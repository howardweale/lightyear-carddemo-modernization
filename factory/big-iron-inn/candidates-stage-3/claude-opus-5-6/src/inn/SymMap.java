package inn;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * A symbolic map. A field without a value holds nulls, a field without an
 * attribute holds X'00', and cursor stands for a length of -1.
 */
final class SymMap {
    final MapDef def;
    private final Map<String, String> data = new HashMap<>();
    private final Map<String, Character> attrs = new HashMap<>();
    private final Set<String> cursors = new HashSet<>();

    SymMap(MapDef def) {
        this.def = def;
    }

    /** MOVE text TO the output field. */
    SymMap put(String name, String text) {
        data.put(name, Cob.pad(text, def.field(name).len));
        return this;
    }

    SymMap attr(String name, char a) {
        def.field(name);
        attrs.put(name, a);
        return this;
    }

    /** MOVE -1 TO the length field. */
    SymMap cursor(String name) {
        def.field(name);
        cursors.add(name);
        return this;
    }

    /** The data of the field, or null for nulls. */
    String data(String name) {
        return data.get(name);
    }

    /** An input field with nulls turned into spaces. */
    String in(String name) {
        String s = data.get(name);
        return s == null ? Cob.spaces(def.field(name).len) : s;
    }

    /** True when the field came in with at least one character. */
    boolean received(String name) {
        return data.containsKey(name);
    }

    char attrOf(String name) {
        Character c = attrs.get(name);
        return c == null ? Attr.NONE : c;
    }

    boolean hasCursor(String name) {
        return cursors.contains(name);
    }
}
