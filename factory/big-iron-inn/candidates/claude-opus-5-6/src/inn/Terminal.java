package inn;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * One 3270 model 2 display with the BMS output and input that the programs use, and
 * what CICS keeps for the terminal between tasks: next transaction and COMMAREA.
 */
final class Terminal {
    static final int ROWS = 24;
    static final int COLUMNS = 80;
    private static final int SIZE = ROWS * COLUMNS;
    private static final char NUL = '\0';

    private static final class Field {
        final String name;
        final int start;
        final int length;
        boolean isProtected;
        boolean modified;

        Field(String name, int start, int length, Attr attr) {
            this.name = name;
            this.start = start;
            this.length = length;
            set(attr);
        }

        void set(Attr attr) {
            isProtected = attr.isProtected;
            modified = attr.fset;
        }
    }

    final String id;
    private final char[] buffer = new char[SIZE];
    /** The fields on the display by the offset of their first character. */
    private final Map<Integer, Field> fields = new HashMap<>();
    private int cursor;
    private String nextTransid;
    private Context commarea;

    Terminal(String id) {
        this.id = id;
    }

    // ---- What the user does -------------------------------------------------

    /** Fills an input field; false when no unprotected field starts there. */
    boolean type(int row, int col, String text) {
        Field field = fields.get((row - 1) * COLUMNS + col - 1);
        if (field == null || field.isProtected) {
            return false;
        }
        put(field, text);
        field.modified = true;
        return true;
    }

    /** The display goes blank, as after the CLEAR key. */
    void erase() {
        Arrays.fill(buffer, NUL);
        fields.clear();
        cursor = 0;
    }

    // ---- BMS ----------------------------------------------------------------

    /** SEND MAP with ERASE, or with DATAONLY when erase is false. */
    void sendMap(ScreenMap map, SymbolicMap out, boolean erase) {
        if (erase) {
            erase();
        }
        for (ScreenMap.FieldDef def : map.fields()) {
            String value = def.name() == null ? null : out.valueOf(def.name());
            Attr attr = def.name() == null ? null : out.attributeOf(def.name());
            if (erase) {
                Field field = new Field(def.name(), def.start(), def.length(),
                        attr == null ? def.attr() : attr);
                fields.put(field.start, field);
                buffer[field.start - 1] = NUL;
                put(field, value == null ? def.initial() : value);
            } else {
                Field field = fields.get(def.start());
                if (field != null) {
                    if (attr != null) {
                        field.set(attr);
                    }
                    if (value != null) {
                        put(field, value);
                    }
                }
            }
            if (def.name() != null && def.name().equals(out.cursorField())) {
                cursor = def.start();
            }
        }
    }

    /** SEND TEXT ERASE: an attribute byte in the first position, then the text. */
    void sendText(String text) {
        erase();
        int length = Math.min(text.length(), SIZE - 1);
        for (int i = 0; i < length; i++) {
            buffer[i + 1] = text.charAt(i);
        }
    }

    /**
     * One field of RECEIVE MAP. The terminal leaves nulls out and BMS pads the rest
     * with blanks; a field that is empty or not tagged as modified comes as nulls.
     */
    String receive(String name) {
        for (Field field : fields.values()) {
            if (name.equals(field.name)) {
                StringBuilder data = new StringBuilder();
                if (field.modified) {
                    for (int i = 0; i < field.length; i++) {
                        char c = buffer[field.start + i];
                        if (c != NUL) {
                            data.append(c);
                        }
                    }
                }
                if (data.length() == 0) {
                    return String.valueOf(NUL).repeat(field.length);
                }
                return Cobol.fit(data.toString(), field.length);
            }
        }
        throw new IllegalStateException("field " + name + " is not on the display");
    }

    /** Puts a text into a field; the positions after it become nulls. */
    private void put(Field field, String text) {
        for (int i = 0; i < field.length; i++) {
            buffer[field.start + i] = i < text.length() ? text.charAt(i) : NUL;
        }
    }

    // ---- Between tasks ------------------------------------------------------

    /** RETURN: a null transid ends the session. */
    void endTask(String transid, Context area) {
        nextTransid = transid;
        commarea = area;
        if (transid == null) {
            fields.clear();
        }
    }

    String nextTransid() {
        return nextTransid;
    }

    Context commarea() {
        return commarea;
    }

    /** The answer to START and KEY. */
    String screen() {
        StringBuilder text = new StringBuilder("SCREEN\n");
        for (int row = 0; row < ROWS; row++) {
            text.append('|');
            for (int col = 0; col < COLUMNS; col++) {
                char c = buffer[row * COLUMNS + col];
                text.append(c == NUL ? ' ' : c);
            }
            text.append("|\n");
        }
        text.append("CURSOR ").append(cursor / COLUMNS + 1).append(' ')
                .append(cursor % COLUMNS + 1).append('\n');
        text.append(nextTransid == null ? "ENDED" : "READY").append('\n');
        return text.toString();
    }
}
