import unittest
from unittest.mock import Mock

from tools.posttran_beacon.schema import Refused
from . import freeze, test_subscription_adapter
from .coordinator import Coordinator


class RecoveryTests(unittest.TestCase):
    def setUp(self):
        self.fx = test_subscription_adapter.SubscriptionAdapterTests()
        self.addCleanup(self.fx.doCleanups)
        self.fx.setUp()
        self.adapter = self.fx.adapter

    def journal(self):
        export, _ = self.fx.f.proof()
        return export, self.fx.trust

    def reopen(self):
        return Coordinator(self.fx.f.tmp/"effects.sqlite", self.adapter, self.fx.env, self.journal)

    def interrupt(self, stop):
        for name in ("issue", "reserve"):
            original = getattr(self.adapter, name)

            def dispatch(*args, name=name, original=original):
                sha = original(*args)
                self.fx.trust.head = sha  # Independent fixture trust publisher.
                if name == stop:
                    raise ConnectionResetError("lost-ack")
                return sha

            setattr(self.adapter, name, Mock(side_effect=dispatch))
        with self.assertRaises(ConnectionResetError):
            self.reopen().admit()

    def check_recovery(self, phase):
        self.interrupt(phase)
        held = self.reopen().admit()
        self.assertEqual(self.reopen().admit(), held)
        self.assertEqual([e["kind"] for e in self.fx.events()], ["fixture_genesis", freeze.ISSUE, freeze.HOLD])
        self.assertEqual((self.adapter.issue.call_count, self.adapter.reserve.call_count), (1, 1))

    def test_lost_issue_ack(self):
        self.check_recovery("issue")

    def test_lost_reserve_ack(self):
        self.check_recovery("reserve")

    def test_competing_event_stops_recovery(self):
        self.interrupt("issue")
        with self.fx.service.transaction() as db:
            self.fx.trust.head = self.fx.service.append(db, freeze.ISSUE, self.fx.f.ctx.issue_payload(),
                                                        freeze.service_actor("competitor"))["content_sha256"]
        with self.assertRaisesRegex(Refused, "competing-event"):
            self.reopen().admit()
        self.adapter.reserve.assert_not_called()
        self.assertEqual(len(self.fx.events()), 3)

    def check_competitor(self, actor, body):
        def competitor(_):
            with self.fx.service.transaction() as db:
                event = self.fx.service.append(db, freeze.ISSUE, body, freeze.service_actor(actor))
                self.fx.trust.head = event["content_sha256"]
            raise ConnectionResetError
        self.adapter.issue = Mock(side_effect=competitor)
        with self.assertRaises(ConnectionResetError):
            self.reopen().admit()
        with self.assertRaisesRegex(Refused, "competing-event"):
            self.reopen().admit()
        self.adapter.issue.assert_called_once()
        self.assertEqual(len(self.fx.events()), 2)

    def test_wrong_actor(self):
        self.check_competitor("competitor", self.fx.f.ctx.issue_payload())

    def test_wrong_content(self):
        self.check_competitor(self.fx.f.lock["authority"], dict(self.fx.f.ctx.issue_payload(), commitment="0"*64))

    def test_uncertain_without_original_stops(self):
        self.adapter.issue = Mock(side_effect=ConnectionResetError)
        with self.assertRaises(ConnectionResetError):
            self.reopen().admit()
        with self.assertRaisesRegex(Refused, "uncertain-effect"):
            self.reopen().admit()
        self.adapter.issue.assert_called_once()
