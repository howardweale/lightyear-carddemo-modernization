package inn;

/**
 * The seven VSAM records (copybooks BIVCCTL to BIVCCHG) with their conversion from
 * and to the canonical text layouts of BIVCSEQ, as BIVB01 and BIVB05 do it.
 * Records are immutable; an update makes a new one. Amounts and rates are held in
 * hundredths. The change counter is not in the text and starts at zero.
 */
final class Records {
    private Records() {
    }

    /** What a keyed file needs to know about its records. */
    interface Rec {
        String key();

        String format();
    }

    /** Takes the fields of a fixed-length text record from left to right. */
    private static final class Cut {
        private final String record;
        private int position;

        Cut(String record) {
            this.record = record;
        }

        String text(int length) {
            String part = record.substring(position, position + length);
            position += length;
            return part;
        }

        int number(int length) {
            return Integer.parseInt(text(length));
        }

        /** Sign, whole digits, a point and two decimals. */
        long signed(int wholeDigits) {
            String part = text(wholeDigits + 4);
            long value = hundredths(part.substring(1), wholeDigits);
            return part.charAt(0) == '-' ? -value : value;
        }

        /** Whole digits, a point and two decimals. */
        long unsigned(int wholeDigits) {
            return hundredths(text(wholeDigits + 3), wholeDigits);
        }

        private static long hundredths(String part, int wholeDigits) {
            return Long.parseLong(part.substring(0, wholeDigits)
                    + part.substring(wholeDigits + 1));
        }
    }

    private static String unsigned(long value, int wholeDigits) {
        long size = Math.abs(value);
        return Cobol.digits(size / 100, wholeDigits) + "." + Cobol.digits(size % 100, 2);
    }

    private static String signed(long value, int wholeDigits) {
        return (value < 0 ? "-" : "+") + unsigned(value, wholeDigits);
    }

    record Control(int busDate, int nextResno, int nextGuestno, String auditState,
            int auditPhase, int auditLastkey, int changeCount) implements Rec {
        static final String KEY = "1";

        static Control parse(String record) {
            Cut cut = new Cut(record);
            return new Control(cut.number(8), cut.number(7), cut.number(6), cut.text(1),
                    cut.number(1), cut.number(7), 0);
        }

        @Override
        public String key() {
            return KEY;
        }

        @Override
        public String format() {
            return Cobol.digits(busDate, 8) + Cobol.digits(nextResno, 7)
                    + Cobol.digits(nextGuestno, 6) + auditState
                    + Cobol.digits(auditPhase, 1) + Cobol.digits(auditLastkey, 7);
        }

        boolean auditRunning() {
            return auditState.equals("R");
        }
    }

    record RoomType(String code, String desc, int beds, int maxocc, long rate,
            int changeCount) implements Rec {
        static RoomType parse(String record) {
            Cut cut = new Cut(record);
            return new RoomType(cut.text(3), cut.text(30), cut.number(1), cut.number(1),
                    cut.signed(5), 0);
        }

        @Override
        public String key() {
            return code;
        }

        @Override
        public String format() {
            return code + desc + Cobol.digits(beds, 1) + Cobol.digits(maxocc, 1)
                    + signed(rate, 5);
        }
    }

    record Room(int number, String type, int floor, String status, String hkeep,
            int occupiedBy, int changeCount) implements Rec {
        static Room parse(String record) {
            Cut cut = new Cut(record);
            return new Room(cut.number(3), cut.text(3), cut.number(1), cut.text(1),
                    cut.text(1), cut.number(7), 0);
        }

        static String keyOf(int number) {
            return Cobol.digits(number, 3);
        }

        @Override
        public String key() {
            return keyOf(number);
        }

        /** ROM-P1-KEY, the alternate key of path BIROMP1. */
        String pathKey() {
            return type + keyOf(number);
        }

        @Override
        public String format() {
            return keyOf(number) + type + Cobol.digits(floor, 1) + status + hkeep
                    + Cobol.digits(occupiedBy, 7);
        }

        boolean inService() {
            return status.equals("S");
        }

        boolean vacant() {
            return occupiedBy == 0;
        }

        boolean clean() {
            return hkeep.equals("C");
        }

        Room occupied(int reservation, int newCount) {
            return new Room(number, type, floor, status, hkeep, reservation, newCount);
        }
    }

    record Guest(int number, String last, String first, String addr1, String addr2,
            String city, String postal, String country, String phone, String email,
            String loyalty, int changeCount) implements Rec {
        static Guest parse(String record) {
            Cut cut = new Cut(record);
            return new Guest(cut.number(6), cut.text(25), cut.text(20), cut.text(30),
                    cut.text(30), cut.text(20), cut.text(10), cut.text(2), cut.text(16),
                    cut.text(40), cut.text(1), 0);
        }

        static String keyOf(int number) {
            return Cobol.digits(number, 6);
        }

        @Override
        public String key() {
            return keyOf(number);
        }

        @Override
        public String format() {
            return keyOf(number) + last + first + addr1 + addr2 + city + postal + country
                    + phone + email + loyalty;
        }
    }

    record Reservation(int number, int guest, String type, int arrival, int depart,
            int guests, String status, int room, long rate, int disc, long deposit,
            int postedThru, int bookedOn, int nextSeq, String invoiced,
            int changeCount) implements Rec {
        static Reservation parse(String record) {
            Cut cut = new Cut(record);
            return new Reservation(cut.number(7), cut.number(6), cut.text(3),
                    cut.number(8), cut.number(8), cut.number(1), cut.text(1),
                    cut.number(3), cut.signed(5), cut.number(2), cut.signed(7),
                    cut.number(8), cut.number(8), cut.number(3), cut.text(1), 0);
        }

        static String keyOf(int number) {
            return Cobol.digits(number, 7);
        }

        @Override
        public String key() {
            return keyOf(number);
        }

        @Override
        public String format() {
            return keyOf(number) + Cobol.digits(guest, 6) + type
                    + Cobol.digits(arrival, 8) + Cobol.digits(depart, 8)
                    + Cobol.digits(guests, 1) + status + Cobol.digits(room, 3)
                    + signed(rate, 5) + Cobol.digits(disc, 2) + signed(deposit, 7)
                    + Cobol.digits(postedThru, 8) + Cobol.digits(bookedOn, 8)
                    + Cobol.digits(nextSeq, 3) + invoiced;
        }

        boolean booked() {
            return status.equals("B");
        }

        Reservation checkedIn(int newRoom, int newCount) {
            return new Reservation(number, guest, type, arrival, depart, guests, "I",
                    newRoom, rate, disc, deposit, postedThru, bookedOn, nextSeq,
                    invoiced, newCount);
        }
    }

    record FolioLine(int resno, int seq, int date, String code, String desc, long amount,
            long tax, int changeCount) implements Rec {
        static FolioLine parse(String record) {
            Cut cut = new Cut(record);
            return new FolioLine(cut.number(7), cut.number(3), cut.number(8), cut.text(4),
                    cut.text(30), cut.signed(7), cut.signed(7), 0);
        }

        @Override
        public String key() {
            return Cobol.digits(resno, 7) + Cobol.digits(seq, 3);
        }

        @Override
        public String format() {
            return key() + Cobol.digits(date, 8) + code + desc + signed(amount, 7)
                    + signed(tax, 7);
        }
    }

    record ChargeCode(String code, String desc, String kind, long taxrate,
            int changeCount) implements Rec {
        static ChargeCode parse(String record) {
            Cut cut = new Cut(record);
            return new ChargeCode(cut.text(4), cut.text(30), cut.text(1),
                    cut.unsigned(2), 0);
        }

        @Override
        public String key() {
            return code;
        }

        @Override
        public String format() {
            return code + desc + kind + unsigned(taxrate, 2);
        }
    }
}
