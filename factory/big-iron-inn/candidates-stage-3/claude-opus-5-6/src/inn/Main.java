package inn;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Reads the requests of the protocol and answers them one by one. */
public final class Main {
    private final Store store = new Store();
    private final Map<String, Terminal> terminals = new HashMap<>();
    /** The stopped task of each busy terminal. */
    private final Map<String, Task> busy = new HashMap<>();

    private Main() {
    }

    public static void main(String[] args) throws IOException {
        PrintStream out = new PrintStream(System.out, false, StandardCharsets.ISO_8859_1);
        BufferedReader in = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.ISO_8859_1));
        Main main = new Main();
        String line;
        while ((line = in.readLine()) != null) {
            if (line.isEmpty()) {
                continue;
            }
            out.print(main.answer(line));
            out.flush();
        }
        System.exit(0);
    }

    private String answer(String line) {
        String[] word = line.split(" ", 2);
        String rest = word.length > 1 ? word[1] : "";
        try {
            switch (word[0]) {
                case "OPEN":
                    store.open(Path.of(rest));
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
                case "WAIT":
                    return resume(rest);
                case "JOB":
                    return job(rest);
                default:
                    System.err.println("Unknown request: " + line);
                    return "ERROR\n";
            }
        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
            return "ERROR\n";
        }
    }

    private String start(String id) {
        Terminal t = new Terminal(id);
        terminals.put(id, t);
        return run(t, "ENTER");
    }

    private String type(String rest) {
        String[] p = rest.split(" ", 4);
        Terminal t = terminals.get(p[0]);
        String text = p.length > 3 ? p[3] : "";
        boolean typed = t != null && t.type(Integer.parseInt(p[1]), Integer.parseInt(p[2]), text);
        return typed ? "OK\n" : "LOCKED\n";
    }

    private String key(String rest) {
        String[] p = rest.trim().split(" ");
        Terminal t = terminals.get(p[0]);
        if (t == null) {
            throw new IllegalStateException("No terminal " + p[0]);
        }
        if (p[1].equals("CLEAR")) {
            t.clear();
        }
        return run(t, p[1]);
    }

    private String run(Terminal t, String aid) {
        Task task = new Task(t, store, aid);
        task.start();
        return screen(t, task);
    }

    private String resume(String id) {
        Task task = busy.get(id);
        if (task == null) {
            throw new IllegalStateException("Terminal " + id + " is not busy");
        }
        task.resume();
        return screen(task.term, task);
    }

    private String screen(Terminal t, Task task) {
        if (t.busy) {
            busy.put(t.id, task);
        } else {
            busy.remove(t.id);
        }
        String answer = t.render();
        if (t.ended) {
            terminals.remove(t.id);
        }
        return answer;
    }

    private String job(String rest) throws IOException {
        String[] p = rest.split(" ", 2);
        int rc = Batch.run(p[0], store, Path.of(p[1]));
        return "RC " + rc + "\n";
    }
}
