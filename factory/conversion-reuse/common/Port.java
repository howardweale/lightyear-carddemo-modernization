import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Common read-only Java 21 interface. No application rules or expected results. */
public final class Port {
    public interface App {
        Frame step(String key, String id, Store db);
    }
    public record Field(int row, int column, int width, boolean editable, String text) {}
    public record Frame(String map, String cursor, Map<String,Field> fields) {}
    public record Row(int code, Map<String,String> values) {}
    public interface Store {
        byte[] read(String file, String key);
        List<byte[]> scan(String file, String prefix);
        Row select(String table, long key);
        void write(String resource);
    }

    private final Map<String,SortedMap<String,byte[]>> files = new HashMap<>();
    private final Map<String,Map<Long,Row>> tables = new HashMap<>();
    private final List<String> reads = new ArrayList<>();
    private int writes;
    private static void check(boolean ok) {
        if (!ok) throw new IllegalArgumentException("Protocol violation");
    }
    private static String ascii(String value) {
        check(value != null && value.chars().allMatch(c -> c >= 32 && c <= 126));
        return value;
    }
    private static String symbol(String value) {
        check(value != null && value.matches("[A-Z0-9_]{1,32}"));
        return value;
    }
    private Store access() {
        return new Store() {
            public byte[] read(String file, String key) {
                reads.add("READ/" + symbol(file) + "/" + ascii(key));
                var data = files.getOrDefault(file, Collections.emptySortedMap()).get(key);
                return data == null ? null : data.clone();
            }
            public List<byte[]> scan(String file, String prefix) {
                reads.add("SCAN/" + symbol(file) + "/" + ascii(prefix));
                return files.getOrDefault(file, Collections.emptySortedMap()).entrySet().stream()
                    .filter(e -> e.getKey().startsWith(prefix)).map(e -> e.getValue().clone()).toList();
            }
            public Row select(String table, long key) {
                reads.add("SELECT/" + symbol(table) + "/" + key);
                return tables.getOrDefault(table, Map.of()).getOrDefault(key, new Row(100, Map.of()));
            }
            public void write(String resource) {
                writes++;
                throw new UnsupportedOperationException("Read-only inquiry");
            }
        };
    }
    private void seed(String[] v) {
        if (v[0].equals("RAW")) {
            check(v.length == 4);
            var rows = files.computeIfAbsent(symbol(v[1]), ignored -> new TreeMap<>());
            check(rows.putIfAbsent(ascii(v[2]), HexFormat.of().parseHex(v[3])) == null);
        } else {
            check(v[0].equals("ROW") && v.length >= 5 && v.length % 2 == 1);
            var columns = new HashMap<String,String>();
            for (int i=3; i<v.length; i+=2)
                check(columns.putIfAbsent(symbol(v[i]), ascii(v[i+1])) == null);
            var rows = tables.computeIfAbsent(symbol(v[1]), ignored -> new HashMap<>());
            check(rows.putIfAbsent(Long.parseLong(v[2]), new Row(0, Map.copyOf(columns))) == null);
        }
    }
    private String encode(Frame f) {
        StringJoiner out = new StringJoiner("\t");
        out.add(symbol(f.map())).add(f.cursor().equals("-") ? "-" : symbol(f.cursor()));
        check(f.cursor().equals("-") || f.fields().containsKey(f.cursor()));
        check(!f.fields().isEmpty() && f.fields().size() <= 100);
        for (var pair : new TreeMap<>(f.fields()).entrySet()) {
            Field p = pair.getValue();
            check(p.row() >= 1 && p.row() <= 24 && p.column() >= 1 && p.column() <= 80);
            check(p.width() >= 1 && p.width() <= 80 && p.column()+p.width()-1 <= 80);
            String s = ascii(p.text());
            check(s.length() <= p.width());
            String padded = s + " ".repeat(p.width()-s.length());
            out.add(symbol(pair.getKey()) + ":" + p.row() + ":" + p.column() + ":" + p.width()
                + ":" + (p.editable() ? "E" : "P") + ":"
                + HexFormat.of().formatHex(padded.getBytes(StandardCharsets.US_ASCII)));
        }
        return out.toString();
    }
    private void run(App app) throws IOException {
        var reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        Store db = access();
        boolean started=false;
        String line;
        while ((line=reader.readLine()) != null) {
            String[] v=line.split("\t",-1);
            if (!v[0].equals("KEY")) {
                check(!started);
                seed(v);
                continue;
            }
            check(v.length == 3 && started != v[1].equals("OPEN"));
            started=true;
            reads.clear();
            Frame result=app.step(symbol(v[1]), ascii(v[2]), db);
            String frame=encode(result);
            check(writes==0);
            System.out.println(frame);
            System.out.flush();
            System.err.println("IO\t" + writes + "\t" + String.join(",", reads));
            System.err.flush();
        }
        check(started);
    }
    public static void main(String[] args) throws Exception {
        check(args.length == 0);
        new Port().run(new Candidate());
    }
}
