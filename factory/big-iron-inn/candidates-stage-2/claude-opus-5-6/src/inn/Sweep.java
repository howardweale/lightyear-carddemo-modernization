package inn;

import java.util.ArrayList;
import java.util.List;

/** Program BIVO08: housekeeping sweep F08, screen BI08A. The run after Enter is conversational. */
final class Sweep extends Program {
    private static final int ROW_LIMIT = 9;
    private static final int BAR_SIZE = 50;
    private static final int MAX_FLOOR_ROOMS = 99;

    private static final class Row {
        String floor = "";
        String rooms = "";
        String cleaned = "";
        String service = "";
        String skipped = "";
        String state = "";
    }

    /** WS-SWEEP-INPUT, kept in CA-INPUT. */
    private static final class Input {
        String scope = " ";
        final List<Row> rows = new ArrayList<>();
        String totalRooms = "";
        String totalCleaned = "";
        String totalService = "";
        String totalSkipped = "";
        String bar = "";
        String percent = "";
    }

    private Input sw = new Input();
    private boolean scopeWrong;

    private int floorLow;
    private int floorHigh;
    /** WS-FLOOR-TABLE: the floors in scope that have rooms. */
    private final List<Integer> floors = new ArrayList<>();
    private int roomsInScope;
    private int roomsDone;

    Sweep(Task task, CommArea commArea) {
        super(task, commArea, "08");
    }

    @Override
    void run() {
        readControl();
        if (freshSession() || !ca.program.equals(programId)) {
            if (freshSession()) {
                newCommArea();
            }
            setContext("BI08A");
            ca.state = CommArea.ENTRY;
            sendErase = true;
            sendScreen();
        } else {
            if (ca.input instanceof Input kept) {
                sw = kept;
            }
            setContext("BI08A");
            switch (aid) {
                case "ENTER":
                    checkAndRun();
                    break;
                case "F3":
                    ca.input = null;
                    ca.nextMsgId = "";
                    ca.state = CommArea.ENTRY;
                    xctl("BIVO00");
                    break;
                default:
                    show("BI002E");
                    sendErase = true;
                    sendScreen();
                    break;
            }
        }
        endTask();
    }

    // Screen --------------------------------------------------------------------------------

    private MapData buildMap() {
        MapData out = new MapData(ScreenMap.BI08A);
        out.set("HDDATE", headerDate);
        out.set("SCOPE", sw.scope);
        for (int i = 1; i <= ROW_LIMIT; i++) {
            boolean used = i <= sw.rows.size();
            Row row = used ? sw.rows.get(i - 1) : new Row();
            out.set("FLR" + i, row.floor);
            out.set("RMS" + i, row.rooms);
            out.set("CLN" + i, row.cleaned);
            out.set("SRV" + i, row.service);
            out.set("SKP" + i, row.skipped);
            out.set("STA" + i, row.state);
            out.attribute(used ? Attr.ASKIP : Attr.ASKIP_DRK, "FLR" + i, "RMS" + i, "CLN" + i,
                    "SRV" + i, "SKP" + i, "STA" + i);
        }
        out.set("TROOMS", sw.totalRooms);
        out.set("TCLEAN", sw.totalCleaned);
        out.set("TSERV", sw.totalService);
        out.set("TSKIP", sw.totalSkipped);
        out.set("BAR", sw.bar);
        out.set("PCT", sw.percent);
        out.attribute(scopeWrong ? Attr.UNPROT_BRT_FSET : Attr.UNPROT_FSET, "SCOPE");
        out.cursor("SCOPE");
        out.set("MSGLINE", message);
        ca.input = sw;
        return out;
    }

    private void sendScreen() {
        send(buildMap());
    }

    /** SEND MAP DATAONLY WAIT: a step of the run. */
    private void sendProgress() {
        terminal.sendDataOnly(buildMap());
        task.pause();
    }

    // Enter ---------------------------------------------------------------------------------

    private void refuseScope(String id, String... values) {
        show(id, values);
        scopeWrong = true;
    }

    private void checkAndRun() {
        MapData map = terminal.receive(ScreenMap.BI08A);
        String scope = map == null ? " " : Cobol.upper(map.clean("SCOPE"));
        // CLEAR-RESULTS: everything below the scope goes blank
        sw = new Input();
        sw.scope = scope;
        checkScope();
        if (!scopeWrong) {
            countFloors();
            if (floors.isEmpty() && !sw.scope.equals("A")) {
                refuseScope("BI802E", sw.scope);
            }
        }
        if (!scopeWrong) {
            if (ca.auditRunning()) {
                show("BI004E");
            } else if (floors.isEmpty()) {
                startTotals();
                finishSweep();
            } else {
                runSweep();
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void checkScope() {
        char c = sw.scope.charAt(0);
        if (c == ' ') {
            refuseScope("BI009E");
        } else if (c == 'A') {
            floorLow = 1;
            floorHigh = 9;
        } else if (c >= '1' && c <= '9') {
            floorLow = c - '0';
            floorHigh = floorLow;
        } else {
            refuseScope("BI801E");
        }
    }

    private void countFloors() {
        int[] seen = new int[ROW_LIMIT + 1];
        Ksds.Browse<Rec.Rom> browse = region.rom.startBrowse(Cobol.digits(floorLow * 100, 3));
        Rec.Rom rom = browse == null ? null : browse.next();
        while (rom != null && rom.floor <= floorHigh) {
            if (rom.floor >= floorLow) {
                seen[rom.floor]++;
                roomsInScope++;
            }
            rom = browse.next();
        }
        for (int floor = floorLow; floor <= floorHigh; floor++) {
            if (seen[floor] > 0) {
                floors.add(floor);
            }
        }
    }

    // The run -------------------------------------------------------------------------------

    private void startTotals() {
        roomsDone = 0;
        ca.sweepCleaned = 0;
        ca.sweepService = 0;
        ca.sweepSkipped = 0;
        showTotals();
    }

    private void runSweep() {
        ca.state = CommArea.LOOP;
        for (int floor : floors) {
            Row row = new Row();
            row.floor = Cobol.digits(floor, 1);
            row.state = "Waiting";
            sw.rows.add(row);
        }
        startTotals();
        sendProgress();
        for (int step = 1; step <= floors.size(); step++) {
            sweepFloor(step);
        }
        finishSweep();
        ca.state = CommArea.ENTRY;
    }

    /** One floor, one unit of work. */
    private void sweepFloor(int step) {
        Row row = sw.rows.get(step - 1);
        ca.floor = floors.get(step - 1);
        row.state = "In progress";
        message = "";
        sendProgress();

        int rooms = 0;
        int cleaned = 0;
        int service = 0;
        int skipped = 0;
        for (String key : loadFloorRooms()) {
            Rec.Rom rom = work.readForUpdate(region.rom, key);
            if (rom == null) {
                continue;
            }
            rooms++;
            boolean vacant = rom.occupiedBy == 0;
            if (!rom.inService()) {
                skipped++;
                work.unlock(region.rom, key);
            } else if (!vacant && rom.hkeep == 'C') {
                rom.hkeep = 'D';
                service++;
                rewriteRoom(rom);
            } else if (vacant && rom.hkeep == 'D') {
                rom.hkeep = 'C';
                cleaned++;
                rewriteRoom(rom);
            } else {
                work.unlock(region.rom, key);
            }
        }
        work.commit();

        row.state = "Done";
        row.rooms = count(rooms);
        row.cleaned = count(cleaned);
        row.service = count(service);
        row.skipped = count(skipped);
        roomsDone += rooms;
        ca.sweepCleaned += cleaned;
        ca.sweepService += service;
        ca.sweepSkipped += skipped;
        showTotals();
        show("BI803I", Cobol.digits(ca.floor, 1), Integer.toString(step),
                Integer.toString(floors.size()));
        sendProgress();
    }

    /** The room numbers of the floor in progress; the browse ends before any update. */
    private List<String> loadFloorRooms() {
        List<String> keys = new ArrayList<>();
        Ksds.Browse<Rec.Rom> browse = region.rom.startBrowse(Cobol.digits(ca.floor * 100, 3));
        Rec.Rom rom = browse == null ? null : browse.next();
        while (rom != null && rom.floor == ca.floor && keys.size() < MAX_FLOOR_ROOMS) {
            keys.add(rom.key());
            rom = browse.next();
        }
        return keys;
    }

    private void rewriteRoom(Rec.Rom rom) {
        rom.changeCount = Cobol.nextCount(rom.changeCount);
        work.rewrite(region.rom, rom);
        audit('S', "ROM", rom.key());
    }

    private static String count(int value) {
        return Cobol.edit("ZZ9", value);
    }

    private void showTotals() {
        sw.totalRooms = count(roomsDone);
        sw.totalCleaned = count(ca.sweepCleaned);
        sw.totalService = count(ca.sweepService);
        sw.totalSkipped = count(ca.sweepSkipped);
        if (roomsInScope == 0) {
            showProgress(0, 0);
        } else if (roomsDone >= roomsInScope) {
            showProgress(100, BAR_SIZE);
        } else {
            showProgress(roomsDone * 100 / roomsInScope, roomsDone * BAR_SIZE / roomsInScope);
        }
    }

    private void showProgress(int percent, int length) {
        sw.bar = "#".repeat(length) + ".".repeat(BAR_SIZE - length);
        sw.percent = count(percent) + "%";
    }

    private void finishSweep() {
        showProgress(100, BAR_SIZE);
        show("BI804I", Cobol.trim(count(roomsDone)), Cobol.trim(count(ca.sweepCleaned)),
                Cobol.trim(count(ca.sweepService)));
    }
}
