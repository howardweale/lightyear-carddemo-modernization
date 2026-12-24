package inn;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** What the batch programs have in common. Each run gets a new instance. */
abstract class Job {
    /** One KEYWORD=value item of the parameter record. */
    static final class Item {
        /** WS-ITEM. */
        final String text;
        /** WS-KEYWORD, without trailing spaces. */
        final String keyword;
        /** WS-KEY-VALUE, without trailing spaces. */
        final String value;
        /** WS-EQUALS, the number of equal signs. */
        final int equals;

        Item(String text) {
            this.text = text;
            int n = 0;
            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) == '=') {
                    n++;
                }
            }
            equals = n;
            int first = text.indexOf('=');
            if (first < 0) {
                keyword = Cob.rtrim(Cob.pad(text, 20));
                value = "";
            } else {
                keyword = Cob.rtrim(Cob.pad(text.substring(0, first), 20));
                int second = text.indexOf('=', first + 1);
                String v = second < 0 ? text.substring(first + 1) : text.substring(first + 1, second);
                value = Cob.rtrim(Cob.pad(v, 20));
            }
        }
    }

    /** A print file: a carriage control character and 80 print positions. */
    static final class Report {
        private final String ddName;
        private final List<String> lines = new ArrayList<>();

        private Report(String ddName) {
            this.ddName = ddName;
        }

        /** AFTER ADVANCING PAGE. */
        void page(String s) {
            lines.add("1" + Cob.pad(s, 80));
        }

        /** AFTER ADVANCING 1 LINE. */
        void line(String s) {
            lines.add(" " + Cob.pad(s, 80));
        }
    }

    final String program;
    final Store store;
    final Path folder;
    final Edit ed = new Edit();
    /** WS-STOPPED. */
    boolean stopped;
    /** WS-RC. */
    int rc;

    private final List<String> log = new ArrayList<>();
    private Report report;

    Job(String program, Store store, Path folder) {
        this.program = program;
        this.store = store;
        this.folder = folder;
    }

    /** The program between OPEN and CLOSE of its job log. */
    abstract void execute() throws IOException;

    /** Runs the program and writes the files it opened; gives the return code. */
    final int run() throws IOException {
        try {
            execute();
        } finally {
            Store.writeRecords(folder.resolve("JOBLOG"), log);
            if (report != null) {
                Store.writeRecords(folder.resolve(report.ddName), report.lines);
            }
        }
        return rc;
    }

    Report openReport(String ddName) {
        report = new Report(ddName);
        return report;
    }

    /** DISPLAY. */
    void display(String text) {
        System.err.println(program + " " + text);
    }

    /** WRITE-MESSAGE: one formatted line in the job log. */
    void message(String id, String... values) {
        log.add(ed.message(id, values));
    }

    void stop(int code) {
        rc = code;
        stopped = true;
    }

    /** VSAM-FAILED. */
    void fileFailed(String status, String where) {
        display("FILE STATUS " + status + " AT " + where);
        stop(16);
    }

    /** STORE-NOT-READY. */
    void storeLacks(String what) {
        display("THE STORE LACKS " + what);
        stop(12);
    }

    /** REJECT-PARAMETER-ITEM. */
    void rejectParameter(String text) {
        message("BI909E", text);
        stop(12);
    }

    /** The parameter record without trailing spaces; empty when there is none. */
    String parameterText() throws IOException {
        List<String> records = Store.readRecords(folder.resolve("BIPARM"), 80);
        return records.isEmpty() ? "" : Cob.rtrim(records.get(0));
    }

    /** The items between commas, without apostrophes around the whole record. */
    List<Item> parameterItems() throws IOException {
        String t = parameterText();
        if (t.length() > 1 && t.startsWith("'") && t.endsWith("'")) {
            t = Cob.rtrim(t.substring(1, t.length() - 1));
        }
        List<Item> items = new ArrayList<>();
        int p = 0;
        while (p < t.length()) {
            int q = t.indexOf(',', p);
            if (q < 0) {
                q = t.length();
            }
            items.add(new Item(t.substring(p, q)));
            p = q + 1;
        }
        return items;
    }

    /** The control record, or null after an environment error. */
    Rec.Ctl readControlRecord() {
        Rec.Ctl c = store.ctl.read("1");
        if (c == null || c.busDate == 0) {
            storeLacks("READ BICTL");
            return null;
        }
        return c;
    }

    /** A guest column: last name, a comma and the first name, cut to the width. */
    static String lastFirst(Rec.Gst g, int width) {
        return Cob.pad(Cob.rtrim(g.last) + ", " + Cob.rtrim(g.first), width);
    }
}
