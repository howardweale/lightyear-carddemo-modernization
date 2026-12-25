public final class Candidate {
    private final char op, tier, rail, fault;
    private final int key, amount, age, risk, day;

    private int cash, held, income, seq;
    private char stage;
    private int ref, face, fee, book, version, proof, closed;
    private char result, receipt;
    private int paid, credit;
    private char mark;
    private int cursor;

    // Each decision owns a fresh block. Numeric scratch fields start at zero.
    private String status = "CONT";
    private char writer = 'X';
    private int rate, limit, cost, total, band, aux;
    private String note = "        ";

    public static String decide(String line) {
        Candidate payment = new Candidate(line);
        payment.computeBand(); // @rule PBAND
        payment.computeLimit(); // @rule PCAP
        payment.computeRate(); // @rule PRATE
        payment.settle(); // @rule SETTLE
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

    private Candidate(String line) {
        op = line.charAt(0);
        key = Integer.parseInt(line, 1, 7, 10);
        amount = Integer.parseInt(line, 7, 13, 10);
        tier = line.charAt(13);
        age = Integer.parseInt(line, 14, 17, 10);
        rail = line.charAt(17);
        risk = Integer.parseInt(line, 18, 20, 10);
        fault = line.charAt(20);
        day = Integer.parseInt(line, 21, 24, 10);

        cash = Integer.parseInt(line, 24, 33, 10);
        held = Integer.parseInt(line, 33, 39, 10);
        income = Integer.parseInt(line, 39, 47, 10);
        seq = Integer.parseInt(line, 47, 51, 10);
        stage = line.charAt(51);
        ref = Integer.parseInt(line, 52, 58, 10);
        face = Integer.parseInt(line, 58, 64, 10);
        fee = Integer.parseInt(line, 64, 68, 10);
        book = Integer.parseInt(line, 68, 71, 10);
        version = Integer.parseInt(line, 71, 75, 10);
        proof = Integer.parseInt(line, 75, 81, 10);
        closed = Integer.parseInt(line, 81, 84, 10);
        result = line.charAt(84);
        receipt = line.charAt(85);
        paid = Integer.parseInt(line, 86, 92, 10);
        credit = Integer.parseInt(line, 92, 101, 10);
        mark = line.charAt(101);
        cursor = Integer.parseInt(line, 102, 108, 10);
    }

    private static String digits(int value, int width) {
        String text = Integer.toString(value);
        return "0".repeat(width - text.length()) + text;
    }

    private String reply() {
        return status + writer
                + digits(cash, 9) + digits(held, 6) + digits(income, 8) + digits(seq, 4)
                + stage + digits(ref, 6) + digits(face, 6) + digits(fee, 4)
                + digits(book, 3) + digits(version, 4) + digits(proof, 6)
                + digits(closed, 3) + result
                + receipt + digits(paid, 6) + digits(credit, 9)
                + mark + digits(cursor, 6);
    }

    private void computeBand() {
        band = risk / 10; // @rule PBAND
        if (age < 30) band += 2; // @rule PBAND
    }

    private void computeLimit() {
        switch (tier) {
            case 'S' -> limit = 120000; // @rule PCAP
            case 'G' -> limit = 450000; // @rule PCAP
            case 'V' -> limit = 800000; // @rule PCAP
            default -> limit = 0; // @rule PCAP
        }
        if (age < 30) limit /= 2; // @rule PCAP
        if (band >= 6 && limit >= 3000) limit -= 3000; // @rule PCAP
    }

    private void computeRate() {
        switch (rail) {
            case 'D' -> rate = 17; // @rule PRATE
            case 'I' -> rate = 63; // @rule PRATE
            default -> rate = 0; // @rule PRATE
        }
        if (band >= 6) rate += 11; // @rule PRATE
        if (tier == 'V' && rate >= 7) rate -= 7; // @rule PRATE
    }

    private boolean pending() {
        return status.equals("CONT");
    }

    private void settle() {
        checkStage(); // @rule SETTLE
        if (pending()) checkReceipt(); // @rule SETTLE
        if (pending()) checkPair(); // @rule SETTLE
        if (pending()) checkMark(); // @rule SETTLE
        if (pending()) route(); // @rule SETTLE
    }

    private void checkStage() {
        if (stage == 'N') {
            checkEmpty(); // @rule SSTAGE
        } else if (stage == 'H' || stage == 'S' || stage == 'V') {
            checkLink(); // @rule SSTAGE
            if (pending()) {
                if (stage == 'H') checkHeld(); // @rule SSTAGE
                else checkClosed(); // @rule SSTAGE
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
        switch (stage) {
            case 'N' -> status = "OPEN"; // @rule SQUERY
            case 'H' -> status = "WAIT"; // @rule SQUERY
            default -> status = "FINL"; // @rule SQUERY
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
            if (pending()) {
                computeBaseFee(); // @rule SPOST
                adjustFee(); // @rule SPOST
                checkFunds(); // @rule SPOST
            }
            if (pending()) bookPayment(); // @rule SPOST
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

    private void computeBaseFee() {
        cost = (amount * rate + 5000) / 10000; // @rule SBASEFEE
        if (rail == 'D' && cost < 7) cost = 7; // @rule SBASEFEE
        else if (rail == 'I' && cost < 39) cost = 39; // @rule SBASEFEE
    }

    private void adjustFee() {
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
        seq++; // @rule SBOOK
        version = seq; // @rule SBOOK
        stage = 'H'; // @rule SBOOK
        status = "BOOK"; // @rule SBOOK
        writer = 'D'; // @rule SBOOK
    }

    // Advance just one durable step, using the receipt and checkpoint read this time.
    private void resume() {
        if (stage == 'N') {
            status = "NONE"; // @rule SRESUME
        } else if (stage == 'H') {
            if (receipt == 'N') answer(); // @rule SRESUME
            else closePayment(); // @rule SRESUME
        } else {
            save(); // @rule SRESUME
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
            finalizePayment(); // @rule SCLOSE
        }
    }

    private void refund() {
        cash = cash + face + fee; // @rule SREFUND
        income -= fee; // @rule SREFUND
    }

    private void finalizePayment() {
        seq++; // @rule SFINAL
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

    private void save() {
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
