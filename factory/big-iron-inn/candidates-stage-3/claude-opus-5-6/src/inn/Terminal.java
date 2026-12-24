package inn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A 3270 of 24 by 80 with the context its transactions keep between keys. */
final class Terminal {
    /** A field on the display; pos is the offset of its attribute byte. */
    private static final class Shown {
        final int pos;
        final char[] data;
        char attr;
        boolean mdt;

        Shown(int pos, int len, char attr) {
            this.pos = pos;
            this.data = new char[len];
            this.attr = attr;
            this.mdt = Attr.modified(attr);
        }
    }

    private static final int COLS = 80;
    private static final int ROWS = 24;

    final String id;
    /** The transaction and COMMAREA of the last RETURN; null when there is none. */
    String transid;
    CommArea ca;
    /** The program that owns transid. */
    String program;
    boolean ended;
    boolean busy;

    private final List<Shown> fields = new ArrayList<>();
    private String text;
    private int cursorRow = 1;
    private int cursorCol = 1;

    Terminal(String id) {
        this.id = id;
    }

    void clear() {
        fields.clear();
        text = null;
        cursorRow = 1;
        cursorCol = 1;
    }

    private static int offset(int row, int col) {
        return (row - 1) * COLS + col - 1;
    }

    private Shown at(int pos) {
        for (Shown s : fields) {
            if (s.pos == pos) {
                return s;
            }
        }
        return null;
    }

    /** False when no unprotected field starts at row and col. */
    boolean type(int row, int col, String typed) {
        Shown s = at(offset(row, col) - 1);
        if (s == null || !Attr.unprotected(s.attr)) {
            return false;
        }
        Arrays.fill(s.data, '\0');
        for (int i = 0; i < typed.length() && i < s.data.length; i++) {
            s.data[i] = typed.charAt(i);
        }
        s.mdt = true;
        return true;
    }

    /** RECEIVE MAP: the modified fields without their nulls. */
    SymMap receive(MapDef def) {
        SymMap m = new SymMap(def);
        for (MapDef.Fld f : def.fields) {
            if (f.name == null) {
                continue;
            }
            Shown s = at(offset(f.row, f.col));
            if (s == null || !s.mdt) {
                continue;
            }
            StringBuilder b = new StringBuilder();
            for (char c : s.data) {
                if (c != '\0') {
                    b.append(c);
                }
            }
            if (b.length() > 0) {
                m.put(f.name, b.toString());
            }
        }
        return m;
    }

    /** SEND MAP with ERASE: fixed text, defaults and the symbolic map. */
    void sendErase(SymMap m) {
        clear();
        for (MapDef.Fld f : m.def.fields) {
            char attr = f.name == null ? Attr.NONE : m.attrOf(f.name);
            Shown s = new Shown(offset(f.row, f.col), f.len, attr == Attr.NONE ? f.attr : attr);
            String value = f.name == null ? null : m.data(f.name);
            if (value == null) {
                value = f.initial;
            }
            fill(s, value);
            fields.add(s);
            if (f.ic) {
                cursorRow = f.row;
                cursorCol = f.col + 1;
            }
        }
        placeCursor(m);
    }

    /** SEND MAP DATAONLY: only what the symbolic map holds. */
    void sendData(SymMap m) {
        text = null;
        for (MapDef.Fld f : m.def.fields) {
            if (f.name == null) {
                continue;
            }
            char attr = m.attrOf(f.name);
            String value = m.data(f.name);
            if (attr == Attr.NONE && value == null) {
                continue;
            }
            Shown s = at(offset(f.row, f.col));
            if (s == null) {
                s = new Shown(offset(f.row, f.col), f.len, f.attr);
                fields.add(s);
            }
            if (attr != Attr.NONE) {
                s.attr = attr;
                s.mdt = Attr.modified(attr);
            }
            if (value != null) {
                fill(s, value);
            }
        }
        placeCursor(m);
    }

    /** SEND TEXT ERASE: the text starts at row 1, column 2. */
    void sendText(String s) {
        clear();
        text = s;
    }

    private static void fill(Shown s, String value) {
        Arrays.fill(s.data, '\0');
        if (value != null) {
            for (int i = 0; i < s.data.length && i < value.length(); i++) {
                s.data[i] = value.charAt(i);
            }
        }
    }

    /** The first field of the map with a length of -1 takes the cursor. */
    private void placeCursor(SymMap m) {
        for (MapDef.Fld f : m.def.fields) {
            if (f.name != null && m.hasCursor(f.name)) {
                cursorRow = f.row;
                cursorCol = f.col + 1;
                return;
            }
        }
    }

    /** The answer lines of one screen, each with its line feed. */
    String render() {
        char[] screen = new char[ROWS * COLS];
        Arrays.fill(screen, ' ');
        if (text != null) {
            for (int i = 0; i < text.length() && i + 1 < screen.length; i++) {
                screen[i + 1] = shown(text.charAt(i));
            }
        }
        for (Shown s : fields) {
            if (Attr.dark(s.attr)) {
                continue;
            }
            for (int i = 0; i < s.data.length && s.pos + 1 + i < screen.length; i++) {
                screen[s.pos + 1 + i] = shown(s.data[i]);
            }
        }
        StringBuilder b = new StringBuilder("SCREEN\n");
        for (int r = 0; r < ROWS; r++) {
            b.append('|').append(screen, r * COLS, COLS).append("|\n");
        }
        b.append("CURSOR ").append(cursorRow).append(' ').append(cursorCol).append('\n');
        b.append(busy ? "BUSY" : ended ? "ENDED" : "READY").append('\n');
        return b.toString();
    }

    private static char shown(char c) {
        return c < ' ' || c > '~' ? ' ' : c;
    }
}
