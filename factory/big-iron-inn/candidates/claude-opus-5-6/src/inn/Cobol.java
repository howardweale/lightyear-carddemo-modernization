package inn;

/** The few COBOL MOVE and intrinsic-function rules that the programs rely on. */
final class Cobol {
    private Cobol() {
    }

    static String spaces(int length) {
        return " ".repeat(length);
    }

    /** MOVE to PIC X(length): left-justified, padded with spaces or cut on the right. */
    static String fit(String text, int length) {
        if (text.length() >= length) {
            return text.substring(0, length);
        }
        return text + " ".repeat(length - text.length());
    }

    /** MOVE to PIC 9(length): leading zeros, high-order digits cut, no sign. */
    static String digits(long value, int length) {
        String text = Long.toString(Math.abs(value));
        if (text.length() >= length) {
            return text.substring(text.length() - length);
        }
        return "0".repeat(length - text.length()) + text;
    }

    static String trimRight(String text) {
        int end = text.length();
        while (end > 0 && text.charAt(end - 1) == ' ') {
            end--;
        }
        return text.substring(0, end);
    }

    /** FUNCTION TRIM: spaces only, on both sides; all spaces give an empty text. */
    static String trim(String text) {
        String right = trimRight(text);
        int start = 0;
        while (start < right.length() && right.charAt(start) == ' ') {
            start++;
        }
        return right.substring(start);
    }

    static boolean isSpaces(String text) {
        return trimRight(text).isEmpty();
    }

    /** The class test IS NUMERIC on an alphanumeric item. */
    static boolean isNumeric(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return !text.isEmpty();
    }
}
