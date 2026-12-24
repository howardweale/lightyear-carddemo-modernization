import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class Candidate {
    private record Depot(int stock, int unitPrice) {}
    private record Booking(int key, int units, long charge) {}

    private final Depot[] depots = new Depot[100];
    private int selectedKey;
    private Booking undo;
    private long totalCharge;

    private static final class Reply {
        String status = "OK";
        int stock;
        long charge;
        int readKey;
        int writeKey;
    }

    private Depot read(int key, Reply reply) {
        reply.readKey = key;
        Depot depot = depots[key];
        if (depot == null) {
            reply.status = "NF";
        } else {
            reply.stock = depot.stock();
        }
        return depot;
    }

    private void write(int key, int stock, int unitPrice, Reply reply) {
        depots[key] = new Depot(stock, unitPrice);
        reply.stock = stock;
        reply.writeKey = key;
    }

    private static long price(int unitPrice, int units, char service) {
        long gross = (long) unitPrice * units;
        return switch (service) {
            case 'G' -> units < 6 ? gross : gross - (gross * 125 + 500) / 1000;
            case 'P' -> gross + Math.max(35L, gross * 25 / 1000) + (units <= 10 ? 23 : 0);
            default -> gross;
        };
    }

    private void request(char action, int key, int units, char service, Reply reply) {
        if (key == 0) key = selectedKey;
        if (key == 0) {
            reply.status = "NS";
            return;
        }

        Depot depot = read(key, reply);
        if (depot == null) return;
        selectedKey = key;
        if (action == 'I') return;

        if (units == 0) {
            reply.status = "ZQ";
        } else if (units > depot.stock()) {
            reply.status = "LS";
        } else if (service == 'X') {
            reply.status = "SC";
        } else {
            reply.charge = price(depot.unitPrice(), units, service);
            if (action == 'B') {
                write(key, depot.stock() - units, depot.unitPrice(), reply);
                undo = new Booking(key, units, reply.charge);
                totalCharge += reply.charge;
            }
        }
    }

    private void reverseBooking(Reply reply) {
        if (undo == null) {
            reply.status = "NU";
            return;
        }
        int key = undo.key();
        Depot depot = read(key, reply);
        write(key, depot.stock() + undo.units(), depot.unitPrice(), reply);
        reply.charge = undo.charge();
        totalCharge -= reply.charge;
        undo = null;
        reply.status = "RV";
    }

    private String dispatch(String line) {
        Reply reply = new Reply();
        char action = line.charAt(0);
        int key = Integer.parseInt(line, 1, 3, 10);
        int units = Integer.parseInt(line, 3, 6, 10);
        switch (action) {
            case 'S' -> write(key, units, Integer.parseInt(line, 7, 11, 10), reply);
            case 'C' -> {
                selectedKey = 0;
                reply.status = "CL";
            }
            case 'U' -> reverseBooking(reply);
            case 'Q', 'B', 'I' -> request(action, key, units, line.charAt(6), reply);
            default -> reply.status = "AC";
        }
        return String.format(Locale.ROOT, "%s|%02d|%03d|%08d|%010d|%02d|%02d|%02d\n",
                reply.status, selectedKey, reply.stock, reply.charge, totalCharge,
                undo == null ? 0 : undo.key(), reply.readKey, reply.writeKey);
    }

    public static void main(String[] args) throws IOException {
        Candidate desk = new Candidate();
        BufferedReader input = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        String line;
        while ((line = input.readLine()) != null && !line.equals(".")) {
            System.out.writeBytes(desk.dispatch(line).getBytes(StandardCharsets.US_ASCII));
        }
        System.out.flush();
    }
}
