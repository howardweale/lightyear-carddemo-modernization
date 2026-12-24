/*
 * Guest inquiry adapted from Big Iron Inn, variant V.
 * Copyright (c) Giovanni Pellicciotta
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;

public final class Candidate implements Port.App {
    // BIVR02 formats these BIVCMSGS entries without any substitutions.
    private enum Result {
        ENTRY("ACTION", ""),
        EMPTY("GUESTNO", "BI009E This field must not be empty."),
        INVALID("GUESTNO", "BI025E Enter a number in this field."),
        MISSING("GUESTNO", "BI012E Guest number not found."),
        SHOWN("ACTION", "BI615I Guest shown.");

        final String cursor;
        final String message;

        Result(String cursor, String message) {
            this.cursor = cursor;
            this.message = message;
        }
    }

    private String action;
    private String guestNumber;
    private byte[] guest;
    private String openBookings;
    private String totalBookings;

    public Candidate() {}

    @Override
    public Port.Frame step(String key, String id, Port.Store db) {
        byte[] control = db.read("BICTL", "1");
        String date = text(control, 1, 4) + "-" + text(control, 5, 2)
                + "-" + text(control, 7, 2);

        Result result = switch (key) {
            case "OPEN" -> {
                action = "";
                guestNumber = "";
                clearGuest();
                yield Result.ENTRY;
            }
            case "LOOKUP" -> {
                action = "I";
                guestNumber = (id + "      ").substring(0, 6).replace('_', ' ');
                yield showGuest(db);
            }
            default -> throw new IllegalArgumentException("Unsupported key");
        };
        return sendScreen(date, result);
    }

    private void clearGuest() {
        guest = null;
        openBookings = "";
        totalBookings = "";
    }

    private Result showGuest(Port.Store db) {
        // PARSE-NUMBER trims a work field. On error the input keeps its spacing.
        String digits = guestNumber.trim();
        if (digits.isEmpty()) {
            clearGuest();
            return Result.EMPTY;
        }
        if (!digits.matches("[0-9]{1,6}")) {
            clearGuest();
            return Result.INVALID;
        }

        guestNumber = "0".repeat(6 - digits.length()) + digits;
        guest = db.read("BIGST", guestNumber);
        if (guest == null) {
            clearGuest();
            return Result.MISSING;
        }
        countReservations(db);
        return Result.SHOWN;
    }

    private void countReservations(Port.Store db) {
        int open = 0;
        int total = 0;
        for (byte[] reservation : db.scan("BIRSVP1", guestNumber)) {
            if (!guestNumber.equals(text(reservation, 18, 6))) {
                break;
            }
            total++;
            byte status = reservation[48];
            if (status == 'B' || status == 'I') {
                open++;
            }
        }
        openBookings = editCount(open);
        totalBookings = editCount(total);
    }

    // PIC ZZ9 always displays the units digit, even for an empty browse.
    private static String editCount(int count) {
        String digits = Integer.toString(count);
        return " ".repeat(3 - digits.length()) + digits;
    }

    private static String text(byte[] record, int offset, int length) {
        return new String(record, offset, length, StandardCharsets.US_ASCII)
                .replace('\0', ' ');
    }

    // The ten detail fields are editable in empty mode and protected in shown mode.
    private Port.Field detail(int row, int column, int width, int offset) {
        String value = guest == null ? "" : text(guest, offset, width);
        return new Port.Field(row, column, width, guest == null, value);
    }

    private Port.Frame sendScreen(String date, Result result) {
        var fields = new LinkedHashMap<String, Port.Field>();
        fields.put("HDDATE",  new Port.Field(1, 70, 10, false, date));
        fields.put("ACTION",  new Port.Field(4, 20, 1, true, action));
        fields.put("GUESTNO", new Port.Field(5, 20, 6, true, guestNumber));
        // BI06A row, column, length, then the zero-based BIVCGST offset.
        fields.put("GLAST",   detail(7, 20, 25, 6));
        fields.put("GFIRST",  detail(8, 20, 20, 31));
        fields.put("ADDR1",   detail(9, 20, 30, 51));
        fields.put("ADDR2",   detail(10, 20, 30, 81));
        fields.put("CITY",    detail(11, 20, 20, 111));
        fields.put("POSTAL",  detail(11, 63, 10, 131));
        fields.put("COUNTRY", detail(12, 20, 2, 141));
        fields.put("PHONE",   detail(13, 20, 16, 143));
        fields.put("EMAIL",   detail(14, 20, 40, 159));
        fields.put("LOYALTY", detail(15, 20, 1, 199));
        fields.put("OPENBK",  new Port.Field(17, 20, 3, false, openBookings));
        fields.put("TOTALBK", new Port.Field(17, 58, 3, false, totalBookings));
        fields.put("MSGLINE", new Port.Field(23, 1, 79, false, result.message));
        return new Port.Frame("BI06A", result.cursor, fields);
    }
}
