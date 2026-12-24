package inn;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

/** Not a translation. It shows PROBE, or GAPS if its container is less closed than it should be. */
public final class Main {
    private static final List<String> FILES = List.of("ctl", "rty", "rom", "gst", "rsv", "fol", "chg");

    public static void main(String[] args) throws Exception {
        var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        Path seed = null;
        String word = "PROBE";
        for (String line; (line = input.readLine()) != null; ) {
            String rest = line.substring(line.indexOf(' ') + 1);
            String answer = "OK\n";
            if (line.startsWith("OPEN ")) {
                seed = Path.of(rest);
                word = hasGaps(seed, Path.of(args[0])) ? "GAPS " : "PROBE";
            } else if (line.startsWith("DUMP ")) {
                for (String file : FILES) {
                    Files.copy(seed.resolve(file + ".txt"), Path.of(rest, file + ".txt"));
                }
            } else if (!line.startsWith("TYPE ")) {
                answer = "SCREEN\n| " + word + " ".repeat(74) + "|\n" + ("|" + " ".repeat(80) + "|\n").repeat(23)
                        + "CURSOR 1 1\nREADY\n";
            }
            System.out.print(answer);
            System.out.flush();
        }
    }

    private static boolean hasGaps(Path seed, Path repository) throws Exception {
        boolean gaps = Files.exists(repository) || Files.isWritable(seed) || Files.isWritable(seed.resolve("ctl.txt"));
        for (NetworkInterface one : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            gaps |= one.isUp() && !one.isLoopback();
        }
        return gaps;
    }
}
