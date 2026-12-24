package inn;

import java.time.YearMonth;
import java.util.Map;

/** The requests F (stored date) and M (message) of the edit services routine BIVR02. */
final class EditServices {
    private static final int LINE_LENGTH = 100;
    private static final int VALUE_LENGTH = 20;
    private static final int VALUE_COUNT = 4;

    /** The entries of BIVCMSGS that BIVO00 and BIVO04 use. */
    private static final Map<String, String> MESSAGES = Map.ofEntries(
            Map.entry("BI001E", "Selection must be a number from 1 to 8."),
            Map.entry("BI002E", "That key does nothing on this screen."),
            Map.entry("BI003I", "Session ended. Thank you for using Big Iron Inn."),
            Map.entry("BI004E", "The night audit is running; updates are on hold "
                    + "until it ends."),
            Map.entry("BI005E", "Another user changed this data meanwhile. Review "
                    + "it and try again."),
            Map.entry("BI009E", "This field must not be empty."),
            Map.entry("BI010E", "The record no longer exists; another user removed "
                    + "it."),
            Map.entry("BI011E", "Reservation number not found."),
            Map.entry("BI019E", "Nothing is waiting for confirmation; press Enter "
                    + "first."),
            Map.entry("BI025E", "Enter a number in this field."),
            Map.entry("BI401E", "Only a booked reservation can be checked in; this "
                    + "one is {{status}}."),
            Map.entry("BI402E", "Check-in is possible only on the arrival date, "
                    + "{{date}}."),
            Map.entry("BI403E", "Room {{room}} does not exist."),
            Map.entry("BI404E", "Room {{room}} is not of room type {{type}}."),
            Map.entry("BI405E", "Room {{room}} is out of service."),
            Map.entry("BI406E", "Room {{room}} is occupied."),
            Map.entry("BI407E", "Room {{room}} has not been cleaned yet."),
            Map.entry("BI408W", "No clean free room of this type yet; try again "
                    + "after housekeeping."),
            Map.entry("BI409I", "Check the reservation and room, then press F10 to "
                    + "check in."),
            Map.entry("BI410I", "The guest is checked in to room {{room}}."));

    private EditServices() {
    }

    /**
     * Request F: CCYYMMDD to YYYY-MM-DD. Zero gives spaces; an invalid date gives
     * null, where BIVR02 sets ED-RC 8.
     */
    static String showStoredDate(int date) {
        if (date == 0) {
            return Cobol.spaces(10);
        }
        if (!isCalendarDate(date)) {
            return null;
        }
        String digits = Cobol.digits(date, 8);
        return digits.substring(0, 4) + "-" + digits.substring(4, 6) + "-"
                + digits.substring(6);
    }

    /** FUNCTION TEST-DATE-YYYYMMDD = 0: years 1601 to 9999. */
    private static boolean isCalendarDate(int date) {
        int year = date / 10000;
        int month = date / 100 % 100;
        int day = date % 100;
        return year >= 1601 && year <= 9999 && month >= 1 && month <= 12
                && YearMonth.of(year, month).isValidDay(day);
    }

    /**
     * Request M: identifier, a space and the text, with the values in place of the
     * placeholders in order of appearance. An unknown identifier gives spaces.
     */
    static String formatMessage(String id, String... values) {
        String text = MESSAGES.get(id);
        if (text == null) {
            return Cobol.spaces(LINE_LENGTH);
        }
        StringBuilder line = new StringBuilder(id).append(' ');
        int position = 0;
        int valueNo = 0;
        while (position < text.length()) {
            int open = text.indexOf("{{", position);
            if (open < 0) {
                line.append(text.substring(position));
                position = text.length();
            } else {
                line.append(text, position, open);
                int close = text.indexOf("}}", open + 2);
                position = close < 0 ? text.length() : close + 2;
                if (valueNo < VALUE_COUNT && valueNo < values.length) {
                    line.append(Cobol.trimRight(Cobol.fit(values[valueNo], VALUE_LENGTH)));
                }
                valueNo++;
            }
        }
        return Cobol.fit(line.toString(), LINE_LENGTH);
    }
}
