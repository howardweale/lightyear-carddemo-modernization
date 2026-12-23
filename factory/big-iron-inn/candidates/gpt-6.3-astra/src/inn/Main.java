package inn;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static java.nio.charset.StandardCharsets.US_ASCII;

public final class Main {
    private final Map<String, Session> sessions = new HashMap<>();
    private Store store;

    public static void main(String[] args) throws IOException {
        Main program = new Main();
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, US_ASCII));
        BufferedWriter output = new BufferedWriter(new OutputStreamWriter(System.out, US_ASCII));
        for (String line; (line = input.readLine()) != null; ) {
            output.write(program.request(line));
            output.write('\n');
            output.flush();
        }
    }

    private String request(String line) throws IOException {
        if (line.startsWith("OPEN ")) {
            store = new Store(Path.of(line.substring(5)));
            return "OK";
        }
        if (line.startsWith("DUMP ")) {
            store.dump(Path.of(line.substring(5)));
            return "OK";
        }

        // Positive limit preserves the entire field, even an empty replacement.
        String[] parts = line.split(" ", 5);
        String id = parts[1];
        if (parts[0].equals("START")) {
            sessions.put(id, new Session(store, id));
        }
        Session session = sessions.get(id);
        if (parts[0].equals("TYPE")) {
            int row = Integer.parseInt(parts[2]);
            int col = Integer.parseInt(parts[3]);
            return session.type(row, col, parts[4]) ? "OK" : "LOCKED";
        }

        Screen result = session.run(parts[0].equals("START") ? null : parts[2]);
        if (result.ended()) {
            sessions.remove(id);
        }
        return result.answer();
    }
}
