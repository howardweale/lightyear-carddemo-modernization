package inn;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** The request loop: terminal requests on standard input, answers on standard output. */
public final class Main {
    private final Region region = new Region();
    private final Map<String, Terminal> terminals = new HashMap<>();

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        InputStream in = new BufferedInputStream(System.in);
        PrintStream out = System.out;
        Main main = new Main();
        String request = readLine(in);
        while (request != null) {
            String answer = main.answer(request);
            out.write(answer.getBytes(StandardCharsets.ISO_8859_1));
            out.flush();
            request = readLine(in);
        }
        // Tasks still waiting for WAIT run in daemon threads.
        System.exit(0);
    }

    /** One line without its line feed, or null at the end of the input. */
    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        int b = in.read();
        if (b < 0) {
            return null;
        }
        while (b >= 0 && b != '\n') {
            line.write(b);
            b = in.read();
        }
        return new String(line.toByteArray(), StandardCharsets.ISO_8859_1);
    }

    private String answer(String request) throws IOException {
        int space = request.indexOf(' ');
        String verb = space < 0 ? request : request.substring(0, space);
        String rest = space < 0 ? "" : request.substring(space + 1);
        switch (verb) {
            case "OPEN":
                region.load(folderName(rest));
                return "OK\n";
            case "DUMP":
                region.dump(folderName(rest));
                return "OK\n";
            case "START":
                return start(rest.trim());
            case "TYPE":
                return type(rest);
            case "KEY":
                return key(rest);
            case "WAIT":
                return resume(rest.trim());
            default:
                System.err.println("unknown request: " + request);
                return "";
        }
    }

    /** Folder names arrive as bytes; give them back their real characters. */
    private static String folderName(String text) {
        return new String(text.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
    }

    private String start(String session) {
        Terminal terminal = new Terminal(session);
        terminals.put(session, terminal);
        return run(session, terminal, "BV00", "ENTER");
    }

    private String type(String rest) {
        // session row col text: one space before the text, any more belong to it
        int afterSession = rest.indexOf(' ');
        int afterRow = rest.indexOf(' ', afterSession + 1);
        int afterCol = rest.indexOf(' ', afterRow + 1);
        String session = rest.substring(0, afterSession);
        int row = Integer.parseInt(rest.substring(afterSession + 1, afterRow));
        int col = Integer.parseInt(afterCol < 0
                ? rest.substring(afterRow + 1) : rest.substring(afterRow + 1, afterCol));
        String text = afterCol < 0 ? "" : rest.substring(afterCol + 1);
        Terminal terminal = terminals.get(session);
        return terminal != null && terminal.type(row, col, text) ? "OK\n" : "LOCKED\n";
    }

    private String key(String rest) {
        int space = rest.indexOf(' ');
        String session = rest.substring(0, space);
        String aid = rest.substring(space + 1).trim();
        Terminal terminal = terminals.get(session);
        if (aid.equals("CLEAR")) {
            terminal.erase();
        }
        return run(session, terminal, terminal.nextTransaction, aid);
    }

    private String run(String session, Terminal terminal, String transaction, String aid) {
        terminal.task = new Task(region, terminal, transaction, aid);
        terminal.task.start();
        return screen(session, terminal);
    }

    private String resume(String session) {
        Terminal terminal = terminals.get(session);
        terminal.task.resume();
        return screen(session, terminal);
    }

    private String screen(String session, Terminal terminal) {
        if (!terminal.task.isFinished()) {
            return terminal.screen("BUSY");
        }
        terminal.task = null;
        if (terminal.nextTransaction == null) {
            terminals.remove(session);
            return terminal.screen("ENDED");
        }
        return terminal.screen("READY");
    }
}
