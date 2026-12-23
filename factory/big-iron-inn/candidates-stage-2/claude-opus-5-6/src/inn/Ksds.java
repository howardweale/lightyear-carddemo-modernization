package inn;

import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.function.Function;

/** One VSAM key-sequenced file with its alternate index paths, all in memory. */
final class Ksds<R extends Rec> {
    final String name;
    private final TreeMap<String, R> base = new TreeMap<>();
    private final List<AltPath<R>> paths = new ArrayList<>();

    /** An alternate index of the upgrade set. */
    static final class AltPath<R extends Rec> {
        private final Function<R, String> keyOf;
        private final TreeMap<String, R> index = new TreeMap<>();

        private AltPath(Function<R, String> keyOf) {
            this.keyOf = keyOf;
        }

        /** STARTBR GTEQ on the path; null stands for NOTFND. */
        Browse<R> startBrowse(String key) {
            return Browse.start(index, key);
        }
    }

    Ksds(String name) {
        this.name = name;
    }

    AltPath<R> addPath(Function<R, String> keyOf) {
        AltPath<R> path = new AltPath<>(keyOf);
        paths.add(path);
        return path;
    }

    void clear() {
        base.clear();
        for (AltPath<R> path : paths) {
            path.index.clear();
        }
    }

    /** The record itself, for the unit of work and the dump. Programs get copies. */
    R stored(String key) {
        return base.get(key);
    }

    Iterable<R> all() {
        return base.values();
    }

    /** READ: a copy of the record, or null for NOTFND. */
    @SuppressWarnings("unchecked")
    R read(String key) {
        R r = base.get(key);
        return r == null ? null : (R) r.copy();
    }

    /** STARTBR GTEQ on the base file; null stands for NOTFND. */
    Browse<R> startBrowse(String key) {
        return Browse.start(base, key);
    }

    void put(R record) {
        remove(record.key());
        base.put(record.key(), record);
        for (AltPath<R> path : paths) {
            path.index.put(path.keyOf.apply(record), record);
        }
    }

    void remove(String key) {
        R old = base.remove(key);
        if (old != null) {
            for (AltPath<R> path : paths) {
                path.index.remove(path.keyOf.apply(old));
            }
        }
    }

    /** A browse of a file or a path. The first read in either direction returns the start record. */
    static final class Browse<R extends Rec> {
        /** Stands after the last record. */
        static final String HIGH_VALUES = String.valueOf(Character.MAX_VALUE);

        private final NavigableMap<String, R> map;
        private String position;
        private boolean started;

        private Browse(NavigableMap<String, R> map, String position) {
            this.map = map;
            this.position = position;
        }

        private static <R extends Rec> Browse<R> start(NavigableMap<String, R> map, String key) {
            if (key.equals(HIGH_VALUES)) {
                return new Browse<>(map, HIGH_VALUES);
            }
            String found = map.ceilingKey(key);
            return found == null ? null : new Browse<>(map, found);
        }

        /** READNEXT: a copy of the next record, or null for ENDFILE. */
        R next() {
            if (position != null && started) {
                position = map.higherKey(position);
            }
            return take();
        }

        /** READPREV: a copy of the record before, or null for ENDFILE. */
        R previous() {
            if (position != null && (started || position.equals(HIGH_VALUES))) {
                position = map.lowerKey(position);
            }
            return take();
        }

        @SuppressWarnings("unchecked")
        private R take() {
            started = true;
            R r = position == null ? null : map.get(position);
            return r == null ? null : (R) r.copy();
        }
    }
}
