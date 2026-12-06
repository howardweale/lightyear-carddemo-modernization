"""Public fixture for one machine-wide booking authority. No host operations."""
from contextlib import closing, contextmanager
from dataclasses import dataclass
from hashlib import sha256
import json
import os
from pathlib import Path
import re
import sqlite3


class Refused(ValueError):
    pass


def need(ok, code):
    if not ok:
        raise Refused(code)


def pin(value):
    need(isinstance(value, str) and re.fullmatch("[0-9a-f]{64}", value), "pin")


def encode(value):
    return json.dumps(value, sort_keys=True, separators=(",", ":")).encode("ascii")


def fingerprint(value):
    return sha256(encode(value)).hexdigest()


@dataclass(frozen=True)
class Schedule:
    machine: str
    start: int
    end: int
    verification: tuple

    def __post_init__(self):
        pin(self.machine)
        need(type(self.start) is int and type(self.end) is int and self.start < self.end, "horizon")
        previous = self.start
        for left, right in self.verification:
            need(type(left) is int and type(right) is int and previous <= left < right <= self.end, "calendar")
            previous = right

    @property
    def binding(self):
        return fingerprint(["public-booking-calendar/1", self.machine, self.start, self.end, self.verification])


class Bookings:
    """Clock, current session identity and cleanup appraisal belong to the local authority."""
    def __init__(self, path, schedule, observation):
        self.path = Path(path)
        self.schedule = schedule
        self.observation = observation

    def initialize(self):
        # Exclusive creation belongs to fixture provisioning. Reopening never initializes.
        fd = os.open(self.path, os.O_CREAT | os.O_EXCL | os.O_WRONLY, 0o600)
        os.close(fd)
        with closing(self.connect()) as db, db:
            db.executescript("""
                CREATE TABLE config (binding TEXT PRIMARY KEY, high_time INTEGER NOT NULL);
                CREATE TABLE lease (id TEXT PRIMARY KEY, kind TEXT NOT NULL, session TEXT NOT NULL,
                    start INTEGER NOT NULL, end INTEGER NOT NULL, phase TEXT NOT NULL, receipt TEXT UNIQUE);
                CREATE UNIQUE INDEX one_occupant ON lease ((1)) WHERE phase != 'CLOSED';
                CREATE TABLE effect (id TEXT PRIMARY KEY, lease TEXT NOT NULL REFERENCES lease(id), result TEXT);
            """)
            db.execute("INSERT INTO config VALUES(?,?)", (self.schedule.binding, self.schedule.start))

    def connect(self):
        db = sqlite3.connect(self.path.resolve().as_uri() + "?mode=rw", uri=True, timeout=5)
        db.execute("PRAGMA synchronous=FULL")
        db.execute("PRAGMA foreign_keys=ON")
        return db

    @contextmanager
    def gate(self):
        with closing(self.connect()) as db, db:
            db.execute("BEGIN IMMEDIATE")
            binding, previous = db.execute("SELECT binding,high_time FROM config").fetchone()
            need(binding == self.schedule.binding, "calendar-changed")
            now, session = self.observation()
            pin(session)
            need(type(now) is int, "clock")
            # Commit the fence even when the attempted action is subsequently refused.
            if now < previous:
                db.execute("UPDATE lease SET phase='CLEANUP' WHERE phase='ACTIVE'")
                db.commit()
                raise Refused("clock-rollback")
            db.execute("UPDATE config SET high_time=?", (now,))
            db.execute("UPDATE lease SET phase='CLEANUP' WHERE phase='ACTIVE' AND (end<=? OR session!=?)",
                       (now, session))
            try:
                yield db, now, session
            except Refused:
                # Public methods perform every refusal check before their own mutation.
                db.commit()
                raise

    def admit(self, kind, booking, until):
        pin(booking)
        need(kind in ("dummy", "verification"), "kind")
        with self.gate() as (db, now, session):
            need(type(until) is int and self.schedule.start <= now < until <= self.schedule.end, "window")
            windows = self.schedule.verification
            if kind == "dummy":
                need(not any(now < right and left < until for left, right in windows), "verification-window")
            else:
                need(any(left <= now < until <= right for left, right in windows), "outside-verification")
            need(db.execute("SELECT 1 FROM lease WHERE phase!='CLOSED'").fetchone() is None, "occupied")
            need(db.execute("SELECT 1 FROM lease WHERE id=?", (booking,)).fetchone() is None, "replay")
            db.execute("INSERT INTO lease VALUES(?,?,?,?,?,'ACTIVE',NULL)", (booking, kind, session, now, until))

    @staticmethod
    def active_dummy(db, booking):
        need(db.execute("SELECT kind,phase FROM lease WHERE id=?", (booking,)).fetchone()
             == ("dummy", "ACTIVE"), "dummy-window-closed")

    def check(self, booking):
        with self.gate() as (db, _, _):
            self.active_dummy(db, booking)

    def effect(self, booking, effect_id, action):
        pin(effect_id)
        with self.gate() as (db, _, _):
            self.active_dummy(db, booking)
            need(db.execute("SELECT 1 FROM effect WHERE id=?", (effect_id,)).fetchone() is None, "effect-replay")
            db.execute("INSERT INTO effect VALUES(?,?,NULL)", (effect_id, booking))
        # An uncertain callback leaves a durable intent. Cleanup cannot release this lease.
        try:
            result = action()
        except BaseException:
            self.stop(booking)
            raise
        with self.gate() as (db, _, _):
            db.execute("UPDATE effect SET result=? WHERE id=? AND lease=? AND result IS NULL",
                       (fingerprint(result), effect_id, booking))
            self.active_dummy(db, booking)
        return result

    def stop(self, booking):
        with self.gate() as (db, _, _):
            need(db.execute("SELECT phase FROM lease WHERE id=?", (booking,)).fetchone()
                 in (("ACTIVE",), ("CLEANUP",)), "stop-binding")
            db.execute("UPDATE lease SET phase='CLEANUP' WHERE id=?", (booking,))

    def close(self, booking, appraise):
        # appraise is a trusted local observation port, never an incoming owner frame.
        with self.gate() as (db, now, current_session):
            row = db.execute("SELECT kind,session,phase FROM lease WHERE id=?", (booking,)).fetchone()
            need(row and row[2] == "CLEANUP", "cleanup-phase")
            effects = db.execute("SELECT id,result FROM effect WHERE lease=? ORDER BY id", (booking,)).fetchall()
            need(all(result for _, result in effects), "uncertain-effect")
            basis = dict(calendar=self.schedule.binding, machine=self.schedule.machine, booking=booking,
                         kind=row[0], original_session=row[1], current_session=current_session, utc=now,
                         effects=fingerprint(effects))
            expected = dict(basis=basis, owners_quiet=True, processes_reaped=True, credentials_closed=True,
                            verification_prerequisites_restored=True)
            readback = appraise(basis.copy())
            need(encode(readback) == encode(expected), "cleanup-readback")
            receipt = fingerprint(readback)
            db.execute("UPDATE lease SET phase='CLOSED',receipt=? WHERE id=?", (receipt, booking))
            return receipt


class BookedOwner:
    def __init__(self, bookings, booking, observe):
        self.bookings = bookings
        self.booking = booking
        self.observe = observe

    def __call__(self, effect, slot, phase):
        return self.bookings.effect(self.booking, effect, lambda: self.observe(effect, slot, phase))


class BookedTower:
    """Wrap each modifying B2 callback. The effect receipt stores only its result digest."""
    def __init__(self, bookings, scope, authority):
        self.bookings, self.scope, self.authority = bookings, scope, authority

    def _call(self, verb, invoke):
        key = fingerprint(["public-b3-tower/1", self.scope.pair, self.scope.mandate, verb])
        # Convert opaque receipt bytes to hex in this fixture, then restore exact B2 bytes.
        result = self.bookings.effect(self.scope.booking, key, lambda: invoke().hex())
        return bytes.fromhex(result)

    def issue(self):
        return self._call("issue", self.authority.issue)

    def reserve(self, proof):
        return self._call("reserve", lambda: self.authority.reserve(proof))

    def close(self, held):
        return self._call("close", lambda: self.authority.close(held))

    def project(self, closed):
        self.bookings.check(self.scope.booking)
        return self.authority.project(closed)
