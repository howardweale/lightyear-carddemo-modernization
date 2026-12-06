"""Installed-mode entry gate. None of the independent pins are read from the request."""
from .lock_pins import bind
from .lock_review import measure_files, verify_installed
from .mandate import mandate
from .schema import canonical, digest, require


def verify_before_use(install, raw):
    plan, _ = mandate(raw)
    trusted = install.approved_lock_inputs()
    evidence = install.lock_files()
    static = measure_files(evidence.static)
    deployed = measure_files(evidence.deployed)
    measured = {"static_members":static,"deployed":deployed}
    checked = verify_installed(trusted.lock, measured, evidence.source_map, trusted.source_map,
                               evidence.review, trusted.review, trusted.candidate)
    bind(canonical(checked), trusted.lock, plan)
    require(digest(install.tsa_ca) == static["review/tsa-ca.pem"]["sha256"], "tsa-ca")
    require(install.quicknet_binary_sha256 == deployed["quicknet_native"]["sha256"]
            and install.operator_python_sha256 == deployed["operator_python"]["sha256"]
            and install.operator_helper_sha256 == static["git/tools/posttran_beacon/operator/sign_v3.py"]["sha256"],
            "executable-alias")
    # Installation checks descriptor identity, ownership, mounts, read-only executables,
    # sandboxed candidate, deployment-specific smoke receipts and key designations.
    install.verify_live_identity_and_isolation(checked, plan)
