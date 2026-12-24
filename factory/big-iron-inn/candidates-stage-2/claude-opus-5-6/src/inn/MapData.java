package inn;

import java.util.HashMap;
import java.util.Map;

/** A symbolic map: data, attribute and cursor per named field. A field that is not set holds LOW-VALUES. */
final class MapData {
    final ScreenMap map;
    private final Map<String, String> data = new HashMap<>();
    private final Map<String, Character> attributes = new HashMap<>();
    private String cursor;

    MapData(ScreenMap map) {
        this.map = map;
    }

    /** MOVE to the data of a field, padded with spaces to its length. */
    void set(String field, String value) {
        data.put(field, Cobol.pad(value, map.field(field).length));
    }

    void set(String field, char value) {
        set(field, String.valueOf(value));
    }

    /** The data of a field, or null for LOW-VALUES. */
    String get(String field) {
        map.field(field);
        return data.get(field);
    }

    /** The received text with underscores and nulls as spaces. */
    String clean(String field) {
        return Cobol.clean(get(field), map.field(field).length);
    }

    void attribute(char attribute, String... fields) {
        for (String field : fields) {
            map.field(field);
            attributes.put(field, attribute);
        }
    }

    char attributeOf(String field) {
        Character a = attributes.get(field);
        return a == null ? Attr.NONE : a;
    }

    /** MOVE -1 to the length of a field. BMS uses the first such field; no program sets two. */
    void cursor(String field) {
        map.field(field);
        if (cursor == null) {
            cursor = field;
        }
    }

    String cursorField() {
        return cursor;
    }

    /** The field in error: bright, unprotected, modified, with the cursor. */
    void error(String field) {
        attribute(Attr.UNPROT_BRT_FSET, field);
        cursor(field);
    }
}
