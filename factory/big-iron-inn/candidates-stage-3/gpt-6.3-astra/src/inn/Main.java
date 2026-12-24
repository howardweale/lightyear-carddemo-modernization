package inn;

import java.io.*;
import java.nio.file.Path;
import java.util.*;
import static java.nio.charset.StandardCharsets.US_ASCII;

public final class Main {
    private final Store store = new Store();
    private final Map<String,Terminal> sessions = new HashMap<>();

    public static void main(String[] args) throws IOException {
        Main app = new Main();
        var input = new BufferedReader(new InputStreamReader(System.in, US_ASCII));
        var output = new BufferedWriter(new OutputStreamWriter(System.out, US_ASCII));
        String request;
        while ((request = input.readLine()) != null) {
            output.write(app.answer(request));
            output.write('\n');
            output.flush();
        }
    }

    String answer(String request) throws IOException {
        String[] args = request.split(" ", 3);
        String id = args[1];
        switch (args[0]) {
            case "OPEN" -> store.open(Path.of(request.substring(5)));
            case "DUMP" -> store.dump(Path.of(request.substring(5)));
            case "JOB" -> { return "RC " + Batch.execute(store, id, Path.of(args[2])); }
            case "START" -> {
                Terminal t = new Terminal(store, id);
                sessions.put(id, t);
                return result(t, t.key(""));
            }
            case "TYPE" -> {
                String[] input = args[2].split(" ", 3);
                return sessions.get(id).type(Integer.parseInt(input[0]),
                        Integer.parseInt(input[1]), input[2]) ? "OK" : "LOCKED";
            }
            case "KEY" -> {
                Terminal t = sessions.get(id);
                return result(t, t.key(args[2]));
            }
            case "WAIT" -> {
                Terminal t = sessions.get(id);
                return result(t, t.proceed());
            }
            default -> throw new IllegalArgumentException(request);
        }
        return "OK";
    }

    private String result(Terminal t, String screen) {
        if (t.transaction == null) sessions.remove(t.id);
        return screen;
    }
}
