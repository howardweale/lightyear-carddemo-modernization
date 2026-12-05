from datetime import datetime, timezone
from unittest import TestCase

from .mandate import mandate
from .round_lock import derive_round_lock
from .schema import PLAN_V3, Refused, canonical
from .test_mandate import example


def dynamic():
    doc = example()
    del doc["reveal_round"]
    doc.update(schema=PLAN_V3, round_rule="first-round-at-or-after-verified-freeze-genTime-plus-1800s/v1")
    return doc


class DynamicRoundTest(TestCase):
    def test_signed_rule_forbids_selected_round(self):
        doc = dynamic()
        self.assertEqual(mandate(canonical(doc))[0], doc)
        for change in (dict(reveal_round=7441), dict(round_rule="first-available"), dict(freeze_before=1)):
            with self.subTest(change=change), self.assertRaises(Refused):
                mandate(canonical(dict(doc, **change)))

    def test_exact_boundary_and_one_microsecond(self):
        policy = dynamic()
        c = policy["chain"]["genesis"] + 3000
        f = canonical(dict(terminal_utc_second=c, commitment_sha256="1"*64))
        stamp = datetime.fromtimestamp(c, timezone.utc)
        parts = (policy, f, b"request", b"issued DER")
        record, cutoff, r = derive_round_lock(*parts, stamp.isoformat())
        self.assertEqual((cutoff, r), (c+900, 1601))
        self.assertEqual(derive_round_lock(*parts, stamp.replace(microsecond=1).isoformat())[2], 1602)
        self.assertNotEqual(derive_round_lock(policy,f,b"request",b"other DER",stamp.isoformat())[0], record)

    def test_no_late_timestamp_or_reanchor(self):
        policy = dynamic()
        c = policy["chain"]["genesis"] + 3000
        f = canonical(dict(terminal_utc_second=c, commitment_sha256="1"*64))
        for delta in (-1, 600, 1800, 3600):
            time = datetime.fromtimestamp(c+delta, timezone.utc).isoformat()
            with self.subTest(delta=delta), self.assertRaisesRegex(Refused, "freeze-token-window"):
                derive_round_lock(policy, f, b"q", b"r", time)
        time = datetime.fromtimestamp(c, timezone.utc).isoformat()
        with self.assertRaisesRegex(Refused, "freeze-void-deadline"):
            derive_round_lock(dict(policy,freeze_before=c+1), f,b"q",b"r",time)

    def test_archive_precedes_all_eligible_rounds(self):
        from .evidence import archive
        policy = dynamic()
        c = policy["chain"]["genesis"] + 3000
        f = canonical(dict(terminal_utc_second=c, commitment_sha256="1"*64))
        moment = datetime.fromtimestamp(c+599, timezone.utc).isoformat()
        lock, cutoff, r = derive_round_lock(policy, f, b"q", b"r", moment)
        url = "https://venue.example.invalid/ROUND-LOCK.json"
        def obs(ts):
            label = datetime.fromtimestamp(ts, timezone.utc).strftime("%Y%m%d%H%M%S")
            return dict(live_url=url, replay_url=f"https://web.archive.org/web/{label}id_/"+url,
                        live_status=200, replay_status=200, live_redirects=[], replay_redirects=[])
        archive(lock, lock, lock, obs(cutoff-1), url, cutoff)
        for capture in (cutoff, c+1800, policy["chain"]["genesis"]+r*policy["chain"]["period"]):
            with self.subTest(capture=capture), self.assertRaisesRegex(Refused,"archive-late"):
                archive(lock, lock, lock, obs(capture), url, cutoff)
        with self.assertRaisesRegex(Refused,"archive-payload"):
            archive(lock, lock, b"substituted selector", obs(cutoff-1), url, cutoff)
