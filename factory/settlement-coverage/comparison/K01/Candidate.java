public final class Candidate {
    public static String decide(String line) {
        Candidate item = new Candidate(line);
        item.computeBand(); // @rule PBAND
        item.computeLimit(); // @rule PCAP
        item.computeRate(); // @rule PRATE
        item.settle(); // @rule SETTLE
        return item.reply();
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

    // Each decision has its own command, state and scratch fields.
    private final char op;
    private final int key, amount;
    private final char tier;
    private final int age;
    private final char rail;
    private final int risk;
    private final char fault;
    private final int day;

    private int cash, held, income, seq;
    private char stage;
    private int ref, face, fee, book, version, proof, closed;
    private char result;
    private char receipt;
    private int paid, credit;
    private char mark;
    private int cursor;

    private static final String CONT = "CONT";
    private String status = CONT;
    private char writer = 'X';
    // Java initializes all numeric scratch fields to zero.
    private int rate, limit, cost, total, band, aux;
    private String note = "        ";

    private static final class Input {
        private final String line;
        private int pos;

        private Input(String line) {
            this.line = line;
        }

        private char symbol() {
            return line.charAt(pos++);
        }

        private int number(int width) {
            int start = pos;
            pos += width;
            return Integer.parseInt(line, start, pos, 10);
        }
    }

    private Candidate(String line) {
        Input in = new Input(line);
        op = in.symbol();
        key = in.number(6);
        amount = in.number(6);
        tier = in.symbol();
        age = in.number(3);
        rail = in.symbol();
        risk = in.number(2);
        fault = in.symbol();
        day = in.number(3);

        cash = in.number(9);
        held = in.number(6);
        income = in.number(8);
        seq = in.number(4);
        stage = in.symbol();
        ref = in.number(6);
        face = in.number(6);
        fee = in.number(4);
        book = in.number(3);
        version = in.number(4);
        proof = in.number(6);
        closed = in.number(3);
        result = in.symbol();
        receipt = in.symbol();
        paid = in.number(6);
        credit = in.number(9);
        mark = in.symbol();
        cursor = in.number(6);
    }

    private static void digits(StringBuilder out, int value, int width) {
        String decimal = Integer.toString(value);
        for (int i = decimal.length(); i < width; i++) {
            out.append('0');
        }
        out.append(decimal);
    }

    private String reply() {
        StringBuilder out = new StringBuilder(89);
        out.append(status).append(writer);
        digits(out, cash, 9);
        digits(out, held, 6);
        digits(out, income, 8);
        digits(out, seq, 4);
        out.append(stage);
        digits(out, ref, 6);
        digits(out, face, 6);
        digits(out, fee, 4);
        digits(out, book, 3);
        digits(out, version, 4);
        digits(out, proof, 6);
        digits(out, closed, 3);
        out.append(result);
        out.append(receipt);
        digits(out, paid, 6);
        digits(out, credit, 9);
        out.append(mark);
        digits(out, cursor, 6);
        return out.toString();
    }

    private void computeBand() {
        band = risk / 10; // @rule PBAND
        if (age < 30) {
            band += 2; // @rule PBAND
        }
    }

    private void computeLimit() {
        switch (tier) {
            case 'S' -> limit = 120000; // @rule PCAP
            case 'G' -> limit = 450000; // @rule PCAP
            case 'V' -> limit = 800000; // @rule PCAP
            default -> limit = 0; // @rule PCAP
        }
        if (age < 30) {
            limit /= 2; // @rule PCAP
        }
        if (band >= 6 && limit >= 3000) {
            limit -= 3000; // @rule PCAP
        }
    }

    private void computeRate() {
        switch (rail) {
            case 'D' -> rate = 17; // @rule PRATE
            case 'I' -> rate = 63; // @rule PRATE
            default -> rate = 0; // @rule PRATE
        }
        if (band >= 6) {
            rate += 11; // @rule PRATE
        }
        if (tier == 'V' && rate >= 7) {
            rate -= 7; // @rule PRATE
        }
    }

    private void settle() {
        checkStage(); // @rule SETTLE
        if (CONT.equals(status)) checkReceipt(); // @rule SETTLE
        if (CONT.equals(status)) checkPair(); // @rule SETTLE
        if (CONT.equals(status)) checkMark(); // @rule SETTLE
        if (CONT.equals(status)) route(); // @rule SETTLE
    }

    private void checkStage() {
        if (stage == 'N') {
            checkEmpty(); // @rule SSTAGE
        } else if (stage == 'H' || stage == 'S' || stage == 'V') {
            checkLink(); // @rule SSTAGE
            if (CONT.equals(status)) {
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
            if (CONT.equals(status)) {
                baseFee(); // @rule SPOST
                adjustFee(); // @rule SPOST
                checkFunds(); // @rule SPOST
            }
            if (CONT.equals(status)) bookPayment(); // @rule SPOST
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

    private void adjustFee() {
        if (tier == 'G' && amount >= 100000) {
            cost -= 3; // @rule SADJUST
        }
        if (rail == 'I' && day % 7 == 0) {
            cost += 13; // @rule SADJUST
        }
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

    // Advance only the next step visible in the locked state.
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
            finalizePayment(); // @rule SCLOSE
        }
    }

    private void refund() {
        cash += face + fee; // @rule SREFUND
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
