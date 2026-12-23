package inn;

/** A record of the store. count is its CHANGE-COUNT, which no file shows. */
abstract class Rec<T extends Rec<T>> implements Cloneable {
    int count;

    /** The primary key as the characters of its VSAM key. */
    abstract String key();

    /** The record in its canonical layout, without a line feed. */
    abstract String line();

    @SuppressWarnings("unchecked")
    final T copy() {
        try {
            return (T) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException(e);
        }
    }

    static int n(String s, int start, int len) {
        return Integer.parseInt(s.substring(start - 1, start - 1 + len));
    }

    static String x(String s, int start, int len) {
        return s.substring(start - 1, start - 1 + len);
    }

    /** BICTL, the control record. Its key is always 1. */
    static final class Ctl extends Rec<Ctl> {
        int busDate;
        int nextResno;
        int nextGuestno;
        char auditState = ' ';
        int auditPhase;
        int auditLastkey;

        static Ctl parse(String s) {
            Ctl r = new Ctl();
            r.busDate = n(s, 1, 8);
            r.nextResno = n(s, 9, 7);
            r.nextGuestno = n(s, 16, 6);
            r.auditState = s.charAt(21);
            r.auditPhase = n(s, 23, 1);
            r.auditLastkey = n(s, 24, 7);
            return r;
        }

        boolean running() {
            return auditState == 'R';
        }

        @Override
        String key() {
            return "1";
        }

        @Override
        String line() {
            return Cob.num(busDate, 8) + Cob.num(nextResno, 7) + Cob.num(nextGuestno, 6)
                    + auditState + Cob.num(auditPhase, 1) + Cob.num(auditLastkey, 7);
        }
    }

    /** BIRTY, a room type. */
    static final class Rty extends Rec<Rty> {
        String code;
        String desc;
        int beds;
        int maxocc;
        long rate;

        static Rty parse(String s) {
            Rty r = new Rty();
            r.code = x(s, 1, 3);
            r.desc = x(s, 4, 30);
            r.beds = n(s, 34, 1);
            r.maxocc = n(s, 35, 1);
            r.rate = Cob.parseSigned(x(s, 36, 9));
            return r;
        }

        @Override
        String key() {
            return code;
        }

        @Override
        String line() {
            return code + desc + Cob.num(beds, 1) + Cob.num(maxocc, 1) + Cob.signed(rate, 5);
        }
    }

    /** BIROM, a room. */
    static final class Rom extends Rec<Rom> {
        int number;
        String type;
        int floor;
        char status;
        char hkeep;
        int occupiedBy;

        static Rom parse(String s) {
            Rom r = new Rom();
            r.number = n(s, 1, 3);
            r.type = x(s, 4, 3);
            r.floor = n(s, 7, 1);
            r.status = s.charAt(7);
            r.hkeep = s.charAt(8);
            r.occupiedBy = n(s, 10, 7);
            return r;
        }

        boolean inService() {
            return status == 'S';
        }

        @Override
        String key() {
            return Cob.num(number, 3);
        }

        @Override
        String line() {
            return Cob.num(number, 3) + type + Cob.num(floor, 1) + status + hkeep + Cob.num(occupiedBy, 7);
        }
    }

    /** BIGST, a guest. Texts keep their full length. */
    static final class Gst extends Rec<Gst> {
        int number;
        String last;
        String first;
        String addr1;
        String addr2;
        String city;
        String postal;
        String country;
        String phone;
        String email;
        char loyalty;

        static Gst parse(String s) {
            Gst r = new Gst();
            r.number = n(s, 1, 6);
            r.last = x(s, 7, 25);
            r.first = x(s, 32, 20);
            r.addr1 = x(s, 52, 30);
            r.addr2 = x(s, 82, 30);
            r.city = x(s, 112, 20);
            r.postal = x(s, 132, 10);
            r.country = x(s, 142, 2);
            r.phone = x(s, 144, 16);
            r.email = x(s, 160, 40);
            r.loyalty = s.charAt(199);
            return r;
        }

        @Override
        String key() {
            return Cob.num(number, 6);
        }

        @Override
        String line() {
            return Cob.num(number, 6) + last + first + addr1 + addr2 + city + postal + country
                    + phone + email + loyalty;
        }
    }

    /** BIRSV, a reservation. */
    static final class Rsv extends Rec<Rsv> {
        int number;
        int guest;
        String type;
        int arrival;
        int depart;
        int guests;
        char status;
        int room;
        long rate;
        int disc;
        long deposit;
        int postedThru;
        int bookedOn;
        int nextSeq;
        char invoiced;

        static Rsv parse(String s) {
            Rsv r = new Rsv();
            r.number = n(s, 1, 7);
            r.guest = n(s, 8, 6);
            r.type = x(s, 14, 3);
            r.arrival = n(s, 17, 8);
            r.depart = n(s, 25, 8);
            r.guests = n(s, 33, 1);
            r.status = s.charAt(33);
            r.room = n(s, 35, 3);
            r.rate = Cob.parseSigned(x(s, 38, 9));
            r.disc = n(s, 47, 2);
            r.deposit = Cob.parseSigned(x(s, 49, 11));
            r.postedThru = n(s, 60, 8);
            r.bookedOn = n(s, 68, 8);
            r.nextSeq = n(s, 76, 3);
            r.invoiced = s.charAt(78);
            return r;
        }

        /** RSV-ST-OPEN: booked or checked in. */
        boolean open() {
            return status == 'B' || status == 'I';
        }

        /** The key of path BIRSVP1: guest, arrival, number. */
        String p1() {
            return Cob.num(guest, 6) + p2();
        }

        /** The key of path BIRSVP2: arrival, number. */
        String p2() {
            return Cob.num(arrival, 8) + Cob.num(number, 7);
        }

        /** The key of path BIRSVP3, type and arrival, then the number to order equal keys. */
        String p3() {
            return type + p2();
        }

        @Override
        String key() {
            return Cob.num(number, 7);
        }

        @Override
        String line() {
            return Cob.num(number, 7) + Cob.num(guest, 6) + type + Cob.num(arrival, 8) + Cob.num(depart, 8)
                    + Cob.num(guests, 1) + status + Cob.num(room, 3) + Cob.signed(rate, 5) + Cob.num(disc, 2)
                    + Cob.signed(deposit, 7) + Cob.num(postedThru, 8) + Cob.num(bookedOn, 8)
                    + Cob.num(nextSeq, 3) + invoiced;
        }
    }

    /** BIFOL, a folio line. */
    static final class Fol extends Rec<Fol> {
        int resno;
        int seq;
        int date;
        String code;
        String desc;
        long amount;
        long tax;

        static Fol parse(String s) {
            Fol r = new Fol();
            r.resno = n(s, 1, 7);
            r.seq = n(s, 8, 3);
            r.date = n(s, 11, 8);
            r.code = x(s, 19, 4);
            r.desc = x(s, 23, 30);
            r.amount = Cob.parseSigned(x(s, 53, 11));
            r.tax = Cob.parseSigned(x(s, 64, 11));
            return r;
        }

        @Override
        String key() {
            return Cob.num(resno, 7) + Cob.num(seq, 3);
        }

        @Override
        String line() {
            return Cob.num(resno, 7) + Cob.num(seq, 3) + Cob.num(date, 8) + code + desc
                    + Cob.signed(amount, 7) + Cob.signed(tax, 7);
        }
    }

    /** BICHG, a charge code. The tax rate is in hundredths of a percent. */
    static final class Chg extends Rec<Chg> {
        String code;
        String desc;
        char kind;
        int taxrate;

        static Chg parse(String s) {
            Chg r = new Chg();
            r.code = x(s, 1, 4);
            r.desc = x(s, 5, 30);
            r.kind = s.charAt(34);
            r.taxrate = n(s, 36, 2) * 100 + n(s, 39, 2);
            return r;
        }

        @Override
        String key() {
            return code;
        }

        @Override
        String line() {
            return code + desc + kind + Cob.num(taxrate / 100, 2) + "." + Cob.num(taxrate % 100, 2);
        }
    }
}
