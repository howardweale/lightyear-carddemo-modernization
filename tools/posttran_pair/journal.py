"""Single offline, operator-only Tower command for a closed sitting's public digest bundle."""
from tools.posttran_pair.cli import Arguments, command
from datetime import datetime
import getpass
import json
from pathlib import Path
import warnings

from tools.posttran_pair.protocol import ACTIONS, HEX, canonical, check_decision, require, sha

SEQUENCES = {"intel-key-test": ("custody", "key-test", "generate"), "intel": ("custody", "generate"), "publication": ("publish",),
             "mac-check": ("offline-check",), "arm": ("issue-seal-preflight","launch")}


def verify_sitting(raw, expected):
    require(sha(raw) == expected, "sitting-digest")
    row = json.loads(raw)
    require(canonical(row) == raw and set(row) == {"schema","sitting","operation","terminal","receipts"}
            and row["schema"] == "posttran-closed-sitting/1" and HEX.fullmatch(row["operation"])
            and row["terminal"] in ("closed","refused") and row["sitting"] in SEQUENCES, "sitting")
    receipts = row["receipts"]
    steps = SEQUENCES[row["sitting"]]
    require(type(receipts) is list and len(receipts) <= len(steps)
            and (row["terminal"] == "refused" or len(receipts) == len(steps)), "receipt-count")
    checked = []
    arm = None
    previous_time = None
    for action, item in zip(steps, receipts):
        require(set(item) == {"decision","sha256","issued_at"} and action in ACTIONS, "receipt-fields")
        decision = item["decision"]
        issued = datetime.fromisoformat(item["issued_at"].replace("Z","+00:00"))
        check_decision(decision, action, issued)
        require(previous_time is None or previous_time <= issued, "receipt-order")
        previous_time = issued
        require(item["sha256"] == sha(canonical(decision)) and row["operation"] == decision["operation"]
                and (arm is None or decision["arm"] == arm), "receipt-join")
        arm = decision["arm"]
        checked.append({"action":action, "sha256":item["sha256"]})
    return {"sitting_sha256":expected, "operation":row["operation"], "sitting":row["sitting"],
            "terminal":row["terminal"], "receipts":checked}


def existing(events, payload):
    matches = [e for e in events if e["kind"] == "posttran_sitting_receipts_recorded" and
               e["payload"]["operation"] == payload["operation"] and e["payload"]["sitting"] == payload["sitting"]]
    if not matches:
        return None
    require(len(matches) == 1 and matches[0]["payload"] == payload, "sitting-conflict")
    return matches[0]["content_sha256"]


def append(root, authority_path, payload):
    from lightyear_control_tower.console import ConsoleService
    from lightyear_factory.tower_authority import configured_authority
    from tools.factory_install.journal_head import verified_head
    trust = configured_authority()
    require(trust is not None, "existing-governing-authority")
    config = json.loads(authority_path.read_bytes())
    require(config["console_scope"] == "factory", "factory-scope")
    public_key = authority_path.parent / config["public_key"]
    require(public_key.read_bytes() == trust.public_key, "authority-key")
    before = verified_head(root, public_key)
    # Readback can be repeated without login or a second event. Verify the complete chain first.
    import sqlite3
    from contextlib import closing
    database = root / "work/control-tower/scopes/factory/decisions.sqlite3"
    with closing(sqlite3.connect(database.resolve().as_uri()+"?mode=ro",uri=True)) as db:
        saved = existing([json.loads(s) for s, in db.execute("SELECT envelope FROM events ORDER BY sequence")],payload)
    if saved:
        return saved
    require(before == trust.head, "trusted-head")
    # ConsoleService acquires its existing single-writer lock. Never stop or reconfigure the service.
    service = ConsoleService(root, authority_path)
    token = None
    try:
        require(verified_head(root,public_key) == before, "head-changed")
        with warnings.catch_warnings():
            warnings.simplefilter("error", getpass.GetPassWarning)
            token = service.login(getpass.getpass("Tower operator credential: "))["token"]
        session = service.authenticate(token, "qualification-approver")
        require(session["actor"]["kind"] == "human" and session["actor"]["id"] == "howard", "operator")
        with service.transaction() as db:
            events = service.events(db)
            require(events[-1]["kind"] == "session_started" and events[-1]["previous_sha256"] == before,
                    "session-head")
            result = service.append(db,"posttran_sitting_receipts_recorded",payload,session["actor"],session["id"])
    finally:
        try:
            if token is not None:
                service.logout(token)
        finally:
            service.close()
    verified_head(root, public_key)
    with closing(sqlite3.connect(database.resolve().as_uri()+"?mode=ro",uri=True)) as db:
        saved = existing([json.loads(s) for s, in db.execute("SELECT envelope FROM events ORDER BY sequence")],payload)
    require(saved == result["content_sha256"], "append-readback")
    return saved


def main():
    parser = Arguments()
    parser.add_argument("sitting", type=Path)
    parser.add_argument("reviewed_sha256")
    parser.add_argument("--root", required=True, type=Path)
    parser.add_argument("--authority", required=True, type=Path)
    args = parser.parse_args()
    evidence = verify_sitting(args.sitting.read_bytes(), args.reviewed_sha256)
    print("TOWER-RECEIPTS-RECORDED", append(args.root,args.authority,evidence))


if __name__ == "__main__":
    raise SystemExit(command("TOWER-AUDIT-REFUSED", main))
