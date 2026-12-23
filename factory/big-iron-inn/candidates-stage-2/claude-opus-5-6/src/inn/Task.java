package inn;

import java.util.concurrent.Semaphore;

/**
 * One CICS task. It runs in its own thread, so that it can stop in the middle after a send and go on
 * at the next WAIT; the caller always waits for it, so only one thread runs at any time.
 */
final class Task {
    /** EXEC CICS RETURN; without a transaction the session ends. */
    static final class Return extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final transient String transaction;
        private final transient CommArea commArea;

        Return(String transaction, CommArea commArea) {
            super(null, null, false, false);
            this.transaction = transaction;
            this.commArea = commArea;
        }
    }

    /** EXEC CICS XCTL. */
    static final class Xctl extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final transient String program;
        private final transient CommArea commArea;
        private final transient ErrorBlock error;

        Xctl(String program, CommArea commArea, ErrorBlock error) {
            super(null, null, false, false);
            this.program = program;
            this.commArea = commArea;
            this.error = error;
        }
    }

    final Region region;
    final Terminal terminal;
    final UnitOfWork work;
    /** EIBTRNID: stays the same when programs pass control. */
    final String transId;
    /** EIBAID: ENTER, CLEAR, PA1 to PA3 or F1 to F24. */
    final String aid;

    private final Semaphore go = new Semaphore(0);
    private final Semaphore stopped = new Semaphore(0);
    private boolean finished;

    Task(Region region, Terminal terminal, String transId, String aid) {
        this.region = region;
        this.terminal = terminal;
        this.work = new UnitOfWork(region);
        this.transId = transId;
        this.aid = aid;
    }

    // Called by the request loop ------------------------------------------------------------

    /** Runs the task to its end or to its first stop. */
    void start() {
        Thread thread = new Thread(this::run, "task-" + transId);
        thread.setDaemon(true);
        thread.start();
        stopped.acquireUninterruptibly();
    }

    /** WAIT: lets the task run on. */
    void resume() {
        go.release();
        stopped.acquireUninterruptibly();
    }

    boolean isFinished() {
        return finished;
    }

    // Called by the programs ----------------------------------------------------------------

    /** SEND ... WAIT that is not the last one of the task: the screen is shown as BUSY. */
    void pause() {
        stopped.release();
        go.acquireUninterruptibly();
    }

    private void run() {
        try {
            runPrograms();
        } catch (Throwable t) {
            t.printStackTrace();
            terminal.nextTransaction = null;
            terminal.commArea = null;
        } finally {
            finished = true;
            stopped.release();
        }
    }

    private void runPrograms() {
        String program = programOf(transId);
        CommArea commArea = terminal.commArea;
        ErrorBlock error = null;
        while (true) {
            try {
                if (error != null) {
                    new ErrorHandler(this, error).run();
                } else {
                    create(program, commArea).run();
                }
                throw new IllegalStateException("program ended without RETURN: " + program);
            } catch (Return r) {
                work.commit();
                terminal.nextTransaction = r.transaction;
                terminal.commArea = r.commArea;
                return;
            } catch (Xctl x) {
                program = x.program;
                commArea = x.commArea;
                error = x.error;
            } catch (RuntimeException e) {
                // HANDLE ABEND PROGRAM('BIVE00')
                e.printStackTrace();
                work.rollback();
                if (error != null) {
                    terminal.nextTransaction = null;
                    terminal.commArea = null;
                    return;
                }
                error = new ErrorBlock();
                error.program = program;
                error.command = "HANDLE ABEND EXIT";
                error.abendCode = "ASRA";
                error.transId = transId;
                error.termId = terminal.id;
                error.rolledBack = true;
            }
        }
    }

    private static String programOf(String transId) {
        return "BIVO" + transId.substring(2);
    }

    private Program create(String program, CommArea commArea) {
        switch (program) {
            case "BIVO00":
                return new MainMenu(this, commArea);
            case "BIVO01":
                return new Availability(this, commArea);
            case "BIVO02":
                return new Reservation(this, commArea);
            case "BIVO03":
                return new ReservationList(this, commArea);
            case "BIVO04":
                return new CheckIn(this, commArea);
            case "BIVO05":
                return new Folio(this, commArea);
            case "BIVO06":
                return new GuestMaintenance(this, commArea);
            case "BIVO07":
                return new RoomMaintenance(this, commArea);
            case "BIVO08":
                return new Sweep(this, commArea);
            default:
                throw new IllegalArgumentException("unknown program " + program);
        }
    }
}
