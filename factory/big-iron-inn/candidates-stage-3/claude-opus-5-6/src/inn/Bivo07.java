package inn;

/** BIVO07, rooms (BI07A) and room types (BI07B), F07. */
final class Bivo07 extends Prog {
    private static final int SLOT = 1;
    private static final int NIGHT_LIMIT = 380;
    private static final String ROOM_SCREEN = "BI07A";
    private static final String TYPE_SCREEN = "BI07B";

    /** WS-ROOM-INPUT. */
    private static final class RoomInput {
        String action = " ";
        String roomno = Cob.spaces(3);
        String type = Cob.spaces(3);
        String status = " ";
        String hkeep = " ";
        String tdesc = "";
        String floor = "";
        String occup = "";
        String sentType = Cob.spaces(3);
        String sentStatus = " ";
        String sentHkeep = " ";
        int shownRoomno;
    }

    /** WS-TYPE-INPUT. */
    private static final class TypeInput {
        String action = " ";
        String code = Cob.spaces(3);
        String desc = Cob.spaces(30);
        String beds = " ";
        String maxocc = " ";
        String rate = Cob.spaces(9);
        String rooms = "";
        String inserv = "";
        String sentDesc = Cob.spaces(30);
        String sentBeds = " ";
        String sentMaxocc = " ";
        String sentRate = Cob.spaces(9);
        String shownCode = Cob.spaces(3);
    }

    private RoomInput rm;
    private TypeInput rt;
    /** WS-ERROR-FIELD: space, A, K, T, S, H, D, B, M or R. */
    private char error = ' ';

    /** The room as read, WS-OLD-* and WS-READ-COUNT. */
    private Rec.Rom room;
    /** BIRTY-REC as read; null when the type is gone. */
    private Rec.Rty rty;
    private int roomNo;

    private String newDesc;
    private int newBeds;
    private int newMaxocc = 9;
    private long newRate;

    private int rooms;
    private int inService;
    private int reserved;
    private int larger;
    /** The first overbooked night as YYYY-MM-DD, or null. */
    private String overbookNight;

    Bivo07(Task task) {
        super(task, "BIVO07", "F07", ROOM_SCREEN);
    }

    /** The screen in the context area stays, since this program has two. */
    @Override
    void setContext() {
        String screen = ca.screen;
        super.setContext();
        ca.screen = screen;
    }

    @Override
    void run() {
        boolean first = firstEntry();
        ca = term.ca == null ? new CommArea() : term.ca;
        readControl();
        if (first) {
            ca.screen = ROOM_SCREEN;
            setContext();
            clearScreen();
            throw endTask();
        }
        if (onTypes()) {
            rt = (TypeInput) ca.input;
        } else {
            rm = (RoomInput) ca.input;
        }
        setContext();
        boolean confirm = ca.state == 'C' || ca.state == 'D';
        String aid = task.aid;
        if (aid.equals("F3")) {
            ca.state = 'E';
            throw returnToMenu();
        } else if (aid.equals("F10")) {
            if (confirm) {
                confirmUpdate();
            } else {
                receiveScreen();
                msg("BI019E");
            }
            sendErase = false;
            sendScreen();
        } else if (aid.equals("F12")) {
            if (confirm) {
                ca.state = 'E';
                sendErase = false;
                sendScreen();
            } else {
                clearScreen();
            }
        } else if (aid.equals("ENTER") && !confirm) {
            receiveScreen();
            ca.clearCounters();
            if (onTypes()) {
                checkTypeEntries();
            } else {
                checkRoomEntries();
            }
            sendErase = false;
            sendScreen();
        } else if (aid.equals("F4") && !confirm) {
            ca.screen = onTypes() ? ROOM_SCREEN : TYPE_SCREEN;
            clearScreen();
        } else {
            msg("BI002E");
            sendErase = true;
            sendScreen();
        }
        throw endTask();
    }

    private boolean onTypes() {
        return ca.screen.equals(TYPE_SCREEN);
    }

    private void clearScreen() {
        rm = new RoomInput();
        rt = new TypeInput();
        ca.state = 'E';
        ca.roomNo = 0;
        ca.roomType = "   ";
        ca.clearCounters();
        sendErase = true;
        sendScreen();
    }

    private void receiveScreen() {
        if (onTypes()) {
            SymMap m = receive(Maps.BI07B);
            rt.action = cleanUpper(m.in("BACTION"));
            rt.code = Cob.pad(Cob.ltrim(cleanUpper(m.in("BCODE"))), 3);
            rt.desc = Cob.pad(Cob.ltrim(clean(m.in("BDESC"))), 30);
            rt.beds = clean(m.in("BBEDS"));
            rt.maxocc = clean(m.in("BMAXOCC"));
            rt.rate = clean(m.in("BRATE"));
        } else {
            SymMap m = receive(Maps.BI07A);
            rm.action = cleanUpper(m.in("AACTION"));
            rm.roomno = clean(m.in("AROOMNO"));
            rm.type = Cob.pad(Cob.ltrim(cleanUpper(m.in("ATYPE"))), 3);
            rm.status = cleanUpper(m.in("ASTATUS"));
            rm.hkeep = cleanUpper(m.in("AHKEEP"));
        }
    }

    private void sendScreen() {
        if (onTypes()) {
            sendTypeScreen();
        } else {
            sendRoomScreen();
        }
    }

    private void sendRoomScreen() {
        SymMap m = new SymMap(Maps.BI07A);
        m.put("ADATE", dateText);
        m.put("AACTION", rm.action);
        m.put("AROOMNO", rm.roomno);
        m.put("ATYPE", rm.type);
        m.put("ATDESC", rm.tdesc);
        m.put("AFLOOR", rm.floor);
        m.put("ASTATUS", rm.status);
        m.put("AHKEEP", rm.hkeep);
        m.put("AOCCUP", rm.occup);
        setAttributes(m, "AKTSH", "AACTION", "AROOMNO", "ATYPE", "ASTATUS", "AHKEEP");
        m.put("AMSG", message);
        rm.sentType = rm.type;
        rm.sentStatus = rm.status;
        rm.sentHkeep = rm.hkeep;
        ca.input = rm;
        send(m);
    }

    private void sendTypeScreen() {
        SymMap m = new SymMap(Maps.BI07B);
        m.put("BDATE", dateText);
        m.put("BACTION", rt.action);
        m.put("BCODE", rt.code);
        m.put("BDESC", rt.desc);
        m.put("BBEDS", rt.beds);
        m.put("BMAXOCC", rt.maxocc);
        m.put("BRATE", rt.rate);
        m.put("BROOMS", rt.rooms);
        m.put("BINSERV", rt.inserv);
        setAttributes(m, "AKDBMR", "BACTION", "BCODE", "BDESC", "BBEDS", "BMAXOCC", "BRATE");
        m.put("BMSG", message);
        rt.sentDesc = rt.desc;
        rt.sentBeds = rt.beds;
        rt.sentMaxocc = rt.maxocc;
        rt.sentRate = rt.rate;
        ca.input = rt;
        send(m);
    }

    /** codes holds the error letter of each input field. */
    private void setAttributes(SymMap m, String codes, String... inputs) {
        boolean confirm = ca.state == 'C' || ca.state == 'D';
        for (String f : inputs) {
            m.attr(f, confirm ? Attr.ASKIP_FSET : Attr.UNPROT_FSET);
        }
        int wrong = codes.indexOf(error);
        if (wrong >= 0) {
            m.attr(inputs[wrong], Attr.UNPROT_BRT_FSET).cursor(inputs[wrong]);
        } else {
            m.cursor(inputs[0]);
        }
    }

    private void fail(char field, String id, String... values) {
        msg(id, values);
        error = field;
    }

    private void enterConfirm(char action) {
        ca.action = action;
        if (action == 'D') {
            ca.state = 'D';
            msg("BI018W");
        } else {
            ca.state = 'C';
            msg("BI017I");
        }
    }

    private static boolean badAction(String action) {
        return "ACDI".indexOf(action.charAt(0)) < 0;
    }

    // Enter on BI07A

    private void checkRoomEntries() {
        if (badAction(rm.action)) {
            fail('A', "BI016E");
            return;
        }
        if (Cob.blank(rm.roomno)) {
            fail('K', "BI009E");
            return;
        }
        rm.roomno = Cob.pad(Cob.trim(rm.roomno), 3);
        if (!Cob.digits(rm.roomno) || rm.roomno.charAt(0) == '0' || rm.roomno.endsWith("00")) {
            fail('K', "BI702E");
            return;
        }
        roomNo = Integer.parseInt(rm.roomno);
        room = store.rom.read(rm.roomno);
        if (rm.action.equals("A")) {
            checkRoomAdd();
        } else if (room == null) {
            clearRoom();
            fail('K', "BI704E");
        } else if (rm.action.equals("C")) {
            checkRoomChange();
        } else if (rm.action.equals("D")) {
            checkRoomDelete();
        } else {
            showRoom();
        }
    }

    private void checkRoomAdd() {
        rm.tdesc = "";
        rm.occup = "";
        rm.floor = rm.roomno.substring(0, 1);
        rm.shownRoomno = roomNo;
        if (rm.status.equals(" ")) {
            rm.status = "S";
        }
        if (rm.hkeep.equals(" ")) {
            rm.hkeep = "C";
        }
        if (room != null) {
            fail('K', "BI703E", rm.roomno);
        } else if (Cob.blank(rm.type)) {
            fail('T', "BI009E");
        } else {
            checkRoomFields();
        }
        if (error == ' ') {
            enterConfirm('A');
        }
    }

    private void checkRoomFields() {
        rty = store.rty.read(rm.type);
        rm.tdesc = rty == null ? "" : rty.desc;
        if (rty == null) {
            fail('T', "BI013E");
        } else if (!rm.status.equals("S") && !rm.status.equals("O")) {
            fail('S', "BI705E");
        } else if (!rm.hkeep.equals("C") && !rm.hkeep.equals("D")) {
            fail('H', "BI706E");
        }
    }

    private void checkRoomChange() {
        mergeRoomInput();
        showRoomDerived();
        checkRoomFields();
        if (error == ' ') {
            testRoomChangeRules();
        }
        if (error != ' ') {
            return;
        }
        if (rm.type.equals(room.type) && rm.status.charAt(0) == room.status
                && rm.hkeep.charAt(0) == room.hkeep) {
            msg("BI007I");
        } else {
            keepRoomCounter();
            enterConfirm('C');
        }
    }

    /** Blank fields, and fields left over from another room, take the values on file. */
    private void mergeRoomInput() {
        boolean other = roomNo != rm.shownRoomno;
        if (Cob.blank(rm.type) || other && rm.type.equals(rm.sentType)) {
            rm.type = room.type;
        }
        if (rm.status.equals(" ") || other && rm.status.equals(rm.sentStatus)) {
            rm.status = String.valueOf(room.status);
        }
        if (rm.hkeep.equals(" ") || other && rm.hkeep.equals(rm.sentHkeep)) {
            rm.hkeep = String.valueOf(room.hkeep);
        }
        rm.shownRoomno = roomNo;
    }

    private void testRoomChangeRules() {
        char field = ' ';
        if (rm.status.equals("O") && room.status == 'S') {
            field = 'S';
        } else if (!rm.type.equals(room.type)) {
            field = 'T';
        }
        if (field == ' ') {
            return;
        }
        if (room.occupiedBy != 0) {
            fail(field, "BI707E", rm.roomno);
        } else if (room.status == 'S') {
            checkOverbooking(room.type);
            if (overbookNight != null) {
                fail(field, "BI708E", room.type, overbookNight);
            }
        }
    }

    private void checkRoomDelete() {
        showRoom();
        testRoomDeleteRules();
        if (error == ' ') {
            keepRoomCounter();
            enterConfirm('D');
        } else {
            clearRoom();
        }
    }

    private void testRoomDeleteRules() {
        if (room.occupiedBy != 0) {
            fail('K', "BI707E", rm.roomno);
        } else if (roomIsReserved()) {
            fail('K', "BI709E", rm.roomno);
        } else if (room.status == 'S') {
            checkOverbooking(room.type);
            if (overbookNight != null) {
                fail('K', "BI708E", room.type, overbookNight);
            }
        }
    }

    private void showRoom() {
        rm.type = room.type;
        rm.status = String.valueOf(room.status);
        rm.hkeep = String.valueOf(room.hkeep);
        rm.shownRoomno = roomNo;
        showRoomDerived();
        rty = store.rty.read(rm.type);
        rm.tdesc = rty == null ? "" : rty.desc;
    }

    private void showRoomDerived() {
        rm.floor = rm.roomno.substring(0, 1);
        rm.occup = room.occupiedBy == 0 ? "" : Cob.num(room.occupiedBy, 7);
    }

    private void keepRoomCounter() {
        ca.roomNo = roomNo;
        ca.keepCounter(SLOT, "BIROM", rm.roomno, room.count);
        ca.counterUsed = 1;
    }

    private void clearRoom() {
        rm.type = Cob.spaces(3);
        rm.status = " ";
        rm.hkeep = " ";
        rm.tdesc = "";
        rm.floor = "";
        rm.occup = "";
        rm.shownRoomno = 0;
        ca.roomNo = 0;
        ca.clearCounters();
    }

    // Enter on BI07B

    private void checkTypeEntries() {
        if (badAction(rt.action)) {
            fail('A', "BI016E");
            return;
        }
        if (Cob.blank(rt.code)) {
            fail('K', "BI009E");
            return;
        }
        for (int i = 0; i < 3; i++) {
            char c = rt.code.charAt(i);
            if (c < 'A' || c > 'Z') {
                fail('K', "BI710E");
                return;
            }
        }
        rty = store.rty.read(rt.code);
        if (rt.action.equals("A")) {
            checkTypeAdd();
        } else if (rty == null) {
            clearType();
            fail('K', "BI013E");
        } else if (rt.action.equals("C")) {
            checkTypeChange();
        } else if (rt.action.equals("D")) {
            checkTypeDelete();
        } else {
            showType();
        }
    }

    private void checkTypeAdd() {
        rt.shownCode = rt.code;
        rooms = 0;
        inService = 0;
        showTypeCounts();
        if (rty != null) {
            fail('K', "BI711E", rt.code);
        } else {
            checkTypeFields();
        }
        if (error == ' ') {
            enterConfirm('A');
        }
    }

    private void checkTypeFields() {
        char beds = rt.beds.charAt(0);
        char maxocc = rt.maxocc.charAt(0);
        if (Cob.blank(rt.desc)) {
            fail('D', "BI009E");
        } else if (beds == ' ') {
            fail('B', "BI009E");
        } else if (beds < '0' || beds > '9') {
            fail('B', "BI025E");
        } else if (beds < '1' || beds > '4') {
            fail('B', "BI712E");
        } else if (maxocc == ' ') {
            fail('M', "BI009E");
        } else if (maxocc < '0' || maxocc > '9') {
            fail('M', "BI025E");
        } else if (maxocc < beds || maxocc > '6') {
            fail('M', "BI712E");
        } else {
            checkRate();
        }
    }

    private void checkRate() {
        ed.signAllowed = false;
        ed.checkAmount(rt.rate);
        if (ed.rc == Edit.EMPTY) {
            fail('R', "BI009E");
        } else if (!ed.ok()) {
            message = ed.msgLine;
            error = 'R';
        } else if (ed.amount < 100 || ed.amount > 999999) {
            fail('R', "BI713E");
        } else {
            newRate = ed.amount;
            newDesc = rt.desc;
            newBeds = rt.beds.charAt(0) - '0';
            newMaxocc = rt.maxocc.charAt(0) - '0';
            showRate(newRate);
        }
    }

    /** EDIT-RATE: the rate in its screen form, such as 92.00. */
    private void showRate(long rate) {
        rt.rate = Cob.pad(ed.editAmount(rate), 9);
    }

    private void checkTypeChange() {
        mergeTypeInput();
        countTypeRooms(rt.code);
        showTypeCounts();
        checkTypeFields();
        if (error == ' ' && newMaxocc < rty.maxocc) {
            countAllTypeReservations();
            if (larger > 0) {
                fail('M', "BI723E");
            }
        }
        if (error != ' ') {
            return;
        }
        if (newDesc.equals(rty.desc) && newBeds == rty.beds && newMaxocc == rty.maxocc
                && newRate == rty.rate) {
            msg("BI007I");
        } else {
            keepTypeCounter();
            enterConfirm('C');
        }
    }

    private void mergeTypeInput() {
        boolean other = !rt.code.equals(rt.shownCode);
        if (Cob.blank(rt.desc) || other && rt.desc.equals(rt.sentDesc)) {
            rt.desc = rty.desc;
        }
        if (rt.beds.equals(" ") || other && rt.beds.equals(rt.sentBeds)) {
            rt.beds = Cob.num(rty.beds, 1);
        }
        if (rt.maxocc.equals(" ") || other && rt.maxocc.equals(rt.sentMaxocc)) {
            rt.maxocc = Cob.num(rty.maxocc, 1);
        }
        if (Cob.blank(rt.rate) || other && rt.rate.equals(rt.sentRate)) {
            showRate(rty.rate);
        }
        rt.shownCode = rt.code;
    }

    private void checkTypeDelete() {
        showType();
        countAllTypeReservations();
        if (rooms > 0 || reserved > 0) {
            clearType();
            fail('K', "BI714E", rt.code);
        } else {
            keepTypeCounter();
            enterConfirm('D');
        }
    }

    private void showType() {
        rt.desc = rty.desc;
        rt.beds = Cob.num(rty.beds, 1);
        rt.maxocc = Cob.num(rty.maxocc, 1);
        showRate(rty.rate);
        rt.shownCode = rt.code;
        countTypeRooms(rt.code);
        showTypeCounts();
    }

    private void showTypeCounts() {
        rt.rooms = Cob.z9(rooms, 3);
        rt.inserv = Cob.z9(inService, 3);
    }

    private void keepTypeCounter() {
        ca.roomType = rt.code;
        ca.keepCounter(SLOT, "BIRTY", rt.code, rty.count);
        ca.counterUsed = 1;
    }

    private void clearType() {
        rt.desc = Cob.spaces(30);
        rt.beds = " ";
        rt.maxocc = " ";
        rt.rate = Cob.spaces(9);
        rt.rooms = "";
        rt.inserv = "";
        rt.shownCode = Cob.spaces(3);
        ca.roomType = "   ";
        ca.clearCounters();
    }

    // Loops over browses

    private void countTypeRooms(String type) {
        rooms = 0;
        inService = 0;
        for (Rec.Rom r : store.rom.path(0).tailMap(type, true).values()) {
            if (!r.type.equals(type)) {
                break;
            }
            rooms++;
            if (r.inService()) {
                inService++;
            }
        }
    }

    /** All reservations of the type, and the booked ones over newMaxocc guests. */
    private void countAllTypeReservations() {
        reserved = 0;
        larger = 0;
        for (Rec.Rsv r : store.rsv.path(Store.P3).tailMap(rt.code + "00000000", true).values()) {
            if (!r.type.equals(rt.code)) {
                break;
            }
            reserved++;
            if (r.status == 'B' && r.guests > newMaxocc) {
                larger++;
            }
        }
    }

    /** BR-24: overbookNight is the first night with more open stays than rooms left. */
    private void checkOverbooking(String type) {
        overbookNight = null;
        countTypeRooms(type);
        int capacity = inService - 1;
        int firstDay = businessDay;
        int[] booked = new int[NIGHT_LIMIT + 1];
        String from = type + Cob.num(Cob.dateOf(firstDay - 14), 8);
        for (Rec.Rsv r : store.rsv.path(Store.P3).tailMap(from, true).values()) {
            if (!r.type.equals(type)) {
                break;
            }
            if (r.open() && r.depart > businessDate) {
                int end = Cob.dayOf(r.depart);
                for (int d = Math.max(Cob.dayOf(r.arrival), firstDay); d < end; d++) {
                    int nx = d - firstDay + 1;
                    if (nx <= NIGHT_LIMIT) {
                        booked[nx]++;
                    }
                }
            }
        }
        for (int nx = 1; nx <= NIGHT_LIMIT; nx++) {
            if (booked[nx] > capacity) {
                overbookNight = ed.dateFromNumber(Cob.dateOf(firstDay + nx - 1));
                return;
            }
        }
    }

    /** BR-25: any reservation, open or closed, that names the room. */
    private boolean roomIsReserved() {
        for (Rec.Rsv r : store.rsv.all()) {
            if (r.room == roomNo) {
                return true;
            }
        }
        return false;
    }

    // F10

    private void confirmUpdate() {
        if (ctl.running()) {
            msg("BI004E");
            return;
        }
        ca.state = 'E';
        if (onTypes()) {
            if (ca.action == 'A') {
                applyTypeAdd();
            } else if (ca.action == 'C') {
                applyTypeChange();
            } else {
                applyTypeDelete();
            }
        } else {
            roomNo = Integer.parseInt(rm.roomno);
            if (ca.action == 'A') {
                applyRoomAdd();
            } else if (ca.action == 'C') {
                applyRoomChange();
            } else {
                applyRoomDelete();
            }
        }
    }

    private void applyRoomAdd() {
        if (!lockType(rm.type)) {
            store.rollback();
            fail('T', "BI013E");
            return;
        }
        rm.tdesc = rty.desc;
        Rec.Rom r = new Rec.Rom();
        r.number = roomNo;
        r.type = rm.type;
        r.floor = rm.roomno.charAt(0) - '0';
        r.status = rm.status.charAt(0);
        r.hkeep = rm.hkeep.charAt(0);
        if (store.rom.write(r)) {
            finishUpdate('A', "ROM", rm.roomno);
            msg("BI715I", rm.roomno);
        } else {
            store.rollback();
            fail('K', "BI703E", rm.roomno);
        }
    }

    private void applyRoomChange() {
        if (!checkCurrentRoom()) {
            return;
        }
        boolean newType = !rm.type.equals(room.type);
        if (newType) {
            rty = store.rty.read(rm.type);
            if (rty == null) {
                fail('T', "BI013E");
                return;
            }
        }
        testRoomChangeRules();
        if (error != ' ') {
            return;
        }
        markRoomLock();
        if (newType) {
            lockType(rm.type);
        }
        room.type = rm.type;
        room.status = rm.status.charAt(0);
        room.hkeep = rm.hkeep.charAt(0);
        room.count = Cob.nextCount(room.count);
        rewrite(store.rom, room, "REWRITE-ROOM", "BIROM");
        finishUpdate('C', "ROM", rm.roomno);
        showRoom();
        msg("BI716I", rm.roomno);
    }

    private void applyRoomDelete() {
        if (!checkCurrentRoom()) {
            return;
        }
        testRoomDeleteRules();
        if (error != ' ') {
            clearRoom();
            return;
        }
        markRoomLock();
        mark("APPLY-ROOM-DELETE", "DELETE BIROM", "BIROM", rm.roomno);
        store.rom.delete(rm.roomno);
        finishUpdate('D', "ROM", rm.roomno);
        clearRoom();
        msg("BI717I", rm.roomno);
    }

    /** LOCK-CURRENT-ROOM finds the record checkCurrentRoom read, as no task ran between. */
    private void markRoomLock() {
        mark("LOCK-ROOM", "READ BIROM UPDATE", "BIROM", rm.roomno);
    }

    /** False after BI010E or BI005E. */
    private boolean checkCurrentRoom() {
        int seen = ca.counter(SLOT);
        room = store.rom.read(rm.roomno);
        if (room == null) {
            clearRoom();
            fail('K', "BI010E");
            return false;
        }
        if (room.count != seen) {
            showRoom();
            msg("BI005E");
            return false;
        }
        return true;
    }

    private void applyTypeAdd() {
        parseShownType();
        Rec.Rty r = new Rec.Rty();
        r.code = rt.code;
        moveTypeFields(r);
        if (store.rty.write(r)) {
            finishUpdate('A', "RTY", rt.code);
            msg("BI718I", rt.code);
        } else {
            store.rollback();
            fail('K', "BI711E", rt.code);
        }
    }

    private void applyTypeChange() {
        if (!lockCurrentType()) {
            return;
        }
        parseShownType();
        larger = 0;
        if (newMaxocc < rty.maxocc) {
            countAllTypeReservations();
        }
        if (larger > 0) {
            store.rollback();
            fail('M', "BI723E");
            return;
        }
        moveTypeFields(rty);
        rty.count = Cob.nextCount(rty.count);
        rewrite(store.rty, rty, "APPLY-TYPE-CHANGE", "BIRTY");
        finishUpdate('C', "RTY", rt.code);
        msg("BI719I", rt.code);
    }

    private void applyTypeDelete() {
        if (!lockCurrentType()) {
            return;
        }
        countTypeRooms(rt.code);
        countAllTypeReservations();
        if (rooms > 0 || reserved > 0) {
            store.rollback();
            clearType();
            fail('K', "BI714E", rt.code);
            return;
        }
        mark("APPLY-TYPE-DELETE", "DELETE BIRTY", "BIRTY", rt.code);
        store.rty.delete(rt.code);
        finishUpdate('D', "RTY", rt.code);
        clearType();
        msg("BI720I", rt.code);
    }

    /** False after BI010E or BI005E. */
    private boolean lockCurrentType() {
        int seen = ca.counter(SLOT);
        if (!lockType(rt.code)) {
            store.rollback();
            clearType();
            fail('K', "BI010E");
            return false;
        }
        if (rty.count != seen) {
            store.rollback();
            showType();
            msg("BI005E");
            return false;
        }
        return true;
    }

    private boolean lockType(String code) {
        rty = store.rty.read(code);
        if (rty == null) {
            return false;
        }
        mark("LOCK-TYPE", "READ BIRTY UPDATE", "BIRTY", code);
        return true;
    }

    private void parseShownType() {
        newDesc = rt.desc;
        newBeds = rt.beds.charAt(0) - '0';
        newMaxocc = rt.maxocc.charAt(0) - '0';
        ed.signAllowed = false;
        ed.checkAmount(rt.rate);
        newRate = ed.amount;
    }

    private void moveTypeFields(Rec.Rty r) {
        r.desc = newDesc;
        r.beds = newBeds;
        r.maxocc = newMaxocc;
        r.rate = newRate;
    }

    private void finishUpdate(char action, String file, String key) {
        writeAudit(action, file, key);
        commit();
        ca.clearCounters();
    }
}
