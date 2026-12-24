import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class Candidate {
    private record Depot(int stock, int unitPrice) {}
    private record Booking(int key, int units, int charge) {}

    private final Depot[] depots = new Depot[100];
    private int selectedKey;
    private Booking undo;
    private long totalCharge;

    // These fields are initialized anew for each command.
    private static final class Reply {
        String status = "OK";
        int stock;
        int charge;
        int readKey;
        int writeKey;
    }

    private Depot readStock(int key, Reply reply) {
        reply.readKey = key;
        Depot depot = depots[key];
        if (depot == null) {
            reply.status = "NF";
        } else {
            reply.stock = depot.stock();
        }
        return depot;
    }

    private void writeStock(int key, int stock, int unitPrice, Reply reply) {
        depots[key] = new Depot(stock, unitPrice);
        reply.stock = stock;
        reply.writeKey = key;
    }

    private static int price(int units, char service, int unitPrice) {
        int gross = units * unitPrice;
        if (service == 'G' && units >= 6) {
            // Round the discount to the nearest cent before subtracting it.
            int discount = (gross * 125 + 500) / 1000;
            return gross - discount;
        }
        if (service == 'P') {
            int surcharge = Math.max(35, gross * 25 / 1000);
            return gross + surcharge + (units <= 10 ? 23 : 0);
        }
        return gross;
    }

    private void request(char action, int key, int units, char service, Reply reply) {
        if (key == 0) {
            key = selectedKey;
        }
        if (key == 0) {
            reply.status = "NS";
            return;
        }
        Depot depot = readStock(key, reply);
        if (depot == null) {
            return;
        }

        selectedKey = key;
        if (action == 'I') {
            return;
        }
        if (units == 0) {
            reply.status = "ZQ";
        } else if (units > depot.stock()) {
            reply.status = "LS";
        } else if (service == 'X') {
            reply.status = "SC";
        } else {
            reply.charge = price(units, service, depot.unitPrice());
            if (action == 'B') {
                writeStock(key, depot.stock() - units, depot.unitPrice(), reply);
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
        Depot depot = readStock(key, reply);
        writeStock(key, depot.stock() + undo.units(), depot.unitPrice(), reply);
        reply.charge = undo.charge();
        totalCharge -= reply.charge;
        undo = null;
        reply.status = "RV";
    }

    private void process(String line, PrintWriter output) {
        char action = line.charAt(0);
        int key = Integer.parseInt(line, 1, 3, 10);
        int units = Integer.parseInt(line, 3, 6, 10);
        char service = line.charAt(6);
        Reply reply = new Reply();
        switch (action) {
            case 'S' -> writeStock(key, units, Integer.parseInt(line, 7, 11, 10), reply);
            case 'C' -> {
                selectedKey = 0;
                reply.status = "CL";
            }
            case 'U' -> reverseBooking(reply);
            case 'Q', 'B', 'I' -> request(action, key, units, service, reply);
            default -> reply.status = "AC";
        }

        output.printf(Locale.ROOT, "%s|%02d|%03d|%08d|%010d|%02d|%02d|%02d\n",
                reply.status, selectedKey, reply.stock, reply.charge, totalCharge,
                undo == null ? 0 : undo.key(), reply.readKey, reply.writeKey);
    }

    public static void main(String[] args) throws IOException {
        BufferedReader input = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        PrintWriter output = new PrintWriter(System.out, true, StandardCharsets.US_ASCII);
        Candidate desk = new Candidate();
        String line;
        while ((line = input.readLine()) != null && !line.startsWith(".") && !line.isBlank()) {
            desk.process(line, output);
        }
    }
}
