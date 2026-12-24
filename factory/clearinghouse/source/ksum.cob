identification division.
program-id. KSUM.
data division.
linkage section.
COPY "shared.cpy".
procedure division using ch-area.
total-state.
    *> After disposition, w-num(1) carries field 41 to KPRINT.
    *> Sum numeric book fields, one per record and one per open item.
    move 0 to w-num(1)
    add g-policy g-limit g-day g-step g-pend g-post b-stop b-ord
        f-mark a-mark b-mark d-mark to w-num(1)
    perform varying w-i from 1 by 1 until w-i > 8
        add a-tier(w-i) a-lock(w-i) a-free(w-i) a-held(w-i)
            a-load(w-i) a-out(w-i) a-in(w-i) a-spend(w-i) a-ops(w-i)
            to w-num(1)
    end-perform
    perform varying w-i from 1 by 1 until w-i > 6
        add m-cat(w-i) m-book(w-i) m-pay(w-i) m-pend(w-i)
            m-gross(w-i) m-back(w-i) m-sales(w-i) m-returns(w-i) m-items(w-i)
            to w-num(1)
    end-perform
    perform varying w-i from 1 by 1 until w-i > 40
        if t-kind(w-i) not = spaces
            add 1 t-seq(w-i) t-day(w-i) t-ser(w-i) t-ac(w-i) t-mc(w-i)
                t-ref(w-i) t-code(w-i) t-policy(w-i) t-limit(w-i)
                t-amt(w-i) t-fee(w-i) t-exp(w-i) t-left(w-i) t-res(w-i)
                t-back(w-i) t-open(w-i) t-end-day(w-i) t-end-ser(w-i)
                t-end-code(w-i) t-end-step(w-i) t-ord(w-i) to w-num(1)
            if t-state(w-i) = "OP" or t-state(w-i) = "PT"
                add 1 to w-num(1)
            end-if
        end-if
    end-perform
    compute w-num(1) = function mod(w-num(1), 1000000000)
    goback.
end program KSUM.
