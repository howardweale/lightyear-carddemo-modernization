package inn;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * One CICS unit of work: the before-images of its updates, the record locks it holds
 * and the audit records it wrote to the recoverable queue BVAU. A syncpoint starts
 * the next unit of work of the same task, so the object is used again.
 */
final class UnitOfWork {
    private final List<String> committedAudit;
    private final Deque<Runnable> undo = new ArrayDeque<>();
    private final List<Runnable> releases = new ArrayList<>();
    private final List<String> pendingAudit = new ArrayList<>();

    UnitOfWork(List<String> committedAudit) {
        this.committedAudit = committedAudit;
    }

    void onRollback(Runnable restore) {
        undo.push(restore);
    }

    void onEnd(Runnable release) {
        releases.add(release);
    }

    /** WRITEQ TD QUEUE('BVAU'). */
    void writeAudit(String record) {
        pendingAudit.add(record);
    }

    /** SYNCPOINT. */
    void commit() {
        committedAudit.addAll(pendingAudit);
        end();
    }

    /** SYNCPOINT ROLLBACK: before-images go back, the latest update first. */
    void rollback() {
        while (!undo.isEmpty()) {
            undo.pop().run();
        }
        end();
    }

    private void end() {
        undo.clear();
        pendingAudit.clear();
        for (Runnable release : releases) {
            release.run();
        }
        releases.clear();
    }
}
