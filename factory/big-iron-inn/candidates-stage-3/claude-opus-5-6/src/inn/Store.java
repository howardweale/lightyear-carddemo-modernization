package inn;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The seven files, the unit of work of the running online task, the audit
 * log and the temporary storage queues.
 */
final class Store {
    final KFile<Rec.Ctl> ctl = new KFile<>(this, "ctl.txt", 30, Rec.Ctl::parse);
    final KFile<Rec.Rty> rty = new KFile<>(this, "rty.txt", 44, Rec.Rty::parse);
    final KFile<Rec.Rom> rom = new KFile<>(this, "rom.txt", 16, Rec.Rom::parse);
    final KFile<Rec.Gst> gst = new KFile<>(this, "gst.txt", 200, Rec.Gst::parse);
    final KFile<Rec.Rsv> rsv = new KFile<>(this, "rsv.txt", 79, Rec.Rsv::parse);
    final KFile<Rec.Fol> fol = new KFile<>(this, "fol.txt", 74, Rec.Fol::parse);
    final KFile<Rec.Chg> chg = new KFile<>(this, "chg.txt", 40, Rec.Chg::parse);

    /** Path numbers of rsv. */
    static final int P1 = 0;
    static final int P2 = 1;
    static final int P3 = 2;

    /** Temporary storage queues by name; items count from 1. */
    final Map<String, List<Object>> queues = new HashMap<>();

    /** The committed audit records, 80 characters each. */
    private final List<String> auditLog = new ArrayList<>();
    private final List<String> auditPending = new ArrayList<>();
    private final Deque<Runnable> undoLog = new ArrayDeque<>();
    private boolean batch;

    Store() {
        rom.addPath(r -> r.type + Cob.num(r.number, 3));
        rsv.addPath(Rec.Rsv::p1);
        rsv.addPath(Rec.Rsv::p2);
        rsv.addPath(Rec.Rsv::p3);
    }

    private List<KFile<?>> files() {
        return List.of(ctl, rty, rom, gst, rsv, fol, chg);
    }

    void open(Path folder) throws IOException {
        for (KFile<?> f : files()) {
            f.load(readRecords(folder.resolve(f.fileName), f.length));
        }
    }

    void dump(Path folder) throws IOException {
        for (KFile<?> f : files()) {
            List<String> lines = new ArrayList<>();
            for (Rec<?> r : f.all()) {
                lines.add(r.line());
            }
            writeRecords(folder.resolve(f.fileName), lines);
        }
    }

    /** Fixed-length records, each followed by a line feed. */
    static List<String> readRecords(Path file, int length) throws IOException {
        List<String> out = new ArrayList<>();
        if (!Files.exists(file)) {
            return out;
        }
        String all = new String(Files.readAllBytes(file), StandardCharsets.ISO_8859_1);
        for (int p = 0; p < all.length(); p += length + 1) {
            out.add(Cob.pad(all.substring(p, Math.min(p + length, all.length())), length));
        }
        return out;
    }

    static void writeRecords(Path file, List<String> lines) throws IOException {
        StringBuilder b = new StringBuilder();
        for (String s : lines) {
            b.append(s).append('\n');
        }
        Files.write(file, b.toString().getBytes(StandardCharsets.ISO_8859_1));
    }

    /** In batch every write counts at once, so nothing is kept to undo. */
    void batch(boolean on) {
        batch = on;
        undoLog.clear();
    }

    void undo(Runnable step) {
        if (!batch) {
            undoLog.push(step);
        }
    }

    /** WRITEQ TD BVAU inside the unit of work. */
    void audit(String rec) {
        auditPending.add(rec);
    }

    /** SYNCPOINT. */
    void commit() {
        undoLog.clear();
        auditLog.addAll(auditPending);
        auditPending.clear();
    }

    /** SYNCPOINT ROLLBACK. */
    void rollback() {
        while (!undoLog.isEmpty()) {
            undoLog.pop().run();
        }
        auditPending.clear();
    }
}
