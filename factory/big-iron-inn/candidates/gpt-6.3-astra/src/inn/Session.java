package inn;

import static inn.Edit.message;

/** BIVO00 and the transaction owner of a single terminal. */
final class Session {
    private final Store store;
    private final String id;
    private Screen terminal;
    private String selection = "";
    private CheckIn checkIn;

    Session(Store store, String id) {
        this.store = store;
        this.id = id;
    }

    boolean type(int row, int col, String text) {
        return terminal.type(row, col, text);
    }

    Screen run(String key) {
        String transaction = checkIn == null ? "BV00" : "BV04";
        try {
            Store.Control control = store.readControl();
            if (checkIn == null) {
                terminal = menu(control, key);
            } else if (key.equals("F3")) {
                checkIn = null;
                selection = "";
                terminal = menu(store.readControl(), null);
            } else {
                terminal = checkIn.key(control, terminal, key);
            }
        } catch (Failure failure) {
            String owner = checkIn == null ? "00" : "04";
            terminal = failure.report("BIVO" + owner, "F" + owner, transaction, id);
        }
        return terminal;
    }

    private Screen menu(Store.Control control, String key) {
        String date = control.displayDate();
        if (key == null) {
            return Screen.menu(date, "", "");
        }
        if (key.equals("F3")) {
            return Screen.text(message("BI003I"));
        }
        if (!key.equals("ENTER")) {
            return Screen.menu(date, selection, message("BI002E"));
        }

        selection = terminal.receive(Screen.Field.SELECTION);
        if ("4".equals(selection)) {
            checkIn = new CheckIn(store, id);
            return checkIn.start(store.readControl());
        }
        if ("1235678".contains(selection)) {
            selection = "";
            return Screen.menu(date, selection, "NOT IN THIS STAGE");
        }
        return Screen.menu(date, selection, message("BI001E"));
    }
}
