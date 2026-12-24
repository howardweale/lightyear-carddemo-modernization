package inn;

/** BIVCATTR: the 3270 attribute characters the programs send. */
final class Attr {
    /** No attribute in the symbolic map: the screen keeps its own. */
    static final char NONE = '\0';

    static final char UNPROT = ' ';
    static final char UNPROT_FSET = 'A';
    static final char UNPROT_BRT = 'H';
    static final char UNPROT_BRT_FSET = 'I';
    static final char UNPROT_DRK = '<';
    static final char UNPROT_DRK_FSET = '(';
    static final char NUM = '&';
    static final char NUM_FSET = 'J';
    static final char NUM_BRT = 'Q';
    static final char NUM_BRT_FSET = 'R';
    static final char PROT = '-';
    static final char PROT_FSET = '/';
    static final char PROT_BRT = 'Y';
    static final char PROT_BRT_FSET = 'Z';
    static final char PROT_DRK = '%';
    static final char ASKIP = '0';
    static final char ASKIP_FSET = '1';
    static final char ASKIP_BRT = '8';
    static final char ASKIP_BRT_FSET = '9';
    static final char ASKIP_DRK = '@';

    private Attr() {
    }

    static boolean unprotected(char a) {
        return " AHI<(&JQR".indexOf(a) >= 0;
    }

    static boolean dark(char a) {
        return "<(%@".indexOf(a) >= 0;
    }

    /** The modified data tag is on. */
    static boolean modified(char a) {
        return "AI(JR/Z19".indexOf(a) >= 0;
    }
}
