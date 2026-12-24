package inn;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What all terminals share: the seven files, the record locks, the temporary storage queues and the audit log. */
final class Region {
    final Ksds<Rec.Ctl> ctl = new Ksds<>("BICTL");
    final Ksds<Rec.Rty> rty = new Ksds<>("BIRTY");
    final Ksds<Rec.Rom> rom = new Ksds<>("BIROM");
    final Ksds<Rec.Gst> gst = new Ksds<>("BIGST");
    final Ksds<Rec.Rsv> rsv = new Ksds<>("BIRSV");
    final Ksds<Rec.Fol> fol = new Ksds<>("BIFOL");
    final Ksds<Rec.Chg> chg = new Ksds<>("BICHG");

    /** BIROMP1: type and number. */
    final Ksds.AltPath<Rec.Rom> romByType = rom.addPath(Rec.Rom::p1Key);
    /** BIRSVP1: guest, arrival and number. */
    final Ksds.AltPath<Rec.Rsv> rsvByGuest = rsv.addPath(Rec.Rsv::p1Key);
    /** BIRSVP2: arrival and number. */
    final Ksds.AltPath<Rec.Rsv> rsvByArrival = rsv.addPath(Rec.Rsv::p2Key);
    /** BIRSVP3: type and arrival. */
    final Ksds.AltPath<Rec.Rsv> rsvByType = rsv.addPath(Rec.Rsv::p3Key);

    /** Record locks: file name and key, to the unit of work that holds them. */
    final Map<String, UnitOfWork> locks = new HashMap<>();

    /** Temporary storage: queue name to its items. Kept until a program deletes the queue. */
    final Map<String, List<Object>> queues = new HashMap<>();

    /** Committed audit records of queue BVAU, 80 characters each. */
    final List<String> auditLog = new ArrayList<>();

    /** Charge codes in the order of the input file; no function changes them. */
    private final List<Rec.Chg> chargeOrder = new ArrayList<>();

    // Load: the record conversion of BIVB01 -------------------------------------------------

    void load(String folder) throws IOException {
        Path dir = Path.of(folder);
        ctl.clear();
        rty.clear();
        rom.clear();
        gst.clear();
        rsv.clear();
        fol.clear();
        chg.clear();
        chargeOrder.clear();
        locks.clear();
        queues.clear();
        auditLog.clear();
        for (Fields f : readFile(dir, "ctl.txt")) {
            Rec.Ctl r = new Rec.Ctl();
            r.busDate = f.number(8);
            r.nextResNo = f.number(7);
            r.nextGuestNo = f.number(6);
            r.auditState = f.character();
            r.auditPhase = f.number(1);
            r.auditLastKey = f.number(7);
            ctl.put(r);
        }
        for (Fields f : readFile(dir, "rty.txt")) {
            Rec.Rty r = new Rec.Rty();
            r.code = f.text(3);
            r.desc = f.text(30);
            r.beds = f.number(1);
            r.maxOcc = f.number(1);
            r.rate = f.decimal(9);
            rty.put(r);
        }
        for (Fields f : readFile(dir, "rom.txt")) {
            Rec.Rom r = new Rec.Rom();
            r.number = f.number(3);
            r.type = f.text(3);
            r.floor = f.number(1);
            r.status = f.character();
            r.hkeep = f.character();
            r.occupiedBy = f.number(7);
            rom.put(r);
        }
        for (Fields f : readFile(dir, "gst.txt")) {
            Rec.Gst r = new Rec.Gst();
            r.number = f.number(6);
            r.last = f.text(25);
            r.first = f.text(20);
            r.addr1 = f.text(30);
            r.addr2 = f.text(30);
            r.city = f.text(20);
            r.postal = f.text(10);
            r.country = f.text(2);
            r.phone = f.text(16);
            r.email = f.text(40);
            r.loyalty = f.character();
            gst.put(r);
        }
        for (Fields f : readFile(dir, "rsv.txt")) {
            Rec.Rsv r = new Rec.Rsv();
            r.number = f.number(7);
            r.guest = f.number(6);
            r.type = f.text(3);
            r.arrival = f.number(8);
            r.depart = f.number(8);
            r.guests = f.number(1);
            r.status = f.character();
            r.room = f.number(3);
            r.rate = f.decimal(9);
            r.disc = f.number(2);
            r.deposit = f.decimal(11);
            r.postedThru = f.number(8);
            r.bookedOn = f.number(8);
            r.nextSeq = f.number(3);
            r.invoiced = f.character();
            rsv.put(r);
        }
        for (Fields f : readFile(dir, "fol.txt")) {
            Rec.Fol r = new Rec.Fol();
            r.resNo = f.number(7);
            r.seq = f.number(3);
            r.date = f.number(8);
            r.code = f.text(4);
            r.desc = f.text(30);
            r.amount = f.decimal(11);
            r.tax = f.decimal(11);
            fol.put(r);
        }
        for (Fields f : readFile(dir, "chg.txt")) {
            Rec.Chg r = new Rec.Chg();
            r.code = f.text(4);
            r.desc = f.text(30);
            r.kind = f.character();
            r.taxRate = (int) f.decimal(5);
            chg.put(r);
            chargeOrder.add(r);
        }
    }

    private static List<Fields> readFile(Path dir, String name) throws IOException {
        String all = new String(Files.readAllBytes(dir.resolve(name)), StandardCharsets.ISO_8859_1);
        List<Fields> records = new ArrayList<>();
        int start = 0;
        while (start < all.length()) {
            int end = all.indexOf('\n', start);
            if (end < 0) {
                end = all.length();
            }
            records.add(new Fields(all.substring(start, end)));
            start = end + 1;
        }
        return records;
    }

    /** Takes the fields of one record from left to right. */
    private static final class Fields {
        private final String record;
        private int pos;

        Fields(String record) {
            this.record = record;
        }

        String text(int width) {
            int from = Math.min(pos, record.length());
            int to = Math.min(pos + width, record.length());
            pos += width;
            return Cobol.pad(record.substring(from, to), width);
        }

        char character() {
            return text(1).charAt(0);
        }

        int number(int width) {
            return Integer.parseInt(text(width));
        }

        /** An optional sign, digits, a point and two decimals, as cents. */
        long decimal(int width) {
            String s = text(width);
            boolean negative = s.charAt(0) == '-';
            StringBuilder digits = new StringBuilder();
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c >= '0' && c <= '9') {
                    digits.append(c);
                }
            }
            long value = Long.parseLong(digits.toString());
            return negative ? -value : value;
        }
    }

    // Dump: the record conversion of BIVB05 -------------------------------------------------

    void dump(String folder) throws IOException {
        Path dir = Path.of(folder);
        StringBuilder sb = new StringBuilder();
        for (Rec.Ctl r : ctl.all()) {
            sb.append(Cobol.digits(r.busDate, 8)).append(Cobol.digits(r.nextResNo, 7))
                    .append(Cobol.digits(r.nextGuestNo, 6)).append(r.auditState)
                    .append(Cobol.digits(r.auditPhase, 1)).append(Cobol.digits(r.auditLastKey, 7))
                    .append('\n');
        }
        writeFile(dir, "ctl.txt", sb);
        for (Rec.Rty r : rty.all()) {
            sb.append(Cobol.pad(r.code, 3)).append(Cobol.pad(r.desc, 30))
                    .append(Cobol.digits(r.beds, 1)).append(Cobol.digits(r.maxOcc, 1))
                    .append(signed(r.rate, 5)).append('\n');
        }
        writeFile(dir, "rty.txt", sb);
        for (Rec.Rom r : rom.all()) {
            sb.append(Cobol.digits(r.number, 3)).append(Cobol.pad(r.type, 3))
                    .append(Cobol.digits(r.floor, 1)).append(r.status).append(r.hkeep)
                    .append(Cobol.digits(r.occupiedBy, 7)).append('\n');
        }
        writeFile(dir, "rom.txt", sb);
        for (Rec.Gst r : gst.all()) {
            sb.append(Cobol.digits(r.number, 6)).append(Cobol.pad(r.last, 25))
                    .append(Cobol.pad(r.first, 20)).append(Cobol.pad(r.addr1, 30))
                    .append(Cobol.pad(r.addr2, 30)).append(Cobol.pad(r.city, 20))
                    .append(Cobol.pad(r.postal, 10)).append(Cobol.pad(r.country, 2))
                    .append(Cobol.pad(r.phone, 16)).append(Cobol.pad(r.email, 40))
                    .append(r.loyalty).append('\n');
        }
        writeFile(dir, "gst.txt", sb);
        for (Rec.Rsv r : rsv.all()) {
            sb.append(Cobol.digits(r.number, 7)).append(Cobol.digits(r.guest, 6))
                    .append(Cobol.pad(r.type, 3)).append(Cobol.digits(r.arrival, 8))
                    .append(Cobol.digits(r.depart, 8)).append(Cobol.digits(r.guests, 1))
                    .append(r.status).append(Cobol.digits(r.room, 3)).append(signed(r.rate, 5))
                    .append(Cobol.digits(r.disc, 2)).append(signed(r.deposit, 7))
                    .append(Cobol.digits(r.postedThru, 8)).append(Cobol.digits(r.bookedOn, 8))
                    .append(Cobol.digits(r.nextSeq, 3)).append(r.invoiced).append('\n');
        }
        writeFile(dir, "rsv.txt", sb);
        for (Rec.Fol r : fol.all()) {
            sb.append(Cobol.digits(r.resNo, 7)).append(Cobol.digits(r.seq, 3))
                    .append(Cobol.digits(r.date, 8)).append(Cobol.pad(r.code, 4))
                    .append(Cobol.pad(r.desc, 30)).append(signed(r.amount, 7))
                    .append(signed(r.tax, 7)).append('\n');
        }
        writeFile(dir, "fol.txt", sb);
        for (Rec.Chg r : chargeOrder) {
            String rate = Cobol.digits(r.taxRate, 4);
            sb.append(Cobol.pad(r.code, 4)).append(Cobol.pad(r.desc, 30)).append(r.kind)
                    .append(rate, 0, 2).append('.').append(rate, 2, 4).append('\n');
        }
        writeFile(dir, "chg.txt", sb);
    }

    private static void writeFile(Path dir, String name, StringBuilder sb) throws IOException {
        Files.write(dir.resolve(name), sb.toString().getBytes(StandardCharsets.ISO_8859_1));
        sb.setLength(0);
    }

    /** PIC +9(whole).99; zero is positive. */
    private static String signed(long cents, int whole) {
        String s = Cobol.digits(cents, whole + 2);
        return (cents < 0 ? "-" : "+") + s.substring(0, whole) + "." + s.substring(whole);
    }
}
