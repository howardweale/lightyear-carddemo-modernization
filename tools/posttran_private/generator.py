"""STEP15 input-only generator. Importable by the custodian; no CLI or storage."""
import hashlib
import hmac
from datetime import date, timedelta

WIDTHS = {"ACCTFILE": 300, "DALYTRAN": 350, "DALYREJS": 430,
          "TCATBALF": 50, "TRANFILE": 350, "XREFFILE": 50}
STRATA = ("empty batch", "clean posting", "new category", "existing category",
          "repeated category", "mixed signs", "missing card", "missing account",
          "limit equality", "one cent over limit", "expiry equality", "expired account",
          "expired and over limit", "reject then valid", "duplicate transaction write",
          "absent daily allocation")


def number(seed, index, field, modulus):
    label = f"posttran-input/v1/{index}/{field}".encode("ascii")
    raw = hmac.digest(seed, label, "sha256")
    return int.from_bytes(raw, "big") % modulus


def signed(value, width):
    digits = str(abs(value)).zfill(width)
    if len(digits) != width:
        raise ValueError("pic-width")
    alphabet = "}JKLMNOPQR" if value < 0 else "{ABCDEFGHI"
    return digits[:-1] + alphabet[int(digits[-1])]


def before_images(seed, index):
    if type(seed) is not bytes or len(seed) != 32 or type(index) is not int or not 0 <= index < 64:
        raise ValueError("input-domain")
    kind = index // 4 + 1
    # Slot suffix makes primary keys distinct across all 64 cases, independent of entropy.
    acct = f"7{number(seed, index, 'acct', 10**8):08d}{index:02d}"
    card = f"6{number(seed, index, 'card', 10**13):013d}{index:02d}"
    missing_card = "8" + card[1:]
    tx_base = 10**14 + 2 * number(seed, index, "tx", 10**13)
    limit = 50000 + number(seed, index, "limit", 50001)
    amount = 100 + number(seed, index, "amount", 3901)
    if kind == 9:
        amount = limit
    if kind in (10, 13):
        amount = limit + 1
    day = date(2022, 1, 1) + timedelta(days=number(seed, index, "date", 160))
    expiry = day if kind == 11 else day + timedelta(days=-1 if kind in (12, 13) else 365)
    category = f"{1 + number(seed, index, 'category', 9999):04d}"
    def transaction(seq, cents, card_key):
        return "".join((f"{tx_base + seq:016d}", "01", category, "BATCH".ljust(10),
                        "POSTING".ljust(100), signed(cents, 11), "000000001",
                        "MERCHANT".ljust(50), "CITY".ljust(50), "00000".ljust(10),
                        card_key, str(day) + "-12.00.00.000000", " " * 46))
    account = "".join((acct, "Y", signed(1000, 12), signed(limit, 12), signed(limit, 12),
                       "2020-01-01", str(expiry), "2022-01-01", signed(0, 12), signed(0, 12),
                       "00000".ljust(10), "BATCH".ljust(10), " " * 178))
    rows = [transaction(0, amount, missing_card if kind in (7, 14) else card)]
    if kind == 1:
        rows = []
    if kind in (5, 6, 14):
        rows.append(transaction(1, -amount if kind == 6 else amount, card))
    if kind == 15:
        rows *= 2
    balance_category = category
    if kind == 3:
        # Keep a different category on the same account, even when the new code is 9999.
        balance_category = f"{int(category) % 9999 + 1:04d}"
    files = {"ACCTFILE": [] if kind == 8 else [account], "DALYTRAN": rows,
             "TCATBALF": [] if kind in (2, 5) else [acct + "01" + balance_category + signed(1050, 11) + " " * 22],
             "TRANFILE": [], "DALYREJS": [], "XREFFILE": [card + "000000001" + acct + " " * 14]}
    if kind == 16:
        del files["DALYTRAN"]
    for name, records in files.items():
        if any(len(record) != WIDTHS[name] for record in records):
            raise ValueError("record-width")
    return {name: "".join(records).encode("cp037") for name, records in files.items()}


def input_digest(files):
    h = hashlib.sha256()
    for name in sorted(WIDTHS):
        h.update(name.encode("ascii") + bytes([name in files]))
        if name in files:
            h.update(hashlib.sha256(files[name]).digest())
    return h.hexdigest()
