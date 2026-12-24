package inn;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** BIVR02 functions F and M, and fixed-width edits used on BI04A. */
final class Edit {
    private Edit() {}

    static String limit(String text, int width) {
        return text.substring(0, Math.min(text.length(), width));
    }

    static String pad(String text, int width) {
        String value = limit(text, width);
        return value + " ".repeat(width - value.length());
    }

    private static String trailingTrim(String text) {
        int end = text.length();
        while (end > 0 && text.charAt(end - 1) == ' ') {
            end--;
        }
        return text.substring(0, end);
    }

    static String trim(String text) {
        int start = 0;
        while (start < text.length() && text.charAt(start) == ' ') {
            start++;
        }
        return trailingTrim(text.substring(start));
    }

    // PARSE-NUMBER and the subsequent MOVE to PIC 9(n). The input is
    // already bounded to the field width. Empty and bad are distinct.
    static String number(String text, int width) {
        String digits = trim(text);
        if (digits.isEmpty()) {
            return "";
        }
        for (int i = 0; i < digits.length(); i++) {
            if (digits.charAt(i) < '0' || digits.charAt(i) > '9') {
                return null;
            }
        }
        return "0".repeat(width - digits.length()) + digits;
    }

    private static LocalDate calendar(String digits) {
        try {
            LocalDate date = LocalDate.parse(digits, DateTimeFormatter.BASIC_ISO_DATE);
            return date.getYear() >= 1601 ? date : null;
        } catch (DateTimeException invalid) {
            return null;
        }
    }

    // A null result is ED-RC 8. Zero is a successful blank date.
    static String storedDate(String digits) {
        if (digits.equals("00000000")) {
            return "";
        }
        LocalDate date = calendar(digits);
        return date == null ? null : date.toString();
    }

    // BIVO04 FORMAT-DATE splits the digits directly for the two stay dates.
    static String stayDate(String digits) {
        return digits.equals("00000000") ? ""
                : digits.substring(0, 4) + "-" + digits.substring(4, 6) + "-" + digits.substring(6);
    }

    private static final long DAY_ZERO = LocalDate.of(1600, 12, 31).toEpochDay();

    private static long integerOfDate(String digits) {
        LocalDate date = calendar(digits);
        return date == null ? 0 : date.toEpochDay() - DAY_ZERO;
    }

    static String nights(String arrival, String depart) {
        long value = Math.abs(integerOfDate(depart) - integerOfDate(arrival)) % 100;
        return (value < 10 ? " " : "") + value;  // PIC Z9
    }

    static String message(String id, String... values) {
        // BIVCMSGS entries referenced by BIVO00 and BIVO04.
        String template = switch (id) {
            case "BI001E" -> "Selection must be a number from 1 to 8.";
            case "BI002E" -> "That key does nothing on this screen.";
            case "BI003I" -> "Session ended. Thank you for using Big Iron Inn.";
            case "BI004E" -> "The night audit is running; updates are on hold until it ends.";
            case "BI005E" -> "Another user changed this data meanwhile. Review it and try again.";
            case "BI009E" -> "This field must not be empty.";
            case "BI010E" -> "The record no longer exists; another user removed it.";
            case "BI011E" -> "Reservation number not found.";
            case "BI019E" -> "Nothing is waiting for confirmation; press Enter first.";
            case "BI025E" -> "Enter a number in this field.";
            case "BI401E" -> "Only a booked reservation can be checked in; this one is {{status}}.";
            case "BI402E" -> "Check-in is possible only on the arrival date, {{date}}.";
            case "BI403E" -> "Room {{room}} does not exist.";
            case "BI404E" -> "Room {{room}} is not of room type {{type}}.";
            case "BI405E" -> "Room {{room}} is out of service.";
            case "BI406E" -> "Room {{room}} is occupied.";
            case "BI407E" -> "Room {{room}} has not been cleaned yet.";
            case "BI408W" -> "No clean free room of this type yet; try again after housekeeping.";
            case "BI409I" -> "Check the reservation and room, then press F10 to check in.";
            case "BI410I" -> "The guest is checked in to room {{room}}.";
            default -> null;
        };
        if (template == null) {
            return "";
        }
        StringBuilder line = new StringBuilder(id).append(' ');
        int pos = 0;
        int index = 0;
        for (int next; (next = template.indexOf("{{", pos)) >= 0; ) {
            line.append(template, pos, next);
            if (index < 4 && index < values.length) {
                line.append(trailingTrim(limit(values[index], 20)));
            }
            index++;
            pos = template.indexOf("}}", next + 2) + 2;
        }
        line.append(template, pos, template.length());
        return limit(line.toString(), 100);
    }
}
