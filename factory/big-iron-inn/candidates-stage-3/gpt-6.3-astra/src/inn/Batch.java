package inn;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import static java.nio.charset.StandardCharsets.US_ASCII;

abstract class Batch extends Cobol {
    private Store store;
    private Path folder;
    private final List<DD> files = new ArrayList<>();
    private final List<String> sorted = new ArrayList<>();
    private int cursor;

    Batch(int size) { super(size); }

    abstract void run();

    static int execute(Store store, String name, Path folder) {
        Batch job = switch (name) {
            case "BJ01" -> new BIVB01();
            case "BJ02" -> new BIVB02();
            case "BJ03" -> new BIVB03();
            case "BJ04" -> new BIVB04();
            case "BJ05" -> new BIVB05();
            default -> throw new IllegalArgumentException(name);
        };
        job.store = store;
        job.folder = folder;
        try {
            job.run();
            return 0;
        } catch (Stop stopped) {
            return stopped.rc;
        } finally {
            for (DD file : job.files) file.close();
        }
    }

    static final class Stop extends RuntimeException {
        final int rc;
        Stop(int rc) { this.rc = rc; }
    }

    void stop(Field rc) { throw new Stop(integer(rc)); }

    final class DD {
        final String name;
        final Field record, status;
        final boolean indexed;
        BufferedReader input;
        BufferedWriter output;
        NavigableMap<String,String> tree;
        String nextKey, path;

        DD(String name, Field record, Field status) {
            this.name = name;
            this.record = record;
            this.status = status;
            indexed = Store.FILES.contains(name);
            files.add(this);
        }

        void open(String mode) {
            move("00", status);
            if (indexed) {
                path = name;
                tree = store.index(path);
                nextKey = tree.isEmpty() ? null : tree.firstKey();
            } else {
                Path file = folder.resolve(name);
                try {
                    if (mode.equals("OUTPUT")) output = Files.newBufferedWriter(file, US_ASCII);
                    else input = Files.newBufferedReader(file, US_ASCII);
                } catch (NoSuchFileException e) {
                    move(name.equals("BIPARM") ? "05" : "35", status);
                } catch (IOException e) { move("30", status); }
            }
        }

        void close() {
            try {
                if (input != null) input.close();
                if (output != null) output.close();
                input = null;
                output = null;
                move("00", status);
            } catch (IOException e) { move("30", status); }
        }

        void start(String alternate, String comparison, Field key) {
            path = alternate.isEmpty() ? name : alternate;
            tree = store.index(path);
            String k = key.raw();
            nextKey = comparison.equals(">") ? tree.higherKey(k) : tree.ceilingKey(k);
            if (comparison.equals("=") && nextKey != null && !nextKey.startsWith(k)) nextKey = null;
            move(nextKey == null ? "23" : "00", status);
        }

        boolean read(boolean next, Field into) {
            String value;
            String code = "00";
            if (indexed) {
                if (next) {
                    value = nextKey == null ? null : tree.get(nextKey);
                    if (nextKey != null) {
                        String previous = nextKey;
                        nextKey = tree.higherKey(previous);
                        if (path.equals("BIRSVP3") && nextKey != null &&
                            nextKey.startsWith(previous.substring(0, 11))) code = "02";
                    }
                } else {
                    value = store.index(name).get(Store.key(name, record.raw()));
                }
            } else {
                try { value = input == null ? null : Store.readFixed(input, record.len); }
                catch (IOException e) { move("30", status); return false; }
            }
            if (value == null) {
                move(indexed && !next ? "23" : "10", status);
                return false;
            }
            move(value, record);
            if (into != null) move(record, into);
            move(code, status);
            return true;
        }

        void write(String advance, boolean rewrite) {
            String value = record.raw();
            if (indexed) {
                String key = Store.key(name, value);
                if (store.index(name).containsKey(key) != rewrite) {
                    move(rewrite ? "23" : "22", status);
                    return;
                }
                store.put(new Store.Key(name, key), value);
            } else {
                try {
                    output.write(advance);
                    output.write(value);
                    output.write('\n');
                } catch (IOException e) { move("30", status); return; }
            }
            move("00", status);
        }
    }

    void release(Field f) { sorted.add(f.raw()); }

    void sort(Field record, Field... keys) {
        sorted.sort((a,b) -> {
            for (Field key : keys) {
                int start = key.pos - record.pos;
                int result = a.substring(start, start + key.len).compareTo(b.substring(start, start + key.len));
                if (result != 0) return result;
            }
            return 0;
        });
    }

    boolean nextSorted(Field record) {
        if (cursor == sorted.size()) return false;
        move(sorted.get(cursor++), record);
        return true;
    }
}
