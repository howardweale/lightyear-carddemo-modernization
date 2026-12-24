import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class Candidate {
    private record Depot(int stock, int price) {}

    private final Depot[] depots = new Depot[100];
    private int selectedKey;
    private int undoKey;
    private int undoUnits;
    private int undoCharge;
    private long totalCharge;

    // A new shared record resets the result and access indicators for each command.
    private static final class DeskRecord {
        final char action;
        int key;
        final int units;
        final char service;
        int price;
        String status = "OK";
        int stock;
        int charge;
        int read;
        int write;

        DeskRecord(String line) {
            action = line.charAt(0);
            key = Integer.parseInt(line, 1, 3, 10);
            units = Integer.parseInt(line, 3, 6, 10);
            service = line.charAt(6);
            price = Integer.parseInt(line, 7, 11, 10);
        }
    }

    private void readStock(DeskRecord d) {
        d.read = d.key;
        Depot depot = depots[d.key];
        if (depot == null) {
            d.status = "NF";
        } else {
            d.stock = depot.stock();
            d.price = depot.price();
        }
    }

    private void persistStock(DeskRecord d) {
        depots[d.key] = new Depot(d.stock, d.price);
        d.write = d.key;
    }

    private void findDepot(DeskRecord d) {
        if (d.key == 0) {
            d.key = selectedKey;
        }
        if (d.key == 0) {
            d.status = "NS";
            return;
        }
        readStock(d);
        if (d.status.equals("OK")) {
            selectedKey = d.key;
        }
    }

    private static int priceRequest(DeskRecord d) {
        int gross = d.price * d.units;
        // Only the G adjustment is rounded to the nearest cent.
        if (d.service == 'G' && d.units >= 6) {
            return gross - (gross * 125 + 500) / 1000;
        }
        if (d.service == 'P') {
            int adjustment = Math.max(35, gross * 25 / 1000);
            return gross + adjustment + (d.units <= 10 ? 23 : 0);
        }
        return gross;
    }

    private void offerFreight(DeskRecord d) {
        if (d.units == 0) {
            d.status = "ZQ";
        } else if (d.units > d.stock) {
            d.status = "LS";
        } else if (d.service == 'X') {
            d.status = "SC";
        } else {
            d.charge = priceRequest(d);
            if (d.action == 'B') {
                d.stock -= d.units;
                persistStock(d);
                undoKey = d.key;
                undoUnits = d.units;
                undoCharge = d.charge;
                totalCharge += d.charge;
            }
        }
    }

    private void reverseBooking(DeskRecord d) {
        if (undoKey == 0) {
            d.status = "NU";
            return;
        }
        d.key = undoKey;
        readStock(d);
        d.stock += undoUnits;
        persistStock(d);
        d.charge = undoCharge;
        totalCharge -= undoCharge;
        undoKey = 0;
        d.status = "RV";
    }

    private void dispatch(DeskRecord d) {
        switch (d.action) {
            case 'S' -> {
                d.stock = d.units;
                persistStock(d);
            }
            case 'C' -> {
                selectedKey = 0;
                d.status = "CL";
            }
            case 'U' -> reverseBooking(d);
            case 'Q', 'B', 'I' -> {
                findDepot(d);
                if (d.status.equals("OK") && d.action != 'I') {
                    offerFreight(d);
                }
            }
            default -> d.status = "AC";
        }
    }

    private void paintScreen(DeskRecord d, PrintWriter out) {
        out.printf(Locale.ROOT, "%s|%02d|%03d|%08d|%010d|%02d|%02d|%02d\n",
                d.status, selectedKey, d.stock, d.charge, totalCharge, undoKey, d.read, d.write);
    }

    public static void main(String[] args) throws IOException {
        Candidate desk = new Candidate();
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        PrintWriter out = new PrintWriter(System.out, true, StandardCharsets.US_ASCII);
        String line;
        while ((line = in.readLine()) != null && !line.startsWith(".") && !line.isBlank()) {
            DeskRecord d = new DeskRecord(line);
            desk.dispatch(d);
            desk.paintScreen(d, out);
        }
        out.flush();
    }
}
