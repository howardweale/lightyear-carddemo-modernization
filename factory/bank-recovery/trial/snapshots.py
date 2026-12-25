"""Independent fixtures. A key identifies a control and its local variations."""

_WIRE = (
    "{op}{key:06d}{packed}{flags:02X}{day:03d}{fault}"
    "{parent:06d}{child:06d}{status}{tier}{limit:08d}{used:08d}"
    "{balance:09d}{suspense:09d}{income:09d}{seq:04d}"
    "{stage}{saved:06d}{amount:07d}{fee:06d}{stamp:03d}{ver:04d}"
    "{token:06d}{endday:03d}{endver:04d}{result}"
    "{receipt}{ref:06d}{paid:07d}{remote:09d}"
    "{mark}{cursor:06d}{seen:04d}"
)


def _case(row, family, rule, expected, **changes):
    return family, rule, _WIRE.format_map(row | changes), expected


def _new(key, amount, tier, flags, sign):
    customer = 200000 + key % 99000
    return dict(
        op="P", key=key, packed=f"{amount:07d}{sign}", flags=flags,
        day=1 + key % 365, fault="0", parent=customer, child=customer,
        status="A", tier=tier, limit=99999999, used=key * 17389 % 80000000,
        balance=20000000 + key * 104729 % 900000000, suspense=0,
        income=key * 31337 % 900000000, seq=key % 9998,
        stage="N", saved=0, amount=0, fee=0, stamp=0, ver=0,
        token=0, endday=0, endver=0, result="N",
        receipt="N", ref=0, paid=0, remote=key * 65537 % 900000000,
        mark="N", cursor=0, seen=0,
    )


# Each tier has 20 principals. Fees are fixed in flag order 00, 40, 80, C0.
# The triples around 5000, 15000 and 25000 bracket exact half units.
_PRICES = (
    (1, (1, 2297, 2298, 2567), (9, 4, 84, 79)),
    (1, (2568,), (10, 5, 85, 80)),
    (1, (4999,), (18, 9, 93, 84)),
    (1, (5000, 5001), (19, 9, 94, 84)),
    (1, (10000,), (37, 18, 112, 93)),
    (1, (14999,), (55, 27, 130, 102)),
    (1, (15000, 15001), (56, 28, 131, 103)),
    (1, (24999,), (92, 46, 167, 121)),
    (1, (25000, 25001), (93, 46, 168, 121)),
    (1, (945810,), (3499, 1749, 3574, 1824)),
    (1, (945811, 946081, 946082, 9999999), (3500, 1750, 3575, 1825)),
    (2, (1, 3695, 3696, 4130), (9, 4, 84, 79)),
    (2, (4131,), (10, 5, 85, 80)),
    (2, (4999,), (11, 5, 86, 80)),
    (2, (5000, 5001), (12, 6, 87, 81)),
    (2, (10000,), (23, 11, 98, 86)),
    (2, (14999,), (34, 17, 109, 92)),
    (2, (15000, 15001), (35, 17, 110, 92)),
    (2, (24999,), (57, 28, 132, 103)),
    (2, (25000, 25001), (58, 29, 133, 104)),
    (2, (1521521,), (3499, 1749, 3574, 1824)),
    (2, (1521522, 1521956, 1521957, 9999999), (3500, 1750, 3575, 1825)),
    (3, (1, 4999, 5000, 5001, 7727, 7728, 8636), (9, 4, 84, 79)),
    (3, (8637,), (10, 5, 85, 80)),
    (3, (10000,), (11, 5, 86, 80)),
    (3, (14999,), (16, 8, 91, 83)),
    (3, (15000, 15001), (17, 8, 92, 83)),
    (3, (24999,), (27, 13, 102, 88)),
    (3, (25000, 25001), (28, 14, 103, 89)),
    (3, (3181363,), (3499, 1749, 3574, 1824)),
    (3, (3181364, 3182272, 3182273, 9999999), (3500, 1750, 3575, 1825)),
)


def _boundaries():
    key = 100001
    for tier, principals, fees in _PRICES:
        for amount in principals:
            for flags, fee in zip((0, 64, 128, 192), fees, strict=True):
                need = amount + fee
                for index, sign in enumerate("CFFC"):
                    row = _new(key, amount, tier, flags, sign)
                    key += 1
                    if index == 0:
                        row.update(used=0, income=0, seq=0, day=1)
                    elif index == 1:
                        row.update(used=99999999 - amount, income=999999999 - fee,
                                   seq=9997, day=365)
                    ceiling = row["used"] + amount
                    row.update(limit=ceiling, balance=need)
                    yield _case(row, "clean", "both_exact", "BOOKD")
                    yield _case(row, "clean", "funds_spare", "BOOKD", balance=need + 1)
                    if index != 1:
                        yield _case(row, "clean", "limit_spare", "BOOKD", limit=ceiling + 1)
                    yield _case(row, "exception", "fee_short", "FUNDX", balance=need - 1)
                    yield _case(row, "exception", "principal_only", "FUNDX", balance=amount)
                    yield _case(row, "exception", "limit_short", "LIMTX", limit=ceiling - 1)


# Stage, receipt and mark identify a fixture. The two columns give ordinary
# P and R controls. Only the listed faults change those R controls.
_SHAPES = (
    ("NNN", "BOOKD", "NONEX", {}),
    ("WNN", "DUPLX", "SENDO", {"T": "TIMEX", "V": "DECLO"}),
    ("WSN", "DUPLX", "DONED", {"D": "RETRX"}),
    ("WVN", "DUPLX", "UNDOD", {"D": "RETRX"}),
    ("SSN", "DUPLX", "MARKK", {"K": "BUSYX"}),
    ("VVN", "DUPLX", "MARKK", {"K": "BUSYX"}),
    ("SSS", "DUPLX", "SAMEX", {}),
    ("VVV", "DUPLX", "SAMEX", {}),
)


def _snapshot(key, i, shape, *, room=False):
    # Small, capped and exact whole-unit fees, independent of the price grid.
    lots = 1 + key % 94
    amount, tier, flags, fee = (
        (1, 1, 0, 9),
        (9999999, 3, 192, 1825),
        (1 + key * 19 % 8000, 3, 128, 84),
        (1600000 + key * 103 % 8400000, 2, 64, 1750),
        (10000 * lots, 1, 0, 37 * lots),
        (10000 * lots, 2, 128, 23 * lots + 75),
        (5000, 1, 192, 84),
    )[i % 7]
    row = _new(key, amount, tier, flags, "CF"[i % 2])
    if room:
        # Leave space for neighbors on both sides of the valid intervals.
        stamp = 2 + key % 190
        end = stamp + i % 77
        day = end + key % 97
        ver, lag = 1 + key % 9995, (i + i // 6) % 3
    else:
        stamp, end, day = (
            (1, 1, 1), (1, 1, 365), (1, 365, 365), (365, 365, 365),
            (17, 177, 281),
        )[i % 5]
        ver, lag = ((1, 0), (9998, 0), (9997, 1), (31, 205))[i % 4]
        # A restored fee is historical. There is no repricing at import.
        if i in (17, 18):
            fee = (0, 999999)[i - 17]
    row.update(day=day, seq=ver - 1)
    if i % 3 == 0:
        row.update(income=0, remote=0)
    stage, receipt, mark = shape
    if stage == "N":
        return row
    if i % 6 == 0:
        row["balance"] = 0
    elif i % 6 == 1:
        row.update(balance=999999999 - amount - fee, remote=999999999 - amount)
    row.update(stage=stage, saved=key, amount=amount, fee=fee,
               stamp=stamp, ver=ver, receipt=receipt, mark=mark)
    if stage == "W":
        row.update(seq=ver, suspense=amount, income=row["income"] + fee)
    else:
        row.update(seq=ver + 1 + lag, token=key, endday=end,
                   endver=ver + 1, result=stage)
    if receipt != "N":
        row["ref"] = key
    if receipt == "S":
        row["paid"] = amount
    # Also fund a possible opposite receipt on a closed refusal. A pending
    # send still needs space to add its principal to the opening balance.
    if receipt == "S" or (room and stage == "V"):
        row["remote"] += amount
    if mark != "N":
        row.update(cursor=key, seen=ver + 1)
    return row


def _submission():
    for i in range(32):
        row = _snapshot(110001 + i, i, "NNN")
        alien = row["parent"] + 1
        yield _case(row, "clean", "submit", "BOOKD")
        for fault in "TVKZ":
            yield _case(row, "clean", "submit_ignored_fault", "BOOKD", fault=fault)
        for rule, expected, change in (
            ("lookup", "IMSEX", dict(fault="I")),
            ("missing_parent", "MISSX", dict(parent=0)),
            ("missing_both", "MISSX", dict(parent=0, child=0)),
            ("absent", "MISSX", dict(status="X")),
            ("missing_child", "TREEX", dict(child=0)),
            ("wrong_child", "TREEX", dict(child=alien)),
            ("held", "STOPX", dict(status="H")),
            ("unknown_status", "STOPX", dict(status="Z")),
            ("tier_zero", "TIERX", dict(tier=0)),
            ("tier_four", "TIERX", dict(tier=4)),
            ("tier_nine", "TIERX", dict(tier=9)),
            ("limit_used", "LIMTX", dict(limit=row["used"])),
            ("no_funds", "FUNDX", dict(balance=0)),
            ("last_version_reserved", "FULLX", dict(seq=9998)),
            ("no_versions", "FULLX", dict(seq=9999)),
            ("booking_retry", "RETRX", dict(fault="D")),
        ):
            yield _case(row, "exception", rule, expected, **change)

        # Add one higher-priority failure at a time.
        stacked = dict(fault="D")
        for rule, expected, change in (
            ("full_before_retry", "FULLX", dict(seq=9998)),
            ("fund_before_full", "FUNDX", dict(balance=0)),
            ("limit_before_fund", "LIMTX", dict(limit=0)),
            ("tier_before_limit", "TIERX", dict(tier=0)),
            ("stop_before_tier", "STOPX", dict(status="H")),
            ("tree_before_stop", "TREEX", dict(child=alien)),
            ("miss_before_tree", "MISSX", dict(status="X")),
            ("lookup_before_miss", "IMSEX", dict(fault="I")),
            ("bits_before_lookup", "BITSX", dict(flags=193)),
            ("zero_before_bits", "ZEROX", dict(packed="0000000F")),
            ("pack_before_zero", "PACKX", dict(packed="0000000D")),
        ):
            stacked.update(change)
            yield _case(row, "exception", rule, expected, **stacked)


def _decode():
    for i, (shape, submit, _, _) in enumerate(_SHAPES):
        row = _snapshot(120001 + i, i, shape)
        packed = row["packed"]
        for high in (0, 64, 128, 192):
            yield _case(row, "clean", "allowed_flags", submit, flags=high)
            for low in range(1, 64):
                yield _case(row, "exception", "reserved_bits", "BITSX", flags=high | low)
        for pos in range(7):
            for bad in "ABCDEF":
                word = packed[:pos] + bad + packed[pos + 1:]
                yield _case(row, "exception", f"packed_digit_{pos}", "PACKX", packed=word)
        for sign in "0123456789ABDE":
            yield _case(row, "exception", "packed_sign", "PACKX", packed=packed[:7] + sign)
        for sign in "CF":
            yield _case(row, "exception", "zero", "ZEROX", packed="0000000" + sign)


def _neighbor(amount):
    return amount - 1 if amount > 1 else 2


def _operations():
    faults = "0IDTVKZ"
    for i in range(32):
        for j, (shape, _, resume, overrides) in enumerate(_SHAPES):
            row = _snapshot(130001 + 10 * i + j, i, shape)
            noise = (
                {}, dict(packed="A000000D"), dict(flags=255), dict(parent=0),
                dict(status="X"), dict(status="H"),
                dict(tier=0, limit=0, child=0),
                dict(packed="0000000C", flags=1, tier=9, status="X"),
            )[i % 8]
            restart = row | noise | dict(op="R")
            for fault in faults:
                family = "exception" if fault in overrides else "clean"
                yield _case(restart, family, "resume_" + shape.lower(),
                            overrides.get(fault, resume), fault=fault)
            fault = faults[i % len(faults)]
            yield _case(restart, "clean", "inquiry", "INQRX", op="Q", fault=fault)
            yield _case(restart, "exception", "unknown_op", "OPERX", op="B", fault=fault)
            if shape != "NNN":
                retry = row | dict(fault=fault)
                if i % 4:
                    retry.update(day=365, status="AHXH"[i % 4], limit=0,
                                 flags=row["flags"] ^ 192, tier=0)
                    retry["packed"] = row["packed"][:7] + "FC"[i % 2]
                other = f"{_neighbor(row['amount']):07d}" + retry["packed"][-1]
                yield _case(retry, "clean", "replay", "DUPLX")
                yield _case(retry, "exception", "conflict", "CONFX", packed=other)
                yield _case(retry, "exception", "bits_before_conflict", "BITSX",
                            packed=other, flags=retry["flags"] | 1)

            # A stale or exhausted version matters only after a receipt.
            if shape[0] == "W":
                for fault in "0DTV":
                    code = overrides.get(fault, resume) if shape == "WNN" else "RACEX"
                    family = "clean" if code == "SENDO" else "exception"
                    yield _case(restart, family, "version_lag", code,
                                seq=row["ver"] + 1, fault=fault)
                    yield _case(restart, family, "version_ceiling", code,
                                seq=9999, ver=9999, fault=fault)


def _instruction_damage(r):
    key, amount, stage = r["key"], r["amount"], r["stage"]
    if stage == "N":
        for field in ("saved", "amount", "fee", "stamp", "ver", "token",
                      "endday", "endver", "result", "suspense"):
            value = {"saved": key, "token": key, "result": "S"}.get(field, 1)
            yield "empty_" + field, "EMPTX", {field: value}
        yield "empty_before_receipt", "EMPTX", dict(token=key, paid=1)
        return

    yield "stage_unknown", "STAGX", dict(stage="Z")
    yield "stage_before_receipt", "STAGX", dict(stage="Z", receipt="Z")
    yield "saved_zero", "LINKX", dict(saved=0)
    yield "saved_other", "LINKX", dict(saved=key + 1)
    yield "amount_zero", "LINKX", dict(amount=0)
    yield "stamp_zero", "LINKX", dict(stamp=0)
    yield "stamp_future", "LINKX", dict(stamp=r["day"] + 1)
    yield "version_zero", "LINKX", dict(ver=0)
    yield "version_ahead", "LINKX", dict(ver=r["seq"] + 1)
    yield "link_before_suspense", "LINKX", dict(saved=key + 1, suspense=int(stage != "W"))

    if stage == "W":
        short = r["fee"] - 1
        yield "hold_absent", "HOLDX", dict(suspense=0)
        yield "hold_wrong", "HOLDX", dict(suspense=_neighbor(amount))
        yield "income_short", "FEESX", dict(income=short)
        yield "waiting_token", "BORDX", dict(token=key)
        yield "waiting_endday", "BORDX", dict(endday=r["day"])
        yield "waiting_endver", "BORDX", dict(endver=r["ver"] + 1)
        yield "waiting_success", "BORDX", dict(result="S")
        yield "waiting_refusal", "BORDX", dict(result="V")
        yield "hold_before_fees", "HOLDX", dict(suspense=0, income=short)
        yield "fees_before_border", "FEESX", dict(income=short, token=key)
        yield "border_before_receipt", "BORDX", dict(result="S", receipt="Z")
    else:
        yield "closed_hold", "CLOSX", dict(suspense=amount)
        yield "token_zero", "CLOSX", dict(token=0)
        yield "token_other", "CLOSX", dict(token=key + 1)
        yield "endday_zero", "CLOSX", dict(endday=0)
        yield "endday_early", "CLOSX", dict(endday=r["stamp"] - 1)
        yield "endday_late", "CLOSX", dict(endday=r["day"] + 1)
        yield "endver_zero", "CLOSX", dict(endver=0)
        yield "endver_unchanged", "CLOSX", dict(endver=r["ver"])
        yield "endver_skip", "CLOSX", dict(endver=r["ver"] + 2)
        yield "endver_ahead", "CLOSX", dict(seq=r["ver"])
        yield "result_absent", "CLOSX", dict(result="N")
        yield "result_opposite", "CLOSX", dict(result="V" if stage == "S" else "S")
        yield "closed_before_receipt", "CLOSX", dict(token=0, receipt="Z")


def _external_damage(r):
    key, amount, receipt = r["key"], r["amount"], r["receipt"]
    yield "receipt_unknown", "ORPHX", dict(receipt="Z")
    yield "receipt_before_restart", "ORPHX", dict(receipt="Z", mark="Z")
    if receipt == "N":
        yield "stray_ref", "ORPHX", dict(ref=key)
        yield "stray_paid", "ORPHX", dict(paid=1)
        if r["stage"] == "N":
            yield "empty_success", "ORPHX", dict(receipt="S")
            yield "empty_refusal", "ORPHX", dict(receipt="V")
    else:
        yield "ref_zero", "ORPHX", dict(ref=0)
        yield "ref_other", "ORPHX", dict(ref=key + 1)
        if receipt == "S":
            yield "paid_zero", "ORPHX", dict(paid=0)
            yield "paid_other", "ORPHX", dict(paid=_neighbor(amount))
            yield "remote_short", "ORPHX", dict(remote=amount - 1)
        else:
            yield "refusal_paid", "ORPHX", dict(paid=amount)

    if r["stage"] in "SV":
        # The opposite outcome is valid in isolation, even for a new success.
        opposite = dict(receipt="V", paid=0) if receipt == "S" else dict(receipt="S", paid=amount)
        missing = dict(receipt="N", ref=0, paid=0)
        yield "pair_opposite", "PAIRX", opposite
        yield "pair_absent", "PAIRX", missing
        yield "pair_before_restart", "PAIRX", missing | dict(mark="Z")
        yield "ref_before_pair", "ORPHX", opposite | dict(ref=key + 1)
    else:
        yield "early_success_mark", "CKPTX", dict(mark="S", cursor=r["saved"])
        yield "early_refusal_mark", "CKPTX", dict(mark="V", cursor=r["saved"])

    yield "mark_unknown", "CKPTX", dict(mark="Z")
    if r["mark"] == "N":
        yield "stray_cursor", "CKPTX", dict(cursor=key)
        yield "stray_seen", "CKPTX", dict(seen=1)
    else:
        yield "mark_opposite", "CKPTX", dict(mark="V" if receipt == "S" else "S")
        yield "cursor_zero", "CKPTX", dict(cursor=0)
        yield "cursor_other", "CKPTX", dict(cursor=key + 1)
        yield "seen_zero", "CKPTX", dict(seen=0)
        yield "seen_old", "CKPTX", dict(seen=r["ver"])
        if r["seq"] > r["endver"]:
            yield "seen_too_new", "CKPTX", dict(seen=r["seq"])
        yield "missing_mark", "CKPTX", dict(mark="N")


def _restoration():
    for i in range(24):
        for j, (shape, submit, resume, _) in enumerate(_SHAPES):
            row = _snapshot(140001 + 10 * i + j, i, shape, room=True)
            family, expected, command = (
                ("clean", "INQRX", dict(op="Q")),
                ("clean", resume, dict(op="R")),
                ("clean", submit, dict(op="P")),
                ("exception", "OPERX", dict(op="Z", flags=255)),
                ("exception", "PACKX", dict(packed="000A000C", fault="I")),
                ("clean", "INQRX", dict(op="Q", flags=255, status="X", fault="D")),
            )[i % 6]
            if family == "exception":
                yield _case(row, "clean", "restore_clean", "INQRX", op="Q")
            row.update(command)
            yield _case(row, family, "restore_control", expected)
            for mutations in (_instruction_damage, _external_damage):
                for rule, code, fields in mutations(row):
                    yield _case(row, "corrupt", rule, code, **fields)


def cases():
    """Yield family, rule, request and code with writer, without line endings."""
    yield from _boundaries()   # 60 * 4 * (6 + 5 + 6 + 6)
    yield from _submission()   # 32 * 32
    yield from _decode()       # 8 * (256 + 42 + 14 + 2)
    yield from _operations()   # 32 * (8 * 9 + 7 * 3 + 3 * 8)
    yield from _restoration()  # 24 * (8 + 268) + 16 * 2 + 8 * 8
