package inn;

/** Program BIVO07: rooms and room types F07, screens BI07A (rooms) and BI07B (room types). */
final class RoomMaintenance extends Program {
    private static final String ROOM_SCREEN = "BI07A";
    private static final String TYPE_SCREEN = "BI07B";
    private static final int SLOT = 1;

    /** A stay arrives at most 365 days ahead and lasts at most 14 nights. */
    private static final int NIGHT_LIMIT = 380;
    private static final int LONGEST_STAY = 14;

    /** WS-ROOM-INPUT: the fields of BI07A, kept in CA-INPUT. */
    private static final class RoomInput {
        String action = " ";
        String roomNo = Cobol.spaces(3);
        String type = Cobol.spaces(3);
        String status = " ";
        String hkeep = " ";
        String typeDesc = "";
        String floor = "";
        String occupant = "";
        /** The input fields as last sent, to tell typed values from those of another room. */
        String sentType = Cobol.spaces(3);
        String sentStatus = " ";
        String sentHkeep = " ";
        int shownRoomNo;
    }

    /** WS-TYPE-INPUT: the fields of BI07B, kept in CA-INPUT. */
    private static final class TypeInput {
        String action = " ";
        String code = Cobol.spaces(3);
        String desc = Cobol.spaces(30);
        String beds = " ";
        String maxOcc = " ";
        String rate = Cobol.spaces(9);
        String rooms = "";
        String inService = "";
        String sentDesc = Cobol.spaces(30);
        String sentBeds = " ";
        String sentMaxOcc = " ";
        String sentRate = Cobol.spaces(9);
        String shownCode = Cobol.spaces(3);
    }

    private RoomInput rm = new RoomInput();
    private TypeInput rt = new TypeInput();
    /** The map field in error, or null. */
    private String error;

    private int roomNo;
    /** The room as last read, WS-OLD-* and WS-READ-COUNT; null when it is gone. */
    private Rec.Rom room;
    /** The room type as last read; null when it is gone. */
    private Rec.Rty type;

    // The room type values checked at Enter, WS-NEW-*.
    private int newBeds;
    private int newMaxOcc;
    private long newRate;

    // Counts of the browses.
    private int rooms;
    private int inService;
    private int reserved;
    private int larger;

    RoomMaintenance(Task task, CommArea commArea) {
        super(task, commArea, "07");
    }

    @Override
    void run() {
        readControl();
        if (freshSession() || !ca.program.equals(programId)) {
            if (freshSession()) {
                newCommArea();
            }
            setContext(ROOM_SCREEN);
            clearScreen();
        } else {
            loadInput();
            setContext(ca.screen);
            if (ca.state == CommArea.CONFIRM || ca.state == CommArea.DELETE) {
                switch (aid) {
                    case "F3":
                        returnToMenu();
                        break;
                    case "F10":
                        confirmUpdate();
                        break;
                    case "F12":
                        ca.state = CommArea.ENTRY;
                        sendErase = false;
                        sendScreen();
                        break;
                    default:
                        rejectKey();
                        break;
                }
            } else {
                switch (aid) {
                    case "ENTER":
                        checkEntries();
                        break;
                    case "F3":
                        returnToMenu();
                        break;
                    case "F4":
                        ca.screen = typeScreen() ? ROOM_SCREEN : TYPE_SCREEN;
                        clearScreen();
                        break;
                    case "F10":
                        receiveScreen();
                        show("BI019E");
                        sendErase = false;
                        sendScreen();
                        break;
                    case "F12":
                        clearScreen();
                        break;
                    default:
                        rejectKey();
                        break;
                }
            }
        }
        endTask();
    }

    private boolean typeScreen() {
        return ca.screen.equals(TYPE_SCREEN);
    }

    private void loadInput() {
        if (typeScreen()) {
            if (ca.input instanceof TypeInput kept) {
                rt = kept;
            }
        } else {
            ca.screen = ROOM_SCREEN;
            if (ca.input instanceof RoomInput kept) {
                rm = kept;
            }
        }
    }

    private void returnToMenu() {
        ca.input = null;
        ca.nextMsgId = "";
        ca.state = CommArea.ENTRY;
        xctl("BIVO00");
    }

    private void clearScreen() {
        rm = new RoomInput();
        rt = new TypeInput();
        ca.state = CommArea.ENTRY;
        ca.roomNo = 0;
        ca.roomType = "";
        ca.initCounters();
        sendErase = true;
        sendScreen();
    }

    private void rejectKey() {
        show("BI002E");
        sendErase = true;
        sendScreen();
    }

    private void refuse(String field, String id, String... values) {
        show(id, values);
        error = field;
    }

    // Screen input and output ---------------------------------------------------------------

    private void receiveScreen() {
        if (typeScreen()) {
            receiveTypeScreen();
        } else {
            receiveRoomScreen();
        }
    }

    /** Every BI07A input folds to upper case. */
    private void receiveRoomScreen() {
        MapData map = terminal.receive(ScreenMap.BI07A);
        if (map == null) {
            map = new MapData(ScreenMap.BI07A);
        }
        rm.action = Cobol.upper(map.clean("AACTION"));
        rm.roomNo = map.clean("AROOMNO");
        rm.type = Cobol.pad(Cobol.trim(Cobol.upper(map.clean("ATYPE"))), 3);
        rm.status = Cobol.upper(map.clean("ASTATUS"));
        rm.hkeep = Cobol.upper(map.clean("AHKEEP"));
    }

    /** The description keeps its case. */
    private void receiveTypeScreen() {
        MapData map = terminal.receive(ScreenMap.BI07B);
        if (map == null) {
            map = new MapData(ScreenMap.BI07B);
        }
        rt.action = Cobol.upper(map.clean("BACTION"));
        rt.code = Cobol.pad(Cobol.trim(Cobol.upper(map.clean("BCODE"))), 3);
        rt.desc = Cobol.pad(Cobol.trim(map.clean("BDESC")), 30);
        rt.beds = map.clean("BBEDS");
        rt.maxOcc = map.clean("BMAXOCC");
        rt.rate = map.clean("BRATE");
    }

    private void sendScreen() {
        if (typeScreen()) {
            sendTypeScreen();
        } else {
            sendRoomScreen();
        }
    }

    private void sendRoomScreen() {
        MapData out = new MapData(ScreenMap.BI07A);
        out.set("ADATE", headerDate);
        out.set("AACTION", rm.action);
        out.set("AROOMNO", rm.roomNo);
        out.set("ATYPE", rm.type);
        out.set("ATDESC", rm.typeDesc);
        out.set("AFLOOR", rm.floor);
        out.set("ASTATUS", rm.status);
        out.set("AHKEEP", rm.hkeep);
        out.set("AOCCUP", rm.occupant);
        out.attribute(inputAttribute(), "AACTION", "AROOMNO", "ATYPE", "ASTATUS", "AHKEEP");
        if (error != null) {
            out.error(error);
        } else {
            out.cursor("AACTION");
        }
        out.set("AMSG", message);
        rm.sentType = rm.type;
        rm.sentStatus = rm.status;
        rm.sentHkeep = rm.hkeep;
        ca.input = rm;
        send(out);
    }

    private void sendTypeScreen() {
        MapData out = new MapData(ScreenMap.BI07B);
        out.set("BDATE", headerDate);
        out.set("BACTION", rt.action);
        out.set("BCODE", rt.code);
        out.set("BDESC", rt.desc);
        out.set("BBEDS", rt.beds);
        out.set("BMAXOCC", rt.maxOcc);
        out.set("BRATE", rt.rate);
        out.set("BROOMS", rt.rooms);
        out.set("BINSERV", rt.inService);
        out.attribute(inputAttribute(), "BACTION", "BCODE", "BDESC", "BBEDS", "BMAXOCC", "BRATE");
        if (error != null) {
            out.error(error);
        } else {
            out.cursor("BACTION");
        }
        out.set("BMSG", message);
        rt.sentDesc = rt.desc;
        rt.sentBeds = rt.beds;
        rt.sentMaxOcc = rt.maxOcc;
        rt.sentRate = rt.rate;
        ca.input = rt;
        send(out);
    }

    /** The confirm state protects every input; leaving it restores them. */
    private char inputAttribute() {
        return ca.state == CommArea.CONFIRM || ca.state == CommArea.DELETE
                ? Attr.ASKIP_FSET : Attr.UNPROT_FSET;
    }

    // Enter on BI07A ------------------------------------------------------------------------

    private void checkEntries() {
        receiveScreen();
        ca.initCounters();
        if (typeScreen()) {
            checkTypeEntries();
        } else {
            checkRoomEntries();
        }
        sendErase = false;
        sendScreen();
    }

    private static boolean knownAction(String action) {
        return "ACDI".indexOf(action.charAt(0)) >= 0;
    }

    private void checkRoomEntries() {
        if (!knownAction(rm.action)) {
            refuse("AACTION", "BI016E");
        } else if (Cobol.isBlank(rm.roomNo)) {
            refuse("AROOMNO", "BI009E");
        } else {
            checkRoomNumber();
        }
        if (error != null) {
            return;
        }
        readRoom();
        if (rm.action.equals("A")) {
            checkRoomAdd();
        } else if (room == null) {
            clearRoom();
            refuse("AROOMNO", "BI704E");
        } else if (rm.action.equals("C")) {
            checkRoomChange();
        } else if (rm.action.equals("D")) {
            checkRoomDelete();
        } else {
            showRoom();
        }
    }

    /** BR-33: three digits, floor 1 to 9, room 01 to 99. */
    private void checkRoomNumber() {
        rm.roomNo = Cobol.pad(Cobol.trim(rm.roomNo), 3);
        if (Cobol.isNumeric(rm.roomNo) && rm.roomNo.charAt(0) != '0'
                && !rm.roomNo.endsWith("00")) {
            roomNo = Integer.parseInt(rm.roomNo);
        } else {
            refuse("AROOMNO", "BI702E");
        }
    }

    private void checkRoomAdd() {
        rm.typeDesc = "";
        rm.occupant = "";
        rm.floor = rm.roomNo.substring(0, 1);
        rm.shownRoomNo = roomNo;
        if (rm.status.equals(" ")) {
            rm.status = "S";
        }
        if (rm.hkeep.equals(" ")) {
            rm.hkeep = "C";
        }
        if (room != null) {
            refuse("AROOMNO", "BI703E", rm.roomNo);
        } else if (Cobol.isBlank(rm.type)) {
            refuse("ATYPE", "BI009E");
        } else {
            checkRoomFields();
        }
        if (error == null) {
            ca.action = 'A';
            ca.state = CommArea.CONFIRM;
            show("BI017I");
        }
    }

    private void checkRoomFields() {
        type = region.rty.read(rm.type);
        rm.typeDesc = type == null ? "" : type.desc;
        if (type == null) {
            refuse("ATYPE", "BI013E");
        } else if (!rm.status.equals("S") && !rm.status.equals("O")) {
            refuse("ASTATUS", "BI705E");
        } else if (!rm.hkeep.equals("C") && !rm.hkeep.equals("D")) {
            refuse("AHKEEP", "BI706E");
        }
    }

    /** Typed fields change the room, blank ones keep its values; then BR-24. */
    private void checkRoomChange() {
        mergeRoomInput();
        showRoomDerived();
        checkRoomFields();
        if (error == null) {
            testRoomChangeRules();
        }
        if (error != null) {
            return;
        }
        if (rm.type.equals(room.type) && rm.status.charAt(0) == room.status
                && rm.hkeep.charAt(0) == room.hkeep) {
            show("BI007I");
        } else {
            keepRoomCounter();
            ca.action = 'C';
            ca.state = CommArea.CONFIRM;
            show("BI017I");
        }
    }

    /**
     * Same room as shown: every field that is not blank counts as typed. Another room: a field
     * that still holds what the screen showed belongs to the old room.
     */
    private void mergeRoomInput() {
        boolean otherKey = roomNo != rm.shownRoomNo;
        if (Cobol.isBlank(rm.type) || otherKey && rm.type.equals(rm.sentType)) {
            rm.type = room.type;
        }
        if (rm.status.equals(" ") || otherKey && rm.status.equals(rm.sentStatus)) {
            rm.status = String.valueOf(room.status);
        }
        if (rm.hkeep.equals(" ") || otherKey && rm.hkeep.equals(rm.sentHkeep)) {
            rm.hkeep = String.valueOf(room.hkeep);
        }
        rm.shownRoomNo = roomNo;
    }

    /**
     * BR-24: an occupied room keeps its service and type; a room in service that leaves service
     * or its type must not overbook its old type.
     */
    private void testRoomChangeRules() {
        String field;
        if (rm.status.equals("O") && room.status == 'S') {
            field = "ASTATUS";
        } else if (!rm.type.equals(room.type)) {
            field = "ATYPE";
        } else {
            return;
        }
        if (room.occupiedBy != 0) {
            refuse(field, "BI707E", rm.roomNo);
        } else if (room.status == 'S') {
            String night = overbookedNight(room.type);
            if (night != null) {
                refuse(field, "BI708E", room.type, night);
            }
        }
    }

    /** A refused delete clears the fields below the room number. */
    private void checkRoomDelete() {
        showRoom();
        testRoomDeleteRules();
        if (error == null) {
            keepRoomCounter();
            ca.action = 'D';
            ca.state = CommArea.DELETE;
            show("BI018W");
        } else {
            clearRoom();
        }
    }

    private void testRoomDeleteRules() {
        if (room.occupiedBy != 0) {
            refuse("AROOMNO", "BI707E", rm.roomNo);
        } else if (roomReserved()) {
            refuse("AROOMNO", "BI709E", rm.roomNo);
        } else if (room.status == 'S') {
            String night = overbookedNight(room.type);
            if (night != null) {
                refuse("AROOMNO", "BI708E", room.type, night);
            }
        }
    }

    /** The room as read onto the screen. */
    private void showRoom() {
        rm.type = room.type;
        rm.status = String.valueOf(room.status);
        rm.hkeep = String.valueOf(room.hkeep);
        rm.shownRoomNo = roomNo;
        showRoomDerived();
        type = region.rty.read(rm.type);
        rm.typeDesc = type == null ? "" : type.desc;
    }

    /** Floor from the room number; occupant blank when vacant. */
    private void showRoomDerived() {
        rm.floor = rm.roomNo.substring(0, 1);
        rm.occupant = room.occupiedBy == 0 ? "" : Cobol.digits(room.occupiedBy, 7);
    }

    private void keepRoomCounter() {
        ca.roomNo = roomNo;
        ca.counter(SLOT, "BIROM", rm.roomNo, room.changeCount);
        ca.counterUsed = 1;
    }

    /** Everything below the room number goes blank. */
    private void clearRoom() {
        rm.type = Cobol.spaces(3);
        rm.status = " ";
        rm.hkeep = " ";
        rm.typeDesc = "";
        rm.floor = "";
        rm.occupant = "";
        rm.shownRoomNo = 0;
        ca.roomNo = 0;
        ca.initCounters();
    }

    private void readRoom() {
        room = region.rom.read(Cobol.digits(roomNo, 3));
    }

    // Enter on BI07B ------------------------------------------------------------------------

    private void checkTypeEntries() {
        if (!knownAction(rt.action)) {
            refuse("BACTION", "BI016E");
        } else if (Cobol.isBlank(rt.code)) {
            refuse("BCODE", "BI009E");
        } else if (!threeLetters(rt.code)) {
            refuse("BCODE", "BI710E");
        }
        if (error != null) {
            return;
        }
        type = region.rty.read(rt.code);
        if (rt.action.equals("A")) {
            checkTypeAdd();
        } else if (type == null) {
            clearType();
            refuse("BCODE", "BI013E");
        } else if (rt.action.equals("C")) {
            checkTypeChange();
        } else if (rt.action.equals("D")) {
            checkTypeDelete();
        } else {
            showType();
        }
    }

    private static boolean threeLetters(String code) {
        for (int i = 0; i < 3; i++) {
            char c = code.charAt(i);
            if (c < 'A' || c > 'Z') {
                return false;
            }
        }
        return true;
    }

    private void checkTypeAdd() {
        rt.shownCode = rt.code;
        rooms = 0;
        inService = 0;
        showTypeCounts();
        if (type != null) {
            refuse("BCODE", "BI711E", rt.code);
        } else {
            checkTypeFields();
        }
        if (error == null) {
            ca.action = 'A';
            ca.state = CommArea.CONFIRM;
            show("BI017I");
        }
    }

    /** The first field in error stops; otherwise sets the new values. */
    private void checkTypeFields() {
        char beds = rt.beds.charAt(0);
        char maxOcc = rt.maxOcc.charAt(0);
        if (Cobol.isBlank(rt.desc)) {
            refuse("BDESC", "BI009E");
        } else if (beds == ' ') {
            refuse("BBEDS", "BI009E");
        } else if (!Cobol.isNumeric(rt.beds)) {
            refuse("BBEDS", "BI025E");
        } else if (beds < '1' || beds > '4') {
            refuse("BBEDS", "BI712E");
        } else if (maxOcc == ' ') {
            refuse("BMAXOCC", "BI009E");
        } else if (!Cobol.isNumeric(rt.maxOcc)) {
            refuse("BMAXOCC", "BI025E");
        } else if (maxOcc < beds || maxOcc > '6') {
            refuse("BMAXOCC", "BI712E");
        } else {
            checkTypeRate();
        }
    }

    private void checkTypeRate() {
        edit.checkAmount(rt.rate);
        if (edit.rc == Edit.EMPTY) {
            refuse("BRATE", "BI009E");
        } else if (!edit.ok()) {
            message = Cobol.pad(edit.line, 79);
            error = "BRATE";
        } else if (edit.amount < 100 || edit.amount > 999999) {
            refuse("BRATE", "BI713E");
        } else {
            newRate = edit.amount;
            newBeds = rt.beds.charAt(0) - '0';
            newMaxOcc = rt.maxOcc.charAt(0) - '0';
            rt.rate = rateText(newRate);
        }
    }

    /** A rate in its screen form, such as 92.00. */
    private String rateText(long rate) {
        return Cobol.pad(edit.editAmount(rate), 9);
    }

    /** Typed fields change the type, blank ones keep its values; then BR-26. */
    private void checkTypeChange() {
        mergeTypeInput();
        countTypeRooms(rt.code);
        showTypeCounts();
        checkTypeFields();
        if (error == null && newMaxOcc < type.maxOcc) {
            countTypeReservations(newMaxOcc);
            if (larger > 0) {
                refuse("BMAXOCC", "BI723E");
            }
        }
        if (error != null) {
            return;
        }
        if (rt.desc.equals(type.desc) && newBeds == type.beds && newMaxOcc == type.maxOcc
                && newRate == type.rate) {
            show("BI007I");
        } else {
            keepTypeCounter();
            ca.action = 'C';
            ca.state = CommArea.CONFIRM;
            show("BI017I");
        }
    }

    /** The same rule as mergeRoomInput, for the room type fields. */
    private void mergeTypeInput() {
        boolean otherKey = !rt.code.equals(rt.shownCode);
        if (Cobol.isBlank(rt.desc) || otherKey && rt.desc.equals(rt.sentDesc)) {
            rt.desc = type.desc;
        }
        if (rt.beds.equals(" ") || otherKey && rt.beds.equals(rt.sentBeds)) {
            rt.beds = Cobol.digits(type.beds, 1);
        }
        if (rt.maxOcc.equals(" ") || otherKey && rt.maxOcc.equals(rt.sentMaxOcc)) {
            rt.maxOcc = Cobol.digits(type.maxOcc, 1);
        }
        if (Cobol.isBlank(rt.rate) || otherKey && rt.rate.equals(rt.sentRate)) {
            rt.rate = rateText(type.rate);
        }
        rt.shownCode = rt.code;
    }

    /** BR-26: no rooms and no reservations. A refused delete clears the fields below the code. */
    private void checkTypeDelete() {
        showType();
        countTypeReservations(9);
        if (rooms > 0 || reserved > 0) {
            clearType();
            refuse("BCODE", "BI714E", rt.code);
        } else {
            keepTypeCounter();
            ca.action = 'D';
            ca.state = CommArea.DELETE;
            show("BI018W");
        }
    }

    /** The room type as read onto the screen, with its room counts. */
    private void showType() {
        rt.desc = type.desc;
        rt.beds = Cobol.digits(type.beds, 1);
        rt.maxOcc = Cobol.digits(type.maxOcc, 1);
        rt.rate = rateText(type.rate);
        rt.shownCode = rt.code;
        countTypeRooms(rt.code);
        showTypeCounts();
    }

    private void showTypeCounts() {
        rt.rooms = Cobol.edit("ZZ9", rooms);
        rt.inService = Cobol.edit("ZZ9", inService);
    }

    private void keepTypeCounter() {
        ca.roomType = rt.code;
        ca.counter(SLOT, "BIRTY", rt.code, type.changeCount);
        ca.counterUsed = 1;
    }

    /** Everything below the code goes blank. */
    private void clearType() {
        rt.desc = Cobol.spaces(30);
        rt.beds = " ";
        rt.maxOcc = " ";
        rt.rate = Cobol.spaces(9);
        rt.rooms = "";
        rt.inService = "";
        rt.shownCode = Cobol.spaces(3);
        ca.roomType = "";
        ca.initCounters();
    }

    // Browses -------------------------------------------------------------------------------

    private void countTypeRooms(String code) {
        int[] counts = Rooms.count(region, code);
        rooms = counts[0];
        inService = counts[1];
    }

    /** BR-26: every reservation of the type, and the booked ones with more guests than the limit. */
    private void countTypeReservations(int maxOcc) {
        reserved = 0;
        larger = 0;
        Ksds.Browse<Rec.Rsv> browse = region.rsvByType.startBrowse(rt.code + "00000000");
        Rec.Rsv rsv = browse == null ? null : browse.next();
        while (rsv != null && rsv.type.equals(rt.code)) {
            reserved++;
            if (rsv.status == 'B' && rsv.guests > maxOcc) {
                larger++;
            }
            rsv = browse.next();
        }
    }

    /**
     * BR-24: the first night from the business date on with more open stays than rooms once one
     * room in service leaves the type, in screen form; null when there is none.
     */
    private String overbookedNight(String code) {
        countTypeRooms(code);
        int capacity = inService - 1;
        int[] booked = new int[NIGHT_LIMIT];
        String start = code
                + Cobol.digits(Cobol.dateOfInteger(businessDay - LONGEST_STAY), 8);
        Ksds.Browse<Rec.Rsv> browse = region.rsvByType.startBrowse(start);
        Rec.Rsv rsv = browse == null ? null : browse.next();
        while (rsv != null && rsv.type.equals(code)) {
            if (rsv.open() && rsv.depart > businessDate) {
                int from = Math.max(Cobol.integerOfDate(rsv.arrival), businessDay);
                int to = Math.min(Cobol.integerOfDate(rsv.depart), businessDay + NIGHT_LIMIT);
                for (int day = from; day < to; day++) {
                    booked[day - businessDay]++;
                }
            }
            rsv = browse.next();
        }
        for (int night = 0; night < NIGHT_LIMIT; night++) {
            if (booked[night] > capacity) {
                return Cobol.screenDate(Cobol.dateOfInteger(businessDay + night));
            }
        }
        return null;
    }

    /** BR-25: any reservation, whatever its type and status, that names the room. */
    private boolean roomReserved() {
        Ksds.Browse<Rec.Rsv> browse = region.rsvByType.startBrowse("");
        Rec.Rsv rsv = browse == null ? null : browse.next();
        while (rsv != null) {
            if (rsv.room == roomNo) {
                return true;
            }
            rsv = browse.next();
        }
        return false;
    }

    // F10 -----------------------------------------------------------------------------------

    private void confirmUpdate() {
        if (ctl.auditRunning()) {
            show("BI004E");
        } else {
            ca.state = CommArea.ENTRY;
            if (typeScreen()) {
                applyType();
            } else {
                applyRoom();
            }
        }
        sendErase = false;
        sendScreen();
    }

    private void applyRoom() {
        roomNo = Integer.parseInt(rm.roomNo);
        switch (ca.action) {
            case 'A':
                applyRoomAdd();
                break;
            case 'C':
                applyRoomChange();
                break;
            default:
                applyRoomDelete();
                break;
        }
    }

    private void applyRoomAdd() {
        type = work.readForUpdate(region.rty, rm.type);
        if (type == null) {
            work.rollback();
            refuse("ATYPE", "BI013E");
            return;
        }
        rm.typeDesc = type.desc;
        Rec.Rom added = new Rec.Rom();
        added.number = roomNo;
        added.type = rm.type;
        added.floor = roomNo / 100;
        added.status = rm.status.charAt(0);
        added.hkeep = rm.hkeep.charAt(0);
        if (work.write(region.rom, added)) {
            finishUpdate('A', "ROM", rm.roomNo);
            show("BI715I", rm.roomNo);
        } else {
            work.rollback();
            refuse("AROOMNO", "BI703E", rm.roomNo);
        }
    }

    private void applyRoomChange() {
        int seen = ca.counterValue[SLOT];
        if (!currentRoom(seen)) {
            return;
        }
        if (!rm.type.equals(room.type)) {
            type = region.rty.read(rm.type);
            if (type == null) {
                refuse("ATYPE", "BI013E");
            }
        }
        if (error == null) {
            testRoomChangeRules();
        }
        if (error == null && lockCurrentRoom(seen)) {
            rewriteRoom();
        }
    }

    /** A new type is read for update, so it cannot go meanwhile. */
    private void rewriteRoom() {
        if (!rm.type.equals(room.type)) {
            type = work.readForUpdate(region.rty, rm.type);
            if (type == null) {
                work.rollback();
                refuse("ATYPE", "BI013E");
                return;
            }
        }
        room.type = rm.type;
        room.status = rm.status.charAt(0);
        room.hkeep = rm.hkeep.charAt(0);
        room.changeCount = Cobol.nextCount(room.changeCount);
        work.rewrite(region.rom, room);
        finishUpdate('C', "ROM", rm.roomNo);
        showRoom();
        show("BI716I", rm.roomNo);
    }

    private void applyRoomDelete() {
        int seen = ca.counterValue[SLOT];
        if (!currentRoom(seen)) {
            return;
        }
        testRoomDeleteRules();
        if (error != null) {
            clearRoom();
        } else if (lockCurrentRoom(seen)) {
            work.delete(region.rom, room.key());
            finishUpdate('D', "ROM", rm.roomNo);
            clearRoom();
            show("BI717I", rm.roomNo);
        }
    }

    /** BR-28 on the room as it is now; false when it is gone or changed. */
    private boolean currentRoom(int seen) {
        readRoom();
        return roomUnchanged(seen);
    }

    /** The same under the update lock. */
    private boolean lockCurrentRoom(int seen) {
        room = work.readForUpdate(region.rom, Cobol.digits(roomNo, 3));
        if (room == null || room.changeCount != seen) {
            work.rollback();
        }
        return roomUnchanged(seen);
    }

    private boolean roomUnchanged(int seen) {
        if (room == null) {
            clearRoom();
            refuse("AROOMNO", "BI010E");
            return false;
        }
        if (room.changeCount != seen) {
            showRoom();
            show("BI005E");
            return false;
        }
        return true;
    }

    private void applyType() {
        switch (ca.action) {
            case 'A':
                applyTypeAdd();
                break;
            case 'C':
                applyTypeChange();
                break;
            default:
                applyTypeDelete();
                break;
        }
    }

    private void applyTypeAdd() {
        parseShownType();
        type = new Rec.Rty();
        type.code = rt.code;
        moveTypeFields();
        if (work.write(region.rty, type)) {
            finishUpdate('A', "RTY", rt.code);
            show("BI718I", rt.code);
        } else {
            work.rollback();
            refuse("BCODE", "BI711E", rt.code);
        }
    }

    /** A new rate reaches later bookings only. */
    private void applyTypeChange() {
        if (!lockCurrentType()) {
            return;
        }
        parseShownType();
        larger = 0;
        if (newMaxOcc < type.maxOcc) {
            countTypeReservations(newMaxOcc);
        }
        if (larger > 0) {
            work.rollback();
            refuse("BMAXOCC", "BI723E");
        } else {
            moveTypeFields();
            type.changeCount = Cobol.nextCount(type.changeCount);
            work.rewrite(region.rty, type);
            finishUpdate('C', "RTY", rt.code);
            show("BI719I", rt.code);
        }
    }

    private void applyTypeDelete() {
        if (!lockCurrentType()) {
            return;
        }
        countTypeRooms(rt.code);
        countTypeReservations(9);
        if (rooms > 0 || reserved > 0) {
            work.rollback();
            clearType();
            refuse("BCODE", "BI714E", rt.code);
        } else {
            work.delete(region.rty, type.key());
            finishUpdate('D', "RTY", rt.code);
            clearType();
            show("BI720I", rt.code);
        }
    }

    /** False when the type is gone (BI010E) or changed (BI005E with the current data). */
    private boolean lockCurrentType() {
        int seen = ca.counterValue[SLOT];
        type = work.readForUpdate(region.rty, rt.code);
        if (type == null) {
            work.rollback();
            clearType();
            refuse("BCODE", "BI010E");
            return false;
        }
        if (type.changeCount != seen) {
            work.rollback();
            showType();
            show("BI005E");
            return false;
        }
        return true;
    }

    /** The values checked at Enter, back from their screen form. */
    private void parseShownType() {
        newBeds = rt.beds.charAt(0) - '0';
        newMaxOcc = rt.maxOcc.charAt(0) - '0';
        edit.checkAmount(rt.rate);
        newRate = edit.amount;
    }

    private void moveTypeFields() {
        type.desc = rt.desc;
        type.beds = newBeds;
        type.maxOcc = newMaxOcc;
        type.rate = newRate;
    }

    /** BR-27: audit record and commit; the record stays shown. */
    private void finishUpdate(char action, String file, String key) {
        audit(action, file, key);
        work.commit();
        ca.initCounters();
    }
}
