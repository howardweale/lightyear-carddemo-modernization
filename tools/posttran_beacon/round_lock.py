"""Compute the round only from the authenticated freeze and verified RFC 3161 time."""
from base64 import b64encode
from datetime import datetime, timedelta, timezone

from .schema import canonical, decode, digest, require

EPOCH = datetime(1970, 1, 1, tzinfo=timezone.utc)
MICROS = 1_000_000


def derive_round_lock(plan, freeze_bytes, query, response, verified_time):
    # audit() first matches freeze_bytes to the verified Tower projection and
    # obtains verified_time from timestamp() over these exact DER objects.
    freeze = decode(freeze_bytes)
    closure = freeze["terminal_utc_second"]
    when = datetime.fromisoformat(verified_time)
    require(when.utcoffset() == timedelta(0), "freeze-utc")
    elapsed = when - EPOCH
    instant_us = (elapsed.days * 86400 + elapsed.seconds) * MICROS + elapsed.microseconds
    require(closure * MICROS <= instant_us < (closure + 600) * MICROS, "freeze-token-window")
    deadline = min(plan["freeze_before"], closure + 900)
    require(instant_us + MICROS < plan["freeze_before"] * MICROS, "freeze-void-deadline")
    genesis = plan["chain"]["genesis"]
    period_us = plan["chain"]["period"] * MICROS
    offset = instant_us + (1800 - genesis) * MICROS
    require(offset >= 0, "chain-genesis")
    round_number = 1 + (offset + period_us - 1) // period_us
    # Whatever timestamp was eligible, its R is at least closure + 1800.
    # The complete immutable selector must be archived by closure + 900.
    record = canonical({"schema": "posttran-beacon-round-lock/1", "pair": plan["pair"],
                        "commitment_sha256": freeze["commitment_sha256"],
                        "freeze_sha256": digest(freeze_bytes), "query_sha256": digest(query),
                        "response_sha256": digest(response), "chain_sha256": plan["chain"]["hash"],
                        "query_der_b64": b64encode(query).decode("ascii"),
                        "response_der_b64": b64encode(response).decode("ascii"),
                        "gen_time_utc": when.isoformat(timespec="microseconds"),
                        "reveal_round": round_number})
    return record, deadline, round_number
