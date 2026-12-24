package inn;

/** BIVCCOMM, the context area a terminal keeps between two keys. */
final class CommArea {
    // CA-HEADER
    String program = "";
    String function = "";
    String screen = "";
    /** E entry, C confirm, D delete, L loop. */
    char state = ' ';
    char action = ' ';
    int businessDate;
    char auditState = ' ';
    char fileHold = ' ';
    String nextMsgId = "";

    // CA-KEYS
    int resNo;
    int guestNo;
    int roomNo;
    String roomType = "   ";
    String chargeCode = "    ";
    int folioSeq;
    int floor;

    // CA-COUNTERS
    int counterUsed;
    String[] cntFile = {"", "", "", ""};
    String[] cntKey = {"", "", "", ""};
    int[] cntValue = new int[4];

    // CA-LINK
    String returnFunction = "";
    int returnPage;
    String returnInput = "";
    String linkType = "   ";
    int linkArrival;
    int linkDeparture;
    int linkGuests;
    char linkAction = ' ';
    String linkMsgId = "";

    // CA-PAGING
    int pageNo;
    char pageEdge = ' ';
    String pagePath = "";
    int sweepSkipped;
    int sweepService;
    int sweepCleaned;

    /** CA-INPUT, in the layout of the program that owns the area. */
    Object input;

    void clearKeys() {
        resNo = 0;
        guestNo = 0;
        roomNo = 0;
        roomType = "   ";
        chargeCode = "    ";
        folioSeq = 0;
        floor = 0;
    }

    void clearCounters() {
        counterUsed = 0;
        for (int i = 0; i < 4; i++) {
            cntFile[i] = "";
            cntKey[i] = "";
            cntValue[i] = 0;
        }
    }

    void clearLink() {
        returnFunction = "";
        returnPage = 0;
        returnInput = "";
        linkType = "   ";
        linkArrival = 0;
        linkDeparture = 0;
        linkGuests = 0;
        linkAction = ' ';
        linkMsgId = "";
    }

    void clearPaging() {
        pageNo = 0;
        pageEdge = ' ';
        pagePath = "";
        sweepSkipped = 0;
        sweepService = 0;
        sweepCleaned = 0;
    }

    /** Keeps the change count of a record under slot 1 to 4. */
    void keepCounter(int slot, String file, String key, int value) {
        cntFile[slot - 1] = file;
        cntKey[slot - 1] = key;
        cntValue[slot - 1] = value;
    }

    int counter(int slot) {
        return cntValue[slot - 1];
    }
}
