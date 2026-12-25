public final class Candidate {
    public static String decide(String line) {
        Candidate payment = new Candidate(line);
        payment.prepare();
        payment.settle();
        return payment.reply();
    }

    public static String apply(String command, Port port) {
        String state = port.lock();
        String reply = decide(command + state);
        if (reply.charAt(4) != 'X') {
            port.stage(reply);
        }
        port.commit();
        return reply;
    }

    private final String input;
    private int position;

    private final char op, tier, rail, fault;
    private final int key, amount, age, risk, day;

    private int cash, held, income, seq;
    private char stage;
    private int ref, face, fee, book, version, proof, closed;
    private char result, receipt;
    private int paid, credit;
    private char mark;
    private int cursor;

    private static final String CONT = "CONT";
    private String status = CONT;
    private char writer = 'X';
    // A new block gives every numeric scratch field its initial zero.
    private int rate, limit, cost, total, band, aux;
    private String note = "        ";

    private Candidate(String line) {
        input = line;
        op = readCode();
        key = readNumber(6);
        amount = readNumber(6);
        tier = readCode();
        age = readNumber(3);
        rail = readCode();
        risk = readNumber(2);
        fault = readCode();
        day = readNumber(3);

        cash = readNumber(9);
        held = readNumber(6);
        income = readNumber(8);
        seq = readNumber(4);
        stage = readCode();
        ref = readNumber(6);
        face = readNumber(6);
        fee = readNumber(4);
        book = readNumber(3);
        version = readNumber(4);
        proof = readNumber(6);
        closed = readNumber(3);
        result = readCode();
        receipt = readCode();
        paid = readNumber(6);
        credit = readNumber(9);
        mark = readCode();
        cursor = readNumber(6);
    }

    private char readCode() {
        return input.charAt(position++);
    }

    private int readNumber(int width) {
        int start = position;
        position += width;
        return Integer.parseInt(input, start, position, 10);
    }

    private static String digits(int value, int width) {
        String text = Integer.toString(value);
        return "0".repeat(width - text.length()) + text;
    }

    private String reply() {
        if (writer == 'X') {
            return status + writer + input.substring(24);
        }
        return status + writer
                + digits(cash, 9) + digits(held, 6) + digits(income, 8) + digits(seq, 4)
                + stage + digits(ref, 6) + digits(face, 6) + digits(fee, 4)
                + digits(book, 3) + digits(version, 4) + digits(proof, 6)
                + digits(closed, 3) + result
                + receipt + digits(paid, 6) + digits(credit, 9)
                + mark + digits(cursor, 6);
    }

    private void prepare() {
        band = risk / 10; // @rule PBAND
        if (age < 30) band += 2; // @rule PBAND

        limit = switch (tier) {
            case 'S' -> 120000;
            case 'G' -> 450000;
            case 'V' -> 800000;
            default -> 0;
        };
        if (age < 30) limit /= 2; // @rule PCAP
        if (band >= 6 && limit >= 3000) limit -= 3000; // @rule PCAP

        rate = switch (rail) {
            case 'D' -> 17;
            case 'I' -> 63;
            default -> 0;
        };
        if (band >= 6) rate += 11; // @rule PRATE
        if (tier == 'V' && rate >= 7) rate -= 7; // @rule PRATE
    }

    private void settle() {
        checkStage(); // @rule SETTLE
        if (status.equals(CONT)) checkReceipt(); // @rule SETTLE
        if (status.equals(CONT)) checkPair(); // @rule SETTLE
        if (status.equals(CONT)) checkMark(); // @rule SETTLE
        if (status.equals(CONT)) route(); // @rule SETTLE
    }

    private void checkStage() {
        if (stage == 'N') {
            checkEmpty(); // @rule SSTAGE
        } else if (stage == 'H' || stage == 'S' || stage == 'V') {
            checkLink(); // @rule SSTAGE
            if (status.equals(CONT)) {
                if (stage == 'H') {
                    checkHeld(); // @rule SSTAGE
                } else {
                    checkClosed(); // @rule SSTAGE
                }
            }
        } else {
            status = "STAG"; // @rule SSTAGE
        }
    }

    private void checkEmpty() {
        if (held != 0 || ref != 0 || face != 0 || fee != 0 || book != 0
                || version != 0 || proof != 0 || closed != 0 || result != 'N') {
            status = "EMPT"; // @rule SEMPTY
        }
    }

    private void checkLink() {
        if (ref == 0 || face == 0 || book == 0 || book > day
                || version == 0 || version > seq || fee > 9999) {
            status = "LINK"; // @rule SLINK
        }
    }

    private void checkHeld() {
        if (held != face) {
            status = "HOLD"; // @rule SHELD
        } else if (income < fee) {
            status = "FEES"; // @rule SHELD
        } else if (proof != 0 || closed != 0 || result != 'N') {
            status = "BORD"; // @rule SHELD
        }
    }

    private void checkClosed() {
        if (held != 0 || proof != ref || closed < book || closed > day
                || result != stage || version >= seq) {
            status = "CLOS"; // @rule SCLOSED
        }
    }

    private void checkReceipt() {
        if ((receipt != 'N' && receipt != 'S' && receipt != 'V')
                || (receipt == 'S' && paid != face)
                || (receipt != 'S' && paid != 0)) {
            status = "RCPT"; // @rule SRCPT
        }
    }

    private void checkPair() {
        if (stage != 'H' && receipt != stage) {
            status = "PAIR"; // @rule SPAIR
        }
    }

    private void checkMark() {
        if (mark == 'N') {
            if (cursor != 0) {
                status = "MARK"; // @rule SMARK
            }
        } else if ((stage != 'S' && stage != 'V') || mark != stage || cursor != ref) {
            status = "MARK"; // @rule SMARK
        }
    }

    private void route() {
        if (op == 'Q') {
            query(); // @rule SROUTE
        } else if (op != 'P' && op != 'R') {
            status = "OPER"; // @rule SROUTE
        } else if (stage != 'N' && key != ref) {
            status = "KEYS"; // @rule SROUTE
        } else if (op == 'P') {
            post(); // @rule SROUTE
        } else {
            resume(); // @rule SROUTE
        }
    }

    private void query() {
        if (stage == 'N') {
            status = "OPEN"; // @rule SQUERY
        } else if (stage == 'H') {
            status = "WAIT"; // @rule SQUERY
        } else {
            status = "FINL"; // @rule SQUERY
        }
    }

    private void post() {
        if (amount == 0) {
            status = "ZERO"; // @rule SPOST
        } else if (stage != 'N') {
            if (amount == face) {
                status = "DUPE"; // @rule SPOST
            } else {
                status = "CLAS"; // @rule SPOST
            }
        } else {
            checkTerms(); // @rule SPOST
            if (status.equals(CONT)) {
                baseFee(); // @rule SPOST
                adjust(); // @rule SPOST
                checkFunds(); // @rule SPOST
            }
            if (status.equals(CONT)) bookPayment(); // @rule SPOST
        }
    }

    private void checkTerms() {
        if (tier == 'X') {
            status = "TIER"; // @rule STERMS
        } else if (rail == 'Z') {
            status = "RAIL"; // @rule STERMS
        } else if (risk >= 87 || (rail == 'I' && band >= 8)) {
            status = "RISK"; // @rule STERMS
        } else if (amount > limit) {
            status = "CAPX"; // @rule STERMS
        }
    }

    private void baseFee() {
        cost = (amount * rate + 5000) / 10000; // @rule SBASEFEE
        if (rail == 'D' && cost < 7) {
            cost = 7; // @rule SBASEFEE
        } else if (rail == 'I' && cost < 39) {
            cost = 39; // @rule SBASEFEE
        }
    }

    private void adjust() {
        if (tier == 'G' && amount >= 100000) cost -= 3; // @rule SADJUST
        if (rail == 'I' && day % 7 == 0) cost += 13; // @rule SADJUST
        total = amount + cost; // @rule SADJUST
    }

    private void checkFunds() {
        if (cash < total) {
            status = "FUND"; // @rule SFUNDS
        } else if (seq >= 9998) {
            status = "FULL"; // @rule SFUNDS
        } else if (fault == 'L') {
            status = "LOCK"; // @rule SFUNDS
        }
    }

    private void bookPayment() {
        cash -= total; // @rule SBOOK
        income += cost; // @rule SBOOK
        held = amount; // @rule SBOOK
        face = amount; // @rule SBOOK
        fee = cost; // @rule SBOOK
        ref = key; // @rule SBOOK
        book = day; // @rule SBOOK
        seq += 1; // @rule SBOOK
        version = seq; // @rule SBOOK
        stage = 'H'; // @rule SBOOK
        status = "BOOK"; // @rule SBOOK
        writer = 'D'; // @rule SBOOK
    }

    private void resume() {
        if (stage == 'N') {
            status = "NONE"; // @rule SRESUME
        } else if (stage == 'H') {
            if (receipt == 'N') {
                answer(); // @rule SRESUME
            } else {
                closePayment(); // @rule SRESUME
            }
        } else {
            saveCheckpoint(); // @rule SRESUME
        }
    }

    private void answer() {
        if (fault == 'T') {
            status = "TIME"; // @rule SANSWER
        } else if (fault == 'V') {
            receipt = 'V'; // @rule SANSWER
            status = "DECL"; // @rule SANSWER
            writer = 'O'; // @rule SANSWER
        } else {
            creditPayment(); // @rule SANSWER
        }
    }

    private void creditPayment() {
        receipt = 'S'; // @rule SCREDIT
        paid = face; // @rule SCREDIT
        credit += face; // @rule SCREDIT
        status = "PAID"; // @rule SCREDIT
        writer = 'O'; // @rule SCREDIT
    }

    private void closePayment() {
        if (seq != version || seq >= 9999) {
            status = "RACE"; // @rule SCLOSE
        } else if (fault == 'L') {
            status = "LOCK"; // @rule SCLOSE
        } else {
            if (receipt == 'V') refund(); // @rule SCLOSE
            finishPayment(); // @rule SCLOSE
        }
    }

    private void refund() {
        cash += face + fee; // @rule SREFUND
        income -= fee; // @rule SREFUND
    }

    private void finishPayment() {
        seq += 1; // @rule SFINAL
        held = 0; // @rule SFINAL
        proof = ref; // @rule SFINAL
        closed = day; // @rule SFINAL
        stage = receipt; // @rule SFINAL
        result = receipt; // @rule SFINAL
        if (receipt == 'S') {
            status = "DONE"; // @rule SFINAL
        } else {
            status = "BACK"; // @rule SFINAL
        }
        writer = 'D'; // @rule SFINAL
    }

    private void saveCheckpoint() {
        if (mark != 'N') {
            status = "SAME"; // @rule SSAVE
        } else if (fault == 'K') {
            status = "BUSY"; // @rule SSAVE
        } else {
            mark = stage; // @rule SSAVE
            cursor = ref; // @rule SSAVE
            status = "SAVE"; // @rule SSAVE
            writer = 'K'; // @rule SSAVE
        }
    }
}
