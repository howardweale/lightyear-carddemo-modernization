package inn;

import java.util.HashMap;
import java.util.Map;

/**
 * An output symbolic map after MOVE LOW-VALUES: a field without a value or an
 * attribute here holds nulls there.
 */
final class SymbolicMap {
    private final Map<String, String> values = new HashMap<>();
    private final Map<String, Attr> attributes = new HashMap<>();
    private String cursorField;

    void value(String field, String value) {
        values.put(field, value);
    }

    void attribute(String field, Attr attribute) {
        attributes.put(field, attribute);
    }

    /** MOVE -1 to the length item of the field. */
    void cursor(String field) {
        cursorField = field;
    }

    String valueOf(String field) {
        return values.get(field);
    }

    Attr attributeOf(String field) {
        return attributes.get(field);
    }

    String cursorField() {
        return cursorField;
    }
}
