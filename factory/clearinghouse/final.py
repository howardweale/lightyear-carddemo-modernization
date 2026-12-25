import json
import random


def build(index, rng):
    month, offset = divmod(index, 10)
    day = 30 * month + (1, 2, 6, 7, 14, 15, 16, 20, 29, 30)[offset]
    policy = 1 + (offset + month) % 4
    ceiling = (20000, 24009, 30000, 40001, 60000, 90000, 100001,
               150000, 250000, 300000)[(offset + 3 * month) % 10]
    lead, peer, basic, bank, small, unknown = rng.sample(range(1, 9), 6)
    store, travel, market, absent = rng.sample(range(1, 7), 4)
    keys = rng.sample(range(1, 41), 40)
    probe = keys[-1]
    commands, cuts = [], []

    def send(op, a=0, m=0, slot=0, ref=0, amount=0, code=0, mode="N", date=None):
        d = day if date is None else date
        commands.append(f"{op}{a:02d}{m:02d}{slot:02d}{ref:02d}"
                        f"{amount:06d}{d:03d}{code:02d}{mode}")

    def close(gap, trial=False):
        nonlocal day
        if trial:
            send("DY", mode="F", date=day + gap)
        day += gap
        send("DY")

    def mark(point):
        if index % 8 == point:
            cuts.append(len(commands))

    send("CF", amount=ceiling, code=policy)
    accounts = [(lead, rng.randrange(280000, 300001), 2 + month % 3),
                (peer, rng.randrange(175000, 235000), rng.choice((3, 4))),
                (basic, rng.randrange(159000, 215000), 1),
                (bank, 300000, 4), (small, 10000, 1 + offset % 4)]
    merchants = [(store, rng.choice((1, 2))), (travel, 3 + index % 4 // 2),
                 (market, 1 + (month + 2 * offset) % 4)]
    rng.shuffle(accounts)
    rng.shuffle(merchants)
    for account, opening, tier in accounts:
        send("OA", account, amount=opening, code=tier)
    for merchant, category in merchants:
        send("OM", m=merchant, code=category)

    def wallet():
        u, v, w, x, y, z = keys[:6]
        plan = (offset + month) % 5
        if plan == 0:
            send("CF", amount=20000, code=4)
            send("LD", basic, slot=u, amount=4999)
            send("LD", basic, slot=v, amount=3, mode="F")
            send("LD", basic, slot=v, amount=3)
            send("WD", basic, slot=w, amount=10000)
            send("TR", basic, slot=x, amount=2000, code=bank)
            send("LK", basic)
            send("WD", basic, slot=y, amount=1)
            send("LD", basic, slot=z, amount=5000)
            send("CF", amount=20000, code=3)
            send("WD", basic, slot=y, amount=8000, code=1)
            send("LD", basic, slot=z, amount=14998)
            send("WD", basic, slot=probe, amount=1)
            send("TR", bank, slot=probe, amount=1200, code=basic, mode="F")
        elif plan == 1:
            send("CF", amount=60000, code=1)
            send("TR", bank, slot=u, amount=30001, code=basic)
            send("TR", basic, slot=v, amount=18001, code=bank)
            send("TR", basic, slot=v, amount=18000, code=bank)
            send("TR", bank, slot=w, amount=5999, code=basic)
            send("TR", bank, slot=x, amount=1, code=basic)
            send("TR", basic, slot=x, amount=1, code=bank)
            send("ST", bank, code=1)
            send("CF", amount=60000, code=3)
            send("TR", basic, slot=x, amount=6501, code=bank, mode="F")
            send("TR", basic, slot=x, amount=6501, code=bank)
            send("LD", basic, slot=y, amount=20001, code=1)
            send("WD", bank, slot=z, amount=50001)
            send("TR", basic, slot=probe, amount=1, code=basic)
        elif plan == 2:
            send("CF", amount=40000, code=1)
            send("LD", basic, slot=u, amount=30000)
            send("TR", bank, slot=v, amount=20000, code=basic)
            send("TR", peer, slot=w, amount=1, code=basic)
            send("TR", peer, slot=w, amount=10001, code=basic)
            send("LD", basic, slot=x, amount=10001)
            send("WD", basic, slot=y, amount=30001)
            send("WD", basic, slot=y, amount=30000)
            send("CF", amount=40000, code=2)
            send("LD", basic, slot=x, amount=8000, code=1)
            send("TR", peer, slot=w, amount=1, code=basic)
            send("WD", bank, slot=z, amount=39999, code=1)
            send("TR", bank, slot=w, amount=4000, code=peer)
            send("ST", peer, code=1)
        elif plan == 3:
            send("CF", amount=45001, code=2)
            send("WD", small, slot=u, amount=10000)
            send("AU", small, store, u, amount=10000)
            send("LD", small, slot=u, amount=25, code=1)
            send("LD", small, slot=u, amount=26, code=1)
            send("LK", small, code=1)
            send("LD", small, slot=v, amount=15001)
            send("TR", bank, slot=w, amount=5151, code=small)
            send("LK", small, code=2)
            send("TR", bank, slot=x, amount=309, code=small)
            send("LK", small)
            send("WD", small, slot=x, amount=9999)
            send("TR", small, slot=y, amount=306, code=bank)
            send("LD", bank, slot=z, amount=333)
            send("ST", small)
        else:
            send("CF", amount=300000, code=4)
            send("LD", bank, slot=u, amount=400000, mode="F")
            send("LD", bank, slot=u, amount=400000)
            send("WD", bank, slot=v, amount=300000, code=1)
            send("TR", bank, slot=w, amount=105001, code=peer)
            send("TR", bank, slot=w, amount=105000, code=peer)
            send("LD", bank, slot=x, amount=155000, code=1)
            send("LD", bank, slot=probe, amount=1)
            send("TR", peer, slot=y, amount=45001, code=bank)
            send("TR", peer, slot=y, amount=45000, code=bank)
            send("WD", peer, slot=z, amount=50000)
            send("ST", bank)
            send("QT", slot=w)
        send("QA", basic)
        send("LD", unknown, slot=u, amount=151)
        send("CF", amount=ceiling, code=policy)

    # A split sale shares the first day with the wallet activity.
    order = (month + offset) % 3
    sale, first, second, rebate, early, link = keys[6:12]
    price = min(ceiling, rng.choice((13751, 75001, 160000, 233333)))
    piece = price // rng.choice((2, 3, 5))
    if order == 0:
        wallet()
    send("AU", lead, market, sale, amount=price, code=month % 2, mode="F")
    send("AU", lead, market, sale, amount=price, code=month % 2)
    send("CA", lead, market, first, sale, piece)
    if order == 1:
        wallet()
    send("LK", lead, code=1 + offset % 2)
    send("AU", lead, market, sale, amount=price)
    send("CA", lead, market, second, sale, price - piece, 1)
    send("QT", slot=sale)
    mark(0)
    if index % 8 == 0:
        send("BP", slot=min(first, second), mode="F")
        send("RC", m=market, code=2)
        send("BP", mode="R")
    else:
        send("BP")
    send("RC", m=market, code=1)
    duplicate = index % 3 == 0
    send("DS", lead, market, early, second, price - piece if duplicate else 1639,
         1 if duplicate else 2)
    send("RF", lead, market, rebate, first, 103, 2)
    mark(1)
    if order == 2:
        wallet()
    send("LK", lead, mode="F")
    send("QA", lead)
    send("LK", lead)
    if month % 2:
        send("RF", lead, market, link, first, piece - 104, 1)
        send("RF", lead, market, link, first, piece - 103, 1)
    else:
        send("TR", lead, slot=link, amount=103, code=small)
    send("ST", lead, code=1)
    send("RC", m=market, code=4)
    close(rng.choice((1, 2, 3)), trial=order == 1)

    # Build a mixed-date queue with draws from three merchants.
    cap = rng.choice((20000, 25001, 33333, 40000, 55003))
    send("CF", amount=cap, code=policy % 4 + 1)
    full, large, next_hold, ticket, rental, left, twin, right, short, extra, day_use = keys[12:23]
    fare = rng.randrange(3159, 8701)
    unit, balance = rng.randrange(2301, 5001), rng.randrange(2001, 5000)
    path = (index // 2) % 3

    def purchases():
        send("AU", basic, store, full, amount=cap + 1)
        send("AU", basic, store, full, amount=cap)
        send("CA", basic, store, large, full, cap + 1, 1)
        send("CA", basic, store, large, full, cap - 1)
        send("AU", basic, travel, next_hold, amount=fare, code=2)
        send("CA", basic, travel, ticket, next_hold, fare)
        send("VO", basic, store, ref=full)
        if path == 0:
            send("RJ", basic, store, ref=large, code=1)
            send("CA", basic, travel, ticket, next_hold, fare, 1)
        send("QA", basic)
        send("RC", m=store, code=2)

    def rental_draws():
        send("AU", peer, travel, rental, amount=2 * unit + balance, code=2)
        send("CA", peer, travel, left, rental, unit, mode="F")
        send("CA", peer, travel, left, rental, unit)
        send("CA", peer, travel, twin, rental, unit)
        send("RJ", peer, travel, ref=left, code=3)
        if path != 1:
            send("RJ", peer, travel, ref=twin, code=3, mode="F")
            send("RJ", peer, travel, ref=twin, code=3)
        send("QT", slot=rental)

    opening, following = rng.sample([purchases, rental_draws], 2)
    opening()
    mark(2)
    send("AU", lead, market, short, amount=9127, code=1)
    send("CA", lead, market, extra, short, 4189)
    send("AU", bank, store, day_use, amount=rng.choice((1, 77, 500)), code=1)
    following()
    send("RF", peer, travel, probe, left, 29)
    send("RC", m=travel, code=2)
    send("DY", date=day + 1, mode="F")
    mark(3)
    send("QT", slot=short)
    close(1)
    send("CF", amount=cap + 999, code=2 + index % 3)
    if path == 1:
        send("RJ", basic, store, ref=large, code=2)
        send("RJ", peer, travel, ref=twin, code=2)
    if path != 0:
        send("CA", basic, travel, ticket, next_hold, fare, 1)
    send("CA", peer, travel, right, rental, balance, 1)
    send("CA", lead, market, probe, short, 1)
    send("EX", mode="F")
    mark(4)
    send("QA", lead)
    send("EX")
    send("RC", m=travel, code=3)
    send("BP", slot=twin, mode="F")

    queue = sorted((left, right, ticket, extra))
    stop = queue[rng.randrange(1, 4)]
    send("BP", slot=stop, mode="F")
    if index % 3:
        send("QT", slot=queue[0])
    if index % 3 == 2:
        send("RC", m=travel, code=2)
    cuts.append(len(commands))
    send("QT", slot=stop)
    send("ST", peer, code=2)
    if offset % 2:
        send("LK", peer, code=1)
    send("BP", mode="R")
    send("RC", m=travel, code=1)
    send("QM", m=market)
    send("QT", slot=right)

    # Mix adjustments to both batches with a pair of transfers.
    claim, credit, outward, related, challenge, inward, cancellation, part = keys[23:31]
    related_sale = left if index % 4 < 2 else right
    claim_size = rng.choice((1, 263, 641, 1103))
    credit_size = rng.choice((79, 317, 502))
    partial = offset in (2, 4, 7)
    if partial:
        send("RF", basic, travel, cancellation, ticket, fare - 1011)
        send("DS", basic, travel, challenge, ticket, 1011)
    send("DS", peer, travel, claim, left, claim_size)
    send("TR", peer, slot=outward, amount=rng.randrange(4251, 8901), code=lead)
    send("RV", lead, market, ref=early, code=1 + month % 2)
    send("RF", peer, travel, credit, left, credit_size, mode="F")
    send("LK", peer, code=2)
    send("RF", peer, travel, credit, left, credit_size)
    send("DS", peer, travel, probe, left, 19)
    send("DS", peer, travel, related, related_sale, rng.choice((149, 314, 543)), 2)
    if not partial:
        send("DS", basic, travel, challenge, ticket, fare, 1)
    send("RC", m=travel, code=4)
    mark(5)
    send("RF", basic, travel, probe, ticket, fare, 1)
    send("RV", peer, travel, ref=claim, code=2, mode="F")
    send("RV", peer, travel, ref=claim, code=1 + offset % 2)
    send("QT", slot=left)
    send("TR", lead, slot=inward, amount=1079, code=peer)
    send("LK", peer)
    send("TR", lead, slot=inward, amount=1079, code=peer)
    if partial:
        send("RV", basic, travel, ref=challenge, code=1)
        send("QT", slot=ticket)
    else:
        send("RV", basic, travel, ref=challenge, code=2)
        send("RF", basic, travel, cancellation, ticket, fare, 1)
    send("RF", lead, market, part, extra, 401, 2)
    send("ST", peer, code=1)
    send("RC", m=travel)
    if month % 2:
        send("DS", peer, travel, probe, left, 33, mode="F")
        send("RV", peer, travel, ref=claim, code=1)
    else:
        send("RF", lead, travel, claim, extra, 41)
        send("RJ", peer, travel, ref=right)

    gap = (1, 5, 6, 7, 8, 13, 14, 15, 17, 18, 29, 30, 31, 45, 60, 81)[index % 16]
    send("CF", amount=20001, code=1)
    close(gap, trial=gap > 30)
    mark(6)
    send("RC", m=travel, code=4)
    send("ST", peer, code=2)
    send("RV", peer, travel, ref=related, code=2)
    send("RV", peer, travel, ref=related, code=1)
    send("RF", lead, market, keys[31], extra, 3788, 2 if month % 2 else 0)
    send("ST", lead, code=3)
    send("RC", m=market, code=1)
    if offset in (0, 5):
        for cents in (11000, 13000):
            send("WD", basic, slot=probe, amount=cents, mode="F")
        for cents in (625, 875, 6667, 6668):
            send("LD", basic, slot=probe, amount=cents, mode="F")
        send("ST", basic, code=1)

    # Leave one slot free for overlapping errors until the last day.
    u, v, w, x, draw, other, last = keys[32:39]
    ending = (month + offset // 2) % 3
    if ending == 0:
        buyer, seller = basic, store
        send("AU", basic, store, u, amount=10001, code=1)
        send("AU", basic, market, v, amount=10000)
        send("AU", basic, travel, w, amount=1)
        send("CA", basic, store, draw, u, 1071)
        send("AU", basic, travel, w, amount=1071)
        send("AU", basic, store, x, amount=3)
        send("VO", basic, market, ref=v, mode="F")
        send("VO", basic, market, ref=v)
        send("AU", basic, store, x, amount=3)
        send("CA", basic, store, other, x, 3, 1)
        send("QT", slot=w)
        close(1)
        send("VO", basic, store, ref=u)
        send("EX")
        send("VO", basic, travel, ref=w)
    elif ending == 1:
        buyer, seller = bank, travel
        send("CF", amount=300000, code=3)
        send("AU", bank, travel, u, amount=190000, code=2)
        send("AU", lead, store, v, amount=999, code=1)
        send("CA", bank, travel, draw, u, 100001)
        send("AU", lead, travel, w, amount=501, code=1)
        send("TR", peer, slot=x, amount=30001, code=bank)
        close(4, trial=True)
        send("EX", mode="F")
        send("EX")
        send("QT", slot=v)
        send("CF", amount=20000, code=4)
        send("CA", bank, travel, other, u, 89999, 1)
        send("CF", amount=30001, code=2)
        send("CA", bank, travel, other, u, 89999, 1)
        send("RC", m=travel, code=2)
    else:
        buyer, seller = small, market
        send("LD", small, slot=u, amount=17001, code=offset % 2)
        send("AU", small, market, v, amount=15673)
        send("WD", small, slot=w, amount=12000, mode="F")
        send("TR", bank, slot=x, amount=5001, code=small)
        send("WD", small, slot=w, amount=12000)
        send("CA", small, market, draw, v, 3905)
        send("LK", small, code=2)
        send("CA", small, market, other, v, 3905)
        send("RJ", small, market, ref=other, code=3)
        send("VO", small, market, ref=v)
        close(1)
        send("LK", small, code=2)
        send("ST", small, code=2)
        send("QA", small)
        send("RC", m=market, code=3)
    if index % 2:
        send("BP", slot=draw, mode="F")
        mark(7)
        send("QT", slot=draw)
        send("BP", mode="R")
    else:
        send("BP")
    if index % 3:
        send("RF", buyer, seller, last, draw, 401, mode="F")
        send("RF", buyer, seller, last, draw, 401)
    else:
        send("DS", buyer, seller, last, draw, 513, 2)
        send("RV", buyer, seller, ref=last, code=1)
    send("QT", slot=draw)
    send("RC", m=seller, code=1)
    send("ST", buyer)

    if offset < 3:
        send("QT", slot=probe)
        send("RF", unknown, seller, draw, probe, 5)
        send("CA", buyer, absent, last, probe, 1)
        send("RJ", buyer, seller, ref=probe)
    elif offset < 7:
        send("VO", buyer, seller, ref=draw)
        send("CA", unknown, market, draw, probe, 11)
        send("DS", buyer, seller, probe, draw, 400000)
        send("ZZ")
    else:
        close(360 - day)
        send("EX")
        send("AU", bank, travel, probe, amount=887, code=2)
        send("QT", slot=probe)
    send("ST", buyer, code=3)
    send("QA", buyer)
    send("QM", m=seller)

    assert 130 <= len(commands) <= 180
    assert len(cuts) == 2 and 9 < cuts[0] < cuts[1] < len(commands)
    serials = sorted(rng.sample(range(401, 1000), len(commands)))
    lines = [f"{body}{serial:03d}" for body, serial in zip(commands, serials)]
    assert all(len(line) == 25 for line in lines)
    return {"commands": lines, "cuts": cuts}


generator = random.Random(93852417)
print(json.dumps([build(i, generator) for i in range(80)], separators=(",", ":")))
