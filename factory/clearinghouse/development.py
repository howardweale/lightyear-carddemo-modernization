import json
import random


def scenario(i, rng):
    day = (1, 6, 15, 29, 46, 90, 121, 163, 226, 302)[i]
    limit = 23000 + 1409 * i
    policy = (2, 3, 1, 4, 2, 1, 3, 4, 1, 2)[i]
    a, b, c, absent = rng.sample(range(1, 9), 4)
    shop, hotel, missing = rng.sample(range(1, 7), 3)
    keys = [0] + rng.sample(range(1, 41), 40)
    rows, cuts = [], []

    def add(op, ac=0, mc=0, slot=0, ref=0, amount=0, code=0, mode="N", date=None):
        when = day if date is None else date
        rows.append(f"{op}{ac:02}{mc:02}{keys[slot]:02}{keys[ref]:02}"
                    f"{amount:06}{when:03}{code:02}{mode}")

    def advance(days):
        nonlocal day
        day += days
        add("DY")

    add("CF", amount=limit, code=policy)
    add("OA", a, amount=110000 + 523 * i, code=1)
    add("OA", b, amount=rng.randrange(90000, 150000), code=2 + i % 3)
    add("OA", c, amount=rng.randrange(150000, 260000), code=4 - i % 2)
    add("OM", mc=shop, code=1 + i % 2)
    add("OM", mc=hotel, code=rng.choice((3, 4)))

    def funding():
        if i % 3 == 0:
            add("LD", a, slot=1, amount=4999, mode="F")
            add("LD", a, slot=1, amount=4999)
            add("LD", a, slot=2, amount=3)
            add("WD", a, slot=3, amount=9999 + i % 4, code=i % 2)
            add("TR", b, slot=4, amount=3801, code=a)
            add("TR", a, slot=5, amount=701, code=b)
            add("ST", b)
            add("QA", a)
            add("LD", b, slot=4, amount=200)
        elif i % 3 == 1:
            add("LK", c, code=1)
            add("LD", c, slot=1, amount=6781, code=1)
            add("TR", b, slot=2, amount=4000, code=c)
            add("TR", c, slot=3, amount=111, code=a)
            add("LK", c)
            add("WD", c, slot=3, amount=8888)
            add("TR", c, slot=4, amount=3400, code=b)
            add("TR", b, slot=5, amount=1200, code=c)
            add("QT", slot=2)
        else:
            add("LD", a, slot=1, amount=limit // 3, code=1)
            add("WD", a, slot=2, amount=101)
            add("TR", a, slot=3, amount=202, code=c)
            add("WD", a, slot=4, amount=303, code=1)
            add("LD", a, slot=5, amount=404)
            add("LD", a, slot=6, amount=505)
            add("QT", slot=6)
            add("LK", a)
            add("ST", a, code=1)

    if i < 5:
        funding()
    if i % 2 == 0:
        add("AU", a, shop, 7, amount=limit)
        add("CA", a, shop, 8, 7, limit - 1, 1)
        add("CA", a, shop, 8, 7, limit - 1)
        add("AU", a, hotel, 9, amount=2503, code=2)
        add("CA", a, hotel, 10, 9, 2503, 1)
        add("RJ", a, shop, ref=8, code=1, mode="F")
        add("RJ", a, shop, ref=8, code=1)
        add("CA", a, hotel, 10, 9, 2503, 1)
        add("VO", a, shop, ref=7)
        add("QT", slot=8)
        add("RC", mc=shop, code=3)
        buyer = a
    else:
        add("AU", b, hotel, 9, amount=9051)
        add("AU", a, shop, 7, amount=limit - 17)
        add("CA", b, hotel, 10, 9, 4500)
        add("CA", a, shop, 8, 7, 3201)
        add("LK", a, code=1)
        add("VO", a, shop, ref=7)
        add("CA", b, hotel, 11, 9, 4551, 1)
        add("RJ", b, hotel, ref=11)
        add("LK", a)
        add("RC", mc=hotel, code=2)
        add("QT", slot=9)
        buyer = b
    if i >= 5:
        funding()
    if i % 3 == 0:
        cuts.append(len(rows))

    part = rng.randrange(1901, 7300)
    add("AU", c, hotel, 12, amount=2 * part + 307, code=2)
    add("CA", c, hotel, 13, 12, part)
    add("AU", b, shop, 15, amount=6019, code=1)
    add("CA", c, hotel, 14, 12, part)
    add("CA", b, shop, 16, 15, 1379)
    add("RJ", c, hotel, ref=14, code=3)
    add("RF", c, hotel, 18, 13, 123)
    add("EX")
    add("BP", slot=15, mode="F")
    add("CF", amount=limit + 8500, code=policy % 4 + 1)
    if i % 3 == 1:
        cuts.append(len(rows))
    add("DY", date=day + 1, mode="F")
    add("RC", mc=shop, code=2)
    advance(1)
    if i % 2:
        add("RJ", a, shop, ref=8, code=2)
    add("VO", b, shop, ref=15)
    add("EX", mode="F")
    add("EX")
    add("QT", slot=15)
    add("VO", c, hotel, ref=12, mode="F")
    add("VO", c, hotel, ref=12)
    stop = sorted((10, 13, 16), key=keys.__getitem__)[1 + i % 2]
    add("BP", slot=stop, mode="F")
    if i % 2:
        add("QT", slot=stop)
    cuts.append(len(rows))
    add("RC", mc=hotel, code=2)
    add("ST", c, code=2)
    add("BP", mode="R")
    add("BP")
    add("QT", slot=13)
    add("QM", mc=shop)

    add("DS", c, hotel, 17, 13, 733, i % 2 * 2)
    add("RF", c, hotel, 18, 13, 401, mode="F")
    add("TR", c, slot=19, amount=732, code=a)
    add("RF", c, hotel, 18, 13, 401)
    add("DS", b, shop, 20, 16, 1379, 1)
    add("RC", mc=hotel, code=4)
    if i % 3 == 2:
        cuts.append(len(rows))
    add("RV", b, shop, ref=20, code=2, mode="F")
    add("RV", b, shop, ref=20, code=2)
    add("RF", b, shop, 21, 16, 1379, 1)
    add("LK", c, code=2)
    add("RV", c, hotel, ref=17, code=1 + i % 2)
    add("RF", c, hotel, 22, 13, 209, 2)
    add("TR", a, slot=23, amount=821, code=c)
    add("LK", c)
    add("TR", a, slot=23, amount=821, code=c)
    add("ST", a, code=1)
    add("DS", buyer, hotel, 24, 10, 701)
    add("RJ", buyer, hotel, ref=10)
    add("RF", buyer, hotel, 25, 10, 101, 1)
    add("RF", buyer, hotel, 25, 10, 101)
    add("QT", slot=10)

    if i < 5:
        add("AU", a, shop, 26, amount=5100, code=1)
        add("AU", a, hotel, 27, amount=8100)
        add("AU", a, shop, 28, amount=1100)
        add("AU", a, hotel, 29, amount=900)
        add("VO", a, hotel, ref=27)
        add("AU", a, hotel, 29, amount=900)
        add("CA", a, shop, 30, 28, 1100, 1)
        add("BP")
        advance(2)
    else:
        add("LD", b, slot=26, amount=25, code=1)
        add("LD", b, slot=26, amount=26, code=1)
        add("TR", absent, slot=10, amount=835, code=b)
        add("AU", a, missing, 10, amount=211)
        add("DS", b, shop, 27, 39, 200)
        add("CA", b, shop, 28, 7, 1)
        add("QT", slot=39)
        add("ZZ")
        advance(20 + i)
    add("RC", mc=hotel, code=4)
    add("RV", buyer, hotel, ref=24, code=2)
    add("RV", buyer, hotel, ref=24, code=1)
    add("EX")
    add("ST", buyer, code=3)
    add("RC", mc=shop, code=1)
    add("QT", slot=24)
    add("QA", buyer)
    add("QM", mc=hotel)

    assert 80 <= len(rows) <= 120 and len(cuts) == 2
    assert 6 < cuts[0] < cuts[1] < len(rows)
    serials = sorted(rng.sample(range(101, 301), len(rows)))
    commands = [row + f"{serial:03}" for row, serial in zip(rows, serials)]
    assert all(len(line) == 25 for line in commands)
    return {"commands": commands, "cuts": cuts}


randomizer = random.Random(614921)
print(json.dumps([scenario(i, randomizer) for i in range(10)], separators=(",", ":")))
