package inn;

/** Records of the seven files. Amounts and rates are in cents; every record carries its change counter. */
abstract class Rec {
    int changeCount;

    /** The primary key in the characters of the VSAM key. */
    abstract String key();

    abstract Rec copy();

    /** Record of BICTL. */
    static final class Ctl extends Rec {
        int busDate;
        int nextResNo;
        int nextGuestNo;
        char auditState;
        int auditPhase;
        int auditLastKey;

        boolean auditRunning() {
            return auditState == 'R';
        }

        @Override
        String key() {
            return "1";
        }

        @Override
        Ctl copy() {
            Ctl c = new Ctl();
            c.changeCount = changeCount;
            c.busDate = busDate;
            c.nextResNo = nextResNo;
            c.nextGuestNo = nextGuestNo;
            c.auditState = auditState;
            c.auditPhase = auditPhase;
            c.auditLastKey = auditLastKey;
            return c;
        }
    }

    /** Record of BIRTY. */
    static final class Rty extends Rec {
        String code = "";
        String desc = "";
        int beds;
        int maxOcc;
        long rate;

        @Override
        String key() {
            return code;
        }

        @Override
        Rty copy() {
            Rty c = new Rty();
            c.changeCount = changeCount;
            c.code = code;
            c.desc = desc;
            c.beds = beds;
            c.maxOcc = maxOcc;
            c.rate = rate;
            return c;
        }
    }

    /** Record of BIROM. */
    static final class Rom extends Rec {
        int number;
        String type = "";
        int floor;
        char status;
        char hkeep;
        int occupiedBy;

        boolean inService() {
            return status == 'S';
        }

        @Override
        String key() {
            return Cobol.digits(number, 3);
        }

        /** Key of path BIROMP1: type and number. */
        String p1Key() {
            return type + Cobol.digits(number, 3);
        }

        @Override
        Rom copy() {
            Rom c = new Rom();
            c.changeCount = changeCount;
            c.number = number;
            c.type = type;
            c.floor = floor;
            c.status = status;
            c.hkeep = hkeep;
            c.occupiedBy = occupiedBy;
            return c;
        }
    }

    /** Record of BIGST. */
    static final class Gst extends Rec {
        int number;
        String last = "";
        String first = "";
        String addr1 = "";
        String addr2 = "";
        String city = "";
        String postal = "";
        String country = "";
        String phone = "";
        String email = "";
        char loyalty;

        @Override
        String key() {
            return Cobol.digits(number, 6);
        }

        @Override
        Gst copy() {
            Gst c = new Gst();
            c.changeCount = changeCount;
            c.number = number;
            c.last = last;
            c.first = first;
            c.addr1 = addr1;
            c.addr2 = addr2;
            c.city = city;
            c.postal = postal;
            c.country = country;
            c.phone = phone;
            c.email = email;
            c.loyalty = loyalty;
            return c;
        }
    }

    /** Record of BIRSV. */
    static final class Rsv extends Rec {
        int number;
        int guest;
        String type = "";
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

        /** Booked or checked in: the stay holds a room. */
        boolean open() {
            return status == 'B' || status == 'I';
        }

        /** Status name of the functional specification. */
        String statusName() {
            switch (status) {
                case 'B':
                    return "Booked";
                case 'I':
                    return "Checked in";
                case 'O':
                    return "Checked out";
                case 'C':
                    return "Canceled";
                default:
                    return "No-show";
            }
        }

        @Override
        String key() {
            return Cobol.digits(number, 7);
        }

        /** Key of path BIRSVP1: guest, arrival and number. */
        String p1Key() {
            return Cobol.digits(guest, 6) + p2Key();
        }

        /** Key of path BIRSVP2: arrival and number. */
        String p2Key() {
            return Cobol.digits(arrival, 8) + Cobol.digits(number, 7);
        }

        /** Key of path BIRSVP3, type and arrival, made unique with the number. */
        String p3Key() {
            return type + p2Key();
        }

        @Override
        Rsv copy() {
            Rsv c = new Rsv();
            c.changeCount = changeCount;
            c.number = number;
            c.guest = guest;
            c.type = type;
            c.arrival = arrival;
            c.depart = depart;
            c.guests = guests;
            c.status = status;
            c.room = room;
            c.rate = rate;
            c.disc = disc;
            c.deposit = deposit;
            c.postedThru = postedThru;
            c.bookedOn = bookedOn;
            c.nextSeq = nextSeq;
            c.invoiced = invoiced;
            return c;
        }
    }

    /** Record of BIFOL. */
    static final class Fol extends Rec {
        int resNo;
        int seq;
        int date;
        String code = "";
        String desc = "";
        long amount;
        long tax;

        @Override
        String key() {
            return Cobol.digits(resNo, 7) + Cobol.digits(seq, 3);
        }

        @Override
        Fol copy() {
            Fol c = new Fol();
            c.changeCount = changeCount;
            c.resNo = resNo;
            c.seq = seq;
            c.date = date;
            c.code = code;
            c.desc = desc;
            c.amount = amount;
            c.tax = tax;
            return c;
        }
    }

    /** Record of BICHG. The tax rate is in hundredths of a percent. */
    static final class Chg extends Rec {
        String code = "";
        String desc = "";
        char kind;
        int taxRate;

        @Override
        String key() {
            return code;
        }

        @Override
        Chg copy() {
            Chg c = new Chg();
            c.changeCount = changeCount;
            c.code = code;
            c.desc = desc;
            c.kind = kind;
            c.taxRate = taxRate;
            return c;
        }
    }
}
