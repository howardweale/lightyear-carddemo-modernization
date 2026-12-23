package inn;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The unit of work of one task. Changes go straight to the files, each with an undo step; locks and
 * audit records are held until SYNCPOINT or SYNCPOINT ROLLBACK.
 */
final class UnitOfWork {
    private final Region region;
    private final Deque<Runnable> undo = new ArrayDeque<>();
    private final Set<String> held = new HashSet<>();
    private final Set<String> changed = new HashSet<>();
    private final List<String> audits = new ArrayList<>();

    UnitOfWork(Region region) {
        this.region = region;
    }

    private static String lockName(Ksds<?> file, String key) {
        return file.name + "/" + key;
    }

    private void lock(Ksds<?> file, String key) {
        String name = lockName(file, key);
        UnitOfWork owner = region.locks.get(name);
        if (owner != null && owner != this) {
            // Requests run one at a time and no task stops while it holds a lock.
            throw new IllegalStateException("record held by another task: " + name);
        }
        region.locks.put(name, this);
        held.add(name);
    }

    /** READ UPDATE: a copy of the record, locked until the unit of work ends; null for NOTFND. */
    <R extends Rec> R readForUpdate(Ksds<R> file, String key) {
        R r = file.read(key);
        if (r != null) {
            lock(file, key);
        }
        return r;
    }

    /** UNLOCK: gives up a record that was read for update and not changed. */
    void unlock(Ksds<?> file, String key) {
        String name = lockName(file, key);
        if (!changed.contains(name) && held.remove(name)) {
            region.locks.remove(name);
        }
    }

    /** REWRITE of a record read with readForUpdate. */
    @SuppressWarnings("unchecked")
    <R extends Rec> void rewrite(Ksds<R> file, R record) {
        String key = record.key();
        String name = lockName(file, key);
        if (!held.contains(name)) {
            throw new IllegalStateException("REWRITE without READ UPDATE: " + name);
        }
        R before = file.stored(key);
        changed.add(name);
        file.put((R) record.copy());
        undo.push(() -> file.put(before));
    }

    /** WRITE of a new record; false for DUPREC. */
    @SuppressWarnings("unchecked")
    <R extends Rec> boolean write(Ksds<R> file, R record) {
        String key = record.key();
        if (file.stored(key) != null) {
            return false;
        }
        lock(file, key);
        changed.add(lockName(file, key));
        file.put((R) record.copy());
        undo.push(() -> file.remove(key));
        return true;
    }

    /** DELETE of a record read with readForUpdate. */
    <R extends Rec> void delete(Ksds<R> file, String key) {
        String name = lockName(file, key);
        if (!held.contains(name)) {
            throw new IllegalStateException("DELETE without READ UPDATE: " + name);
        }
        R before = file.stored(key);
        changed.add(name);
        file.remove(key);
        undo.push(() -> file.put(before));
    }

    /** WRITEQ TD BVAU: one 80-character audit record, dropped by a rollback. */
    void audit(int businessDate, String transId, String function, char action, String file,
            String key, String termId) {
        String record = Cobol.digits(businessDate, 8) + Cobol.pad(transId, 4)
                + Cobol.pad(function, 3) + action + Cobol.pad(file, 3) + Cobol.pad(key, 10)
                + Cobol.pad(termId, 4);
        audits.add(Cobol.pad(record, 80));
    }

    /** SYNCPOINT. */
    void commit() {
        region.auditLog.addAll(audits);
        end();
    }

    /** SYNCPOINT ROLLBACK. */
    void rollback() {
        while (!undo.isEmpty()) {
            undo.pop().run();
        }
        end();
    }

    private void end() {
        for (String name : held) {
            region.locks.remove(name);
        }
        held.clear();
        changed.clear();
        undo.clear();
        audits.clear();
    }
}
