package inn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One BMS map: its fields in the order of the source. */
final class MapDef {
    /** One DFHMDF; row and col give the attribute byte. */
    static final class Fld {
        final String name;
        final int row;
        final int col;
        final int len;
        final char attr;
        final String initial;
        final boolean ic;

        Fld(String name, int row, int col, int len, char attr, String initial, boolean ic) {
            this.name = name;
            this.row = row;
            this.col = col;
            this.len = len;
            this.attr = attr;
            this.initial = initial;
            this.ic = ic;
        }
    }

    final String mapName;
    final List<Fld> fields = new ArrayList<>();
    private final Map<String, Fld> byName = new HashMap<>();

    MapDef(String mapName) {
        this.mapName = mapName;
    }

    Fld field(String name) {
        Fld f = byName.get(name);
        if (f == null) {
            throw new IllegalArgumentException(mapName + " has no field " + name);
        }
        return f;
    }

    private void add(Fld f) {
        fields.add(f);
        if (f.name != null) {
            byName.put(f.name, f);
        }
    }

    /** A fixed text, autoskip and normal. */
    MapDef text(int row, int col, String initial) {
        add(new Fld(null, row, col, initial.length(), Attr.ASKIP, initial, false));
        return this;
    }

    /** A one-byte stopper. */
    MapDef stop(int row, int col) {
        add(new Fld(null, row, col, 1, Attr.ASKIP, null, false));
        return this;
    }

    /** A named output field, autoskip and normal. */
    MapDef out(String name, int row, int col, int len) {
        add(new Fld(name, row, col, len, Attr.ASKIP, null, false));
        return this;
    }

    /** A named input field, unprotected with FSET. */
    MapDef in(String name, int row, int col, int len) {
        add(new Fld(name, row, col, len, Attr.UNPROT_FSET, null, false));
        return this;
    }

    /** The input field that takes the initial cursor. */
    MapDef inIc(String name, int row, int col, int len) {
        add(new Fld(name, row, col, len, Attr.UNPROT_FSET, null, true));
        return this;
    }

    /** The bright message line of row 23. */
    MapDef msg(String name) {
        add(new Fld(name, 23, 1, 79, Attr.ASKIP_BRT, null, false));
        return this;
    }
}
