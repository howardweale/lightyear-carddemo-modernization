package inn;

import java.util.*;

abstract class Online extends Cobol {
    static final int NORMAL = 0, NOTFND = 13, DUPREC = 14, DUPKEY = 15,
        INVREQ = 16, LENGERR = 22, ENDFILE = 20, ITEMERR = 26, QIDERR = 44,
        MAPFAIL = 36, NOTAUTH = 70, DISABLED = 84;
    static final int ENABLED = 1, OPEN = 2, NOTUPDATABLE = 3;

    private Terminal terminal;
    private Store.Unit unit;
    private String failedProgram;
    private int reason;
    private final Map<String,Browse> browses = new HashMap<>();

    Online(int size) { super(size); }

    abstract void run();

    private static Online program(String name) {
        return switch (name) {
            case "BIVO00" -> new BIVO00();
            case "BIVO01" -> new BIVO01();
            case "BIVO02" -> new BIVO02();
            case "BIVO03" -> new BIVO03();
            case "BIVO04" -> new BIVO04();
            case "BIVO05" -> new BIVO05();
            case "BIVO06" -> new BIVO06();
            case "BIVO07" -> new BIVO07();
            case "BIVO08" -> new BIVO08();
            case "BIVE00" -> new BIVE00();
            default -> throw new IllegalArgumentException(name);
        };
    }

    // Nonlocal control transfers leave every active PERFORM. Only RETURN
    // completes the task. XCTL retains both the original transaction and UOW.
    private static final class Transfer extends RuntimeException {
        final String next;
        Transfer(String next) { super(null, null, false, false); this.next = next; }
    }

    static void execute(Terminal term) {
        Store.Unit work = term.store.new Unit();
        String name = "BIVO" + term.transaction.substring(2);
        String failed = "";
        while (true) {
            try {
                Online p = program(name);
                p.terminal = term;
                p.unit = work;
                p.failedProgram = failed;
                p.run();
                throw new IllegalStateException("No RETURN in " + name);
            } catch (Transfer control) {
                if (control.next == null) {
                    work.complete(false);
                    return;
                }
                name = control.next;
            } catch (RuntimeException ex) {
                work.complete(true);
                ex.printStackTrace(System.err);
                term.area = "";
                if (name.equals("BIVE00")) {
                    term.transaction = null;
                    return;
                }
                failed = name;
                name = "BIVE00";
            }
        }
    }

    void context(Field len, Field id, Field trans, Field aid, Field area) {
        move(terminal.area.length(), len);
        move(terminal.id, id);
        move(terminal.transaction, trans);
        move(terminal.aid, aid);
        move(terminal.area, area);
    }

    void finish(String trans, Field area) {
        terminal.transaction = trans;
        terminal.area = area == null ? "" : area.raw();
        throw new Transfer(null);
    }

    void transfer(Object program, Field area) {
        terminal.area = area.raw();
        throw new Transfer(trim(program));
    }

    int assign(Field code, Field caller) {
        move("ASRA", code);
        move(failedProgram, caller);
        return NORMAL;
    }

    void abend(String code) { throw new IllegalStateException(code); }

    int inquire(Field enabled, Field open, Field update) {
        move(ENABLED, enabled);
        move(OPEN, open);
        move(0, update);
        return NORMAL;
    }

    void respond(int result, Field resp, Field resp2) {
        move(result, resp);
        if (resp2 != null) move(reason, resp2);
        reason = 0;
    }

    int error(int result, int detail) {
        reason = detail;
        return result;
    }

    int send(Terminal.Item[] items, Field source, boolean erase, boolean wait) {
        terminal.send(items, source, erase);
        if (wait) terminal.progress();
        return NORMAL;
    }

    int sendText(Field source, Field length) {
        terminal.sendText(source.raw().substring(0, integer(length)));
        return NORMAL;
    }

    int receive(Terminal.Item[] map, Field dest) {
        return terminal.receive(map, dest) ? NORMAL : MAPFAIL;
    }

    int sync(boolean rollback) {
        unit.complete(rollback);
        browses.clear();
        return NORMAL;
    }

    int audit(Field row) {
        unit.log.add(row.raw());
        return NORMAL;
    }

    int read(String file, Field rid, Field dest, boolean update) {
        Store.Key key = new Store.Key(file, rid.raw());
        String row = unit.get(key);
        if (row == null) return error(NOTFND, 80);
        if (update) {
            if (!unit.lock(key)) return INVREQ;
            unit.current.put(file, key);
        }
        dest.put(row);
        return NORMAL;
    }

    int write(String file, Field rid, Field source) {
        Store.Key key = new Store.Key(file, rid.raw());
        if (unit.get(key) != null) return error(DUPREC, 150);
        if (!unit.lock(key)) return INVREQ;
        unit.changes.put(key, source.raw());
        return NORMAL;
    }

    int rewrite(String file, Field source) {
        Store.Key key = unit.current.remove(file);
        if (key == null) return INVREQ;
        unit.changes.put(key, source.raw());
        return NORMAL;
    }

    int delete(String file) {
        Store.Key key = unit.current.remove(file);
        if (key == null) return INVREQ;
        unit.changes.put(key, null);
        return NORMAL;
    }

    int unlock(String file) {
        unit.release(file);
        return NORMAL;
    }

    private static final class Browse {
        final NavigableMap<String,String> index;
        String current;
        boolean first = true;
        Browse(NavigableMap<String,String> index, String start) {
            this.index = index;
            current = index.ceilingKey(start);
        }
    }

    int beginBrowse(Object path, Field rid, int prefix) {
        String file = trim(path);
        String key = rid.raw().substring(0, prefix > 0 ? prefix : Store.keySize(file));
        Browse browse = new Browse(unit.view(file), key);
        if (browse.current == null && !eq(key, HIGH)) return error(NOTFND, 80);
        browses.put(file, browse);
        return NORMAL;
    }

    int fetch(Object path, Field rid, Field dest, boolean previous) {
        String file = trim(path);
        Browse b = browses.get(file);
        if (b == null) return INVREQ;
        if (b.first) {
            b.first = false;
            if (b.current == null && previous && !b.index.isEmpty()) b.current = b.index.lastKey();
        } else if (b.current != null) {
            b.current = previous ? b.index.lowerKey(b.current) : b.index.higherKey(b.current);
        }
        if (b.current == null) return ENDFILE;
        dest.put(b.index.get(b.current));
        String key = b.current.substring(0, Store.keySize(file));
        rid.part(1, key.length()).put(key);
        if (file.equals("BIRSVP3")) {
            String next = b.index.higherKey(b.current);
            if (next != null && next.startsWith(key)) return DUPKEY;
        }
        return NORMAL;
    }

    int endBrowse(Object path) {
        return browses.remove(trim(path)) == null ? INVREQ : NORMAL;
    }

    int readQueue(Field queue, Field target, Field length, Field item) {
        List<String> items = terminal.store.queues.get(queue.raw());
        if (items == null) return QIDERR;
        int n = integer(item);
        if (n < 1 || n > items.size()) return ITEMERR;
        String row = items.get(n - 1);
        int capacity = integer(length);
        row.getChars(0, Math.min(row.length(), capacity), target.area, target.pos);
        move(row.length(), length);
        return row.length() > capacity ? LENGERR : NORMAL;
    }

    int writeQueue(Field queue, Field source, Field item, boolean rewrite) {
        var queues = terminal.store.queues;
        if (rewrite) {
            List<String> items = queues.get(queue.raw());
            if (items == null) return QIDERR;
            int n = integer(item);
            if (n < 1 || n > items.size()) return ITEMERR;
            items.set(n - 1, source.raw());
        } else {
            List<String> items = queues.computeIfAbsent(queue.raw(), k -> new ArrayList<>());
            items.add(source.raw());
            if (item != null) move(items.size(), item);
        }
        return NORMAL;
    }

    int deleteQueue(Field queue) {
        return terminal.store.queues.remove(queue.raw()) == null ? QIDERR : NORMAL;
    }
}
