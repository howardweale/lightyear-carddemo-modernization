package inn;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * A KSDS with its alternate paths. The stored records are never changed in
 * place: read gives a copy and rewrite stores a copy.
 */
final class KFile<T extends Rec<T>> {
    /** The records in the order of one alternate key. */
    private static final class Path<T> {
        final Function<T, String> keyOf;
        final TreeMap<String, T> map = new TreeMap<>();

        Path(Function<T, String> keyOf) {
            this.keyOf = keyOf;
        }
    }

    final String fileName;
    final int length;
    private final Store store;
    private final Function<String, T> parser;
    private final TreeMap<String, T> map = new TreeMap<>();
    private final List<Path<T>> paths = new ArrayList<>();

    KFile(Store store, String fileName, int length, Function<String, T> parser) {
        this.store = store;
        this.fileName = fileName;
        this.length = length;
        this.parser = parser;
    }

    void addPath(Function<T, String> keyOf) {
        paths.add(new Path<>(keyOf));
    }

    /** Fills the file at OPEN; no undo is kept. */
    void load(List<String> lines) {
        map.clear();
        for (Path<T> p : paths) {
            p.map.clear();
        }
        for (String s : lines) {
            put(parser.apply(s));
        }
    }

    boolean isEmpty() {
        return map.isEmpty();
    }

    Collection<T> all() {
        return map.values();
    }

    /** A copy of the record with this key, or null. */
    T read(String key) {
        T r = map.get(key);
        return r == null ? null : r.copy();
    }

    /** False when the key exists already. */
    boolean write(T rec) {
        String key = rec.key();
        if (map.containsKey(key)) {
            return false;
        }
        put(rec.copy());
        store.undo(() -> remove(key));
        return true;
    }

    /** False when the key does not exist. */
    boolean rewrite(T rec) {
        T old = map.get(rec.key());
        if (old == null) {
            return false;
        }
        remove(old.key());
        put(rec.copy());
        store.undo(() -> {
            remove(old.key());
            put(old);
        });
        return true;
    }

    /** False when the key does not exist. */
    boolean delete(String key) {
        T old = map.get(key);
        if (old == null) {
            return false;
        }
        remove(key);
        store.undo(() -> put(old));
        return true;
    }

    /** A copy of the first record whose key is higher, or null. */
    T after(String key) {
        Map.Entry<String, T> e = map.higherEntry(key);
        return e == null ? null : e.getValue().copy();
    }

    /** The records from this key on, for reading only. */
    Collection<T> from(String key) {
        return map.tailMap(key, true).values();
    }

    /** The records in the order of path number i, for reading only. */
    NavigableMap<String, T> path(int i) {
        return paths.get(i).map;
    }

    private void put(T rec) {
        map.put(rec.key(), rec);
        for (Path<T> p : paths) {
            p.map.put(p.keyOf.apply(rec), rec);
        }
    }

    private void remove(String key) {
        T old = map.remove(key);
        if (old != null) {
            for (Path<T> p : paths) {
                p.map.remove(p.keyOf.apply(old));
            }
        }
    }
}
