package inn;

/** BIVO00: main menu F00, transaction BV00, screen BI00A. */
final class MenuProgram extends OnlineProgram {
    static final String PROGRAM = "BIVO00";

    private char selection = ' ';

    MenuProgram(Cics.Task task) {
        super(task, PROGRAM, "F00", "BI00A");
    }

    void run() {
        acceptContext();
        readControl();
        if (isFirstEntry()) {
            startMenu();
        } else {
            selection = ca.menuSelection;
            setContext();
            switch (task.aid) {
                case "ENTER" -> selectFunction();
                case "F3" -> endSession();
                default -> rejectKey();
            }
        }
        throw new Cics.Return("BV00", ca);
    }

    /** First display; a message that a function left in the context shows at once. */
    private void startMenu() {
        if (ca.valid && !Cobol.isSpaces(ca.nextMsgId)) {
            formatMessage(ca.nextMsgId);
        }
        showFreshMenu();
    }

    /**
     * A fresh context and an empty selection. CHECK-FILES has nothing to find: the
     * seven files in memory are always enabled, open and updatable.
     */
    private void showFreshMenu() {
        ca.initialize();
        ca.valid = true;
        setContext();
        ca.filesHeld = false;
        selection = ' ';
        sendMenu(false, true);
    }

    private void setContext() {
        setOwner();
        ca.state = Context.STATE_ENTRY;
    }

    private void selectFunction() {
        selection = blanked(terminal.receive("MENUSEL")).charAt(0);
        if (selection < '1' || selection > '8') {
            formatMessage("BI001E");
            sendMenu(true, false);
        } else if (selection == '4') {
            startCheckIn();
        } else {
            // Stage 1 rule of the contract for the functions not translated yet.
            showMessage("NOT IN THIS STAGE");
            showFreshMenu();
        }
    }

    /** START-FUNCTION; BIVO04 finds another owner and shows its first screen. */
    private void startCheckIn() {
        ca.clearKeys();
        ca.clearCounters();
        ca.clearInput();
        ca.nextMsgId = Cobol.spaces(6);
        throw new Cics.Xctl(CheckInProgram.PROGRAM, ca);
    }

    /** F3: BI003I alone on a cleared screen, and no next transaction. */
    private void endSession() {
        formatMessage("BI003I");
        terminal.sendText(Cobol.trimRight(message));
        throw new Cics.Return(null, null);
    }

    /** The last selection comes back from the context area, not from the screen. */
    private void rejectKey() {
        formatMessage("BI002E");
        sendMenu(false, true);
    }

    private void sendMenu(boolean wrong, boolean erase) {
        SymbolicMap out = new SymbolicMap();
        out.value("HDDATE", dateText);
        out.value("MENUSEL", String.valueOf(selection));
        out.value("MSGLINE", message);
        out.attribute("MENUSEL", wrong ? Attr.UNPROT_BRT_FSET : Attr.UNPROT_FSET);
        out.cursor("MENUSEL");
        ca.menuSelection = selection;
        terminal.sendMap(ScreenMap.BI00A, out, erase);
    }
}
