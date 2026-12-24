package inn;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** BIVB01, job BJ01: checks the seven seed files and loads them into the empty store. */
final class Bivb01 extends Job {
    private static final int CODE_LIMIT = 200;
    private static final int KEY_LIMIT = 9999;
    /** The file names of the messages, by WS-FILE-NO. */
    static final String[] FILE_NAME = {"", "CONTROL", "ROOMTYPE", "ROOM", "GUEST", "RESERVATION",
        "FOLIO", "CHARGECODE"};
    private static final String TEXT_CHARACTERS = " .,'-/@+()&#";

    /** What the later checks need of a room. */
    private static final class Room {
        boolean present;
        boolean rejected;
        String type = "   ";
        int occupiedBy;
        int recordNo;
    }

    /** What the later checks need of a reservation. */
    private static final class Stay {
        char status;
        int room;
        int nextSeq;
    }

    private List<String> ctlSeed;
    private List<String> rtySeed;
    private List<String> romSeed;
    private List<String> gstSeed;
    private List<String> rsvSeed;
    private List<String> folSeed;
    private List<String> chgSeed;

    /** WS-BUSDATE, or zero when no BUSDATE came. */
    private int newBusDate;
    private int errors;
    private int fileNo;
    private int recordNo;
    /** WS-REASON; empty while the record is good. */
    private String reason = "";
    private String prevKey = "";
    private boolean ctlRejected;
    private int nextResno;
    private int nextGuestno;
    /** The maximum occupancy of each room type. */
    private final Map<String, Integer> types = new HashMap<>();
    private final Set<String> charges = new HashSet<>();
    private int chargeCount;
    private final Room[] rooms = new Room[1000];
    private final Set<Integer> guests = new HashSet<>();
    private int lastGuest;
    private final Map<Integer, Stay> stays = new HashMap<>();
    private int lastStay;

    Bivb01(Store store, Path folder) {
        super("BIVB01", store, folder);
        for (int i = 0; i < rooms.length; i++) {
            rooms[i] = new Room();
        }
    }

    @Override
    void execute() throws IOException {
        for (Item item : parameterItems()) {
            checkItem(item);
            if (stopped) {
                return;
            }
        }
        if (storeInUse()) {
            message("BI903S");
            stop(12);
            return;
        }
        readSeedFiles();
        checkSeedFiles();
        if (errors > 0) {
            rc = 8;
        } else {
            loadSeedFiles();
        }
    }

    private void checkItem(Item item) {
        if (item.keyword.equals("BUSDATE") && newBusDate == 0 && isDate(item.value)) {
            newBusDate = Integer.parseInt(item.value);
        } else {
            rejectParameter(item.text);
        }
    }

    private boolean storeInUse() {
        return !(store.ctl.isEmpty() && store.rty.isEmpty() && store.rom.isEmpty() && store.gst.isEmpty()
                && store.rsv.isEmpty() && store.fol.isEmpty() && store.chg.isEmpty());
    }

    private void readSeedFiles() throws IOException {
        ctlSeed = Store.readRecords(folder.resolve("SEEDCTL"), store.ctl.length);
        rtySeed = Store.readRecords(folder.resolve("SEEDRTY"), store.rty.length);
        romSeed = Store.readRecords(folder.resolve("SEEDROM"), store.rom.length);
        gstSeed = Store.readRecords(folder.resolve("SEEDGST"), store.gst.length);
        rsvSeed = Store.readRecords(folder.resolve("SEEDRSV"), store.rsv.length);
        folSeed = Store.readRecords(folder.resolve("SEEDFOL"), store.fol.length);
        chgSeed = Store.readRecords(folder.resolve("SEEDCHG"), store.chg.length);
    }

    // First pass

    private void checkSeedFiles() {
        for (String s : chgSeed) {
            if (chargeCount < CODE_LIMIT) {
                chargeCount++;
                charges.add(Rec.x(s, 1, 4));
            }
        }
        checkControlFile();
        startFile(2);
        for (String s : rtySeed) {
            startRecord();
            checkRoomType(s);
            endRecord();
        }
        startFile(3);
        for (String s : romSeed) {
            startRecord();
            checkRoom(s);
            endRecord();
        }
        startFile(4);
        for (String s : gstSeed) {
            startRecord();
            checkGuest(s);
            endRecord();
        }
        startFile(5);
        for (String s : rsvSeed) {
            startRecord();
            checkReservation(s);
            endRecord();
        }
        checkRoomOccupancy();
        checkControlNumbers();
        startFile(6);
        for (String s : folSeed) {
            startRecord();
            checkFolioLine(s);
            endRecord();
        }
        startFile(7);
        for (String s : chgSeed) {
            startRecord();
            checkChargeCode(s);
            endRecord();
        }
    }

    private void startFile(int no) {
        fileNo = no;
        recordNo = 0;
        prevKey = "";
    }

    private void startRecord() {
        recordNo++;
        reason = "";
    }

    /** END-RECORD-CHECK: a record with a reason gives one line. */
    private void endRecord() {
        if (!good()) {
            errors++;
            message("BI902E", Integer.toString(recordNo), FILE_NAME[fileNo], reason);
        }
    }

    private boolean good() {
        return reason.isEmpty();
    }

    private void checkControlFile() {
        startFile(1);
        for (String s : ctlSeed) {
            startRecord();
            checkControl(s);
            endRecord();
            if (recordNo == 1) {
                if (good()) {
                    nextResno = Rec.n(s, 9, 7);
                    nextGuestno = Rec.n(s, 16, 6);
                } else {
                    ctlRejected = true;
                }
            }
        }
        if (recordNo == 0) {
            recordNo = 1;
            reason = "missing record";
            ctlRejected = true;
            endRecord();
        }
    }

    private void checkControl(String s) {
        char state = s.charAt(21);
        char phase = s.charAt(22);
        if (recordNo > 1) {
            reason = "extra record";
        } else if (!isDate(Rec.x(s, 1, 8))) {
            reason = "bad business date";
        } else if (!Cob.digits(Rec.x(s, 9, 7)) || !Cob.digits(Rec.x(s, 16, 6))
                || !Cob.digits(Rec.x(s, 24, 7))) {
            reason = "bad number";
        } else if (state != ' ' && state != 'R') {
            reason = "bad audit state";
        } else if (phase < '0' || phase > '3') {
            reason = "bad audit phase";
        }
    }

    private void checkRoomType(String s) {
        String code = Rec.x(s, 1, 3);
        char beds = s.charAt(33);
        char maxocc = s.charAt(34);
        if (!isCapitals(code)) {
            reason = "bad room type code";
        } else {
            checkKeyOrder(code);
            if (good() && types.size() < CODE_LIMIT) {
                types.put(code, isDigit(maxocc) ? maxocc - '0' : 0);
            }
        }
        if (!good()) {
            return;
        }
        if (!isText(Rec.x(s, 4, 30))) {
            reason = "bad description";
        } else if (beds < '1' || beds > '4') {
            reason = "bad beds";
        } else if (maxocc < beds || maxocc > '6') {
            reason = "bad occupancy";
        } else if (!isRate(Rec.x(s, 36, 9))) {
            reason = "bad rate";
        }
    }

    private void checkRoom(String s) {
        String number = Rec.x(s, 1, 3);
        boolean numeric = Cob.digits(number);
        if (!numeric || Integer.parseInt(number) < 100) {
            reason = "bad room number";
        } else {
            checkKeyOrder(number);
        }
        if (good()) {
            checkRoomFields(s, rooms[Integer.parseInt(number)]);
        }
        if (!good() && numeric) {
            rooms[Integer.parseInt(number)].rejected = true;
        }
    }

    private void checkRoomFields(String s, Room room) {
        char status = s.charAt(7);
        char hkeep = s.charAt(8);
        String occupant = Rec.x(s, 10, 7);
        room.present = true;
        room.type = Rec.x(s, 4, 3);
        room.recordNo = recordNo;
        if (Cob.digits(occupant)) {
            room.occupiedBy = Integer.parseInt(occupant);
        }
        if (!types.containsKey(room.type)) {
            reason = "unknown room type";
        } else if (s.charAt(6) != s.charAt(0)) {
            reason = "bad floor";
        } else if (status != 'S' && status != 'O') {
            reason = "bad room status";
        } else if (hkeep != 'C' && hkeep != 'D') {
            reason = "bad housekeeping";
        } else if (!Cob.digits(occupant)) {
            reason = "bad occupant";
        } else if (room.occupiedBy > 0 && status == 'O') {
            reason = "occupied and closed";
        }
    }

    private void checkGuest(String s) {
        String number = Rec.x(s, 1, 6);
        if (!isPositive(number)) {
            reason = "bad guest number";
        } else {
            checkKeyOrder(number);
            if (good()) {
                if (guests.size() < KEY_LIMIT) {
                    lastGuest = Integer.parseInt(number);
                    guests.add(lastGuest);
                } else {
                    reason = "too many records";
                }
            }
        }
        if (!good()) {
            return;
        }
        char loyalty = s.charAt(199);
        // Last name to postal code, then phone and email
        if (!isText(Rec.x(s, 7, 135)) || !isText(Rec.x(s, 144, 56))) {
            reason = "bad text";
        } else if (!isCapitals(Rec.x(s, 142, 2))) {
            reason = "bad country";
        } else if (loyalty != 'N' && loyalty != 'S' && loyalty != 'G') {
            reason = "bad loyalty level";
        }
    }

    private void checkReservation(String s) {
        String number = Rec.x(s, 1, 7);
        if (!isPositive(number)) {
            reason = "bad reservation no";
        } else {
            checkKeyOrder(number);
            if (good()) {
                addReservation(s, Integer.parseInt(number));
            }
        }
        if (good()) {
            String guest = Rec.x(s, 8, 6);
            if (!Cob.digits(guest) || !guests.contains(Integer.parseInt(guest))) {
                reason = "unknown guest";
            }
        }
        if (good()) {
            Integer maxocc = types.get(Rec.x(s, 14, 3));
            char n = s.charAt(32);
            if (maxocc == null) {
                reason = "unknown room type";
            } else if (!isDigit(n) || n == '0' || n - '0' > maxocc) {
                reason = "bad number of guests";
            }
        }
        if (good()) {
            checkReservationDates(s);
        }
        char status = s.charAt(33);
        if (good() && "BIOCN".indexOf(status) < 0) {
            reason = "bad status";
        }
        if (good()) {
            checkReservationRoom(s, status);
        }
        if (!good()) {
            return;
        }
        char invoiced = s.charAt(78);
        if (!isRate(Rec.x(s, 38, 9))) {
            reason = "bad rate";
        } else if (!Cob.digits(Rec.x(s, 47, 2))) {
            reason = "bad discount";
        } else if (!isAmount(Rec.x(s, 49, 11))) {
            reason = "bad deposit";
        } else if (!isPositive(Rec.x(s, 76, 3))) {
            reason = "bad next sequence";
        } else if (invoiced != 'Y' && invoiced != 'N') {
            reason = "bad invoiced flag";
        }
    }

    private void addReservation(String s, int number) {
        if (stays.size() >= KEY_LIMIT) {
            reason = "too many records";
            return;
        }
        Stay stay = new Stay();
        stay.status = s.charAt(33);
        String room = Rec.x(s, 35, 3);
        if (Cob.digits(room)) {
            stay.room = Integer.parseInt(room);
        }
        String nextSeq = Rec.x(s, 76, 3);
        if (Cob.digits(nextSeq)) {
            stay.nextSeq = Integer.parseInt(nextSeq);
        }
        stays.put(number, stay);
        lastStay = number;
    }

    private void checkReservationDates(String s) {
        String arrival = Rec.x(s, 17, 8);
        String depart = Rec.x(s, 25, 8);
        String posted = Rec.x(s, 60, 8);
        if (!isDate(arrival) || !isDate(depart) || !isDate(Rec.x(s, 68, 8))
                || !posted.equals("00000000") && !isDate(posted)) {
            reason = "bad date";
        } else if (depart.compareTo(arrival) <= 0) {
            reason = "departure too early";
        }
    }

    private void checkReservationRoom(String s, char status) {
        String text = Rec.x(s, 35, 3);
        if (!Cob.digits(text)) {
            reason = "bad room number";
            return;
        }
        int number = Integer.parseInt(text);
        if (status == 'B' || status == 'C' || status == 'N') {
            if (number != 0) {
                reason = "room not expected";
            }
            return;
        }
        if (number == 0) {
            reason = "room missing";
            return;
        }
        Room room = rooms[number];
        if (!room.present) {
            reason = "unknown room";
        } else if (status == 'I') {
            if (!room.type.equals(Rec.x(s, 14, 3))) {
                reason = "wrong room type";
            } else if (room.occupiedBy != Rec.n(s, 1, 7)) {
                reason = "room not occupied";
            }
        }
    }

    /** Every occupied room needs a checked-in stay in that room. */
    private void checkRoomOccupancy() {
        fileNo = 3;
        for (int number = 1; number <= 999; number++) {
            Room room = rooms[number];
            if (room.present && !room.rejected && room.occupiedBy > 0) {
                Stay stay = stays.get(room.occupiedBy);
                reason = stay == null || stay.status != 'I' || stay.room != number
                        ? "no checked-in guest" : "";
                recordNo = room.recordNo;
                endRecord();
            }
        }
    }

    private void checkControlNumbers() {
        if (ctlRejected) {
            return;
        }
        fileNo = 1;
        recordNo = 1;
        reason = "";
        if (!stays.isEmpty() && nextResno <= lastStay || !guests.isEmpty() && nextGuestno <= lastGuest) {
            reason = "next number too low";
        }
        endRecord();
    }

    private void checkFolioLine(String s) {
        String resno = Rec.x(s, 1, 7);
        String seq = Rec.x(s, 8, 3);
        if (!Cob.digits(resno) || !isPositive(seq)) {
            reason = "bad key";
        } else {
            checkKeyOrder(resno + seq);
        }
        if (!good()) {
            return;
        }
        Stay stay = stays.get(Integer.parseInt(resno));
        if (stay == null) {
            reason = "unknown reservation";
        } else if (Integer.parseInt(seq) >= stay.nextSeq) {
            reason = "sequence too high";
        } else if (!isDate(Rec.x(s, 11, 8))) {
            reason = "bad date";
        } else if (!charges.contains(Rec.x(s, 19, 4))) {
            reason = "unknown charge code";
        } else if (!isText(Rec.x(s, 23, 30))) {
            reason = "bad description";
        } else if (!isAmount(Rec.x(s, 53, 11))) {
            reason = "bad amount";
        } else if (!isAmount(Rec.x(s, 64, 11))) {
            reason = "bad tax";
        }
    }

    private void checkChargeCode(String s) {
        String code = Rec.x(s, 1, 4);
        if (Cob.blank(code) || !isText(code)) {
            reason = "bad charge code";
        } else {
            checkKeyOrder(code);
        }
        if (!good()) {
            return;
        }
        if (recordNo > CODE_LIMIT) {
            reason = "too many records";
        } else if (!isText(Rec.x(s, 5, 30))) {
            reason = "bad description";
        } else if ("CPSR".indexOf(s.charAt(34)) < 0) {
            reason = "bad kind";
        } else if (!Cob.digits(Rec.x(s, 36, 2)) || s.charAt(37) != '.' || !Cob.digits(Rec.x(s, 39, 2))) {
            reason = "bad tax rate";
        }
    }

    /** Keys must rise strictly; a key out of order does not become the previous one. */
    private void checkKeyOrder(String key) {
        int c = key.compareTo(prevKey);
        if (c == 0) {
            reason = "duplicate key";
        } else if (c < 0) {
            reason = "key out of order";
        } else {
            prevKey = key;
        }
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private static boolean isPositive(String s) {
        return Cob.digits(s) && Integer.parseInt(s) > 0;
    }

    /** Eight digits that form a valid date; zeros do not. */
    private static boolean isDate(String s) {
        return s.length() == 8 && Cob.digits(s) && Cob.validDate(Integer.parseInt(s));
    }

    private static boolean isCapitals(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) < 'A' || s.charAt(i) > 'Z') {
                return false;
            }
        }
        return true;
    }

    /** The class condition BI-TEXT. */
    private static boolean isText(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean letter = c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z';
            if (!letter && !isDigit(c) && TEXT_CHARACTERS.indexOf(c) < 0) {
                return false;
            }
        }
        return true;
    }

    /** A sign, digits, a point and two decimals. */
    private static boolean isAmount(String s) {
        int point = s.length() - 3;
        return (s.charAt(0) == '+' || s.charAt(0) == '-') && Cob.digits(s.substring(1, point))
                && s.charAt(point) == '.' && Cob.digits(s.substring(point + 1));
    }

    private static boolean isRate(String s) {
        if (!isAmount(s)) {
            return false;
        }
        long cents = Cob.parseSigned(s);
        return cents >= 100 && cents <= 999999;
    }

    // Second pass

    private void loadSeedFiles() {
        store.ctl.load(ctlSeed);
        if (newBusDate != 0) {
            Rec.Ctl c = store.ctl.read("1");
            c.busDate = newBusDate;
            store.ctl.rewrite(c);
        }
        store.rty.load(rtySeed);
        store.rom.load(romSeed);
        store.gst.load(gstSeed);
        store.rsv.load(rsvSeed);
        store.fol.load(folSeed);
        store.chg.load(chgSeed);
        int[] counts = {0, ctlSeed.size(), rtySeed.size(), romSeed.size(), gstSeed.size(),
            rsvSeed.size(), folSeed.size(), chgSeed.size()};
        for (int i = 1; i <= 7; i++) {
            message("BI901I", Integer.toString(counts[i]), FILE_NAME[i]);
        }
    }
}
