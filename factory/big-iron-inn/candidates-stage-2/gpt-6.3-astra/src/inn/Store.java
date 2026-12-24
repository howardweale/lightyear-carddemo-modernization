package inn;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

// The seven base clusters hold immutable record images, including the
// hidden counters. The path maps use the actual alternate key bytes.
final class Store extends Data {
    record Key(String file, String id) {}

    final Map<Key, Cics> locks = new HashMap<>();
    final List<String> audit = new ArrayList<>();
    final Map<String, List<String>> queues = new HashMap<>();

    private final Map<String, Layout> files = new LinkedHashMap<>();
    private final Map<String, Index> paths = new HashMap<>();

    private record Layout(Field buffer, Field[] columns) {}

    static final class Index {
        final String file;
        final int start, width;
        final boolean duplicates;
        final NavigableMap<String, String> rows = new TreeMap<>();

        Index(String file, int start, int width, boolean duplicates) {
            this.file = file;
            this.start = start;
            this.width = width;
            this.duplicates = duplicates;
        }

        String key(String row) {
            String k = row.substring(start, start + width);
            return duplicates ? k + row.substring(0, 7) : k;
        }
    }

    Store() {
        super(COMMON_SIZE);
        layout("BICTL", BICTL_REC, CTL_KEY, CTL_BUS_DATE, CTL_NEXT_RESNO, CTL_NEXT_GUESTNO,
                CTL_AUDIT_STATE, CTL_AUDIT_PHASE, CTL_AUDIT_LASTKEY);
        layout("BIRTY", BIRTY_REC, RTY_CODE, RTY_CODE, RTY_DESC, RTY_BEDS, RTY_MAXOCC, RTY_RATE);
        layout("BIROM", BIROM_REC, ROM_NUMBER, ROM_NUMBER, ROM_TYPE, ROM_FLOOR, ROM_STATUS,
                ROM_HKEEP, ROM_OCCUPIED_BY);
        layout("BIGST", BIGST_REC, GST_NUMBER, GST_NUMBER, GST_LAST, GST_FIRST, GST_ADDR1,
                GST_ADDR2, GST_CITY, GST_POSTAL, GST_COUNTRY, GST_PHONE, GST_EMAIL, GST_LOYALTY);
        layout("BIRSV", BIRSV_REC, RSV_NUMBER, RSV_NUMBER, RSV_GUEST, RSV_TYPE, RSV_ARRIVAL,
                RSV_DEPART, RSV_GUESTS, RSV_STATUS, RSV_ROOM, RSV_RATE, RSV_DISC, RSV_DEPOSIT,
                RSV_POSTED_THRU, RSV_BOOKED_ON, RSV_NEXT_SEQ, RSV_INVOICED);
        layout("BIFOL", BIFOL_REC, FOL_KEY, FOL_RESNO, FOL_SEQ, FOL_DATE, FOL_CODE, FOL_DESC,
                FOL_AMOUNT, FOL_TAX);
        layout("BICHG", BICHG_REC, CHG_CODE, CHG_CODE, CHG_DESC, CHG_KIND, CHG_TAXRATE);
        path("BIROMP1", "BIROM", ROM_P1_KEY, false);
        path("BIRSVP1", "BIRSV", RSV_P1_KEY, false);
        path("BIRSVP2", "BIRSV", RSV_P2_KEY, false);
        path("BIRSVP3", "BIRSV", RSV_P3_KEY, true);
    }

    private void layout(String name, Field buffer, Field primary, Field... columns) {
        files.put(name, new Layout(buffer, columns));
        path(name, name, primary, false);
    }

    private void path(String name, String base, Field key, boolean duplicates) {
        paths.put(name, new Index(base, key.offset - files.get(base).buffer().offset,
                key.width, duplicates));
    }

    Index index(String name) {
        return paths.get(name);
    }

    String get(Key key) {
        return index(key.file()).rows.get(key.id());
    }

    // Replace all paths together at syncpoint. A null after-image deletes.
    void apply(Key key, String row) {
        String old = get(key);
        for (Index path : paths.values()) {
            if (!path.file.equals(key.file())) continue;
            if (old != null) path.rows.remove(path.key(old));
            if (row != null) path.rows.put(path.key(row), row);
        }
    }

    private static Path filename(Path dir, String file) {
        return dir.resolve(file.substring(2).toLowerCase(Locale.ROOT) + ".txt");
    }

    // BIVB01 and BIVB05 external layouts differ from the clusters by
    // omitted fields, duplicated path fields and edited packed decimals.
    void load(Path dir) throws IOException {
        for (String file : files.keySet()) {
            Layout layout = files.get(file);
            try (var in = Files.newBufferedReader(filename(dir, file), StandardCharsets.US_ASCII)) {
                String line;
                while ((line = in.readLine()) != null) {
                    layout.buffer().initialize();
                    int start = 0;
                    for (Field f : layout.columns()) {
                        int width = f.scale == 0 ? f.width : f.digits + (f == CHG_TAXRATE ? 1 : 2);
                        String s = line.substring(start, start + width);
                        if (f.scale == 0) f.put(s);
                        else f.set(decimal(s));
                        start += width;
                    }
                    switch (file) {
                        case "BICTL" -> CTL_KEY.set(1);
                        case "BIROM" -> ROM_P1_NUMBER.set(ROM_NUMBER);
                        case "BIRSV" -> {
                            RSV_P2_ARRIVAL.set(RSV_ARRIVAL);
                            RSV_P2_NUMBER.set(RSV_NUMBER);
                        }
                    }
                    String row = layout.buffer().raw();
                    apply(new Key(file, index(file).key(row)), row);
                }
            }
        }
    }

    void dump(Path dir) throws IOException {
        for (String file : files.keySet()) {
            Layout layout = files.get(file);
            try (var out = Files.newBufferedWriter(filename(dir, file), StandardCharsets.US_ASCII)) {
                for (String row : index(file).rows.values()) {
                    layout.buffer().put(row);
                    for (Field f : layout.columns()) {
                        if (f.scale == 0) {
                            out.write(f.raw());
                        } else {
                            long cents = number(f).movePointRight(2).longValue();
                            if (f != CHG_TAXRATE) out.write(cents < 0 ? '-' : '+');
                            out.write(digits(cents / 100, f.digits - 2));
                            out.write('.');
                            out.write(digits(cents, 2));
                        }
                    }
                    out.write('\n');
                }
            }
        }
    }
}
