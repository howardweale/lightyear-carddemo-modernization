"""Finish one attended Factory pair session and export both proofs at its closed head."""
import base64
from .decisions import canonical, utcnow
from .factory_policy import require


def close_and_export(service, token, selection):
    with service.lock:
        session = service._write_access(token, "close-posttran-proof", {"campaign-authorizer"}, deciding=True)
        require(session["actor"]["kind"] == "human")
        require(service.scope == "factory" and set(selection) == {"spend","backfill"})
        with service.transaction() as db:
            events = service.events(db)
            indexed = {event["content_sha256"]:event for event in events}
            for label, kind, outcome in (("spend","model-spend-approval","approve"),
                                         ("backfill","factory-decision-backfill","accept")):
                event = indexed.get(selection[label], {})
                require(event.get("kind") == "tower_decision" and event["payload"]["kind"] == kind
                        and event["payload"]["outcome"] == outcome)
                if label == "spend":
                    require(event["payload"]["validation"]["contract"]["program"] == "POSTTRAN" and
                            event["actor"]["id"] == session["actor"]["id"])
            last = service.append(db,"session_ended",{},session["actor"],session["id"])
            journal = service.sign({"record_type":"tower-journal-export/1","scope":"factory",
                "events":[*events,last],"exported_at":utcnow().isoformat(),
                "journal_head_sha256":last["content_sha256"],
                "signature_type":"Service countersignature of authenticated operator intent"})
            # Each byte string is the ordinary canonical proof response. Transport encoding is lossless.
            raw = {name:canonical({"schema":"tower-decision-proof/1","decision_sha256":event_id,
                                   "journal":journal}) for name,event_id in selection.items()}
        del service.sessions[token]
        return {name:base64.b64encode(data).decode("ascii") for name,data in raw.items()}
