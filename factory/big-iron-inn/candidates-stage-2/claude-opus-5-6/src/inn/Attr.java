package inn;

/** Copybook BIVCATTR: the printable 3270 attribute characters the programs use, and what they mean. */
final class Attr {
    private Attr() {
    }

    /** No attribute in the symbolic map: LOW-VALUE. */
    static final char NONE = '\0';
    static final char UNPROT_FSET = 'A';
    static final char UNPROT_BRT_FSET = 'I';
    static final char ASKIP = '0';
    static final char ASKIP_FSET = '1';
    static final char ASKIP_BRT = '8';
    static final char ASKIP_DRK = '@';

    private static final int PROTECTED = 0x20;
    private static final int NON_DISPLAY = 0x0C;
    private static final int MODIFIED = 0x01;

    /** The EBCDIC code point of each attribute character carries the 3270 bits. */
    private static int bits(char attribute) {
        switch (attribute) {
            case ' ':
                return 0x40;
            case 'A':
                return 0xC1;
            case 'H':
                return 0xC8;
            case 'I':
                return 0xC9;
            case '<':
                return 0x4C;
            case '(':
                return 0x4D;
            case '&':
                return 0x50;
            case 'J':
                return 0xD1;
            case 'Q':
                return 0xD8;
            case 'R':
                return 0xD9;
            case '-':
                return 0x60;
            case '/':
                return 0x61;
            case 'Y':
                return 0xE8;
            case 'Z':
                return 0xE9;
            case '%':
                return 0x6C;
            case '0':
                return 0xF0;
            case '1':
                return 0xF1;
            case '8':
                return 0xF8;
            case '9':
                return 0xF9;
            case '@':
                return 0x7C;
            default:
                throw new IllegalArgumentException("not an attribute: " + (int) attribute);
        }
    }

    static boolean isProtected(char attribute) {
        return (bits(attribute) & PROTECTED) != 0;
    }

    static boolean isDark(char attribute) {
        return (bits(attribute) & NON_DISPLAY) == NON_DISPLAY;
    }

    static boolean isModified(char attribute) {
        return (bits(attribute) & MODIFIED) != 0;
    }
}
