"""Intel execution boundary. The attended custody controller calls once, inside its private window."""
from hashlib import file_digest
import json
import os
from pathlib import Path

from tools.posttran_private import exporter, generator, receiver
from tools.posttran_private.admission import canonical, require, sha, verified_members

BIN = {"oracle":"7d02aa89a459233edbe8d4512294af43aa9679441fe4748090b2bf2aaec826ec",
       "ACCTFILE":"b45d5f302a3f08e84f36302161888c82b3349dd8b4652a297a4c763770712615",
       "TCATBALF":"61aa5b76ede9d05bd20516ea42b16762b5c14dee7d2ec2e8d5b6c10df651eba0",
       "TRANFILE":"00cbbfc30a15f8056561fba873797e9d05b9028e429f99c52df31cd8e29db355",
       "XREFFILE":"e3421e7da49a6fcdde7157e0a93ff51346fe50821a18dce42bf4ba1900d8d448",
       "age":"eb7dd1b518f0a307c99cd97782623c5321da049154b04acd2d98d21aa7bc9b2c",
       "runtime_closure":"419994ad0d01ccf1be098ee5babfc5f783a73dfdd009fcc8df3a042e4c8efffc",
       "domain":receiver.DOMAIN, "suite":receiver.SUITE,
       "coverage":"d2d76d69c24e362f7208c555de282a47c54807a54db6ac8ba3a61e3822764ae3"}


def executable_closure(files, policy_path):
    for role, expected in BIN.items():
        f = files[role]
        require(file_digest(f,"sha256").hexdigest() == expected, role + "-closure")
        f.seek(0)
    for module in (generator, exporter, receiver):
        role = module.__name__.split(".")[-1]
        require(sha(Path(module.__file__).read_bytes()) == sha(files[role].read()), role + "-implementation")
        files[role].seek(0)
    coverage = json.loads(files["coverage"].read())
    require(coverage["case_count"] == 64 and coverage["per_stratum"] == 4 and
            tuple(coverage["strata"]) == generator.STRATA and coverage["outcome_resampling"] is False,
            "coverage-implementation")
    policy_raw = policy_path.read_bytes()
    require(policy_raw == files["generator_policy"].read(), "generator-policy-lock")
    policy = json.loads(policy_raw)
    require(policy["generator_sha256"] == sha(Path(generator.__file__).read_bytes()) and
            policy["domain_policy_sha256"] == receiver.DOMAIN and policy["coverage_sha256"] == BIN["coverage"]
            and policy["permitted_runtime_interventions"] == [] and policy["stable_store_required"] is True
            and policy["use_outcome_to_resample"] is False, "domain-implementation")


def run(root, lock_bytes, approved_lock, operation, scratch, destination, controls):
    """Controls provide the independently authenticated custody, immutable runtime and decision ports.

    Called only with the integrated operator controller. No default implementation or permissive shim.
    """
    with verified_members(root, lock_bytes, approved_lock, domain="private") as held:
        executable_closure(held, Path(generator.__file__).with_name("generator-policy.json"))
        exporter.volatile_root(scratch)
        deadline = controls.verify_host_runtime_and_custody(held, operation)
        controls.issue_generation(operation, approved_lock)
        controls.claim(operation)
        destination.mkdir(mode=0o700, exist_ok=False)
        completion = receiver.encrypt(held, approved_lock, operation, scratch, destination, deadline)
        completion["postflight_sha256"] = controls.closing_checkpoint(operation)
        runtime = controls.directory / "RUNTIME-READBACK.json"
        observation = runtime.read_bytes()
        require(sha(observation) == controls.joins["runtime"], "runtime-readback-pin")
        measured = json.loads(observation)
        completion.update(windows_exposure=measured["windows_scope"],
                          windows_record_sha256=measured["windows_record_sha256"],
                          runtime_readback_sha256=sha(observation),
                          key_continuity_sha256=controls.joins["key_continuity"])
        raw = canonical(completion)
        with receiver.exclusive(destination/"completion.json") as output:
            output.write(raw)
            output.flush()
            os.fsync(output.fileno())
        fd = os.open(destination, os.O_DIRECTORY | os.O_RDONLY)
        try:
            os.fsync(fd)
        finally:
            os.close(fd)
        return canonical({"commitment_sha256":sha(raw),"schema":"heldout-public-commitment/1"})
