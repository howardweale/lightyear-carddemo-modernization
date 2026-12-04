"""Shared one-shot slot loop; provider and evaluator are isolated supervisor ports."""
from time import monotonic
from lightyear_factory import public_repair_provider as provider
from tools.posttran_pair.protocol import CAPS, canonical, fresh, hold, require, sha
from tools.posttran_pair.wire import serialize

ROLES = ("planner","builder") + ("analysis","repair") * 5


def measure(arm, operation, root, kit, serializer, owner, ledger, evaluator, *, deadline, clock=monotonic):
    history = []
    plan = analysis = best = recent = None
    nodes = {}
    artifacts = {}
    trusted = set()

    def emit(kind, value, parents):
        raw = value.encode("utf-8") if isinstance(value,str) else serializer.c.canonical(value)
        row = dict(arm=arm,operation=operation,kind=kind,content=sha(raw),parents=list(parents))
        node = sha(canonical(row))
        nodes[node] = row
        trusted.add(node)
        artifacts[node] = value
        return node

    try:
        for slot,role in enumerate(ROLES):
            parents = {} if role == "planner" else {"plan":plan}
            if role in ("analysis","repair"):
                selected = best if best is not None else recent
                parents.update(source=selected["source"], feedback=selected["feedback"],
                               history=emit("score-history",list(history),[selected["feedback"]]))
            if role == "repair":
                parents["analysis"] = analysis
            values = {k:artifacts[v] for k,v in parents.items()}
            count,gen,bound,key = serialize(kit,serializer,arm,slot,values,operation,parents,nodes,trusted)
            require(clock() < deadline and max(len(count),len(gen),bound) <= CAPS[slot], "slot-deadline-or-cap")
            require(ledger.reserve(arm,slot) == hold(CAPS[slot]), "reservation")
            def post(phase, path, body):
                require(clock() < deadline,"deadline")
                fresh(root,f"{slot:02}-{phase}-send.json",canonical({"wire_sha256":sha(body),"bytes":len(body)}))
                status,raw = owner.post(path,body,deadline)
                require(status == 200 and len(raw) <= provider.MAX_RESPONSE, "provider-refusal")
                fresh(root,f"{slot:02}-{phase}-response",raw)
                return raw
            counted = provider.parse(post("count",provider.COUNT,count))
            require(counted.get("object") == "response.input_tokens","count-shape")
            n = provider.integer(counted.get("input_tokens"),bound)
            reply = post("generate",provider.GENERATE,gen)
            item = provider.response(reply,{"role":role},bound,key)
            require(clock() < deadline,"deadline")
            accounted = (11*n+1)//2 + (22*item["input_tokens"]+99*item["output_tokens"]+3)//4
            ledger.settle(arm,slot,accounted)
            value = item["artifact"][key]
            node = emit("provider-"+{"builder":"source","repair":"source"}.get(role,role.replace("planner","plan")),
                        value,parents.values())
            if role == "planner":
                plan = node
            elif role == "analysis":
                analysis = node
            else:
                # Authenticate the emitted source against the exclusion set before any build.
                from tools.posttran_pair.isolation import admit_lineage
                from tools.posttran_pair.wire import exclusions
                admit_lineage(node,arm,operation,nodes,trusted,exclusions())
                evaluation = evaluator(value,len(history),deadline)
                match = evaluation.matches
                require(match is None or type(match) is int and 0 <= match <= 16,"public-score")
                history.append({"round":len(history),"candidate":sha(value.encode())[:16],"match":match,
                                "different":None if match is None else 16-match})
                if match == 16:
                    best = {"round":len(history)-1,"match":match,"jar":evaluation.jar_sha256}
                    break
                feedback = emit("public-evaluation",evaluation.feedback,[node])
                recent = {"round":len(history)-1,"match":match,"source":node,"feedback":feedback,
                          "jar":evaluation.jar_sha256}
                if match is not None and (best is None or match >= best["match"]):
                    best = recent
    finally:
        owner.close(min(deadline,clock()+5))
    fresh(root,"provider-closed.json",canonical({"reaped":True,"further_sends":False}))
    selected = None if best is None else {k:best[k] for k in ("round","match","jar")}
    result = {"arm":arm,"operation":operation,"history":history,"selected":selected,
              "status":"PUBLIC_COMPLETE_HIDDEN_PENDING" if best and best["match"] == 16 else "PUBLIC_FAIL"}
    fresh(root,"result.json",canonical(result))
    ledger.close(arm)
    return result
