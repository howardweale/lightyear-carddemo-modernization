package inn;

import inn.Cobol.Field;
import inn.Store.Index;
import inn.Store.Key;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

import static inn.Cobol.trim;

// One task, from transaction attach through any XCTLs to RETURN.
// Only an intermediate progress send leaves a task attached.
final class Cics {
    static final int NORMAL = 0, DUPKEY = 15, INVREQ = 16, NOTFND = 13, DUPREC = 14,
            ENDFILE = 20, LENGERR = 22, ITEMERR = 26, QIDERR = 44, MAPFAIL = 36,
            NOTAUTH = 70, DISABLED = 84, LOCKED = 100;
    static final int ENABLED = 1, OPEN = 2, UPDATABLE = 3, NOTUPDATABLE = 4;

    private final Store store;
    final Terminal terminal;
    final String aid;
    String area;
    private String program;
    private Runnable continuation;

    private final Map<String, Browse> browses = new HashMap<>();
    private final Map<String, Key> updates = new HashMap<>();
    private final Map<Key, String> pending = new LinkedHashMap<>();
    private final List<String> records = new ArrayList<>();

    Cics(Store store, Terminal terminal, String aid) {
        this.store = store;
        this.terminal = terminal;
        this.aid = aid;
        area = terminal.area;
        program = "BIVO" + terminal.transaction.substring(2);
    }

    private Program attach() {
        return switch (program) {
            case "BIVO00" -> new Bivo00(this);
            case "BIVO01" -> new Bivo01(this);
            case "BIVO02" -> new Bivo02(this);
            case "BIVO03" -> new Bivo03(this);
            case "BIVO04" -> new Bivo04(this);
            case "BIVO05" -> new Bivo05(this);
            case "BIVO06" -> new Bivo06(this);
            case "BIVO07" -> new Bivo07(this);
            case "BIVO08" -> new Bivo08(this);
            case "BIVE00" -> new Bive00(this);
            default -> throw new IllegalStateException(program);
        };
    }

    // Both XCTL and RETURN leave the entire current paragraph stack.
    private static final class Exit extends RuntimeException {
        Exit() { super(null, null, false, false); }
    }
    private static final Exit XCTL = new Exit(), RETURN = new Exit();

    void execute() {
        terminal.busy = null;
        while (true) {
            try {
                Runnable next = continuation;
                continuation = null;
                if (next != null) next.run();
                else attach().run();
                throw new IllegalStateException("Missing RETURN");
            } catch (Exit exit) {
                if (exit == RETURN) return;
            } catch (RuntimeException failure) {
                rollback();
                if (program.equals("BIVE00")) throw failure;
                Bive00 error = new Bive00(this);
                area = error.abend(program);
                program = "BIVE00";
            }
        }
    }

    void transfer(Object target, Field block) {
        program = trim(target);
        area = block.raw();
        throw XCTL;
    }

    void finish(String transaction, Field block) {
        commit();
        terminal.transaction = transaction;
        terminal.area = block == null ? "" : block.raw();
        throw RETURN;
    }

    int receive(Terminal.MapDef map, Field target) {
        return terminal.receive(map, target, aid);
    }

    int send(Terminal.MapDef map, Field image, boolean erase, boolean wait) {
        terminal.send(map, image, erase);
        if (wait) {
            terminal.busy = this;
            throw RETURN;
        }
        return NORMAL;
    }

    void resumeAt(Runnable next) {
        continuation = next;
    }

    int sendText(Field source, Field length) {
        terminal.sendText(source.raw().substring(0, length.integer()));
        return NORMAL;
    }

    private String current(Key key) {
        return pending.containsKey(key) ? pending.get(key) : store.get(key);
    }

    private boolean lock(Key key) {
        Cics owner = store.locks.putIfAbsent(key, this);
        return owner == null || owner == this;
    }

    int read(String file, Field into, Field rid, boolean update) {
        Key key = new Key(file, rid.raw());
        String row = current(key);
        if (row == null) return NOTFND;
        if (update) {
            if (!lock(key)) return LOCKED;
            updates.put(file, key);
        }
        into.put(row);
        return NORMAL;
    }

    int unlock(String file) {
        Key key = updates.remove(file);
        if (key == null) return INVREQ;
        if (!pending.containsKey(key)) store.locks.remove(key, this);
        return NORMAL;
    }

    int rewrite(String file, Field from) {
        Key key = updates.remove(file);
        if (key == null) return INVREQ;
        String row = from.raw();
        if (!key.id().equals(store.index(file).key(row))) return INVREQ;
        pending.put(key, row);
        return NORMAL;
    }

    int write(String file, Field from) {
        String row = from.raw();
        Key key = new Key(file, store.index(file).key(row));
        if (current(key) != null) return DUPREC;
        if (!lock(key)) return LOCKED;
        pending.put(key, row);
        return NORMAL;
    }

    int delete(String file) {
        Key key = updates.remove(file);
        if (key == null) return INVREQ;
        pending.put(key, null);
        return NORMAL;
    }

    int audit(Field record) {
        records.add(record.raw());
        return NORMAL;
    }

    int commit() {
        pending.forEach(store::apply);
        store.audit.addAll(records);
        return release();
    }

    int rollback() {
        return release();
    }

    private int release() {
        store.locks.values().removeIf(owner -> owner == this);
        updates.clear();
        pending.clear();
        records.clear();
        browses.clear();
        return NORMAL;
    }

    // Each open path has its own GTEQ position. Reading in either
    // direction starts with the record found by STARTBR.
    private static final class Browse {
        final Index index;
        final NavigableMap<String, String> rows;
        String position;
        boolean high;

        Browse(Index index, NavigableMap<String, String> rows, String key) {
            this.index = index;
            this.rows = rows;
            high = key.charAt(0) == 255;
            position = rows.ceilingKey(key);
        }
    }

    int startBrowse(Object name, Field rid, int genericLength) {
        String path = trim(name);
        Index index = store.index(path);
        NavigableMap<String, String> rows = index.rows;
        for (var entry : pending.entrySet()) {
            Key key = entry.getKey();
            if (!key.file().equals(index.file)) continue;
            if (rows == index.rows) rows = new TreeMap<>(rows);
            String old = store.get(key);
            if (old != null) rows.remove(index.key(old));
            String value = entry.getValue();
            if (value != null) rows.put(index.key(value), value);
        }
        int n = genericLength == 0 ? index.width : genericLength;
        Browse b = new Browse(index, rows, rid.raw().substring(0, n));
        if (b.position == null && !b.high) return NOTFND;
        browses.put(path, b);
        return NORMAL;
    }

    int browse(Object name, Field into, Field rid, boolean previous) {
        Browse b = browses.get(trim(name));
        if (b == null) return INVREQ;
        if (b.high) {
            b.high = false;
            if (previous && !b.rows.isEmpty()) b.position = b.rows.lastKey();
        }
        String key = b.position;
        if (key == null) return ENDFILE;
        into.put(b.rows.get(key));
        String actual = key.substring(0, b.index.width);
        rid.part(1, actual.length()).put(actual);
        b.position = previous ? b.rows.lowerKey(key) : b.rows.higherKey(key);
        if (b.index.duplicates && b.position != null && b.position.startsWith(actual)) return DUPKEY;
        return NORMAL;
    }

    int endBrowse(Object name) {
        return browses.remove(trim(name)) == null ? INVREQ : NORMAL;
    }

    // MAIN temporary storage is shared and independent of syncpoints.
    int readQueue(Field name, Field into, Field item, Field length) {
        List<String> queue = store.queues.get(name.raw());
        if (queue == null) return QIDERR;
        int i = item.integer() - 1;
        if (i < 0 || i >= queue.size()) return ITEMERR;
        String value = queue.get(i);
        int n = Math.min(length.integer(), value.length());
        into.part(1, n).put(value.substring(0, n));
        length.set(value.length());
        return n < value.length() ? LENGERR : NORMAL;
    }

    int writeQueue(Field name, Field from, Field item, boolean replace) {
        String id = name.raw();
        if (replace) {
            List<String> queue = store.queues.get(id);
            if (queue == null) return QIDERR;
            int i = item.integer() - 1;
            if (i < 0 || i >= queue.size()) return ITEMERR;
            queue.set(i, from.raw());
        } else {
            List<String> queue = store.queues.computeIfAbsent(id, k -> new ArrayList<>());
            queue.add(from.raw());
            if (item != null) item.set(queue.size());
        }
        return NORMAL;
    }

    int deleteQueue(Field name) {
        return store.queues.remove(name.raw()) == null ? QIDERR : NORMAL;
    }
}
