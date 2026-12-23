package inn;

// BIVO08 - Housekeeping sweep
final class Bivo08 extends Program {

    final Field BI08AI = text(6727, 699);
    final Field HDDATEI = text(6744, 10);
    final Field SCOPEL = binary(6754, 2, 4, 0, true);
    final Field SCOPEA = text(6756, 1);
    final Field SCOPEI = text(6759, 1);
    final Field TROOMSI = text(7251, 3);
    final Field TCLEANI = text(7259, 3);
    final Field TSERVI = text(7267, 3);
    final Field TSKIPI = text(7275, 3);
    final Field BARI = text(7283, 50);
    final Field PCTI = text(7338, 4);
    final Field MSGLINEI = text(7347, 79);

    final Field WS_PROGRAM = text(7426, 8);

    final Field WS_FUNCTION = text(7434, 3);

    final Field WS_SCREEN_ID = text(7437, 5);

    final Field WS_ROW_LIMIT = display(7442, 1, 1, 0, false);

    final Field WS_BAR_SIZE = display(7443, 2, 2, 0, false);

    final Field WS_BAR_DONE = text(7445, 50);

    final Field WS_BAR_OPEN = text(7495, 50);

    final Field WS_SWEEP_INPUT = text(7545, 284);
    final Field SW_SCOPE = text(7545, 1);
    final Field SW_ROW_COUNT = display(7546, 1, 1, 0, false);
    final Field SW_ROW = text(7547, 24);
    final Field SW_FLOOR = text(7547, 1);
    final Field SW_ROOMS = text(7548, 3);
    final Field SW_CLEANED = text(7551, 3);
    final Field SW_SERVICE = text(7554, 3);
    final Field SW_SKIPPED = text(7557, 3);
    final Field SW_STATE = text(7560, 11);
    final Field SW_TOTALS = text(7763, 12);
    final Field SW_TROOMS = text(7763, 3);
    final Field SW_TCLEANED = text(7766, 3);
    final Field SW_TSERVICE = text(7769, 3);
    final Field SW_TSKIPPED = text(7772, 3);
    final Field SW_BAR = text(7775, 50);
    final Field SW_PCT = text(7825, 4);
    final Field WS_STATE_WAITING = text(7829, 11);
    final Field WS_STATE_RUNNING = text(7840, 11);
    final Field WS_STATE_DONE = text(7851, 11);

    final Field WS_FLOOR_SEEN = text(7862, 27);
    final Field WS_SEEN_ROOMS = display(7862, 3, 3, 0, false);

    final Field WS_FLOOR_TABLE = text(7889, 37);
    final Field WS_FLOOR_COUNT = display(7889, 1, 1, 0, false);
    final Field WS_FLOOR_NO = display(7890, 1, 1, 0, false);
    final Field WS_FLOOR_ROOMS = display(7891, 3, 3, 0, false);
    final Field WS_ROOM_COUNT = display(7926, 3, 3, 0, false);
    final Field WS_ROOM_NO = display(7929, 3, 3, 0, false);
    final Field WS_BUSINESS_DATE = display(8226, 8, 8, 0, false);
    final Field WS_FLOOR_LOW = display(8234, 1, 1, 0, false);
    final Field WS_FLOOR_HIGH = display(8235, 1, 1, 0, false);
    final Field WS_BROWSE_KEY = display(8236, 3, 3, 0, false);
    final Field WS_STEP = display(8239, 2, 2, 0, false);
    final Field WS_ROW = display(8241, 2, 2, 0, false);
    final Field WS_ROOM_IX = display(8243, 3, 3, 0, false);
    final Field WS_ROOMS_IN_SCOPE = display(8246, 4, 4, 0, false);
    final Field WS_ROOMS_DONE = display(8250, 4, 4, 0, false);
    final Field WS_PERCENT = display(8254, 3, 3, 0, false);
    final Field WS_BAR_LENGTH = display(8257, 2, 2, 0, false);
    final Field WS_COUNT_EDIT = edited(8259, 3, "ZZ9");
    final Field WS_ROOM_EDIT = display(8262, 3, 3, 0, false);
    final Field WS_PERCENT_EDIT = edited(8265, 3, "ZZ9");
    final Field WS_OLD_COUNT = display(8268, 7, 7, 0, false);
    final Field WS_NEW_COUNT = display(8275, 7, 7, 0, false);
    final Field WS_STEP_ROOMS = display(8282, 3, 3, 0, false);
    final Field WS_STEP_CLEANED = display(8285, 3, 3, 0, false);
    final Field WS_STEP_SERVICE = display(8288, 3, 3, 0, false);
    final Field WS_STEP_SKIPPED = display(8291, 3, 3, 0, false);
    final Field WS_SEND_MODE = text(8294, 1);
    final Field WS_ERROR_FIELD = text(8295, 1);
    final Field WS_BROWSE_STATE = text(8296, 1);
    final Field WS_BROWSE_OPEN = text(8297, 1);
    final Field WS_RECORD_STATE = text(8298, 1);
    final Field WS_ROOM_ACTION = text(8299, 1);

    final Field WS_DATE_TEXT = text(8300, 10);

    final Field WS_MESSAGE = text(8310, 79);
    final Field MR_FLR_A = text(6762, 1);
    final Field MR_FLR = text(6765, 1);
    final Field MR_RMS_A = text(6768, 1);
    final Field MR_RMS = text(6771, 3);
    final Field MR_CLN_A = text(6776, 1);
    final Field MR_CLN = text(6779, 3);
    final Field MR_SRV_A = text(6784, 1);
    final Field MR_SRV = text(6787, 3);
    final Field MR_SKP_A = text(6792, 1);
    final Field MR_SKP = text(6795, 3);
    final Field MR_STA_A = text(6800, 1);
    final Field MR_STA = text(6803, 11);

    Bivo08(Cics task) {
        super(task, 8389);
        WS_PROGRAM.set("BIVO08");
        WS_FUNCTION.set("F08");
        WS_SCREEN_ID.set("BI08A");
        zeroField(WS_ROW_LIMIT);
        WS_ROW_LIMIT.set(9);
        zeroField(WS_BAR_SIZE);
        WS_BAR_SIZE.set(50);
        WS_BAR_DONE.set("#".repeat(50));
        WS_BAR_OPEN.set(".".repeat(50));
        zeroField(SW_ROW_COUNT);
        WS_STATE_WAITING.set("Waiting");
        WS_STATE_RUNNING.set("In progress");
        WS_STATE_DONE.set("Done");
        zeroTable(WS_SEEN_ROOMS, 9, 3);
        zeroField(WS_FLOOR_COUNT);
        zeroTable(WS_FLOOR_NO, 9, 4);
        zeroTable(WS_FLOOR_ROOMS, 9, 4);
        zeroField(WS_ROOM_COUNT);
        zeroTable(WS_ROOM_NO, 99, 3);
        zeroField(WS_BUSINESS_DATE);
        zeroField(WS_FLOOR_LOW);
        zeroField(WS_FLOOR_HIGH);
        zeroField(WS_BROWSE_KEY);
        zeroField(WS_STEP);
        zeroField(WS_ROW);
        zeroField(WS_ROOM_IX);
        zeroField(WS_ROOMS_IN_SCOPE);
        zeroField(WS_ROOMS_DONE);
        zeroField(WS_PERCENT);
        zeroField(WS_BAR_LENGTH);
        zeroField(WS_ROOM_EDIT);
        zeroField(WS_OLD_COUNT);
        zeroField(WS_NEW_COUNT);
        zeroField(WS_STEP_ROOMS);
        zeroField(WS_STEP_CLEANED);
        zeroField(WS_STEP_SERVICE);
        zeroField(WS_STEP_SKIPPED);
    }

    @Override
    void run() {
        sweepMain();
    }

    private void sweepMain() {
        // The task boundary installs BIVE00 as the abend exit.
        if (eq(EIBCALEN, BIVCCOMM.width)) {
            BIVCCOMM.set(DFHCOMMAREA.part(1, BIVCCOMM.width));
        } else {
            BIVCCOMM.initialize();
        }
        readControl();
        WS_ERROR_FIELD.set(" "); // WS-NO-ERROR
        WS_MESSAGE.set(" ");
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC") || !eq(CA_PROGRAM, WS_PROGRAM)) {
            startSweep();
        } else {
            WS_SWEEP_INPUT.set(CA_INPUT.part(1, WS_SWEEP_INPUT.width));
            setContext();
            if (eq(task.aid, "ENTER")) {
                checkAndRun();
            } else if (eq(task.aid, "F3")) {
                returnToMenu();
            } else {
                rejectKey();
            }
        }
        endTask();
    }

    private void endTask() {
        task.finish("BV08", BIVCCOMM);
        ER_PARAGRAPH.set("END-TASK");
        ER_COMMAND.set("RETURN TRANSID BV08");
        cicsFailure();
    }

    private void startSweep() {
        if (eq(EIBCALEN, 0) || !eq(CA_EYECATCHER, "BIVC")) {
            BIVCCOMM.initialize();
            CA_EYECATCHER.set("BIVC"); // CA-VALID
        }
        setContext();
        CA_STATE.set("E"); // CA-STATE-ENTRY
        WS_SWEEP_INPUT.initialize();
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendScreen();
    }

    private void setContext() {
        CA_PROGRAM.set(WS_PROGRAM);
        CA_FUNCTION.set(WS_FUNCTION);
        CA_SCREEN.set(WS_SCREEN_ID);
        CA_BUSINESS_DATE.set(WS_BUSINESS_DATE);
        CA_AUDIT_STATE.set(CTL_AUDIT_STATE);
    }

    private void readControl() {
        CTL_KEY.set(1); // CTL-KEY-FIXED
        respond(task.read("BICTL", BICTL_REC, CTL_KEY, false));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("READ-CONTROL");
            ER_COMMAND.set("READ BICTL");
            ER_FILE.set("BICTL");
            ER_RIDFLD.set(CTL_KEY);
            fileFailure();
        }
        ED_DATE.set(CTL_BUS_DATE);
        ED_FUNCTION.set("F"); // ED-DATE-FROM-NUMBER
        callEditServices();
        if (!eq(ED_RC, 0) || eq(CTL_BUS_DATE, 0)) {
            ER_PARAGRAPH.set("READ-CONTROL");
            ER_COMMAND.set("READ BICTL");
            ER_DETAIL.set("CTL-BUS-DATE IS NOT A VALID BUSINESS DATE");
            leaveForErrorHandler();
        }
        WS_DATE_TEXT.set(ED_DATE_TEXT);
        WS_BUSINESS_DATE.set(CTL_BUS_DATE);
    }

    private void returnToMenu() {
        CA_INPUT.set(" ");
        CA_NEXT_MSG_ID.set(" ");
        CA_STATE.set("E"); // CA-STATE-ENTRY
        task.transfer("BIVO00", BIVCCOMM);
        ER_PARAGRAPH.set("RETURN-TO-MENU");
        ER_COMMAND.set("XCTL BIVO00");
        cicsFailure();
    }

    private void rejectKey() {
        ED_MSG_ID.set("BI002E");
        formatMessage();
        WS_SEND_MODE.set("E"); // WS-SEND-ERASE
        sendScreen();
    }

    private void receiveScreen() {
        respond(task.receive(Maps.BI08A, BI08AI));
        if (eq(WS_RESP, Cics.NORMAL)) {
            SW_SCOPE.set(SCOPEI);
        } else if (eq(WS_RESP, Cics.MAPFAIL)) {
            SW_SCOPE.set(" ");
        } else {
            ER_PARAGRAPH.set("RECEIVE-SCREEN");
            ER_COMMAND.set("RECEIVE MAP BI08A");
            cicsFailure();
        }
        SW_SCOPE.cleanInput();
        SW_SCOPE.set(upperCase(SW_SCOPE));
    }

    private void sendScreen() {
        buildMap();
        if (eq(WS_SEND_MODE, "E")) {
            respond(task.send(Maps.BI08A, BI08AI, true, false));
        } else {
            respond(task.send(Maps.BI08A, BI08AI, false, false));
        }
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("SEND-SCREEN");
            ER_COMMAND.set("SEND MAP BI08A");
            cicsFailure();
        }
    }

    private void sendProgress() {
        buildMap();
        respond(task.send(Maps.BI08A, BI08AI, false, true));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("SEND-PROGRESS");
            ER_COMMAND.set("SEND MAP BI08A DATAONLY WAIT");
            cicsFailure();
        }
    }

    private void buildMap() {
        BI08AI.set(LOW);
        HDDATEI.set(WS_DATE_TEXT);
        SCOPEI.set(SW_SCOPE);
        for (WS_ROW.set(1); cmp(WS_ROW, WS_ROW_LIMIT) <= 0; WS_ROW.add(1)) {
            if (cmp(WS_ROW, SW_ROW_COUNT) > 0) {
                MR_FLR.at(WS_ROW, 54).set(" ");
                MR_RMS.at(WS_ROW, 54).set(" ");
                MR_CLN.at(WS_ROW, 54).set(" ");
                MR_SRV.at(WS_ROW, 54).set(" ");
                MR_SKP.at(WS_ROW, 54).set(" ");
                MR_STA.at(WS_ROW, 54).set(" ");
                MR_FLR_A.at(WS_ROW, 54).set(AT_ASKIP_DRK);
                MR_RMS_A.at(WS_ROW, 54).set(AT_ASKIP_DRK);
                MR_CLN_A.at(WS_ROW, 54).set(AT_ASKIP_DRK);
                MR_SRV_A.at(WS_ROW, 54).set(AT_ASKIP_DRK);
                MR_SKP_A.at(WS_ROW, 54).set(AT_ASKIP_DRK);
                MR_STA_A.at(WS_ROW, 54).set(AT_ASKIP_DRK);
            } else {
                MR_FLR.at(WS_ROW, 54).set(SW_FLOOR.at(WS_ROW, 24));
                MR_RMS.at(WS_ROW, 54).set(SW_ROOMS.at(WS_ROW, 24));
                MR_CLN.at(WS_ROW, 54).set(SW_CLEANED.at(WS_ROW, 24));
                MR_SRV.at(WS_ROW, 54).set(SW_SERVICE.at(WS_ROW, 24));
                MR_SKP.at(WS_ROW, 54).set(SW_SKIPPED.at(WS_ROW, 24));
                MR_STA.at(WS_ROW, 54).set(SW_STATE.at(WS_ROW, 24));
                MR_FLR_A.at(WS_ROW, 54).set(AT_ASKIP);
                MR_RMS_A.at(WS_ROW, 54).set(AT_ASKIP);
                MR_CLN_A.at(WS_ROW, 54).set(AT_ASKIP);
                MR_SRV_A.at(WS_ROW, 54).set(AT_ASKIP);
                MR_SKP_A.at(WS_ROW, 54).set(AT_ASKIP);
                MR_STA_A.at(WS_ROW, 54).set(AT_ASKIP);
            }
        }
        TROOMSI.set(SW_TROOMS);
        TCLEANI.set(SW_TCLEANED);
        TSERVI.set(SW_TSERVICE);
        TSKIPI.set(SW_TSKIPPED);
        BARI.set(SW_BAR);
        PCTI.set(SW_PCT);
        setAttributes();
        MSGLINEI.set(WS_MESSAGE);
        CA_INPUT.part(1, WS_SWEEP_INPUT.width).set(WS_SWEEP_INPUT);
    }

    private void setAttributes() {
        if (eq(WS_ERROR_FIELD, "S")) {
            SCOPEA.set(AT_UNPROT_BRT_FSET);
        } else {
            SCOPEA.set(AT_UNPROT_FSET);
        }
        SCOPEL.set(AT_CURSOR_LENGTH);
    }

    private void checkAndRun() {
        receiveScreen();
        clearResults();
        checkScope();
        if (eq(WS_ERROR_FIELD, " ")) {
            countFloors();
            checkFloors();
        }
        if (!eq(WS_ERROR_FIELD, " ")) {
            // Continue.
        } else if (eq(CA_AUDIT_STATE, "R")) {
            ED_MSG_ID.set("BI004E");
            formatMessage();
        } else if (eq(WS_FLOOR_COUNT, 0)) {
            finishEmpty();
        } else {
            runSweep();
        }
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
    }

    private void clearResults() {
        SW_ROW_COUNT.set(0);
        SW_TOTALS.set(" ");
        SW_BAR.set(" ");
        SW_PCT.set(" ");
        for (WS_ROW.set(1); cmp(WS_ROW, WS_ROW_LIMIT) <= 0; WS_ROW.add(1)) {
            SW_ROW.at(WS_ROW, 24).set(" ");
        }
    }

    private void checkScope() {
        if (eq(SW_SCOPE, " ")) {
            ED_MSG_ID.set("BI009E");
            formatMessage();
            WS_ERROR_FIELD.set("S"); // WS-ERROR-SCOPE
        } else if (eq(SW_SCOPE, "A")) {
            WS_FLOOR_LOW.set(1);
            WS_FLOOR_HIGH.set(9);
        } else if (cmp(SW_SCOPE, "1") >= 0 && cmp(SW_SCOPE, "9") <= 0) {
            WS_FLOOR_LOW.set(SW_SCOPE);
            WS_FLOOR_HIGH.set(WS_FLOOR_LOW);
        } else {
            ED_MSG_ID.set("BI801E");
            formatMessage();
            WS_ERROR_FIELD.set("S"); // WS-ERROR-SCOPE
        }
    }

    private void countFloors() {
        WS_FLOOR_SEEN.initialize();
        WS_FLOOR_TABLE.initialize();
        WS_ROOMS_IN_SCOPE.set(0);
        WS_BROWSE_KEY.set(times(WS_FLOOR_LOW, 100));
        startRoomBrowse();
        while (!eq(WS_BROWSE_STATE, "E")) {
            nextRoom();
            if (eq(WS_BROWSE_STATE, "M")) {
                if (cmp(ROM_FLOOR, WS_FLOOR_HIGH) > 0) {
                    WS_BROWSE_STATE.set("E"); // WS-BROWSE-DONE
                } else {
                    if (cmp(ROM_FLOOR, WS_FLOOR_LOW) >= 0) {
                        WS_SEEN_ROOMS.at(ROM_FLOOR, 3).add(1);
                        WS_ROOMS_IN_SCOPE.add(1);
                    }
                }
            }
        }
        endRoomBrowse();
        for (WS_ROW.set(WS_FLOOR_LOW); cmp(WS_ROW, WS_FLOOR_HIGH) <= 0; WS_ROW.add(1)) {
            if (cmp(WS_SEEN_ROOMS.at(WS_ROW, 3), 0) > 0) {
                WS_FLOOR_COUNT.add(1);
                WS_FLOOR_NO.at(WS_FLOOR_COUNT, 4).set(WS_ROW);
                WS_FLOOR_ROOMS.at(WS_FLOOR_COUNT, 4).set(WS_SEEN_ROOMS.at(WS_ROW, 3));
            }
        }
    }

    private void checkFloors() {
        if (eq(WS_FLOOR_COUNT, 0) && !eq(SW_SCOPE, "A")) {
            ED_VALUES.set(" ");
            ED_VALUE.at(1, 20).set(SW_SCOPE);
            ED_MSG_ID.set("BI802E");
            formatMessageValues();
            WS_ERROR_FIELD.set("S"); // WS-ERROR-SCOPE
        }
    }

    private void finishEmpty() {
        WS_ROOMS_DONE.set(0);
        CA_SWEEP_CLEANED.set(0);
        CA_SWEEP_SERVICE.set(0);
        CA_SWEEP_SKIPPED.set(0);
        showTotals();
        finishSweep();
    }

    private void runSweep() {
        CA_STATE.set("L"); // CA-STATE-LOOP
        SW_ROW_COUNT.set(WS_FLOOR_COUNT);
        for (WS_STEP.set(1); cmp(WS_STEP, WS_FLOOR_COUNT) <= 0; WS_STEP.add(1)) {
            SW_FLOOR.at(WS_STEP, 24).set(WS_FLOOR_NO.at(WS_STEP, 4));
            SW_STATE.at(WS_STEP, 24).set(WS_STATE_WAITING);
        }
        WS_ROOMS_DONE.set(0);
        CA_SWEEP_CLEANED.set(0);
        CA_SWEEP_SERVICE.set(0);
        CA_SWEEP_SKIPPED.set(0);
        showTotals();
        // Preserve this task's fields across WAIT. The initial send
        // precedes the first floor, then each floor has two more sends.
        WS_STEP.set(0);
        task.resumeAt(this::nextFloor);
        sendProgress();
    }

    private void nextFloor() {
        WS_STEP.add(1);
        if (cmp(WS_STEP, WS_FLOOR_COUNT) <= 0) {
            sweepFloor();
            return;
        }
        finishSweep();
        CA_STATE.set("E"); // CA-STATE-ENTRY
        WS_SEND_MODE.set("D");
        sendScreen();
        endTask();
    }

    private void sweepFloor() {
        CA_FLOOR.set(WS_FLOOR_NO.at(WS_STEP, 4));
        SW_STATE.at(WS_STEP, 24).set(WS_STATE_RUNNING);
        WS_MESSAGE.set(" ");
        task.resumeAt(this::processFloor);
        sendProgress();
    }

    // Re-browse after the running screen so intervening updates are visible.
    private void processFloor() {
        WS_STEP_ROOMS.set(0);
        WS_STEP_CLEANED.set(0);
        WS_STEP_SERVICE.set(0);
        WS_STEP_SKIPPED.set(0);
        loadFloorRooms();
        for (WS_ROOM_IX.set(1); cmp(WS_ROOM_IX, WS_ROOM_COUNT) <= 0; WS_ROOM_IX.add(1)) {
            sweepRoom();
        }
        commitFloor();
        endFloor();
        task.resumeAt(this::nextFloor);
        sendProgress();
    }

    private void endFloor() {
        SW_STATE.at(WS_STEP, 24).set(WS_STATE_DONE);
        WS_COUNT_EDIT.set(WS_STEP_ROOMS);
        SW_ROOMS.at(WS_STEP, 24).set(WS_COUNT_EDIT);
        WS_COUNT_EDIT.set(WS_STEP_CLEANED);
        SW_CLEANED.at(WS_STEP, 24).set(WS_COUNT_EDIT);
        WS_COUNT_EDIT.set(WS_STEP_SERVICE);
        SW_SERVICE.at(WS_STEP, 24).set(WS_COUNT_EDIT);
        WS_COUNT_EDIT.set(WS_STEP_SKIPPED);
        SW_SKIPPED.at(WS_STEP, 24).set(WS_COUNT_EDIT);
        WS_ROOMS_DONE.add(WS_STEP_ROOMS);
        CA_SWEEP_CLEANED.add(WS_STEP_CLEANED);
        CA_SWEEP_SERVICE.add(WS_STEP_SERVICE);
        CA_SWEEP_SKIPPED.add(WS_STEP_SKIPPED);
        showTotals();
        ED_VALUES.set(" ");
        ED_VALUE.at(1, 20).set(CA_FLOOR);
        WS_COUNT_EDIT.set(WS_STEP);
        ED_VALUE.at(2, 20).set(trim(WS_COUNT_EDIT));
        ED_VALUE.at(3, 20).set(WS_FLOOR_COUNT);
        ED_MSG_ID.set("BI803I");
        formatMessageValues();
    }

    private void showTotals() {
        WS_COUNT_EDIT.set(WS_ROOMS_DONE);
        SW_TROOMS.set(WS_COUNT_EDIT);
        WS_COUNT_EDIT.set(CA_SWEEP_CLEANED);
        SW_TCLEANED.set(WS_COUNT_EDIT);
        WS_COUNT_EDIT.set(CA_SWEEP_SERVICE);
        SW_TSERVICE.set(WS_COUNT_EDIT);
        WS_COUNT_EDIT.set(CA_SWEEP_SKIPPED);
        SW_TSKIPPED.set(WS_COUNT_EDIT);
        if (eq(WS_ROOMS_IN_SCOPE, 0)) {
            WS_PERCENT.set(0);
            WS_BAR_LENGTH.set(0);
        } else if (cmp(WS_ROOMS_DONE, WS_ROOMS_IN_SCOPE) >= 0) {
            WS_PERCENT.set(100);
            WS_BAR_LENGTH.set(WS_BAR_SIZE);
        } else {
            WS_PERCENT.set(divide(times(WS_ROOMS_DONE, 100), WS_ROOMS_IN_SCOPE));
            WS_BAR_LENGTH.set(divide(times(WS_ROOMS_DONE, WS_BAR_SIZE), WS_ROOMS_IN_SCOPE));
        }
        showProgress();
    }

    private void showProgress() {
        SW_BAR.set(WS_BAR_OPEN);
        if (cmp(WS_BAR_LENGTH, 0) > 0) {
            SW_BAR.part(1, WS_BAR_LENGTH).set(WS_BAR_DONE.part(1, WS_BAR_LENGTH));
        }
        WS_PERCENT_EDIT.set(WS_PERCENT);
        SW_PCT.set(" ");
        concatenate(SW_PCT, null, WS_PERCENT_EDIT, "%");
    }

    private void finishSweep() {
        WS_PERCENT.set(100);
        WS_BAR_LENGTH.set(WS_BAR_SIZE);
        showProgress();
        ED_VALUES.set(" ");
        WS_COUNT_EDIT.set(WS_ROOMS_DONE);
        ED_VALUE.at(1, 20).set(trim(WS_COUNT_EDIT));
        WS_COUNT_EDIT.set(CA_SWEEP_CLEANED);
        ED_VALUE.at(2, 20).set(trim(WS_COUNT_EDIT));
        WS_COUNT_EDIT.set(CA_SWEEP_SERVICE);
        ED_VALUE.at(3, 20).set(trim(WS_COUNT_EDIT));
        ED_MSG_ID.set("BI804I");
        formatMessageValues();
    }

    private void loadFloorRooms() {
        WS_ROOM_COUNT.set(0);
        WS_BROWSE_KEY.set(times(CA_FLOOR, 100));
        startRoomBrowse();
        while (!eq(WS_BROWSE_STATE, "E")) {
            nextRoom();
            if (eq(WS_BROWSE_STATE, "M")) {
                if (!eq(ROM_FLOOR, CA_FLOOR) || eq(WS_ROOM_COUNT, 99)) {
                    WS_BROWSE_STATE.set("E"); // WS-BROWSE-DONE
                } else {
                    WS_ROOM_COUNT.add(1);
                    WS_ROOM_NO.at(WS_ROOM_COUNT, 3).set(ROM_NUMBER);
                }
            }
        }
        endRoomBrowse();
    }

    private void sweepRoom() {
        ROM_NUMBER.set(WS_ROOM_NO.at(WS_ROOM_IX, 3));
        lockRoom();
        if (eq(WS_RECORD_STATE, "F")) {
            WS_STEP_ROOMS.add(1);
            WS_ROOM_ACTION.set("K"); // WS-ROOM-KEEP
            if (!eq(ROM_STATUS, "S")) {
                WS_STEP_SKIPPED.add(1);
            } else if (!eq(ROM_OCCUPIED_BY, 0) && eq(ROM_HKEEP, "C")) {
                ROM_HKEEP.set("D"); // ROM-DIRTY
                WS_ROOM_ACTION.set("R"); // WS-ROOM-REWRITE
                WS_STEP_SERVICE.add(1);
            } else if (eq(ROM_OCCUPIED_BY, 0) && eq(ROM_HKEEP, "D")) {
                ROM_HKEEP.set("C"); // ROM-CLEAN
                WS_ROOM_ACTION.set("R"); // WS-ROOM-REWRITE
                WS_STEP_CLEANED.add(1);
            } else {
                // Continue.
            }
            if (eq(WS_ROOM_ACTION, "R")) {
                rewriteRoom();
            } else {
                unlockRoom();
            }
        }
    }

    private void rewriteRoom() {
        WS_OLD_COUNT.set(ROM_CHANGE_COUNT);
        nextCount();
        ROM_CHANGE_COUNT.set(WS_NEW_COUNT);
        respond(task.rewrite("BIROM", BIROM_REC));
        ER_PARAGRAPH.set("REWRITE-ROOM");
        ER_COMMAND.set("REWRITE BIROM");
        ER_FILE.set("BIROM");
        ER_RIDFLD.set(ROM_NUMBER);
        checkUpdateResp();
        writeAudit();
    }

    private void nextCount() {
        if (eq(WS_OLD_COUNT, 9999999)) {
            WS_NEW_COUNT.set(0);
        } else {
            WS_NEW_COUNT.set(plus(WS_OLD_COUNT, 1));
        }
    }

    private void writeAudit() {
        BIVCAUD.initialize();
        AU_BUSINESS_DATE.set(WS_BUSINESS_DATE);
        AU_TRANSID.set(EIBTRNID);
        AU_FUNCTION.set(WS_FUNCTION);
        AU_ACTION.set("S");
        AU_FILE.set("ROM");
        WS_ROOM_EDIT.set(ROM_NUMBER);
        AU_KEY.set(WS_ROOM_EDIT);
        AU_TERMID.set(EIBTRMID);
        respond(task.audit(BIVCAUD));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("WRITE-AUDIT");
            ER_COMMAND.set("WRITEQ TD BVAU");
            cicsFailure();
        }
    }

    private void commitFloor() {
        respond(task.commit());
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("COMMIT-FLOOR");
            ER_COMMAND.set("SYNCPOINT");
            cicsFailure();
        }
        CA_FILE_HOLD.set(" "); // CA-FILES-OPEN
    }

    private void updatesOnHold() {
        respond(task.rollback());
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("UPDATES-ON-HOLD");
            ER_COMMAND.set("SYNCPOINT ROLLBACK");
            cicsFailure();
        }
        CA_FILE_HOLD.set("H"); // CA-FILES-HELD
        CA_STATE.set("E"); // CA-STATE-ENTRY
        SW_STATE.at(WS_STEP, 24).set(WS_STATE_WAITING);
        ED_MSG_ID.set("BI004E");
        formatMessage();
        WS_SEND_MODE.set("D"); // WS-SEND-DATA
        sendScreen();
        endTask();
    }

    private void checkUpdateResp() {
        if (eq(WS_RESP, Cics.NORMAL)) {
            // Continue.
        } else if (eq(WS_RESP, Cics.NOTAUTH) || eq(WS_RESP, Cics.INVREQ) || eq(WS_RESP, Cics.DISABLED)) {
            updatesOnHold();
        } else {
            fileFailure();
        }
    }

    private void startRoomBrowse() {
        respond(task.startBrowse("BIROM", WS_BROWSE_KEY, 0));
        if (eq(WS_RESP, Cics.NORMAL)) {
            WS_BROWSE_OPEN.set("S"); // WS-BROWSE-STARTED
            WS_BROWSE_STATE.set("M"); // WS-BROWSE-MORE
        } else if (eq(WS_RESP, Cics.NOTFND)) {
            WS_BROWSE_OPEN.set("C"); // WS-BROWSE-CLOSED
            WS_BROWSE_STATE.set("E"); // WS-BROWSE-DONE
        } else {
            ER_PARAGRAPH.set("START-ROOM-BROWSE");
            ER_COMMAND.set("STARTBR BIROM");
            ER_FILE.set("BIROM");
            ER_RIDFLD.set(WS_BROWSE_KEY);
            fileFailure();
        }
    }

    private void nextRoom() {
        respond(task.browse("BIROM", BIROM_REC, WS_BROWSE_KEY, false));
        if (eq(WS_RESP, Cics.NORMAL)) {
            // Continue.
        } else if (eq(WS_RESP, Cics.ENDFILE)) {
            WS_BROWSE_STATE.set("E"); // WS-BROWSE-DONE
        } else {
            ER_PARAGRAPH.set("NEXT-ROOM");
            ER_COMMAND.set("READNEXT BIROM");
            ER_FILE.set("BIROM");
            ER_RIDFLD.set(WS_BROWSE_KEY);
            fileFailure();
        }
    }

    private void endRoomBrowse() {
        if (eq(WS_BROWSE_OPEN, "S")) {
            respond(task.endBrowse("BIROM"));
            if (!eq(WS_RESP, Cics.NORMAL)) {
                ER_PARAGRAPH.set("END-ROOM-BROWSE");
                ER_COMMAND.set("ENDBR BIROM");
                ER_FILE.set("BIROM");
                fileFailure();
            }
            WS_BROWSE_OPEN.set("C"); // WS-BROWSE-CLOSED
        }
    }

    private void lockRoom() {
        respond(task.read("BIROM", BIROM_REC, ROM_NUMBER, true));
        if (eq(WS_RESP, Cics.NOTFND)) {
            WS_RECORD_STATE.set("G"); // WS-RECORD-GONE
        } else {
            ER_PARAGRAPH.set("LOCK-ROOM");
            ER_COMMAND.set("READ BIROM UPDATE");
            ER_FILE.set("BIROM");
            ER_RIDFLD.set(ROM_NUMBER);
            checkUpdateResp();
            WS_RECORD_STATE.set("F"); // WS-RECORD-FOUND
        }
    }

    private void unlockRoom() {
        respond(task.unlock("BIROM"));
        if (!eq(WS_RESP, Cics.NORMAL)) {
            ER_PARAGRAPH.set("UNLOCK-ROOM");
            ER_COMMAND.set("UNLOCK BIROM");
            ER_FILE.set("BIROM");
            ER_RIDFLD.set(ROM_NUMBER);
            fileFailure();
        }
    }

    private void formatMessage() {
        ED_VALUES.set(" ");
        formatMessageValues();
    }

    private void formatMessageValues() {
        ED_FUNCTION.set("M"); // ED-FORMAT-MESSAGE
        callEditServices();
        WS_MESSAGE.set(ED_MSG_LINE);
    }

    private void callEditServices() {
        edit();
    }

    private void cicsFailure() {
        ER_KIND.set("C"); // ER-KIND-CICS
        ER_RESP.set(WS_RESP);
        ER_RESP2.set(WS_RESP2);
        leaveForErrorHandler();
    }

    private void fileFailure() {
        ER_KIND.set("F"); // ER-KIND-FILE
        ER_RESP.set(WS_RESP);
        ER_RESP2.set(WS_RESP2);
        leaveForErrorHandler();
    }

    private void leaveForErrorHandler() {
        ER_PROGRAM.set(WS_PROGRAM);
        ER_FUNCTION.set(WS_FUNCTION);
        ER_TRANSID.set(EIBTRNID);
        ER_TERMID.set(EIBTRMID);
        respond(task.rollback());
        if (eq(WS_RESP, Cics.NORMAL)) {
            ER_ROLLBACK.set("Y"); // ER-ROLLED-BACK
        }
        task.transfer("BIVE00", BIVCERR);
    }
}
