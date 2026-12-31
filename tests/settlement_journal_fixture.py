"""Synthetic settlement replacement, for simulation only. State is the sum of a journal."""
from contextlib import closing, contextmanager
import json
from pathlib import Path
import sqlite3

GUARD = ("CREATE TRIGGER IF NOT EXISTS keep_{0} BEFORE {0} ON journal"
         " BEGIN SELECT RAISE(ABORT, 'append only'); END")
SCHEMA = ("CREATE TABLE IF NOT EXISTS journal (seq INTEGER PRIMARY KEY, kind TEXT, event TEXT)",
          GUARD.format("UPDATE"), GUARD.format("DELETE"))
INSERT = "INSERT INTO journal (kind, event) VALUES (?, ?)"


def total(link):
    """Add up the events in order. An opening event sets every field, so it starts afresh."""
    image = {}
    for (text,) in link.execute("SELECT event FROM journal ORDER BY seq").fetchall():
        event = json.loads(text)
        image.update(event["set"])
        for field, change in event["add"].items():
            image[field] += change
    if not image:
        raise LookupError("No opening image")
    return image


def effects(image, command):
    """The journal event and the reply for one new command."""
    entry, fee, sent, revision = command["entry"], 0, 0, image["revision"] + 1
    changed, added = {"receipt": command["id"]}, {"revision": 1}
    if entry == "online":
        added["balance"] = command["amount"]
    elif entry == "dispute":
        changed["frozen"] = command["amount"]
    else:
        available = image["balance"] - image["frozen"]
        fee = available // 200
        sent = available - fee
        changed.update(fee=fee, checkpoint=revision)
        added.update(balance=-available, paid=sent)
    return {"set": changed, "add": added}, dict(status="ok", writer=entry, fee=fee, sent=sent)


class JournalStore:
    def __init__(self, path, revision, configuration):
        self.path, self.revision, self.configuration = Path(path), revision, configuration

    @contextmanager
    def _link(self, mode):
        """One short connection per call. Closing it rolls back anything uncommitted."""
        address = f"{self.path.resolve().as_uri()}?mode={mode}"
        try:
            with closing(sqlite3.connect(address, uri=True, isolation_level=None)) as link:
                yield link
        except sqlite3.Error as error:
            raise OSError("Journal unavailable") from error

    def restore(self, image):
        with self._link("rwc") as link:
            link.execute("BEGIN IMMEDIATE")
            for statement in SCHEMA:
                link.execute(statement)
            link.execute(INSERT, ("open", json.dumps({"set": image, "add": {}})))
            link.execute("COMMIT")

    def readback(self):
        with self._link("ro") as link:
            return total(link)

    def restart(self):
        """Nothing is cached between calls, so confirm the journal reopens intact."""
        with self._link("rw") as link:
            if link.execute("PRAGMA quick_check").fetchone() != ("ok",):
                raise OSError("Journal damaged")

    def execute(self, command):
        cut, reply = command["cut"], dict(status="replay", writer="none", fee=0, sent=0)
        if command["entry"] not in ("online", "dispute", "sweep") or cut not in ("none", "before", "after"):
            raise ValueError("Unknown entry or interruption")
        with self._link("rw") as link:
            link.execute("BEGIN IMMEDIATE")
            image = total(link)
            if image["receipt"] != command["id"]:
                event, reply = effects(image, command)
                link.execute(INSERT, (command["entry"], json.dumps(event)))
            link.execute("ROLLBACK" if cut == "before" else "COMMIT")
        acked = cut == "none"
        return dict(commit=cut != "before", ack=acked, reply=reply if acked else None)
