"""Public-fixture worker-pool prototype. No provider, network or credential interface."""
from contextlib import closing, contextmanager
from dataclasses import dataclass
from hashlib import sha256
from pathlib import Path
import sqlite3
from uuid import uuid4


# The complete worker context is selected inside the fixture transport.
PUBLIC_FIXTURE = b"fixture: add 2 and 3\n"
FIXTURE_DIGEST = sha256(PUBLIC_FIXTURE).hexdigest()
MEASUREMENT = sha256(b"synthetic-worker-v1").hexdigest()
RESULT = sha256(b"5\n").hexdigest()


class Refused(ValueError):
    """Transition refused without admitting new work."""


def require(condition, reason):
    if not condition:
        raise Refused(reason)


def units(value):
    require(type(value) is int and 0 <= value <= 2**63 - 1, "invalid-integer")


@contextmanager
def transaction(path):
    with closing(sqlite3.connect(path, timeout=10, isolation_level=None)) as db:
        db.row_factory = sqlite3.Row
        db.execute("BEGIN IMMEDIATE")
        try:
            yield db
            db.commit()
        except BaseException:
            db.rollback()
            raise


@dataclass(frozen=True)
class Job:
    cap_microdollars: int
    attempt_max_microdollars: int
    max_attempts: int = 1


@dataclass(frozen=True)
class Claim:
    job: int
    generation: int
    challenge: str


@dataclass(frozen=True)
class FixtureAttestation:
    claim: Claim
    worker: str
    measurement: str
    input_digest: str


@dataclass(frozen=True)
class Delivery:
    claim: Claim
    input_digest: str


@dataclass(frozen=True)
class Receipt:
    claim: Claim
    output_digest: str


class FakeTransport:
    """A durable synthetic inbox. Delivery and scheduler acknowledgement commit separately."""

    def __init__(self, path: Path):
        self.path = path
        with transaction(path) as db:
            db.execute("""CREATE TABLE IF NOT EXISTS inbox (
                challenge TEXT PRIMARY KEY, job INTEGER, generation INTEGER, state TEXT)""")
            db.execute("CREATE TABLE IF NOT EXISTS executions (challenge TEXT PRIMARY KEY, result TEXT)")

    @staticmethod
    def observe(claim):
        # Plain fixture witness for protocol tests. No real attestation or signing.
        return FixtureAttestation(claim, f"fixture-worker-{claim.job}", MEASUREMENT, FIXTURE_DIGEST)

    def _deliver(self, message):
        require(message.input_digest == FIXTURE_DIGEST, "public-fixture-required")
        claim = message.claim
        with transaction(self.path) as db:
            row = db.execute("SELECT * FROM inbox WHERE challenge=?", (claim.challenge,)).fetchone()
            if row is None:
                db.execute("INSERT INTO inbox VALUES (?, ?, ?, 'accepted')",
                           (claim.challenge, claim.job, claim.generation))
                db.execute("INSERT INTO executions VALUES (?, ?)", (claim.challenge, RESULT))
            else:
                require((row["job"], row["generation"], row["state"]) ==
                        (claim.job, claim.generation, "accepted"), "delivery-fenced")
        return Receipt(claim, RESULT)

    def lookup(self, claim):
        with transaction(self.path) as db:
            row = db.execute("SELECT state FROM inbox WHERE challenge=? AND job=? AND generation=?",
                             (claim.challenge, claim.job, claim.generation)).fetchone()
            if row and row["state"] == "accepted":
                return Receipt(claim, RESULT)
        return None

    def stop(self, claim):
        """A durable tombstone blocks a delayed send, even if stop arrives first."""
        with transaction(self.path) as db:
            row = db.execute("SELECT * FROM inbox WHERE challenge=?", (claim.challenge,)).fetchone()
            if row is None:
                db.execute("INSERT INTO inbox VALUES (?, ?, ?, 'stopped-unseen')",
                           (claim.challenge, claim.job, claim.generation))
                return False
            require((row["job"], row["generation"]) == (claim.job, claim.generation), "wrong-claim")
            seen = row["state"] in ("accepted", "stopped-seen")
            db.execute("UPDATE inbox SET state=? WHERE challenge=?",
                       ("stopped-seen" if seen else "stopped-unseen", claim.challenge))
            return seen


class SyntheticPool:
    """One database per approved fixture plan. All accounting is simulated in integer µUSD."""

    def __init__(self, path: Path, transport: FakeTransport):
        self.path = path
        self.transport = transport

    @classmethod
    def create(cls, path, transport, *, capacity, run_cap_microdollars, jobs):
        units(capacity)
        units(run_cap_microdollars)
        require(capacity > 0 and jobs, "empty-plan")
        with transaction(path) as db:
            db.execute("CREATE TABLE plan (capacity INTEGER, cap INTEGER)")
            db.execute("INSERT INTO plan VALUES (?, ?)", (capacity, run_cap_microdollars))
            db.execute("CREATE TABLE jobs (id INTEGER PRIMARY KEY, cap INTEGER, quote INTEGER, tries INTEGER)")
            db.execute("""CREATE TABLE attempts (
                job INTEGER, generation INTEGER, challenge TEXT UNIQUE, state TEXT,
                held INTEGER, spent INTEGER, result TEXT, PRIMARY KEY(job, generation))""")
            for job_id, job in enumerate(jobs):
                units(job.cap_microdollars)
                units(job.attempt_max_microdollars)
                units(job.max_attempts)
                require(job.max_attempts > 0, "invalid-attempt-limit")
                db.execute("INSERT INTO jobs VALUES (?, ?, ?, ?)",
                           (job_id, job.cap_microdollars, job.attempt_max_microdollars, job.max_attempts))
        return cls(path, transport)

    def claim(self, job_id):
        units(job_id)
        with transaction(self.path) as db:
            job = db.execute("SELECT * FROM jobs WHERE id=?", (job_id,)).fetchone()
            require(job is not None, "unknown-job")
            plan = db.execute("SELECT capacity, cap FROM plan").fetchone()
            previous = db.execute("SELECT * FROM attempts WHERE job=? ORDER BY generation DESC LIMIT 1",
                                  (job_id,)).fetchone()
            require(previous is None or previous["state"] == "fenced", "job-unavailable")
            generation = 1 if previous is None else previous["generation"] + 1
            require(generation <= job["tries"], "attempt-limit")
            active = db.execute("SELECT count(*) FROM attempts WHERE state NOT IN ('finished','fenced')").fetchone()[0]
            require(active < plan["capacity"], "capacity")
            job_total = db.execute("SELECT coalesce(sum(held+spent),0) FROM attempts WHERE job=?",
                                   (job_id,)).fetchone()[0]
            run_total = db.execute("SELECT coalesce(sum(held+spent),0) FROM attempts").fetchone()[0]
            quote = job["quote"]
            require(job_total + quote <= job["cap"], "job-spend-cap")
            require(run_total + quote <= plan["cap"], "run-spend-cap")
            claim = Claim(job_id, generation, uuid4().hex)
            db.execute("INSERT INTO attempts VALUES (?, ?, ?, 'reserved', ?, 0, NULL)",
                       (job_id, generation, claim.challenge, quote))
            return claim

    @staticmethod
    def _attempt(db, claim, states):
        row = db.execute("SELECT * FROM attempts WHERE job=? AND generation=? AND challenge=?",
                         (claim.job, claim.generation, claim.challenge)).fetchone()
        require(row is not None and row["state"] in states, "stale-or-invalid-attempt")
        return row

    def attest(self, claim, proof):
        with transaction(self.path) as db:
            self._attempt(db, claim, ("reserved",))
            require(proof == FakeTransport.observe(claim), "fixture-attestation")
            db.execute("UPDATE attempts SET state='attested' WHERE challenge=?", (claim.challenge,))

    def dispatch_intent(self, claim):
        with transaction(self.path) as db:
            self._attempt(db, claim, ("attested",))
            db.execute("UPDATE attempts SET state='dispatching' WHERE challenge=?", (claim.challenge,))
        return Delivery(claim, FIXTURE_DIGEST)

    def deliver(self, message):
        # A concurrent fence is enforced at the receiving inbox even after this check.
        with transaction(self.path) as db:
            self._attempt(db, message.claim, ("dispatching", "running"))
        return self.transport._deliver(message)

    def reconcile(self, claim):
        receipt = self.transport.lookup(claim)
        with transaction(self.path) as db:
            self._attempt(db, claim, ("dispatching", "running"))
            require(receipt is not None, "delivery-unresolved")
            db.execute("UPDATE attempts SET state='running' WHERE challenge=?", (claim.challenge,))
            return receipt

    def finish(self, receipt):
        observed = self.transport.lookup(receipt.claim)
        with transaction(self.path) as db:
            row = self._attempt(db, receipt.claim, ("running",))
            require(receipt == observed, "receipt-mismatch")
            # A fixture acknowledgement accounts for the full synthetic quote.
            db.execute("UPDATE attempts SET state='finished', spent=held, held=0, result=? WHERE challenge=?",
                       (receipt.output_digest, row["challenge"]))

    def fence(self, claim):
        with transaction(self.path) as db:
            self._attempt(db, claim, ("reserved", "attested", "dispatching", "running", "stopping"))
            db.execute("UPDATE attempts SET state='stopping' WHERE challenge=?", (claim.challenge,))
        # Repeating the same stop reconciles a crash on either side of the tombstone.
        # An unavailable inbox leaves the stopping attempt charged against both limits.
        seen = self.transport.stop(claim)
        with transaction(self.path) as db:
            self._attempt(db, claim, ("stopping",))
            db.execute("UPDATE attempts SET state='fenced', spent=held*?, held=0 WHERE challenge=?",
                       (int(seen), claim.challenge))

    def accounting(self, job_id=None):
        with transaction(self.path) as db:
            query = "SELECT coalesce(sum(held),0), coalesce(sum(spent),0) FROM attempts"
            if job_id is None:
                return tuple(db.execute(query).fetchone())
            return tuple(db.execute(query + " WHERE job=?", (job_id,)).fetchone())
