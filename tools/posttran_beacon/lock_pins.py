"""Join the signed execution pins to the reconstructed successor lock."""
from .schema import canonical, decode, digest, fields, pin, require


def bind(raw, expected_lock, plan):
    require(digest(raw) == expected_lock == plan["pins"]["execution_lock"], "execution-lock")
    lock = decode(raw)
    require(lock["schema"] == "posttran-beacon-execution-lock/1", "lock-version")
    members = lock["members"]["static_members"]
    deployed = lock["members"]["deployed"]
    def blob(name):
        return members[name]["sha256"]
    def group(names):
        return digest(canonical({k:members[k] for k in names}))
    actual = {role:blob("legacy/"+role) for role in ("coverage","oracle","exporter","generator")}
    actual.update(task_freeze=blob("review/FREEZE.json"),encoder=blob("review/serializer.py"),
                  exclusions=blob("review/BEACON-EXCLUSIONS.json"),
                  result_policy=blob("git/tools/posttran_beacon/result-policy.json"),
                  verifier=digest(canonical({"source":group(lock["roles"]["verifier"]),
                                             "native":deployed["quicknet_native"]})),
                  scoring=group(["git/tools/posttran_beacon/score.py","review/WORKER.json","legacy/exporter"]),
                  runtime=digest(canonical(deployed)),
                  protocol=group(["git/tools/posttran_beacon/paired_run.py","git/tools/posttran_beacon/scheduler.py",
                                  "git/tools/posttran_beacon/run_record.py","git/tools/posttran_beacon/operator_sign.py",
                                  "git/tools/posttran_beacon/operator/sign_v3.py","git/tools/posttran_beacon/command.py"]))
    require(all(plan["pins"][k] == v for k,v in actual.items()), "mandate-role-binding")
    return actual
