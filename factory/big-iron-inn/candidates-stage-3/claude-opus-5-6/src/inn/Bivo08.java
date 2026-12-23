package inn;

import java.util.ArrayList;
import java.util.List;

/** BIVO08, housekeeping sweep, F08: one step and one unit of work per floor. */
final class Bivo08 extends Prog {
    private static final int ROW_LIMIT = 9;
    private static final int BAR_SIZE = 50;
    private static final int FLOOR_ROOM_LIMIT = 99;
    private static final String WAITING = "Waiting";
    private static final String RUNNING = "In progress";
    private static final String DONE = "Done";

    /** WS-SWEEP-INPUT. */
    private static final class Input {
        String scope = " ";
        int rowCount;
        String[] floor = blankRows();
        String[] rooms = blankRows();
        String[] cleaned = blankRows();
        String[] service = blankRows();
        String[] skipped = blankRows();
        String[] state = blankRows();
        String totalRooms = "";
        String totalCleaned = "";
        String totalService = "";
        String totalSkipped = "";
        String bar = "";
        String pct = "";

        /** One text per row; rows count from 1. */
        static String[] blankRows() {
            String[] s = new String[ROW_LIMIT + 1];
            java.util.Arrays.fill(s, "");
            return s;
        }
    }

    private Input in;
    private boolean scopeError;
    private int floorLow;
    private int floorHigh;
    /** The floors in scope that have rooms, in floor order. */
    private final List<Integer> floors = new ArrayList<>();
    private int roomsInScope;
    private int roomsDone;

    // The counts of the floor in progress
    private int stepRooms;
    private int stepCleaned;
    private int stepService;
    private int stepSkipped;

    Bivo08(Task task) {
        super(task, "BIVO08", "F08", "BI08A");
    }

    @Override
    void run() {
        boolean first = firstEntry();
        ca = term.ca == null ? new CommArea() : term.ca;
        readControl();
        setContext();
        if (first) {
            ca.state = 'E';
            in = new Input();
            sendErase = true;
            sendScreen();
            throw endTask();
        }
        in = (Input) ca.input;
        switch (task.aid) {
            case "ENTER":
                checkAndRun();
                break;
            case "F3":
                ca.state = 'E';
                throw returnToMenu();
            default:
                msg("BI002E");
                sendErase = true;
                sendScreen();
                break;
        }
        throw endTask();
    }

    private void sendScreen() {
        send(buildMap());
    }

    /** SEND-PROGRESS: the task stops until the next WAIT. */
    private void sendProgress() {
        term.sendData(buildMap());
        task.stopAfterSend();
    }

    private SymMap buildMap() {
        SymMap m = new SymMap(Maps.BI08A);
        m.put("HDDATE", dateText);
        m.put("SCOPE", in.scope);
        for (int i = 1; i <= ROW_LIMIT; i++) {
            boolean used = i <= in.rowCount;
            char attr = used ? Attr.ASKIP : Attr.ASKIP_DRK;
            String n = Cob.num(i, 2);
            m.put("FLR" + n, used ? in.floor[i] : "").attr("FLR" + n, attr);
            m.put("RMS" + n, used ? in.rooms[i] : "").attr("RMS" + n, attr);
            m.put("CLN" + n, used ? in.cleaned[i] : "").attr("CLN" + n, attr);
            m.put("SRV" + n, used ? in.service[i] : "").attr("SRV" + n, attr);
            m.put("SKP" + n, used ? in.skipped[i] : "").attr("SKP" + n, attr);
            m.put("STA" + n, used ? in.state[i] : "").attr("STA" + n, attr);
        }
        m.put("TROOMS", in.totalRooms);
        m.put("TCLEAN", in.totalCleaned);
        m.put("TSERV", in.totalService);
        m.put("TSKIP", in.totalSkipped);
        m.put("BAR", in.bar);
        m.put("PCT", in.pct);
        m.attr("SCOPE", scopeError ? Attr.UNPROT_BRT_FSET : Attr.UNPROT_FSET).cursor("SCOPE");
        m.put("MSGLINE", message);
        ca.input = in;
        return m;
    }

    private void checkAndRun() {
        String scope = cleanUpper(receive(Maps.BI08A).in("SCOPE"));
        in = new Input();
        in.scope = scope;
        checkScope();
        if (!scopeError) {
            countFloors();
            if (floors.isEmpty() && !scope.equals("A")) {
                msg("BI802E", scope);
                scopeError = true;
            }
        }
        if (!scopeError) {
            if (ca.auditState == 'R') {
                msg("BI004E");
            } else if (floors.isEmpty()) {
                clearTotals();
                showTotals();
                finishSweep();
            } else {
                runSweep();
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void checkScope() {
        char c = in.scope.charAt(0);
        if (c == ' ') {
            msg("BI009E");
            scopeError = true;
        } else if (c == 'A') {
            floorLow = 1;
            floorHigh = 9;
        } else if (c >= '1' && c <= '9') {
            floorLow = c - '0';
            floorHigh = floorLow;
        } else {
            msg("BI801E");
            scopeError = true;
        }
    }

    private void countFloors() {
        int[] seen = new int[ROW_LIMIT + 1];
        for (Rec.Rom r : store.rom.from(Cob.num(floorLow * 100, 3))) {
            if (r.floor > floorHigh) {
                break;
            }
            if (r.floor >= floorLow) {
                seen[r.floor]++;
                roomsInScope++;
            }
        }
        for (int f = floorLow; f <= floorHigh; f++) {
            if (seen[f] > 0) {
                floors.add(f);
            }
        }
    }

    private void clearTotals() {
        roomsDone = 0;
        ca.sweepCleaned = 0;
        ca.sweepService = 0;
        ca.sweepSkipped = 0;
    }

    private void runSweep() {
        ca.state = 'L';
        in.rowCount = floors.size();
        for (int step = 1; step <= floors.size(); step++) {
            in.floor[step] = Cob.num(floors.get(step - 1), 1);
            in.state[step] = WAITING;
        }
        clearTotals();
        showTotals();
        sendProgress();
        for (int step = 1; step <= floors.size(); step++) {
            sweepFloor(step);
        }
        finishSweep();
        ca.state = 'E';
    }

    private void sweepFloor(int step) {
        ca.floor = floors.get(step - 1);
        in.state[step] = RUNNING;
        message = "";
        sendProgress();
        stepRooms = 0;
        stepCleaned = 0;
        stepService = 0;
        stepSkipped = 0;
        for (String key : loadFloorRooms()) {
            sweepRoom(key);
        }
        commit();
        endFloor(step);
        sendProgress();
    }

    private List<String> loadFloorRooms() {
        List<String> keys = new ArrayList<>();
        for (Rec.Rom r : store.rom.from(Cob.num(ca.floor * 100, 3))) {
            if (r.floor != ca.floor || keys.size() == FLOOR_ROOM_LIMIT) {
                break;
            }
            keys.add(r.key());
        }
        return keys;
    }

    /** BR-31 on the room as it is now. */
    private void sweepRoom(String key) {
        Rec.Rom room = store.rom.read(key);
        if (room == null) {
            return;
        }
        stepRooms++;
        if (!room.inService()) {
            stepSkipped++;
        } else if (room.occupiedBy != 0 && room.hkeep == 'C') {
            room.hkeep = 'D';
            stepService++;
            rewriteRoom(room);
        } else if (room.occupiedBy == 0 && room.hkeep == 'D') {
            room.hkeep = 'C';
            stepCleaned++;
            rewriteRoom(room);
        }
    }

    private void rewriteRoom(Rec.Rom room) {
        room.count = Cob.nextCount(room.count);
        rewrite(store.rom, room, "REWRITE-ROOM", "BIROM");
        writeAudit('S', "ROM", room.key());
    }

    private void endFloor(int step) {
        in.state[step] = DONE;
        in.rooms[step] = Cob.z9(stepRooms, 3);
        in.cleaned[step] = Cob.z9(stepCleaned, 3);
        in.service[step] = Cob.z9(stepService, 3);
        in.skipped[step] = Cob.z9(stepSkipped, 3);
        roomsDone += stepRooms;
        ca.sweepCleaned += stepCleaned;
        ca.sweepService += stepService;
        ca.sweepSkipped += stepSkipped;
        showTotals();
        msg("BI803I", Cob.num(ca.floor, 1), Integer.toString(step), Integer.toString(floors.size()));
    }

    /** Percent and bar round down and stop at full. */
    private void showTotals() {
        in.totalRooms = Cob.z9(roomsDone, 3);
        in.totalCleaned = Cob.z9(ca.sweepCleaned, 3);
        in.totalService = Cob.z9(ca.sweepService, 3);
        in.totalSkipped = Cob.z9(ca.sweepSkipped, 3);
        if (roomsInScope == 0) {
            showProgress(0, 0);
        } else if (roomsDone >= roomsInScope) {
            showProgress(100, BAR_SIZE);
        } else {
            showProgress(roomsDone * 100 / roomsInScope, roomsDone * BAR_SIZE / roomsInScope);
        }
    }

    private void showProgress(int percent, int length) {
        in.bar = "#".repeat(length) + ".".repeat(BAR_SIZE - length);
        in.pct = Cob.z9(percent, 3) + "%";
    }

    private void finishSweep() {
        showProgress(100, BAR_SIZE);
        msg("BI804I", Integer.toString(roomsDone), Integer.toString(ca.sweepCleaned),
                Integer.toString(ca.sweepService));
    }
}
