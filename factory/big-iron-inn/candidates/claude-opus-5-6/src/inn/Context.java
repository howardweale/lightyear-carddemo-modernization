package inn;

import java.util.Arrays;

/**
 * BIVCCOMM, the context area of one terminal. It holds the parts that BIVO00 and
 * BIVO04 read or set; the links, paging and other keys belong to later stages.
 */
final class Context {
    static final char STATE_ENTRY = 'E';
    static final char STATE_CONFIRM = 'C';

    /** Slots of the change counters seen at Enter. */
    static final int SLOT_RSV = 0;
    static final int SLOT_ROM = 1;

    /** The BI04A screen data, WS-CHECKIN-INPUT of BIVO04. */
    static final class CheckIn {
        static final char MODE_EMPTY = ' ';
        static final char MODE_REFUSED = 'R';
        static final char MODE_READY = 'S';
        static final char MODE_DONE = 'D';

        String resno = Cobol.spaces(7);
        String room = Cobol.spaces(3);
        String gname;
        String type;
        String tdesc;
        String arrival;
        String depart;
        String guests;
        String nights;
        String status;
        String free;
        char mode = MODE_EMPTY;
        int shownResno;

        CheckIn() {
            clearShown();
        }

        /** INITIALIZE CK-SHOWN. */
        void clearShown() {
            gname = Cobol.spaces(46);
            type = Cobol.spaces(3);
            tdesc = Cobol.spaces(30);
            arrival = Cobol.spaces(10);
            depart = Cobol.spaces(10);
            guests = Cobol.spaces(1);
            nights = Cobol.spaces(2);
            status = Cobol.spaces(11);
            free = Cobol.spaces(79);
        }
    }

    boolean valid;
    String program;
    String function;
    String screen;
    char state;
    int businessDate;
    String auditState;
    boolean filesHeld;
    String nextMsgId;

    int resNo;
    int roomNo;
    String roomType;

    int counterUsed;
    final String[] counterFile = new String[4];
    final String[] counterKey = new String[4];
    final int[] counterValue = new int[4];

    /** CA-INPUT as BIVO00 lays it out. */
    char menuSelection;
    /** CA-INPUT as BIVO04 lays it out; null when it holds spaces. */
    CheckIn checkIn;

    Context() {
        initialize();
    }

    /** INITIALIZE BIVCCOMM. */
    void initialize() {
        valid = false;
        program = "";
        function = "";
        screen = "";
        state = ' ';
        businessDate = 0;
        auditState = " ";
        filesHeld = false;
        nextMsgId = Cobol.spaces(6);
        clearKeys();
        clearCounters();
        clearInput();
    }

    /** INITIALIZE CA-KEYS. */
    void clearKeys() {
        resNo = 0;
        roomNo = 0;
        roomType = Cobol.spaces(3);
    }

    /** INITIALIZE CA-COUNTERS. */
    void clearCounters() {
        counterUsed = 0;
        Arrays.fill(counterFile, Cobol.spaces(8));
        Arrays.fill(counterKey, Cobol.spaces(10));
        Arrays.fill(counterValue, 0);
    }

    void setCounter(int slot, String file, String key, int value) {
        counterFile[slot] = Cobol.fit(file, 8);
        counterKey[slot] = Cobol.fit(key, 10);
        counterValue[slot] = value;
    }

    /** MOVE SPACES TO CA-INPUT. */
    void clearInput() {
        menuSelection = ' ';
        checkIn = null;
    }
}
