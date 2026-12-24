package inn;

import java.util.concurrent.Semaphore;

/**
 * One CICS task. It runs on a thread of its own, but the main thread waits
 * until the task ends or stops after a send, so only one of them is active.
 */
final class Task {
    /** Leaves the running program; the subclasses say how. */
    abstract static class Leave extends RuntimeException {
        private static final long serialVersionUID = 1L;

        Leave() {
            super(null, null, false, false);
        }
    }

    /** XCTL PROGRAM: the context area goes along. */
    static final class Xctl extends Leave {
        private static final long serialVersionUID = 1L;
        final String program;

        Xctl(String program) {
            this.program = program;
        }
    }

    /** RETURN, with the next transaction or null to end the session. */
    static final class Return extends Leave {
        private static final long serialVersionUID = 1L;
        final String transid;

        Return(String transid) {
            this.transid = transid;
        }
    }

    /** XCTL PROGRAM('BIVE00') with the error block. */
    static final class Failed extends Leave {
        private static final long serialVersionUID = 1L;

        Failed() {
        }
    }

    final Terminal term;
    final Store store;
    /** EIBAID: ENTER, CLEAR, PA1 to PA3 or F1 to F24. */
    final String aid;
    /** EIBTRNID, which an XCTL does not change. */
    final String transid;
    /** The error block of a program that failed. */
    Err failure;

    private final Semaphore toMain = new Semaphore(0);
    private final Semaphore toTask = new Semaphore(0);

    Task(Terminal term, Store store, String aid) {
        this.term = term;
        this.store = store;
        this.aid = aid;
        this.transid = term.transid == null ? "BV00" : term.transid;
    }

    /** Runs the task up to its end or its first stop. */
    void start() {
        Thread t = new Thread(this::run, "task-" + term.id);
        t.setDaemon(true);
        t.start();
        toMain.acquireUninterruptibly();
    }

    /** Continues a stopped task up to its end or its next stop. */
    void resume() {
        toTask.release();
        toMain.acquireUninterruptibly();
    }

    /** Called by a program after each send that is not its last. */
    void stopAfterSend() {
        term.busy = true;
        toMain.release();
        toTask.acquireUninterruptibly();
        term.busy = false;
    }

    private void run() {
        try {
            runPrograms();
        } finally {
            term.busy = false;
            toMain.release();
        }
    }

    private void runPrograms() {
        String program = "BIVO" + transid.substring(2);
        String next = null;
        Prog running = null;
        try {
            boolean done = false;
            while (!done) {
                running = create(program);
                try {
                    running.run();
                    throw new IllegalStateException(program + " did not return");
                } catch (Xctl x) {
                    program = x.program;
                } catch (Return r) {
                    next = r.transid;
                    done = true;
                }
            }
            store.commit();
        } catch (Failed f) {
            store.rollback();
            term.sendText(failure.report());
            next = null;
        } catch (RuntimeException | Error e) {
            e.printStackTrace();
            store.rollback();
            Err er = new Err();
            er.command = "HANDLE ABEND EXIT";
            er.abcode = "ASRA";
            er.program = program;
            er.transid = transid;
            er.termid = term.id;
            term.sendText(er.report());
            next = null;
        }
        if (next == null) {
            term.ended = true;
            term.transid = null;
            term.ca = null;
        } else {
            term.transid = next;
        }
    }

    private Prog create(String program) {
        switch (program) {
            case "BIVO00":
                return new Bivo00(this);
            case "BIVO01":
                return new Bivo01(this);
            case "BIVO02":
                return new Bivo02(this);
            case "BIVO03":
                return new Bivo03(this);
            case "BIVO04":
                return new Bivo04(this);
            case "BIVO05":
                return new Bivo05(this);
            case "BIVO06":
                return new Bivo06(this);
            case "BIVO07":
                return new Bivo07(this);
            case "BIVO08":
                return new Bivo08(this);
            default:
                throw new IllegalArgumentException(program);
        }
    }
}
