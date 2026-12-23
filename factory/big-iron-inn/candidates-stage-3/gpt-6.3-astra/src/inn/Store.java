package inn;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import static java.nio.charset.StandardCharsets.US_ASCII;

// Keys and records are immutable. The base trees hold internal copybook
// records. The alternate trees refer to the same record images.
final class Store {
    static final List<String> FILES = List.of("BICTL", "BIRTY", "BIROM", "BIGST", "BIRSV", "BIFOL", "BICHG");
    static final List<String> PATHS = List.of("BIROMP1", "BIRSVP1", "BIRSVP2", "BIRSVP3");
    final Map<String, NavigableMap<String,String>> trees = new HashMap<>();
    final Map<String, List<String>> queues = new HashMap<>();
    final List<String> audits = new ArrayList<>();
    final Map<Key, Unit> locks = new HashMap<>();

    record Key(String file, String id) {}

    Store() {
        for (String name : FILES) trees.put(name, new TreeMap<>());
        for (String name : PATHS) trees.put(name, new TreeMap<>());
    }

    static int keySize(String name) {
        return switch (name) {
            case "BICTL" -> 1;
            case "BIRTY", "BIROM" -> 3;
            case "BICHG" -> 4;
            case "BIGST", "BIROMP1" -> 6;
            case "BIRSV" -> 7;
            case "BIFOL" -> 10;
            case "BIRSVP1" -> 21;
            case "BIRSVP2" -> 15;
            case "BIRSVP3" -> 11;
            default -> throw new IllegalArgumentException(name);
        };
    }

    static String key(String name, String row) {
        // Append the primary key to order ties in the nonunique type path.
        return switch (name) {
            case "BIROMP1" -> row.substring(3, 9);
            case "BIRSVP1" -> row.substring(18, 39);
            case "BIRSVP2" -> row.substring(24, 39);
            case "BIRSVP3" -> row.substring(7, 18) + row.substring(0, 7);
            default -> row.substring(0, keySize(name));
        };
    }

    NavigableMap<String,String> index(String name) { return trees.get(name); }

    void put(Key k, String value) {
        var primary = index(k.file());
        String old = value == null ? primary.remove(k.id()) : primary.put(k.id(), value);
        for (String path : PATHS) {
            if (!path.startsWith(k.file())) continue;
            if (old != null) index(path).remove(key(path, old));
            if (value != null) index(path).put(key(path, value), value);
        }
    }

    // A malformed seed can include control characters. Only the LF after
    // the full record is a separator.
    static String readFixed(Reader reader, int width) throws IOException {
        char[] row = new char[width];
        int used = 0;
        while (used < width) {
            int n = reader.read(row, used, width - used);
            if (n < 0) {
                if (used == 0) return null;
                throw new EOFException();
            }
            used += n;
        }
        if (reader.read() != '\n') throw new IOException("Missing record terminator");
        return new String(row);
    }

    void open(Path folder) throws IOException {
        Formats codec = new Formats();
        for (String name : FILES) {
            try (var reader = Files.newBufferedReader(folder.resolve(filename(name)), US_ASCII)) {
                String line;
                while ((line = readFixed(reader, codec.width(name))) != null) {
                    String row = codec.decode(name, line);
                    put(new Key(name, key(name, row)), row);
                }
            }
        }
    }

    static String filename(String name) { return name.substring(2).toLowerCase(Locale.ROOT) + ".txt"; }

    void dump(Path folder) throws IOException {
        Formats codec = new Formats();
        for (String name : FILES) {
            try (var writer = Files.newBufferedWriter(folder.resolve(filename(name)), US_ASCII)) {
                for (String row : index(name).values()) {
                    writer.write(codec.encode(name, row));
                    writer.write('\n');
                }
            }
        }
    }

    // READ UPDATE has a current record per file. After REWRITE/DELETE
    // the update token is consumed, but the changed key remains locked.
    final class Unit {
        final Map<String,Key> current = new HashMap<>();
        final Map<Key,String> changes = new LinkedHashMap<>();
        final List<String> log = new ArrayList<>();

        String get(Key key) {
            return changes.containsKey(key) ? changes.get(key) : index(key.file()).get(key.id());
        }

        boolean lock(Key key) {
            Unit other = locks.putIfAbsent(key, this);
            return other == null || other == this;
        }

        void release(String file) {
            Key key = current.remove(file);
            if (key != null && !changes.containsKey(key)) locks.remove(key, this);
        }

        NavigableMap<String,String> view(String name) {
            var base = index(name);
            if (changes.isEmpty()) return base;
            var result = new TreeMap<>(base);
            changes.forEach((k,row) -> {
                if (name.startsWith(k.file())) {
                    String old = index(k.file()).get(k.id());
                    if (old != null) result.remove(key(name, old));
                    if (row != null) result.put(key(name, row), row);
                }
            });
            return result;
        }

        void complete(boolean rollback) {
            if (!rollback) {
                changes.forEach(Store.this::put);
                audits.addAll(log);
            }
            locks.values().removeIf(owner -> owner == this);
            current.clear();
            changes.clear();
            log.clear();
        }
    }
}
