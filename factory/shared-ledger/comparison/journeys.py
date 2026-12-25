"""Fixed transaction schedules and independent end images for Crosscurrent."""


def _command(op, mid, key, day, ticket, mwant, iwant, amount=0, flag="0", fault=0):
    return (
        f"{op}{mid}{key}{day:04d}{ticket:05d}{mwant:05d}{iwant:03d}"
        f"{amount:07d}{flag}{fault}"
    )


def _merchant(mid, plan, day, mrev, free, held, pool, paid, limit, bseq, bbase):
    # All initial and final images have an open gate and phase zero.
    return (
        f"{mid}{plan}O{day:04d}{mrev:05d}"
        f"{free:08d}{held:08d}{pool:08d}{paid:08d}{limit:08d}"
        f"0{bseq:05d}{bbase:05d}"
    )


def _unused(mid, ref):
    return mid + ref + "U" + "0" * 32


def _item(mid, ref, state, irev, face, bond, speed, stamp, iseq, ibase):
    return (
        f"{mid}{ref}{state}{irev:03d}{face:07d}{bond:07d}"
        f"{speed}{stamp:04d}{iseq:05d}{ibase:05d}"
    )


def _ordered(mid, online_first):
    rush = _command("R", mid, "LARK", 4826, 38, 0, 0, 6005, "E")
    carry = _command("R", mid, "IBIS", 4826, 64, 1, 0, 3921, "N")
    release = _command("P", mid, "LARK", 4826, 52, 2, 1, 6005)
    sweep = _command("S", mid, "0000", 4826, 70, 2, 0)
    probe = _command("R", mid, "TERN", 4826, 83, 4, 0, 2900, "E")

    # At revision 2 the holds total 10247 against room of 9976.
    # Releasing LARK puts both held and room at exactly 3971.
    if online_first:
        name = "online-first"
        winner = (release, "PAID", "P", "")
        waiter = sweep
        refreshed = _command("S", mid, "0000", 4826, 70, 3, 0)
        lost = (refreshed, "SWPT", "B", "post")
        # Sweep 776 from 2588. The resulting 3031 covers TERN exactly.
        decision = (probe, "BOOK", "R", "")
        inquiry = (_command("I", mid, "TERN", 4826, 0, 5, 1, fault=2), "HELD", "X", "")
        repeat_sweep = _command("S", mid, "0000", 4826, 92, 5, 0, fault=2)
        close = _command("C", mid, "0000", 4826, 92, 5, 0)
        settle = _command("P", mid, "IBIS", 4827, 97, 6, 1, 3921)
        final_merchant = _merchant(mid, "B", 4827, 7, 0, 3031, 1862, 3921, 9976, 92, 5)
        final_items = {
            "0000": _unused(mid, "0000"),
            "LARK": _item(mid, "LARK", "P", 2, 6005, 271, "E", 4826, 52, 2),
            "IBIS": _item(mid, "IBIS", "P", 2, 3921, 50, "N", 4827, 97, 6),
            "TERN": _item(mid, "TERN", "H", 1, 2900, 131, "E", 4826, 83, 4),
        }
    else:
        name = "batch-first"
        winner = (sweep, "SWPT", "B", "")
        waiter = release
        refreshed = _command("P", mid, "LARK", 4826, 52, 3, 1, 6005)
        lost = (refreshed, "PAID", "P", "post")
        # Sweep 231 from 2317. The late bond stays in reserve, leaving 2486 free.
        decision = (probe, "CASH", "X", "")
        inquiry = (_command("I", mid, "TERN", 4826, 0, 4, 0, fault=2), "IDLE", "X", "")
        repeat_sweep = _command("S", mid, "0000", 4826, 92, 4, 0, fault=2)
        close = _command("C", mid, "0000", 4826, 92, 4, 0)
        settle = _command("P", mid, "IBIS", 4827, 97, 5, 1, 3921)
        final_merchant = _merchant(mid, "B", 4827, 6, 2486, 0, 2407, 3921, 9976, 92, 4)
        final_items = {
            "0000": _unused(mid, "0000"),
            "LARK": _item(mid, "LARK", "P", 2, 6005, 271, "E", 4826, 52, 3),
            "IBIS": _item(mid, "IBIS", "P", 2, 3921, 50, "N", 4827, 97, 5),
            "TERN": _unused(mid, "TERN"),
        }

    return {
        "name": name,
        "merchant": _merchant(mid, "B", 4826, 0, 12502, 0, 2317, 0, 9976, 0, 0),
        "items": {key: _unused(mid, key) for key in ("0000", "LARK", "IBIS", "TERN")},
        "race": 3,
        "steps": [
            (rush, "BOOK", "R", ""),
            (carry, "BOOK", "R", "post"),
            (carry, "ECHO", "X", ""),
            winner,
            (waiter, "MVER", "X", ""),
            lost,
            (refreshed, "ECHO", "X", ""),
            (winner[0], "ECHO", "X", ""),
            decision,
            inquiry,
            (repeat_sweep, "DONE", "X", ""),
            (close, "NEXT", "B", "post"),
            (close, "ECHO", "X", ""),
            (carry, "ECHO", "X", ""),
            (settle, "PAID", "P", "pre"),
            (settle, "PAID", "P", ""),
        ],
        "final_merchant": final_merchant,
        "final_items": final_items,
    }


def _competing():
    mid = "K03"
    # Either debit fits alone. Their charges of 4291 and 3431 exceed cash by one.
    first = _command("R", mid, "WREN", 7319, 119, 0, 0, 4155, "E")
    second = _command("R", mid, "DOVE", 7319, 201, 0, 0, 3347, "N")
    refreshed = _command("R", mid, "DOVE", 7319, 201, 1, 0, 3347, "N")
    busy = _command("V", mid, "WREN", 7319, 146, 1, 1, fault=1)
    failed = _command("V", mid, "WREN", 7319, 146, 1, 1, fault=2)
    reverse = _command("V", mid, "WREN", 7319, 146, 1, 1)
    clash = _command("V", mid, "WREN", 7319, 146, 1, 1, flag="N", fault=1)
    reuse = _command("R", mid, "WREN", 7319, 152, 2, 2, 9999, "N", 2)
    funded = _command("R", mid, "DOVE", 7319, 201, 2, 0, 3347, "N")
    pay = _command("P", mid, "DOVE", 7319, 208, 3, 1, 3347)
    inquiry = _command("I", mid, "WREN", 7319, 0, 4, 2)
    return {
        "name": "competing-debits",
        "merchant": _merchant(mid, "C", 7319, 0, 7721, 0, 127, 0, 9903, 0, 0),
        "items": {key: _unused(mid, key) for key in ("0000", "WREN", "DOVE")},
        "race": 0,
        "steps": [
            (first, "BOOK", "R", ""),
            (second, "MVER", "X", ""),
            (refreshed, "CASH", "X", ""),
            (busy, "BUSY", "X", ""),
            (failed, "FAIL", "X", ""),
            (reverse, "BACK", "V", "post"),
            (reverse, "ECHO", "X", ""),
            (first, "PAST", "X", ""),
            (clash, "CLSH", "X", ""),
            (reuse, "REST", "X", ""),
            (funded, "BOOK", "R", "pre"),
            (funded, "BOOK", "R", ""),
            (reverse, "ECHO", "X", ""),
            (pay, "PAID", "P", "post"),
            (pay, "ECHO", "X", ""),
            (inquiry, "VOID", "X", ""),
        ],
        "final_merchant": _merchant(mid, "C", 7319, 4, 4290, 0, 211, 3347, 9903, 0, 0),
        "final_items": {
            "0000": _unused(mid, "0000"),
            "WREN": _item(mid, "WREN", "V", 2, 4155, 136, "E", 7319, 146, 1),
            "DOVE": _item(mid, "DOVE", "P", 2, 3347, 84, "N", 7319, 208, 3),
        },
    }


def plans():
    return [_ordered("K01", True), _ordered("K02", False), _competing()]
