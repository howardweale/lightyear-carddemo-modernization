package inn;

import java.util.Arrays;

/** A 3270 model 2 display: 1920 positions, each an attribute byte or a character. */
final class Terminal {
    static final int ROWS = 24;
    static final int COLUMNS = 80;
    private static final int SIZE = ROWS * COLUMNS;

    /** EIBTRMID, 4 characters. */
    final String id;

    /** Attribute characters by position; NONE where a character stands. */
    private final char[] attributes = new char[SIZE];
    private final char[] characters = new char[SIZE];
    private int cursor;

    /** The transaction of the next key; null when the last task returned without one. */
    String nextTransaction;
    /** The context area kept by RETURN TRANSID COMMAREA; null stands for EIBCALEN zero. */
    CommArea commArea;
    /** The task that waits for WAIT, or null. */
    Task task;

    Terminal(String session) {
        id = Cobol.pad(session, 4);
    }

    void erase() {
        Arrays.fill(attributes, Attr.NONE);
        Arrays.fill(characters, '\0');
        cursor = 0;
    }

    /** TYPE: false when no unprotected field starts at the position. */
    boolean type(int row, int col, String text) {
        int start = (row - 1) * COLUMNS + col - 1;
        int at = Math.floorMod(start - 1, SIZE);
        if (start < 0 || start >= SIZE || attributes[at] == Attr.NONE
                || attributes[start] != Attr.NONE || Attr.isProtected(attributes[at])) {
            return false;
        }
        int offset = 0;
        int pos = start;
        while (attributes[pos] == Attr.NONE && offset < SIZE) {
            characters[pos] = offset < text.length() ? text.charAt(offset) : '\0';
            offset++;
            pos = (pos + 1) % SIZE;
        }
        attributes[at] = modified(attributes[at]);
        return true;
    }

    /** The same attribute with the modified-data tag on. */
    private static char modified(char attribute) {
        if (Attr.isModified(attribute)) {
            return attribute;
        }
        switch (attribute) {
            case ' ':
                return 'A';
            case 'H':
                return 'I';
            case '<':
                return '(';
            case '&':
                return 'J';
            case 'Q':
                return 'R';
            default:
                return attribute;
        }
    }

    /**
     * RECEIVE MAP after a key that sends data. Every field with the modified-data tag returns
     * without its nulls; an empty one stays LOW-VALUES. Null stands for MAPFAIL.
     */
    MapData receive(ScreenMap map) {
        MapData data = new MapData(map);
        boolean any = false;
        for (ScreenMap.Field f : map.fields) {
            char attribute = attributes[f.position];
            if (attribute == Attr.NONE || !Attr.isModified(attribute)) {
                continue;
            }
            any = true;
            if (f.name == null) {
                continue;
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i <= f.length; i++) {
                int pos = (f.position + i) % SIZE;
                if (attributes[pos] == Attr.NONE && characters[pos] != '\0') {
                    sb.append(characters[pos]);
                }
            }
            if (sb.length() > 0) {
                data.set(f.name, sb.toString());
            }
        }
        return any ? data : null;
    }

    /** SEND MAP ERASE: the map with the symbolic data over it. */
    void sendErase(MapData data) {
        erase();
        for (ScreenMap.Field f : data.map.fields) {
            char attribute = f.name == null ? Attr.NONE : data.attributeOf(f.name);
            String text = f.name == null ? null : data.get(f.name);
            attributes[f.position] = attribute == Attr.NONE ? f.attribute : attribute;
            put(f.position + 1, text == null ? f.initial : text);
        }
        ScreenMap.Field initial = data.map.initialCursorField();
        if (initial != null) {
            cursor = initial.position + 1;
        }
        setCursor(data);
    }

    /** SEND MAP DATAONLY: only the attributes and the data the program has set. */
    void sendDataOnly(MapData data) {
        for (ScreenMap.Field f : data.map.fields) {
            if (f.name == null) {
                continue;
            }
            char attribute = data.attributeOf(f.name);
            if (attribute != Attr.NONE) {
                attributes[f.position] = attribute;
            }
            String text = data.get(f.name);
            if (text != null) {
                put(f.position + 1, text);
            }
        }
        setCursor(data);
    }

    private void setCursor(MapData data) {
        if (data.cursorField() != null) {
            cursor = (data.map.field(data.cursorField()).position + 1) % SIZE;
        }
    }

    /** SEND TEXT ERASE: the text starts at row 1, column 2, after its attribute byte. */
    void sendText(String text) {
        erase();
        attributes[0] = Attr.ASKIP;
        put(1, text);
    }

    private void put(int start, String text) {
        for (int i = 0; i < text.length() && start + i < SIZE; i++) {
            characters[start + i] = text.charAt(i);
        }
    }

    /** The answer to START, KEY and WAIT. */
    String screen(String state) {
        StringBuilder sb = new StringBuilder(2100);
        sb.append("SCREEN\n");
        boolean dark = false;
        for (int pos = SIZE - 1; pos >= 0; pos--) {
            if (attributes[pos] != Attr.NONE) {
                dark = Attr.isDark(attributes[pos]);
                break;
            }
        }
        for (int row = 0; row < ROWS; row++) {
            sb.append('|');
            for (int col = 0; col < COLUMNS; col++) {
                int pos = row * COLUMNS + col;
                if (attributes[pos] != Attr.NONE) {
                    dark = Attr.isDark(attributes[pos]);
                    sb.append(' ');
                } else {
                    char c = characters[pos];
                    sb.append(dark || c == '\0' ? ' ' : c);
                }
            }
            sb.append("|\n");
        }
        sb.append("CURSOR ").append(cursor / COLUMNS + 1).append(' ')
                .append(cursor % COLUMNS + 1).append('\n');
        return sb.append(state).append('\n').toString();
    }
}
