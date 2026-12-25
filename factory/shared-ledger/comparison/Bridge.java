import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/** No database connection or expected answer enters the JVM. */
public final class Bridge implements Port {
    private static final BufferedReader IN = new BufferedReader(
        new InputStreamReader(System.in, StandardCharsets.US_ASCII));
    private static final PrintWriter OUT = new PrintWriter(
        new OutputStreamWriter(System.out, StandardCharsets.US_ASCII));

    private static String exchange(String request) {
        OUT.println(request);
        OUT.flush();
        try {
            String answer = IN.readLine();
            if (answer == null) throw new IllegalStateException();
            return answer;
        } catch (java.io.IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void ack(String request) {
        if (!"OK".equals(exchange(request))) throw new IllegalStateException();
    }

    public String lock() { return exchange("L"); }
    public void stage(String reply) { ack("S" + reply); }
    public void commit() { ack("C"); }

    // Probe a single injected Port failure, including any attempt to use
    // the port after it failed. The host supplies a normal writing input.
    private static final class Fault implements Port {
        private final RuntimeException loss = new IllegalStateException();
        private final String state;
        private final int stop;
        private int count;

        Fault(String state, int stop) {
            this.state = state;
            this.stop = stop;
        }

        private void step(int want) {
            if (++count != want) throw new AssertionError();
            if (want == stop) throw loss;
        }

        public String lock() { step(1); return state; }
        public void stage(String reply) { step(2); }
        public void commit() { step(3); }

        private boolean probe(String cmd) {
            try {
                Candidate.apply(cmd, this);
                return false;
            } catch (RuntimeException failure) {
                return failure == loss && count == stop;
            }
        }
    }

    private static String inspect(String row) {
        String command = row.substring(0, 34);
        for (int n = 1; n <= 3; n++) {
            if (!new Fault(row.substring(34), n).probe(command)) return "!FAULT";
        }
        return "OK";
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "apply".equals(args[0])) {
            String cmd = exchange("PID " + ProcessHandle.current().pid());
            String result = Candidate.apply(cmd, new Bridge());
            OUT.println("R" + result);
        } else if (args.length == 1 && "fault".equals(args[0])) {
            OUT.println(inspect(IN.readLine()));
        } else {
            for (String row; (row = IN.readLine()) != null;) {
                String result;
                try {
                    result = Candidate.decide(row);
                } catch (RuntimeException failure) {
                    result = "!ERROR";
                }
                if (result == null || result.length() != 110
                        || result.indexOf('\n') >= 0 || result.indexOf('\r') >= 0) {
                    result = "!ERROR".equals(result) ? "!ERROR" : "!INVALID";
                }
                OUT.println(result);
            }
        }
        OUT.flush();
        if (OUT.checkError()) throw new IllegalStateException();
    }
}
