package inn;

/** BIVO00, the main menu F00. */
final class Bivo00 extends Prog {
    /** WS-MENU-INPUT. */
    private static final class Input {
        String selection = " ";
    }

    private Input in;
    private boolean selectionWrong;

    Bivo00(Task task) {
        super(task, "BIVO00", "F00", "BI00A");
    }

    @Override
    void run() {
        boolean first = firstEntry();
        ca = term.ca == null ? new CommArea() : term.ca;
        readControl();
        if (first) {
            startMenu();
        } else {
            in = (Input) ca.input;
            setContext();
            ca.state = 'E';
            switch (task.aid) {
                case "ENTER":
                    selectFunction();
                    break;
                case "F3":
                    endSession();
                    break;
                default:
                    msg("BI002E");
                    sendErase = true;
                    sendMenu();
                    break;
            }
        }
        throw endTask();
    }

    private void startMenu() {
        if (!Cob.blank(ca.nextMsgId)) {
            msg(ca.nextMsgId);
        }
        ca = new CommArea();
        setContext();
        ca.state = 'E';
        in = new Input();
        sendErase = true;
        sendMenu();
    }

    private void selectFunction() {
        in.selection = clean(receive(Maps.BI00A).in("MENUSEL"));
        char c = in.selection.charAt(0);
        if (c >= '1' && c <= '8') {
            ca.clearKeys();
            ca.clearCounters();
            ca.clearLink();
            ca.clearPaging();
            ca.input = null;
            ca.nextMsgId = "";
            throw xctl("BIVO0" + c);
        }
        msg("BI001E");
        selectionWrong = true;
        sendErase = false;
        sendMenu();
    }

    private void endSession() {
        msg("BI003I");
        term.sendText(Cob.rtrim(message));
        throw new Task.Return(null);
    }

    private void sendMenu() {
        SymMap m = new SymMap(Maps.BI00A);
        m.put("HDDATE", dateText);
        m.put("MENUSEL", in.selection);
        m.put("MSGLINE", message);
        m.attr("MENUSEL", selectionWrong ? Attr.UNPROT_BRT_FSET : Attr.UNPROT_FSET);
        m.cursor("MENUSEL");
        ca.input = in;
        send(m);
    }
}
