package inn;

// Date, amount and message editing.
final class BIVR02 extends Cobol {
    final Field WS_MESSAGE_IDS = field(0, 18, "X", 0);
    final Field WS_MSG_BAD_DATE = field(0, 6, "X", 0);
    final Field WS_MSG_BAD_AMOUNT = field(6, 6, "X", 0);
    final Field WS_MSG_EMPTY = field(12, 6, "X", 0);
    final Field WS_SCREEN_DATE = field(18, 10, "X", 0);
    final Field WS_SD_YEAR = field(18, 4, "X", 0);
    final Field WS_SD_DASH_1 = field(22, 1, "X", 0);
    final Field WS_SD_MONTH = field(23, 2, "X", 0);
    final Field WS_SD_DASH_2 = field(25, 1, "X", 0);
    final Field WS_SD_DAY = field(26, 2, "X", 0);
    final Field WS_DATE_DIGITS = field(28, 8, "X", 0);
    final Field WS_DATE_NUMBER = field(36, 8, "D8", 0);
    final Field WS_STORED_DATE = field(44, 8, "X", 0);
    final Field WS_ST_YEAR = field(44, 4, "D4", 0);
    final Field WS_ST_MONTH = field(48, 2, "D2", 0);
    final Field WS_ST_DAY = field(50, 2, "D2", 0);
    final Field WS_AMOUNT_SCAN = field(52, 16, "X", 0);
    final Field WS_LEADING = field(52, 2, "B3", 0);
    final Field WS_TRAILING = field(54, 2, "B3", 0);
    final Field WS_SCAN_POS = field(56, 2, "B3", 0);
    final Field WS_SCAN_END = field(58, 2, "B3", 0);
    final Field WS_WHOLE_DIGITS = field(60, 2, "B3", 0);
    final Field WS_CENT_DIGITS = field(62, 2, "B3", 0);
    final Field WS_POINTS = field(64, 2, "B3", 0);
    final Field WS_SCAN_CHAR = field(66, 1, "X", 0);
    final Field WS_AMOUNT_FLAG = field(67, 1, "X", 0);
    final Field WS_AMOUNT_EDITED = field(68, 11, "-------9.99", 0);
    final Field WS_MESSAGE_WORK = field(79, 273, "X", 0);
    final Field WS_MSG_ID = field(79, 6, "X", 0);
    final Field WS_MSG_TEXT = field(85, 84, "X", 0);
    final Field WS_MSG_FLAG = field(169, 1, "X", 0);
    final Field WS_TEXT_LEN = field(170, 2, "B3", 0);
    final Field WS_TEXT_PTR = field(172, 2, "B3", 0);
    final Field WS_LINE_PTR = field(174, 2, "B3", 0);
    final Field WS_PIECE = field(176, 84, "X", 0);
    final Field WS_PIECE_LEN = field(260, 2, "B3", 0);
    final Field WS_PIECE_END = field(262, 2, "X", 0);
    final Field WS_NAME = field(264, 84, "X", 0);
    final Field WS_VALUE_NO = field(348, 2, "B3", 0);
    final Field WS_VALUE_LEN = field(350, 2, "B3", 0);
    final Field WS_VALUE_COUNT = field(352, 2, "B3", 0);
    final Field BIVCMSGS = field(354, 10980, "X", 0);
    final Field BIVCMSGS_R = field(354, 10980, "X", 0);
    final Field BIVCMSGS_E = field(354, 90, "X", 90);
    final Field BIVCMSGS_ID = field(354, 6, "X", 90);
    final Field BIVCMSGS_TEXT = field(360, 84, "X", 90);
    final Field BIVCEDIT = field(11334, 225, "X", 0);
    final Field ED_INPUT = field(11334, 88, "X", 0);
    final Field ED_FUNCTION = field(11334, 1, "X", 0);
    final Field ED_SIGN = field(11335, 1, "X", 0);
    final Field ED_MSG_ID = field(11336, 6, "X", 0);
    final Field ED_VALUES = field(11342, 80, "X", 0);
    final Field ED_VALUE = field(11342, 20, "X", 20);
    final Field ED_FIELDS = field(11422, 35, "X", 0);
    final Field ED_DATE_TEXT = field(11422, 10, "X", 0);
    final Field ED_DATE = field(11432, 8, "D8", 0);
    final Field ED_AMOUNT_TEXT = field(11440, 12, "X", 0);
    final Field ED_AMOUNT = field(11452, 5, "P9sv2", 0);
    final Field ED_OUTPUT = field(11457, 102, "X", 0);
    final Field ED_MSG_LINE = field(11457, 100, "X", 0);
    final Field ED_RC = field(11557, 2, "D2", 0);
    final Field BIVCMSGS_X = field(11559, 6, "D6", 0);

    // Initialize the copybook fields before applying explicit VALUE clauses.
    BIVR02() {
        super(11565);
        zeros(WS_DATE_NUMBER, 1);
        zeros(WS_ST_YEAR, 1);
        zeros(WS_ST_MONTH, 1);
        zeros(WS_ST_DAY, 1);
        zeros(WS_LEADING, 1);
        zeros(WS_TRAILING, 1);
        zeros(WS_SCAN_POS, 1);
        zeros(WS_SCAN_END, 1);
        zeros(WS_WHOLE_DIGITS, 1);
        zeros(WS_CENT_DIGITS, 1);
        zeros(WS_POINTS, 1);
        zeros(WS_AMOUNT_EDITED, 1);
        zeros(WS_TEXT_LEN, 1);
        zeros(WS_TEXT_PTR, 1);
        zeros(WS_LINE_PTR, 1);
        zeros(WS_PIECE_LEN, 1);
        zeros(WS_VALUE_NO, 1);
        zeros(WS_VALUE_LEN, 1);
        zeros(WS_VALUE_COUNT, 1);
        zeros(ED_DATE, 1);
        zeros(ED_AMOUNT, 1);
        zeros(ED_RC, 1);
        saveDefaults();
        move("BI006E", WS_MSG_BAD_DATE);
        move("BI008E", WS_MSG_BAD_AMOUNT);
        move("BI009E", WS_MSG_EMPTY);
        move(4, WS_VALUE_COUNT);
        move("BI001E", field(354, 6, "X", 0));
        move("Selection must be a number from 1 to 8.", field(360, 39, "X", 0));
        move("BI002E", field(444, 6, "X", 0));
        move("That key does nothing on this screen.", field(450, 37, "X", 0));
        move("BI003I", field(534, 6, "X", 0));
        move("Session ended. Thank you for using Big Iron Inn.", field(540, 48, "X", 0));
        move("BI004E", field(624, 6, "X", 0));
        move("The night audit is running; updates are on hold ", field(630, 48, "X", 0));
        move("until it ends.", field(678, 14, "X", 0));
        move("BI005E", field(714, 6, "X", 0));
        move("Another user changed this data meanwhile. Review ", field(720, 49, "X", 0));
        move("it and try again.", field(769, 17, "X", 0));
        move("BI006E", field(804, 6, "X", 0));
        move("Enter a valid calendar date as YYYY-MM-DD.", field(810, 42, "X", 0));
        move("BI007I", field(894, 6, "X", 0));
        move("Nothing was changed.", field(900, 20, "X", 0));
        move("BI008E", field(984, 6, "X", 0));
        move("Enter an amount with up to 7 digits and 2 ", field(990, 42, "X", 0));
        move("decimals, without commas.", field(1032, 25, "X", 0));
        move("BI009E", field(1074, 6, "X", 0));
        move("This field must not be empty.", field(1080, 29, "X", 0));
        move("BI010E", field(1164, 6, "X", 0));
        move("The record no longer exists; another user removed ", field(1170, 50, "X", 0));
        move("it.", field(1220, 3, "X", 0));
        move("BI011E", field(1254, 6, "X", 0));
        move("Reservation number not found.", field(1260, 29, "X", 0));
        move("BI012E", field(1344, 6, "X", 0));
        move("Guest number not found.", field(1350, 23, "X", 0));
        move("BI013E", field(1434, 6, "X", 0));
        move("Room type not found.", field(1440, 20, "X", 0));
        move("BI014W", field(1524, 6, "X", 0));
        move("This is the first page.", field(1530, 23, "X", 0));
        move("BI015W", field(1614, 6, "X", 0));
        move("This is the last page.", field(1620, 22, "X", 0));
        move("BI016E", field(1704, 6, "X", 0));
        move("Action must be A, C, D or I.", field(1710, 28, "X", 0));
        move("BI017I", field(1794, 6, "X", 0));
        move("Entries checked. Press F10 to save them or F12 to ", field(1800, 50, "X", 0));
        move("change them.", field(1850, 12, "X", 0));
        move("BI018W", field(1884, 6, "X", 0));
        move("Press F10 to delete this record or F12 to keep it.", field(1890, 50, "X", 0));
        move("BI019E", field(1974, 6, "X", 0));
        move("Nothing is waiting for confirmation; press Enter ", field(1980, 49, "X", 0));
        move("first.", field(2029, 6, "X", 0));
        move("BI020E", field(2064, 6, "X", 0));
        move("The arrival date cannot be before the business ", field(2070, 47, "X", 0));
        move("date.", field(2117, 5, "X", 0));
        move("BI021E", field(2154, 6, "X", 0));
        move("The departure date must be later than the arrival ", field(2160, 50, "X", 0));
        move("date.", field(2210, 5, "X", 0));
        move("BI022E", field(2244, 6, "X", 0));
        move("A stay may last from 1 to 14 nights.", field(2250, 36, "X", 0));
        move("BI023E", field(2334, 6, "X", 0));
        move("The arrival date may be at most 365 days after ", field(2340, 47, "X", 0));
        move("the business date.", field(2387, 18, "X", 0));
        move("BI024E", field(2424, 6, "X", 0));
        move("Enter the number of guests as a digit from 1 to 9.", field(2430, 50, "X", 0));
        move("BI025E", field(2514, 6, "X", 0));
        move("Enter a number in this field.", field(2520, 29, "X", 0));
        move("BI101I", field(2604, 6, "X", 0));
        move("Free rooms for {{nights}} nights shown. Mark a ", field(2610, 47, "X", 0));
        move("type with S and press F6 to book.", field(2657, 33, "X", 0));
        move("BI102W", field(2694, 6, "X", 0));
        move("No room type has a free room on every night of ", field(2700, 47, "X", 0));
        move("these dates.", field(2747, 12, "X", 0));
        move("BI103E", field(2784, 6, "X", 0));
        move("Mark exactly one room type with S before pressing ", field(2790, 50, "X", 0));
        move("F6.", field(2840, 3, "X", 0));
        move("BI104E", field(2874, 6, "X", 0));
        move("Only S is allowed in the selection column.", field(2880, 42, "X", 0));
        move("BI105E", field(2964, 6, "X", 0));
        move("The selected room type has no free room for these ", field(2970, 50, "X", 0));
        move("dates.", field(3020, 6, "X", 0));
        move("BI106I", field(3054, 6, "X", 0));
        move("Enter the guest number and any deposit, then ", field(3060, 45, "X", 0));
        move("press Enter.", field(3105, 12, "X", 0));
        move("BI201E", field(3144, 6, "X", 0));
        move("Action must be N, C, X or I.", field(3150, 28, "X", 0));
        move("BI205E", field(3234, 6, "X", 0));
        move("Room type {{type}} takes at most {{max}} guests.", field(3240, 48, "X", 0));
        move("BI206E", field(3324, 6, "X", 0));
        move("No room of this type is free on every night of ", field(3330, 47, "X", 0));
        move("the stay.", field(3377, 9, "X", 0));
        move("BI207I", field(3414, 6, "X", 0));
        move("Booking checked. Press F10 to confirm it or F12 ", field(3420, 48, "X", 0));
        move("to change the entries.", field(3468, 22, "X", 0));
        move("BI208I", field(3504, 6, "X", 0));
        move("Reservation {{res-no}} is booked; estimated stay ", field(3510, 49, "X", 0));
        move("total {{amount}}.", field(3559, 17, "X", 0));
        move("BI209E", field(3594, 6, "X", 0));
        move("Only booked reservations change or cancel; this ", field(3600, 48, "X", 0));
        move("one is {{status}}.", field(3648, 18, "X", 0));
        move("BI210I", field(3684, 6, "X", 0));
        move("Change checked. Press F10 to save it or F12 to ", field(3690, 47, "X", 0));
        move("change the entries.", field(3737, 19, "X", 0));
        move("BI211I", field(3774, 6, "X", 0));
        move("Reservation {{res-no}} is changed.", field(3780, 34, "X", 0));
        move("BI212I", field(3864, 6, "X", 0));
        move("Canceling is free of charge. Press F10 to cancel ", field(3870, 49, "X", 0));
        move("the reservation.", field(3919, 16, "X", 0));
        move("BI213W", field(3954, 6, "X", 0));
        move("A late fee of {{amount}} applies. Press F10 to ", field(3960, 47, "X", 0));
        move("cancel anyway.", field(4007, 14, "X", 0));
        move("BI214I", field(4044, 6, "X", 0));
        move("Reservation {{res-no}} is canceled; the folio ", field(4050, 46, "X", 0));
        move("balance is {{amount}}.", field(4096, 22, "X", 0));
        move("BI215E", field(4134, 6, "X", 0));
        move("The deposit cannot exceed the estimated stay ", field(4140, 45, "X", 0));
        move("total of {{amount}}.", field(4185, 20, "X", 0));
        move("BI216I", field(4224, 6, "X", 0));
        move("Reservation shown.", field(4230, 18, "X", 0));
        move("BI217I", field(4314, 6, "X", 0));
        move("Change the room type, dates or guests, then press ", field(4320, 50, "X", 0));
        move("Enter.", field(4370, 6, "X", 0));
        move("BI218E", field(4404, 6, "X", 0));
        move("Nothing was changed; change a field or press F12.", field(4410, 49, "X", 0));
        move("BI301E", field(4494, 6, "X", 0));
        move("Enter a guest number or an arrival date, but not ", field(4500, 49, "X", 0));
        move("both.", field(4549, 5, "X", 0));
        move("BI302E", field(4584, 6, "X", 0));
        move("Status filter must be blank, B, I, O, C or N.", field(4590, 45, "X", 0));
        move("BI303W", field(4674, 6, "X", 0));
        move("No reservation matches the selection.", field(4680, 37, "X", 0));
        move("BI304I", field(4764, 6, "X", 0));
        move("Page {{page}} shown. Enter S beside a line to see ", field(4770, 50, "X", 0));
        move("the reservation.", field(4820, 16, "X", 0));
        move("BI305E", field(4854, 6, "X", 0));
        move("Mark only one line with S.", field(4860, 26, "X", 0));
        move("BI306E", field(4944, 6, "X", 0));
        move("Only S is allowed in the selection column.", field(4950, 42, "X", 0));
        move("BI401E", field(5034, 6, "X", 0));
        move("Only a booked reservation can be checked in; this ", field(5040, 50, "X", 0));
        move("one is {{status}}.", field(5090, 18, "X", 0));
        move("BI402E", field(5124, 6, "X", 0));
        move("Check-in is possible only on the arrival date, ", field(5130, 47, "X", 0));
        move("{{date}}.", field(5177, 9, "X", 0));
        move("BI403E", field(5214, 6, "X", 0));
        move("Room {{room}} does not exist.", field(5220, 29, "X", 0));
        move("BI404E", field(5304, 6, "X", 0));
        move("Room {{room}} is not of room type {{type}}.", field(5310, 43, "X", 0));
        move("BI405E", field(5394, 6, "X", 0));
        move("Room {{room}} is out of service.", field(5400, 32, "X", 0));
        move("BI406E", field(5484, 6, "X", 0));
        move("Room {{room}} is occupied.", field(5490, 26, "X", 0));
        move("BI407E", field(5574, 6, "X", 0));
        move("Room {{room}} has not been cleaned yet.", field(5580, 39, "X", 0));
        move("BI408W", field(5664, 6, "X", 0));
        move("No clean free room of this type yet; try again ", field(5670, 47, "X", 0));
        move("after housekeeping.", field(5717, 19, "X", 0));
        move("BI409I", field(5754, 6, "X", 0));
        move("Check the reservation and room, then press F10 to ", field(5760, 50, "X", 0));
        move("check in.", field(5810, 9, "X", 0));
        move("BI410I", field(5844, 6, "X", 0));
        move("The guest is checked in to room {{room}}.", field(5850, 41, "X", 0));
        move("BI501E", field(5934, 6, "X", 0));
        move("Lines can be posted only while the guest is ", field(5940, 44, "X", 0));
        move("checked in.", field(5984, 11, "X", 0));
        move("BI502E", field(6024, 6, "X", 0));
        move("Charge code not found.", field(6030, 22, "X", 0));
        move("BI503E", field(6114, 6, "X", 0));
        move("Charge code {{code}} is posted by the system only.", field(6120, 50, "X", 0));
        move("BI504E", field(6204, 6, "X", 0));
        move("The amount must be from 0.01 to 9999.99.", field(6210, 40, "X", 0));
        move("BI505I", field(6294, 6, "X", 0));
        move("Line {{seq}} is posted; the balance is now ", field(6300, 43, "X", 0));
        move("{{amount}}.", field(6343, 11, "X", 0));
        move("BI506I", field(6384, 6, "X", 0));
        move("Adds {{nights}} nights; due {{amount}}. Enter the ", field(6390, 50, "X", 0));
        move("payment and press F10.", field(6440, 22, "X", 0));
        move("BI507E", field(6474, 6, "X", 0));
        move("Payment method must be CA for cash or CC for card.", field(6480, 50, "X", 0));
        move("BI508E", field(6564, 6, "X", 0));
        move("The payment must equal the balance due of ", field(6570, 42, "X", 0));
        move("{{amount}}.", field(6612, 11, "X", 0));
        move("BI509I", field(6654, 6, "X", 0));
        move("The guest left room {{room}}; the folio is closed ", field(6660, 50, "X", 0));
        move("with a zero balance.", field(6710, 20, "X", 0));
        move("BI510I", field(6744, 6, "X", 0));
        move("Folio shown; the balance is {{amount}}.", field(6750, 39, "X", 0));
        move("BI511I", field(6834, 6, "X", 0));
        move("Posting checked. Press F10 to post it or F12 to ", field(6840, 48, "X", 0));
        move("change it.", field(6888, 10, "X", 0));
        move("BI512E", field(6924, 6, "X", 0));
        move("Only a checked-in guest can be checked out.", field(6930, 43, "X", 0));
        move("BI603E", field(7014, 6, "X", 0));
        move("The last name must start with a letter.", field(7020, 39, "X", 0));
        move("BI604E", field(7104, 6, "X", 0));
        move("Country must be a two-letter code such as US or ", field(7110, 48, "X", 0));
        move("NL.", field(7158, 3, "X", 0));
        move("BI605E", field(7194, 6, "X", 0));
        move("Phone may hold only digits, spaces and the ", field(7200, 43, "X", 0));
        move("characters + - ( ).", field(7243, 19, "X", 0));
        move("BI606E", field(7284, 6, "X", 0));
        move("Email must look like name@domain.tld, without ", field(7290, 46, "X", 0));
        move("spaces.", field(7336, 7, "X", 0));
        move("BI607E", field(7374, 6, "X", 0));
        move("Loyalty level must be N, S or G.", field(7380, 32, "X", 0));
        move("BI609I", field(7464, 6, "X", 0));
        move("Guest {{guest-no}} is added.", field(7470, 28, "X", 0));
        move("BI610I", field(7554, 6, "X", 0));
        move("Guest {{guest-no}} is changed.", field(7560, 30, "X", 0));
        move("BI612I", field(7644, 6, "X", 0));
        move("Guest {{guest-no}} is deleted.", field(7650, 30, "X", 0));
        move("BI613E", field(7734, 6, "X", 0));
        move("The guest has open reservations and cannot be ", field(7740, 46, "X", 0));
        move("deleted.", field(7786, 8, "X", 0));
        move("BI614E", field(7824, 6, "X", 0));
        move("The guest has stay history and cannot be deleted.", field(7830, 49, "X", 0));
        move("BI615I", field(7914, 6, "X", 0));
        move("Guest shown.", field(7920, 12, "X", 0));
        move("BI702E", field(8004, 6, "X", 0));
        move("Room number needs 3 digits: floor 1 to 9, then ", field(8010, 47, "X", 0));
        move("room 01 to 99.", field(8057, 14, "X", 0));
        move("BI703E", field(8094, 6, "X", 0));
        move("Room {{room}} already exists.", field(8100, 29, "X", 0));
        move("BI704E", field(8184, 6, "X", 0));
        move("Room not found.", field(8190, 15, "X", 0));
        move("BI705E", field(8274, 6, "X", 0));
        move("Status must be S for in service or O for out of ", field(8280, 48, "X", 0));
        move("service.", field(8328, 8, "X", 0));
        move("BI706E", field(8364, 6, "X", 0));
        move("Housekeeping state must be C for clean or D for ", field(8370, 48, "X", 0));
        move("dirty.", field(8418, 6, "X", 0));
        move("BI707E", field(8454, 6, "X", 0));
        move("Room {{room}} is occupied; no service change, ", field(8460, 46, "X", 0));
        move("retype or delete now.", field(8506, 21, "X", 0));
        move("BI708E", field(8544, 6, "X", 0));
        move("This change would overbook room type {{type}} on ", field(8550, 49, "X", 0));
        move("{{date}}.", field(8599, 9, "X", 0));
        move("BI709E", field(8634, 6, "X", 0));
        move("Room {{room}} appears in reservations and cannot ", field(8640, 49, "X", 0));
        move("be deleted.", field(8689, 11, "X", 0));
        move("BI710E", field(8724, 6, "X", 0));
        move("Room type code must be three letters from A to Z.", field(8730, 49, "X", 0));
        move("BI711E", field(8814, 6, "X", 0));
        move("Room type {{type}} already exists.", field(8820, 34, "X", 0));
        move("BI712E", field(8904, 6, "X", 0));
        move("Beds must be from 1 to 4, and maximum occupancy ", field(8910, 48, "X", 0));
        move("from the beds up to 6.", field(8958, 22, "X", 0));
        move("BI713E", field(8994, 6, "X", 0));
        move("Nightly rate must be from 1.00 to 9999.99.", field(9000, 42, "X", 0));
        move("BI714E", field(9084, 6, "X", 0));
        move("Room type {{type}} has rooms or reservations; it ", field(9090, 49, "X", 0));
        move("cannot be deleted.", field(9139, 18, "X", 0));
        move("BI715I", field(9174, 6, "X", 0));
        move("Room {{room}} is added.", field(9180, 23, "X", 0));
        move("BI716I", field(9264, 6, "X", 0));
        move("Room {{room}} is changed.", field(9270, 25, "X", 0));
        move("BI717I", field(9354, 6, "X", 0));
        move("Room {{room}} is deleted.", field(9360, 25, "X", 0));
        move("BI718I", field(9444, 6, "X", 0));
        move("Room type {{type}} is added.", field(9450, 28, "X", 0));
        move("BI719I", field(9534, 6, "X", 0));
        move("Room type {{type}} is changed; a new rate applies ", field(9540, 50, "X", 0));
        move("to later bookings.", field(9590, 18, "X", 0));
        move("BI720I", field(9624, 6, "X", 0));
        move("Room type {{type}} is deleted.", field(9630, 30, "X", 0));
        move("BI723E", field(9714, 6, "X", 0));
        move("A booked reservation of this type has more guests ", field(9720, 50, "X", 0));
        move("than the new maximum.", field(9770, 21, "X", 0));
        move("BI801E", field(9804, 6, "X", 0));
        move("Scope must be A for all floors or a floor digit ", field(9810, 48, "X", 0));
        move("from 1 to 9.", field(9858, 12, "X", 0));
        move("BI802E", field(9894, 6, "X", 0));
        move("Floor {{floor}} has no rooms.", field(9900, 29, "X", 0));
        move("BI803I", field(9984, 6, "X", 0));
        move("Sweep running: floor {{floor}} done, {{done}} of ", field(9990, 49, "X", 0));
        move("{{floors}} floors.", field(10039, 18, "X", 0));
        move("BI804I", field(10074, 6, "X", 0));
        move("Sweep done: {{rooms}} rooms, {{cleaned}} cleaned, ", field(10080, 50, "X", 0));
        move("{{service}} set for service.", field(10130, 28, "X", 0));
        move("BI901I", field(10164, 6, "X", 0));
        move("Loaded {{count}} records into {{file}}.", field(10170, 39, "X", 0));
        move("BI902E", field(10254, 6, "X", 0));
        move("Record {{number}} of {{file}} rejected: ", field(10260, 40, "X", 0));
        move("{{reason}}.", field(10300, 11, "X", 0));
        move("BI903S", field(10344, 6, "X", 0));
        move("The application store is not empty; the load is ", field(10350, 48, "X", 0));
        move("stopped.", field(10398, 8, "X", 0));
        move("BI904I", field(10434, 6, "X", 0));
        move("Night audit started for business date {{date}}.", field(10440, 47, "X", 0));
        move("BI905I", field(10524, 6, "X", 0));
        move("Night audit resumed in phase {{phase}} after ", field(10530, 45, "X", 0));
        move("reservation {{res-no}}.", field(10575, 23, "X", 0));
        move("BI907I", field(10614, 6, "X", 0));
        move("Night audit finished; the business date is now ", field(10620, 47, "X", 0));
        move("{{date}}.", field(10667, 9, "X", 0));
        move("BI908S", field(10704, 6, "X", 0));
        move("Stopped after {{count}} commits as requested by ", field(10710, 48, "X", 0));
        move("STOPAFTER.", field(10758, 10, "X", 0));
        move("BI909E", field(10794, 6, "X", 0));
        move("Invalid parameter: {{text}}.", field(10800, 28, "X", 0));
        move("BI910I", field(10884, 6, "X", 0));
        move("Invoices printed: {{count}}.", field(10890, 28, "X", 0));
        move("BI911E", field(10974, 6, "X", 0));
        move("Reservation {{res-no}} is not checked out; no ", field(10980, 46, "X", 0));
        move("invoice is printed.", field(11026, 19, "X", 0));
        move("BI912I", field(11064, 6, "X", 0));
        move("Unloaded {{count}} records from {{file}}.", field(11070, 41, "X", 0));
        move("BI913E", field(11154, 6, "X", 0));
        move("The period must start on or after the business ", field(11160, 47, "X", 0));
        move("date and end on or after its start.", field(11207, 35, "X", 0));
        move("BI914I", field(11244, 6, "X", 0));
        move("Control totals: folio net {{amount}}, folio tax ", field(11250, 48, "X", 0));
        move("{{amount}}, deposits {{amount}}.", field(11298, 32, "X", 0));
    }

    // Procedure division. Each p_ method retains the source paragraph name.
    void run() {
        p_EDIT_REQUEST();
    }

    void p_EDIT_REQUEST() {
        move(SPACE, ED_MSG_LINE);
        move(0, ED_RC);
        if (eq(ED_FUNCTION, "D")) {
            p_CHECK_SCREEN_DATE();
        } else if (eq(ED_FUNCTION, "T")) {
            p_CHECK_SCREEN_DATE();
            if (eq(ED_RC, 0)) {
                move(WS_DATE_NUMBER, ED_DATE);
            } else {
                move(ZERO, ED_DATE);
            }
        } else if (eq(ED_FUNCTION, "F")) {
            p_SHOW_STORED_DATE();
        } else if (eq(ED_FUNCTION, "A")) {
            p_CHECK_AMOUNT_TEXT();
        } else if (eq(ED_FUNCTION, "E")) {
            p_SHOW_AMOUNT();
        } else if (eq(ED_FUNCTION, "M")) {
            move(ED_MSG_ID, WS_MSG_ID);
            p_BUILD_MESSAGE_LINE();
            if (eq(WS_MSG_FLAG, "N")) {
                move(8, ED_RC);
            }
        } else {
            move(8, ED_RC);
        }
        return;
    }

    void p_CHECK_SCREEN_DATE() {
        if (eq(ED_DATE_TEXT, SPACE)) {
            move(4, ED_RC);
            move(WS_MSG_EMPTY, WS_MSG_ID);
            p_BUILD_MESSAGE_LINE();
        } else {
            move(ED_DATE_TEXT, WS_SCREEN_DATE);
            if (eq(WS_SD_DASH_1, "-") && eq(WS_SD_DASH_2, "-") && digits(WS_SD_YEAR) && digits(WS_SD_MONTH) && digits(WS_SD_DAY)) {
                appendTo(WS_DATE_DIGITS, null, WS_SD_YEAR, WS_SD_MONTH, WS_SD_DAY);
                move(WS_DATE_DIGITS, WS_DATE_NUMBER);
                if (!eq(testDate(WS_DATE_NUMBER), ZERO)) {
                    p_REJECT_DATE();
                }
            } else {
                p_REJECT_DATE();
            }
        }
    }

    void p_REJECT_DATE() {
        move(8, ED_RC);
        move(WS_MSG_BAD_DATE, WS_MSG_ID);
        p_BUILD_MESSAGE_LINE();
    }

    void p_SHOW_STORED_DATE() {
        move(SPACE, ED_DATE_TEXT);
        if (!eq(ED_DATE, ZERO)) {
            if (eq(testDate(ED_DATE), ZERO)) {
                move(ED_DATE, WS_STORED_DATE);
                appendTo(ED_DATE_TEXT, null, WS_ST_YEAR, "-", WS_ST_MONTH, "-", WS_ST_DAY);
            } else {
                move(8, ED_RC);
            }
        }
    }

    void p_CHECK_AMOUNT_TEXT() {
        move(ZERO, ED_AMOUNT);
        if (eq(ED_AMOUNT_TEXT, SPACE)) {
            move(4, ED_RC);
            move(WS_MSG_EMPTY, WS_MSG_ID);
            p_BUILD_MESSAGE_LINE();
        } else {
            p_SCAN_AMOUNT_TEXT();
            if (eq(WS_AMOUNT_FLAG, "G")) {
                move(numval(ED_AMOUNT_TEXT), ED_AMOUNT);
            } else {
                move(8, ED_RC);
                move(WS_MSG_BAD_AMOUNT, WS_MSG_ID);
                p_BUILD_MESSAGE_LINE();
            }
        }
    }

    void p_SCAN_AMOUNT_TEXT() {
        move(ZERO, WS_LEADING, WS_TRAILING, WS_WHOLE_DIGITS, WS_CENT_DIGITS, WS_POINTS);
        move("G", WS_AMOUNT_FLAG);
        tally(WS_LEADING, ED_AMOUNT_TEXT, "LEADING", SPACE);
        tally(WS_TRAILING, reverse(ED_AMOUNT_TEXT), "LEADING", SPACE);
        move(plus(WS_LEADING, 1), WS_SCAN_POS);
        move(minus(ED_AMOUNT_TEXT.len, WS_TRAILING), WS_SCAN_END);
        move(ED_AMOUNT_TEXT.part(WS_SCAN_POS, 1), WS_SCAN_CHAR);
        if ((eq(WS_SCAN_CHAR, "+") || eq(WS_SCAN_CHAR, "-")) && eq(ED_SIGN, "Y")) {
            move(plus(WS_SCAN_POS, 1), WS_SCAN_POS);
        }
        move(WS_SCAN_POS, WS_SCAN_POS);
        while (!((cmp(WS_SCAN_POS, WS_SCAN_END) > 0) || eq(WS_AMOUNT_FLAG, "B"))) {
            p_SCAN_AMOUNT_CHAR();
            move(plus(WS_SCAN_POS, 1), WS_SCAN_POS);
        }
        if ((cmp(WS_POINTS, 1) > 0) || (cmp(WS_WHOLE_DIGITS, 7) > 0) || (cmp(WS_CENT_DIGITS, 2) > 0) || eq(plus(WS_WHOLE_DIGITS, WS_CENT_DIGITS), ZERO)) {
            move("B", WS_AMOUNT_FLAG);
        }
    }

    void p_SCAN_AMOUNT_CHAR() {
        move(ED_AMOUNT_TEXT.part(WS_SCAN_POS, 1), WS_SCAN_CHAR);
        if ((cmp(WS_SCAN_CHAR, "0") >= 0 && cmp(WS_SCAN_CHAR, "9") <= 0) && eq(WS_POINTS, ZERO)) {
            move(plus(WS_WHOLE_DIGITS, 1), WS_WHOLE_DIGITS);
        } else if ((cmp(WS_SCAN_CHAR, "0") >= 0 && cmp(WS_SCAN_CHAR, "9") <= 0)) {
            move(plus(WS_CENT_DIGITS, 1), WS_CENT_DIGITS);
        } else if (eq(WS_SCAN_CHAR, ".")) {
            move(plus(WS_POINTS, 1), WS_POINTS);
        } else {
            move("B", WS_AMOUNT_FLAG);
        }
    }

    void p_SHOW_AMOUNT() {
        move(ED_AMOUNT, WS_AMOUNT_EDITED);
        move(ZERO, WS_LEADING);
        tally(WS_LEADING, WS_AMOUNT_EDITED, "LEADING", SPACE);
        move(WS_AMOUNT_EDITED.part(plus(WS_LEADING, 1)), ED_AMOUNT_TEXT);
    }

    void p_BUILD_MESSAGE_LINE() {
        move("N", WS_MSG_FLAG);
        if (locate(BIVCMSGS_X, 122, BIVCMSGS_ID, WS_MSG_ID)) {
            move("Y", WS_MSG_FLAG);
            move(BIVCMSGS_TEXT.at(BIVCMSGS_X), WS_MSG_TEXT);
        }
        move(SPACE, ED_MSG_LINE);
        if (eq(WS_MSG_FLAG, "Y")) {
            move(1, WS_LINE_PTR, WS_TEXT_PTR);
            move(ZERO, WS_VALUE_NO, WS_TRAILING);
            appendTo(ED_MSG_LINE, WS_LINE_PTR, WS_MSG_ID, " ");
            tally(WS_TRAILING, reverse(WS_MSG_TEXT), "LEADING", SPACE);
            move(minus(WS_MSG_TEXT.len, WS_TRAILING), WS_TEXT_LEN);
            while (!((cmp(WS_TEXT_PTR, WS_TEXT_LEN) > 0))) {
                p_COPY_TEXT_PIECE();
            }
        }
    }

    void p_COPY_TEXT_PIECE() {
        move(SPACE, WS_PIECE_END);
        move(ZERO, WS_PIECE_LEN);
        splitInto(WS_MSG_TEXT.part(1, WS_TEXT_LEN), "{{", WS_TEXT_PTR, WS_PIECE_END, WS_PIECE_LEN, WS_PIECE);
        if ((cmp(WS_PIECE_LEN, ZERO) > 0)) {
            appendTo(ED_MSG_LINE, WS_LINE_PTR, WS_PIECE.part(1, WS_PIECE_LEN));
        }
        if (eq(WS_PIECE_END, "{{")) {
            splitInto(WS_MSG_TEXT.part(1, WS_TEXT_LEN), "}}", WS_TEXT_PTR, null, null, WS_NAME);
            move(plus(WS_VALUE_NO, 1), WS_VALUE_NO);
            if (!(cmp(WS_VALUE_NO, WS_VALUE_COUNT) > 0)) {
                p_COPY_VALUE();
            }
        }
    }

    void p_COPY_VALUE() {
        move(ZERO, WS_TRAILING);
        tally(WS_TRAILING, reverse(ED_VALUE.at(WS_VALUE_NO)), "LEADING", SPACE);
        move(minus(ED_VALUE.at(WS_VALUE_NO).len, WS_TRAILING), WS_VALUE_LEN);
        if ((cmp(WS_VALUE_LEN, ZERO) > 0)) {
            appendTo(ED_MSG_LINE, WS_LINE_PTR, ED_VALUE.at(WS_VALUE_NO).part(1, WS_VALUE_LEN));
        }
    }
}
