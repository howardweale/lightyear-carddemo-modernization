"""Transfer journeys grouped by the opening balances and payment terms."""


# Columns follow the four commits in order. The first row is the control.
_CUTS = (
    (None, None, None, None),
    ("before", None, None, None),
    ("after", None, None, None),
    (None, "before", None, None),
    (None, "after", None, None),
    (None, None, "before", None),
    (None, None, "after", None),
    (None, None, None, "before"),
    (None, None, None, "after"),
)

# Disposition, resume fault, remote reply, closing reply.
_SETTLE = ("S", "0", "SENDO", "DONED")
_REVERSE = ("V", "V", "DECLO", "UNDOD")


def _profile(parent, tier, limit, used):
    return f"{parent:06d}{parent:06d}A{tier}{limit:08d}{used:08d}"


def _opening(balance, income, seq, remote):
    ledger = f"{balance:09d}000000000{income:09d}{seq:04d}"
    instruction = "N" + "0" * 39 + "N"
    counterparty = "N" + "0" * 13 + f"{remote:09d}"
    restart = "N" + "0" * 10
    return ledger + instruction + counterparty + restart


def _write(command, cut, reply):
    attempts = [(command, cut, reply)]
    if cut == "before":
        attempts.append((command, None, reply))
    return attempts


def _group(first, profile, opening, terms, days, probe, outcome, fee):
    order, alternate, larger = terms
    start, finish = days
    disposition, fault, decision, closure = outcome

    for number, cuts in enumerate(_CUTS, first):
        key = f"{number:06d}"
        book, send, close, mark = cuts
        submit = f"P{key}{order}{start}"
        excess = f"P{key}{larger}{start}0"
        resume = f"R{key}{order}{finish}"
        advance = resume + fault
        inquiry = (f"Q{key}{order}{finish}0", None, "INQRX")
        duplicate = (f"P{key}{alternate}{finish}I", None, "DUPLX")
        retry = (resume + "D", None, "RETRX")
        busy = (resume + "K", None, "BUSYX")

        # The same larger order is a conflict once the original is booked.
        if probe == "LIMTX":
            initial = (f"R{key}{order}{start}0", None, "NONEX")
            waiting = [
                duplicate,
                (f"P{key}{larger}{finish}0", None, "CONFX"),
                (resume + "T", None, "TIMEX"),
            ]
            decided = [inquiry, retry]
            closed = [busy, inquiry]
        else:
            initial = (f"Q{key}{order}{start}0", None, "INQRX")
            waiting = [
                (f"R{key}{order}{start}T", None, "TIMEX"),
                (excess, None, "CONFX"),
                (f"Q{key}{order}{start}0", None, "INQRX"),
            ]
            decided = [retry, duplicate]
            closed = [duplicate, busy]

        steps = [
            initial,
            (submit + "I", None, "IMSEX"),
            (excess, None, probe),
            (submit + "D", None, "RETRX"),
        ]
        steps += _write(submit + "0", book, "BOOKD")
        if book == "after":
            steps.append((submit + "0", None, "DUPLX"))
        steps += waiting

        # After a lost resume reply the identical command advances one step.
        # Skip intervening probes so that this replay is always immediate.
        steps += _write(advance, send, decision)
        if send != "after":
            steps += decided
        steps += _write(advance, close, closure)
        if close != "after":
            steps += closed
        steps += _write(advance, mark, "MARKK")
        steps += [(advance, None, "SAMEX"), inquiry]
        yield key, profile, opening, steps, disposition, fee


def cases():
    """Yield each control followed by its eight interrupted variants."""
    # Terms give packed principal and flags for the order, retry and excess.
    # Tier 1 rounds 18.5 up. Both the final version and remote reach capacity.
    yield from _group(
        first=400101,
        profile=_profile(163928, 1, 12_345_678, 12_340_678),
        opening=_opening(8_000, 31_409, 9997, 999_994_999),
        terms=("0005000C00", "0005000FC0", "0005001C00"),
        days=("364", "365"),
        probe="LIMTX",
        outcome=_SETTLE,
        fee=19,
    )

    # The tier 3 cap applies before the staff discount and urgent surcharge.
    yield from _group(
        first=400201,
        profile=_profile(748312, 3, 99_999_999, 0),
        opening=_opening(4_001_825, 999_998_174, 0, 0),
        terms=("4000000FC0", "4000000C00", "4000001FC0"),
        days=("001", "002"),
        probe="FUNDX",
        outcome=_SETTLE,
        fee=1825,
    )

    # Tier 2 rounds 34.5 up before adding the urgent surcharge.
    yield from _group(
        first=400301,
        profile=_profile(529647, 2, 90_000, 75_000),
        opening=_opening(77_711, 0, 98, 12_305),
        terms=("0015000F80", "0015000C40", "0015001F80"),
        days=("099", "100"),
        probe="LIMTX",
        outcome=_REVERSE,
        fee=110,
    )

    # Half the minimum rounds down. The reservation exhausts spendable funds.
    yield from _group(
        first=400401,
        profile=_profile(836471, 3, 7, 3),
        opening=_opening(5, 45_627, 4392, 851_000_902),
        terms=("0000001C40", "0000001F80", "0000002C40"),
        days=("009", "010"),
        probe="FUNDX",
        outcome=_REVERSE,
        fee=4,
    )
