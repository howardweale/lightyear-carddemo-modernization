package inn;

/** Runs one pseudo-conversational task: program control, unit of work and abends. */
final class Cics {
    /** The task as its programs see it; tranid, terminal and aid are the EIB fields. */
    static final class Task {
        final Store store;
        final Terminal terminal;
        final String tranid;
        final String aid;
        final UnitOfWork uow;
        /** Null means EIBCALEN zero. */
        Object commarea;
        /** What EXEC CICS ASSIGN returns in the abend exit. */
        String abendCode = "";
        String abendProgram = "";

        Task(Store store, Terminal terminal, String tranid, String aid, Object commarea) {
            this.store = store;
            this.terminal = terminal;
            this.tranid = tranid;
            this.aid = aid;
            this.commarea = commarea;
            this.uow = new UnitOfWork(store.audit);
        }
    }

    /** EXEC CICS XCTL: control never comes back to the program that throws it. */
    static final class Xctl extends RuntimeException {
        private static final long serialVersionUID = 1L;
        final String program;
        final transient Object commarea;

        Xctl(String program, Object commarea) {
            super(program, null, false, false);
            this.program = program;
            this.commarea = commarea;
        }
    }

    /** EXEC CICS RETURN; a null transid ends the session. */
    static final class Return extends RuntimeException {
        private static final long serialVersionUID = 1L;
        final String transid;
        final transient Context commarea;

        Return(String transid, Context commarea) {
            super(transid, null, false, false);
            this.transid = transid;
            this.commarea = commarea;
        }
    }

    private Cics() {
    }

    static void runTask(Store store, Terminal terminal, String tranid, String aid,
            Context commarea) {
        Task task = new Task(store, terminal, tranid, aid, commarea);
        String program = tranid.equals("BV04") ? CheckInProgram.PROGRAM : MenuProgram.PROGRAM;
        while (true) {
            try {
                run(program, task);
                throw new IllegalStateException(program + " ended without RETURN");
            } catch (Xctl xctl) {
                program = xctl.program;
                task.commarea = xctl.commarea;
            } catch (Return end) {
                task.uow.commit();
                terminal.endTask(end.transid, end.commarea);
                return;
            } catch (RuntimeException failure) {
                failure.printStackTrace();
                if (program.equals(ErrorProgram.PROGRAM)) {
                    task.uow.rollback();
                    terminal.endTask(null, null);
                    return;
                }
                // HANDLE ABEND PROGRAM('BIVE00'): it starts without a COMMAREA.
                task.abendCode = "ASRA";
                task.abendProgram = program;
                task.commarea = null;
                program = ErrorProgram.PROGRAM;
            }
        }
    }

    private static void run(String program, Task task) {
        switch (program) {
            case MenuProgram.PROGRAM -> new MenuProgram(task).run();
            case CheckInProgram.PROGRAM -> new CheckInProgram(task).run();
            case ErrorProgram.PROGRAM -> new ErrorProgram(task).run();
            default -> throw new IllegalStateException("no program " + program);
        }
    }
}
