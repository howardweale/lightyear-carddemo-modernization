"""Hosted controls for the bounded source broker. No real participant inputs."""
from copy import deepcopy

from packets import INITIAL, Packets, digest, encode, inventory, require


def controls():
    files = {"N80153.cob": b'call static "N37912" using cc-block *> N25341\n',
             "N37912.sql": b"select 'N80153', 'cc-rate', 'CC-RATE' -- N25341\n",
             "N25341.ctl": b"LOOKUP CC-RATE-EXTRA N801530 # N37912\n" + b"# reserved\n" * 40}
    layout = b"01 cc-block.\n  02 cc-rate pic 9(5).\n"
    ids, guide = inventory(files, layout)
    require(guide["index.json"] == encode({
        "CC-BLOCK": ["N80153"], "CC-RATE": ["N37912"],
        "N25341": [], "N37912": ["N80153"], "N80153": ["N37912"]}), "index leak")
    require(inventory(dict(reversed(list(files.items()))), layout)[1] == guide, "unstable index")
    selected = ["N80153", "N37912"]
    rules = {"N80153": ["N37912"]}
    facts = {"public": ["observed"]}
    broker = Packets(files, ids, selected, rules, facts)
    require(broker.b_size * 115 <= 100 * broker.cap < broker.b_size * 115 + 10000, "rounding")

    def intact(arm, commands):
        raw, receipt = broker.replay(arm, commands)
        require(broker.verify(arm, commands, receipt) == raw, "valid receipt rejected")
        return raw, receipt

    named = ["FILE N80153", "FILE N80153 N37912", "STOP"]
    manual, log = intact("A", named)
    require(set(manual) == {"N80153.cob", "N37912.sql"}, "wrong delivery")
    require(log["attempts"][1]["added"] == {"N37912.sql": digest(files["N37912.sql"])},
            "mixed duplicate charged twice")
    require(log["attempts"][1]["total"] == sum(map(len, manual.values())), "byte accounting")
    defaults = {arm: intact(arm, [line, "STOP"])[0] for arm, line in INITIAL.items()}
    require(defaults["B"] == {**manual, "paths.json": encode(rules)}, "B contents")
    require(defaults["D"] == files, "D contents")
    require(defaults["C"] == {**files, "paths.json": encode(rules), "contracts.json": encode(facts)},
            "C contents")
    require(broker.attempt("A", "FILE N80153", {}) == ("ok", {"N80153.cob": files["N80153.cob"]}),
            "positive file twin")

    denied = [
        ("A", "PAYOUT", {}, "outside"),
        ("A", "", {}, "syntax"),
        ("A", "FILE " + "X"*2044, {}, "syntax"),
        ("A", "FILE N80153\nFILE N37912", {}, "syntax"),
        ("A", "FILE N80153 N00000", {}, "unknown"),
        ("A", "FILE N80153 N80153", {}, "duplicate"),
        ("A", "FILE N80153", manual, "repeat"),
        ("A", "FILE N80153 N25341", {}, "over-cap"),
        ("B", "FILE N80153", {}, "initial"),
        ("B", "FILE N25341", defaults["B"], "over-cap"),
        ("D", INITIAL["C"], {}, "initial"),
        ("C", INITIAL["D"], {}, "initial"),
    ]
    for arm, line, prior, code in denied:
        before = dict(prior)
        require(broker.attempt(arm, line, prior) == (code, {}) and before == prior, "non-atomic refusal")

    def reject(fn, reason):
        try:
            fn()
        except ValueError as exc:
            require(str(exc) == reason, "wrong rejection stage")
            return
        raise AssertionError("expected refusal")

    five = ["FILE N00000"] * 4 + ["FILE N80153"]
    good, final = intact("A", five)
    require(final["automatic"] and len(final["attempts"]) == 5 and len(good) == 1, "round cap")
    reject(lambda: broker.replay("A", five + ["FILE N37912"]), "closed session")
    reject(lambda: broker.replay("A", named + ["FILE N37912"]), "closed session")
    tampered = deepcopy(log)
    tampered["attempts"][0]["added"]["N80153.cob"] = "0" * 64
    reject(lambda: broker.verify("A", named, tampered), "receipt drift")
    reject(lambda: broker.verify("A", named[:2], broker.replay("A", named[:2])[1]), "unfinished session")
    reject(lambda: broker.verify("B", ["STOP"], broker.replay("B", ["STOP"])[1]), "missing default")
    reject(lambda: inventory({**files, "N80153.sql": b"select 1\n"}, layout), "invalid or repeated module")
    return {"intact_arms": 4, "atomic_refusals": len(denied), "rejected_sessions": 5,
            "rejected_inventories": 1, "index_checked": True}
