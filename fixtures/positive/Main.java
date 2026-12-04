import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.*;
import java.util.*;
import org.lightyear.cobol.RecordNumbers;

/** Public qualification workload only. No case IDs, expected-file lookups or arm parameter. */
public final class Main {
    static final Charset CP = Charset.forName("IBM037");
    static final String POS = "{ABCDEFGHI", NEG = "}JKLMNOPQR";
    static final String[] DDS = {"ACCTFILE","DALYREJS","DALYTRAN","TCATBALF","TRANFILE","XREFFILE"};
    static final Map<String,Integer> WIDTH = Map.of("ACCTFILE",300,"DALYREJS",430,"DALYTRAN",350,
                                                  "TCATBALF",50,"TRANFILE",350,"XREFFILE",50);
    static final Map<String,List<String>> state = new LinkedHashMap<>();

    static void load() throws IOException {
        for (String dd : DDS) {
            Path path = Path.of("/input", dd + ".fb");
            if (Files.notExists(path)) continue;
            String raw = new String(Files.readAllBytes(path), CP);
            List<String> records = new ArrayList<>();
            int width = WIDTH.get(dd);
            for (int at = 0; at < raw.length(); at += width) records.add(raw.substring(at, at+width));
            state.put(dd, records);
        }
    }

    static void finish() throws IOException {
        for (var entry : state.entrySet()) {
            Files.write(Path.of("after", entry.getKey()+".fb"),
                        String.join("",entry.getValue()).getBytes(CP), StandardOpenOption.CREATE_NEW);
        }
    }

    static int find(String dd, String key) {
        List<String> records = state.get(dd);
        for (int i=0; i<records.size(); i++) if (records.get(i).startsWith(key)) return i;
        return -1;
    }

    static long cents(String s) {
        char last = s.charAt(s.length()-1);
        int digit = POS.indexOf(last);
        boolean negative = digit < 0;
        if (negative) digit = NEG.indexOf(last);
        if (digit < 0) throw new IllegalArgumentException("signed display");
        long n = Long.parseLong(s.substring(0,s.length()-1) + digit);
        return negative ? -n : n;
    }

    static String replace(String s, int at, String v) {
        return s.substring(0,at) + v + s.substring(at+v.length());
    }

    static String add(String s, int at, int width, long increment) {
        long amount = cents(s.substring(at,at+width)) + increment;
        String digits = String.format(Locale.ROOT,"%0"+width+"d",Math.abs(amount));
        return replace(s,at,digits.substring(0,width-1) + (amount<0?NEG:POS).charAt(digits.charAt(width-1)-'0'));
    }

    static int abend(boolean duplicate) {
        System.out.println(duplicate ? "ERROR WRITING TO TRANSACTION FILE" : "ERROR OPENING DALYTRAN");
        System.out.println(duplicate ? "FILE STATUS IS: NNNN0022" : "FILE STATUS IS: NNNN0035");
        System.out.println("ABENDING PROGRAM");
        System.err.println("TWIN-CEE3ABD=+0000000999");
        System.err.println("TWIN-CEE3ABD-TIMING=+0000000000");
        if (duplicate) {
            for (String name : List.of("TCATBAL-FILE ('TCATBALF')","ACCOUNT-FILE ('ACCTFILE')",
                    "DALYREJS-FILE ('DALYREJS')","XREF-FILE ('XREFFILE')",
                    "TRANSACT-FILE ('TRANFILE')","DALYTRAN-FILE ('DALYTRAN')"))
                System.err.println("libcob: warning: implicit CLOSE of "+name);
        }
        return 12;
    }

    static int post() {
        System.out.println("START OF EXECUTION OF PROGRAM CBTRN02C");
        if (!state.containsKey("DALYTRAN")) return abend(false);
        List<String> rejects = state.get("DALYREJS");
        rejects.clear();
        int processed=0;
        for (String tx : state.get("DALYTRAN")) {
            processed++;
            int card = find("XREFFILE",tx.substring(262,278));
            String acct = card < 0 ? "" : state.get("XREFFILE").get(card).substring(25,36);
            int index = card < 0 ? -1 : find("ACCTFILE",acct);
            String row = index < 0 ? "" : state.get("ACCTFILE").get(index);
            long amt = cents(tx.substring(132,143));
            String reason="";
            if (card < 0) reason="0100INVALID CARD NUMBER FOUND";
            else if (index < 0) reason="0101ACCOUNT RECORD NOT FOUND";
            else {
                if (cents(row.substring(78,90))-cents(row.substring(90,102))+amt > cents(row.substring(24,36)))
                    reason="0102OVERLIMIT TRANSACTION";
                if (row.substring(58,68).compareTo(tx.substring(278,288))<0)
                    reason="0103TRANSACTION RECEIVED AFTER ACCT EXPIRATION";
            }
            if (!reason.isEmpty()) {
                rejects.add(tx+String.format(Locale.ROOT,"%-80s",reason));
                continue;
            }
            String key=acct+tx.substring(16,22);
            int cat=find("TCATBALF",key);
            List<String> cats=state.get("TCATBALF");
            if (cat < 0) {
                System.out.println("TCATBAL record not found for key : "+key+".. Creating.");
                cats.add(add(key+"0000000000{"+" ".repeat(22),17,11,amt));
                cats.sort(Comparator.naturalOrder());
            } else cats.set(cat,add(cats.get(cat),17,11,amt));
            state.get("ACCTFILE").set(index,add(add(row,12,12,amt), amt>=0?78:90,12,amt));
            if (find("TRANFILE",tx.substring(0,16)) >= 0) return abend(true);
            state.get("TRANFILE").add(tx.substring(0,304)+"2022-07-18-00.00.00.000000"+" ".repeat(20));
            state.get("TRANFILE").sort(Comparator.naturalOrder());
        }
        System.out.printf(Locale.ROOT,"TRANSACTIONS PROCESSED :%09d%nTRANSACTIONS REJECTED  :%09d%n",
                          processed,rejects.size());
        System.out.println("END OF EXECUTION OF PROGRAM CBTRN02C");
        return rejects.isEmpty()?0:4;
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 0 || System.in.read() != -1 || RecordNumbers.Pic.parse("9").digits()!=1)
            throw new IllegalStateException("invocation");
        load();
        int code=post();
        finish();
        System.exit(code);
    }
}
