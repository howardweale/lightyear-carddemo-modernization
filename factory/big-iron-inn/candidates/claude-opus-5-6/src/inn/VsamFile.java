package inn;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * One recoverable KSDS in memory. The records keep the order of the input file, which
 * is ascending by key; no program of this stage adds or deletes a record.
 */
final class VsamFile<R extends Records.Rec> {
    /** The outcome of a READ; the record is null unless RESP is NORMAL. */
    record Read<T>(int resp, int resp2, T record) {
        boolean normal() {
            return resp == Resp.NORMAL;
        }

        boolean notFound() {
            return resp == Resp.NOTFND;
        }
    }

    private final String textFile;
    private final Function<String, R> parser;
    private final Map<String, R> records = new LinkedHashMap<>();
    private final Map<String, UnitOfWork> locks = new HashMap<>();

    VsamFile(String textFile, Function<String, R> parser) {
        this.textFile = textFile;
        this.parser = parser;
    }

    void load(Path folder) throws IOException {
        String data = Files.readString(folder.resolve(textFile), StandardCharsets.ISO_8859_1);
        records.clear();
        locks.clear();
        int start = 0;
        while (start < data.length()) {
            int end = data.indexOf('\n', start);
            if (end < 0) {
                end = data.length();
            }
            R record = parser.apply(data.substring(start, end));
            records.put(record.key(), record);
            start = end + 1;
        }
    }

    void dump(Path folder) throws IOException {
        StringBuilder data = new StringBuilder();
        for (R record : records.values()) {
            data.append(record.format()).append('\n');
        }
        Files.write(folder.resolve(textFile),
                data.toString().getBytes(StandardCharsets.ISO_8859_1));
    }

    Collection<R> all() {
        return records.values();
    }

    /** READ. */
    Read<R> read(String key) {
        R record = records.get(key);
        if (record == null) {
            return new Read<>(Resp.NOTFND, Resp.KEY_NOT_FOUND, null);
        }
        return new Read<>(Resp.NORMAL, 0, record);
    }

    /** READ UPDATE: the lock stays with the unit of work until its syncpoint. */
    Read<R> readUpdate(String key, UnitOfWork uow) {
        Read<R> result = read(key);
        if (result.normal()) {
            UnitOfWork holder = locks.putIfAbsent(key, uow);
            if (holder == null) {
                uow.onEnd(() -> locks.remove(key));
            } else if (holder != uow) {
                // CICS would wait here. Tasks run one at a time and each ends with a
                // syncpoint, so no lock can outlive its task.
                throw new IllegalStateException("record " + key + " is locked");
            }
        }
        return result;
    }

    /** REWRITE of a record that this unit of work has read for update. */
    int rewrite(R record, UnitOfWork uow) {
        String key = record.key();
        if (locks.get(key) != uow) {
            return Resp.INVREQ;
        }
        R before = records.put(key, record);
        uow.onRollback(() -> records.put(key, before));
        return Resp.NORMAL;
    }
}
