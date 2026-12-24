// Java translation of the SSC1 inquiry in cicsdev/cics-genapp.
// Original source (C) Copyright IBM Corp. 2011, 2020 and 2021.
// SPDX-License-Identifier: EPL-2.0

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Candidate implements Port.App {
    // SSMAPC1 detail fields are all UNPROT,FSET at attribute column 50.
    private record Detail(String name, int row, int width, String column, int hostWidth) {
        Port.Field display(String value) {
            return new Port.Field(row, 50, width, true, move(value, width));
        }
    }

    private static final List<Detail> DETAILS = List.of(
        new Detail("ENT1FNA",  5, 10, "FIRSTNAME",    10),
        new Detail("ENT1LNA",  6, 20, "LASTNAME",     20),
        new Detail("ENT1DOB",  7, 10, "DATEOFBIRTH",  10),
        new Detail("ENT1HNM",  8, 20, "HOUSENAME",    20),
        new Detail("ENT1HNO",  9,  4, "HOUSENUMBER",   4),
        new Detail("ENT1HPC", 10,  8, "POSTCODE",      8),
        new Detail("ENT1HP1", 11, 20, "PHONEHOME",    20),
        new Detail("ENT1HP2", 12, 20, "PHONEMOBILE",  20),
        new Detail("ENT1HMO", 13, 27, "EMAILADDRESS", 100)
    );

    private Port.Frame terminal;

    public Candidate() {}

    @Override
    public Port.Frame step(String key, String id, Port.Store db) {
        terminal = switch (key) {
            case "OPEN" -> initial("0000000000");
            case "CLEAR" -> initial("");
            case "LOOKUP" -> lookup(id, db);
            case "PF3" -> new Port.Frame("END", "-", Map.of(
                "TEXT", new Port.Field(1, 1, 24, false, move("Transaction ended", 24))));
            default -> throw new IllegalArgumentException("Unsupported key");
        };
        return terminal;
    }

    private static String move(String value, int width) {
        if (value.length() >= width) {
            return value.substring(0, width);
        }
        return value + " ".repeat(width - value.length());
    }

    private static Port.Field message(String text) {
        return new Port.Field(24, 8, 40, false, move(text, 40));
    }

    private static Map<String, Port.Field> menu(String number, String option) {
        Map<String, Port.Field> fields = new HashMap<>();
        fields.put("ENT1CNO", new Port.Field(4, 50, 10, true, move(number, 10)));
        fields.put("ENT1OPT", new Port.Field(22, 24, 1, true, move(option, 1)));
        fields.put("ERRFLD", message(""));
        return fields;
    }

    private static Port.Frame send(Map<String, Port.Field> fields) {
        return new Port.Frame("SSMAPC1", "ENT1CNO", Map.copyOf(fields));
    }

    private static void clearDetails(Map<String, Port.Field> fields) {
        for (Detail detail : DETAILS) {
            fields.put(detail.name(), detail.display(""));
        }
    }

    private static Port.Frame initial(String number) {
        Map<String, Port.Field> fields = menu(number, "");
        clearDetails(fields);
        return send(fields);
    }

    private Port.Frame lookup(String id, Port.Store db) {
        // RECEIVE ASIS carries the unedited FSET fields from the last SEND.
        Map<String, Port.Field> fields = menu(id, "1");
        for (Detail detail : DETAILS) {
            fields.put(detail.name(), terminal.fields().get(detail.name()));
        }

        Port.Row customer = db.select("CUSTOMER", Long.parseLong(id));
        int returnCode = switch (customer.code()) {
            case 0 -> 0;
            case 100 -> 1;
            default -> throw new IllegalStateException("Unexpected SQL status");
        };

        if (returnCode > 0) {
            clearDetails(fields);
            fields.put("ERRFLD", message("No data was returned."));
        } else {
            for (Detail detail : DETAILS) {
                String value = customer.values().getOrDefault(detail.column(), "");
                String host = move(value, detail.hostWidth());
                fields.put(detail.name(), detail.display(host));
            }
        }
        return send(fields);
    }
}
