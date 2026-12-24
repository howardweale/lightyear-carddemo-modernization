package inn;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Reads terminal requests from standard input and answers on standard output. */
public final class Main {
    private final Store store = new Store();
    private final Map<String, Terminal> terminals = new HashMap<>();

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        BufferedReader in = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.ISO_8859_1));
        PrintStream out = System.out;
        Main main = new Main();
        String line;
        while ((line = in.readLine()) != null) {
            out.write(main.answer(line).getBytes(StandardCharsets.ISO_8859_1));
            out.flush();
        }
    }

    private String answer(String line) throws IOException {
        int space = line.indexOf(' ');
        String request = space < 0 ? line : line.substring(0, space);
        String rest = space < 0 ? "" : line.substring(space + 1);
        switch (request) {
            case "OPEN":
                store.load(Path.of(rest));
                return "OK\n";
            case "DUMP":
                store.dump(Path.of(rest));
                return "OK\n";
            case "START":
                return start(rest);
            case "TYPE":
                return type(rest);
            case "KEY":
                return key(rest);
            default:
                throw new IOException("unknown request: " + line);
        }
    }

    private String start(String session) {
        Terminal terminal = new Terminal(session);
        terminals.put(session, terminal);
        Cics.runTask(store, terminal, "BV00", "ENTER", null);
        return terminal.screen();
    }

    /** The text is all that follows the space after the column, so it may be empty. */
    private String type(String rest) {
        String[] parts = rest.split(" ", 4);
        String text = parts.length > 3 ? parts[3] : "";
        boolean done = terminals.get(parts[0]).type(Integer.parseInt(parts[1]),
                Integer.parseInt(parts[2]), text);
        return done ? "OK\n" : "LOCKED\n";
    }

    private String key(String rest) {
        String[] parts = rest.split(" ", 2);
        Terminal terminal = terminals.get(parts[0]);
        String aid = parts[1];
        if (terminal.nextTransid() != null) {
            if (aid.equals("CLEAR")) {
                terminal.erase();
            }
            Cics.runTask(store, terminal, terminal.nextTransid(), aid, terminal.commarea());
        }
        return terminal.screen();
    }
}
