package inn;

import inn.Cobol.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class Terminal {
    // Attribute byte encodings from BIVCATTR, including numeric input.
    private static final String UNPROTECTED = " AH<(&JQR";
    private static final String FSET = "AI(JR/Z19";
    private static final String DARK = "<(%@";

    private static int position(int row, int col) {
        return 80 * (row - 1) + col - 1;
    }

    private record Slot(int pos, int width, char attr, String name, int offset) {}

    // The 12-byte TIOA prefix is followed by length (2), attribute,
    // color, highlight, then data for each named DFHMDF in source order.
    static final class MapDef {
        final char[] background = new char[1920];
        final List<Slot> slots = new ArrayList<>();
        private int offset = 12;

        MapDef fixed(int row, int col, String text) {
            text.getChars(0, text.length(), background, position(row, col));
            return this;
        }

        MapDef field(int row, int col, int width, char attr, String name) {
            slots.add(new Slot(position(row, col), width, attr, name, offset));
            offset += width + 5;
            return this;
        }
    }

    final String id;
    String transaction = "BV00";
    String area = "";
    Cics busy;
    private MapDef map;
    private final char[] screen = new char[1920];
    private final char[] attrs = new char[1920];
    private int cursor;

    Terminal(String id) {
        this.id = id;
    }

    boolean type(int row, int col, String input) {
        if (row < 1 || row > 24 || col < 1 || col > 80) return false;
        int p = position(row, col);
        if (map == null || UNPROTECTED.indexOf(attrs[p]) < 0) return false;
        for (Slot s : map.slots) {
            if (s.pos != p) continue;
            input.getChars(0, input.length(), screen, p);
            Arrays.fill(screen, p + input.length(), p + s.width, '\0');
            return true;
        }
        return false;
    }

    int receive(MapDef def, Field target, String aid) {
        target.set(Cobol.LOW);
        if (aid.equals("CLEAR") || aid.startsWith("PA") || map != def) return Cics.MAPFAIL;
        boolean sent = false;
        for (Slot s : def.slots) {
            if (FSET.indexOf(attrs[s.pos]) < 0) continue;
            sent = true;
            int len = s.width;
            while (len > 0 && screen[s.pos + len - 1] == 0) len--;
            if (len == 0) continue;
            target.part(s.offset + 1, 2).put(new String(new char[]{(char) (len >> 8), (char) (len & 255)}));
            target.part(s.offset + 6, len).put(new String(screen, s.pos, len));
        }
        return sent ? Cics.NORMAL : Cics.MAPFAIL;
    }

    void send(MapDef def, Field source, boolean erase) {
        if (erase) {
            System.arraycopy(def.background, 0, screen, 0, screen.length);
            Arrays.fill(attrs, '\0');
        }
        map = def;
        String image = source.raw();
        cursor = 0;
        for (Slot s : def.slots) {
            int off = s.offset;
            if (image.charAt(off) == 255 && image.charAt(off + 1) == 255) cursor = s.pos;
            char attr = image.charAt(off + 2);
            if (attr != 0) attrs[s.pos] = attr;
            else if (erase) attrs[s.pos] = s.attr;
            int begin = off + 5;
            for (int i = begin; i < begin + s.width; i++) {
                if (image.charAt(i) != 0) {
                    image.getChars(begin, begin + s.width, screen, s.pos);
                    break;
                }
            }
        }
    }

    void sendText(String text) {
        map = null;
        cursor = 0;
        Arrays.fill(screen, ' ');
        text.getChars(0, Math.min(text.length(), screen.length - 1), screen, 1);
    }

    String render() {
        char[] display = screen.clone();
        if (map != null) {
            for (Slot s : map.slots)
                if (DARK.indexOf(attrs[s.pos]) >= 0)
                    Arrays.fill(display, s.pos, s.pos + s.width, ' ');
        }
        for (int i = 0; i < display.length; i++)
            if (display[i] < ' ' || display[i] > '~') display[i] = ' ';
        StringBuilder out = new StringBuilder("SCREEN\n");
        for (int i = 0; i < 1920; i += 80)
            out.append('|').append(display, i, 80).append("|\n");
        out.append("CURSOR ").append(cursor / 80 + 1).append(' ').append(cursor % 80 + 1).append('\n');
        return out.append(busy != null ? "BUSY" : transaction == null ? "ENDED" : "READY").toString();
    }
}
