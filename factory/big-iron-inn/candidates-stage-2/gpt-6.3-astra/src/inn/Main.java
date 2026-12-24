package inn;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class Main {
    private final Store store = new Store();
    private final Map<String, Terminal> sessions = new HashMap<>();

    public static void main(String[] args) throws IOException {
        Main application = new Main();
        var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        var out = new OutputStreamWriter(System.out, StandardCharsets.US_ASCII);
        String line;
        while ((line = in.readLine()) != null) {
            out.write(application.request(line));
            out.write('\n');
            out.flush();
        }
    }

    private String request(String line) throws IOException {
        if (line.startsWith("OPEN ")) {
            store.load(Path.of(line.substring(5)));
            return "OK";
        }
        if (line.startsWith("DUMP ")) {
            store.dump(Path.of(line.substring(5)));
            return "OK";
        }
        // A positive limit preserves both leading spaces and an empty last field.
        String[] parts = line.split(" ", 5);
        String id = parts[1];
        Terminal t = sessions.get(id);
        switch (parts[0]) {
            case "START" -> {
                t = new Terminal(id);
                sessions.put(id, t);
                new Cics(store, t, "").execute();
            }
            case "TYPE" -> {
                int row = Integer.parseInt(parts[2]), col = Integer.parseInt(parts[3]);
                return t.type(row, col, parts[4]) ? "OK" : "LOCKED";
            }
            case "KEY" -> new Cics(store, t, parts[2]).execute();
            case "WAIT" -> t.busy.execute();
            default -> throw new IllegalArgumentException(parts[0]);
        }
        if (t.transaction == null) sessions.remove(id);
        return t.render();
    }
}
