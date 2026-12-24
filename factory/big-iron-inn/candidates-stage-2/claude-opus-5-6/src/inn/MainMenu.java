package inn;

/** Program BIVO00: main menu F00, screen BI00A. */
final class MainMenu extends Program {
    /** MI-SELECTION, kept in CA-INPUT. */
    private String selection = " ";
    private boolean selectionWrong;

    MainMenu(Task task, CommArea commArea) {
        super(task, commArea, "00");
    }

    @Override
    void run() {
        readControl();
        if (freshSession() || !ca.program.equals(programId)) {
            startMenu();
        } else {
            selection = ca.input instanceof String s ? s : " ";
            setContext("BI00A");
            ca.state = CommArea.ENTRY;
            switch (aid) {
                case "ENTER":
                    selectFunction();
                    break;
                case "F3":
                    endSession();
                    break;
                default:
                    show("BI002E");
                    sendErase = true;
                    sendMenu();
                    break;
            }
        }
        endTask();
    }

    /** First display: a fresh context, and the message a function may have left. */
    private void startMenu() {
        if (ca.valid && !Cobol.isBlank(ca.nextMsgId)) {
            show(ca.nextMsgId);
        }
        newCommArea();
        setContext("BI00A");
        ca.state = CommArea.ENTRY;
        sendErase = true;
        sendMenu();
    }

    private void selectFunction() {
        MapData in = terminal.receive(ScreenMap.BI00A);
        selection = in == null ? " " : in.clean("MENUSEL");
        char digit = selection.charAt(0);
        if (digit >= '1' && digit <= '8') {
            ca.initKeys();
            ca.initCounters();
            ca.initLink();
            ca.initPaging();
            ca.input = null;
            ca.nextMsgId = "";
            xctl("BIVO0" + digit);
        }
        show("BI001E");
        selectionWrong = true;
        sendErase = false;
        sendMenu();
    }

    /** F3: BI003I alone on a cleared screen, and no next transaction. */
    private void endSession() {
        show("BI003I");
        terminal.sendText(Cobol.trimRight(message));
        throw new Task.Return(null, null);
    }

    private void sendMenu() {
        MapData out = new MapData(ScreenMap.BI00A);
        out.set("HDDATE", headerDate);
        out.set("MENUSEL", selection);
        out.set("MSGLINE", message);
        out.attribute(selectionWrong ? Attr.UNPROT_BRT_FSET : Attr.UNPROT_FSET, "MENUSEL");
        out.cursor("MENUSEL");
        ca.input = selection;
        send(out);
    }
}
