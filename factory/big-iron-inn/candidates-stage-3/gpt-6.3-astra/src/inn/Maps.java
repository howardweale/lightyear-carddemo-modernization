package inn;

// Physical BMS positions and offsets into the corresponding symbolic maps.
final class Maps {
    static final Terminal.Item[] BI00A = {
        new Terminal.Item(1, 2, 5, -1, '0', false, "BI00A"),
        new Terminal.Item(1, 9, 12, -1, '0', false, "BIG IRON INN"),
        new Terminal.Item(1, 23, 9, -1, '0', false, "MAIN MENU"),
        new Terminal.Item(1, 65, 5, -1, '0', false, "Date:"),
        new Terminal.Item(1, 71, 10, 12, '0', false, ""), // HDDATE
        new Terminal.Item(4, 10, 46, -1, '0', false, "Type the number of a function and press Enter."),
        new Terminal.Item(6, 12, 20, -1, '0', false, "1  Room availability"),
        new Terminal.Item(7, 12, 45, -1, '0', false, "2  Reservations: new, change, cancel, inquire"),
        new Terminal.Item(8, 12, 19, -1, '0', false, "3  Reservation list"),
        new Terminal.Item(9, 12, 11, -1, '0', false, "4  Check-in"),
        new Terminal.Item(10, 12, 22, -1, '0', false, "5  Folio and check-out"),
        new Terminal.Item(11, 12, 20, -1, '0', false, "6  Guest maintenance"),
        new Terminal.Item(12, 12, 23, -1, '0', false, "7  Rooms and room types"),
        new Terminal.Item(13, 12, 21, -1, '0', false, "8  Housekeeping sweep"),
        new Terminal.Item(16, 10, 18, -1, '0', false, "Selection . . .  :"),
        new Terminal.Item(16, 29, 1, 27, 'A', true, ""), // MENUSEL
        new Terminal.Item(23, 2, 79, 33, '0', false, ""), // MSGLINE
        new Terminal.Item(24, 2, 28, -1, '0', false, "Enter=Select  F3=End session"),
    };

    static final Terminal.Item[] BI01A = {
        new Terminal.Item(1, 2, 5, -1, '0', false, "BI01A"),
        new Terminal.Item(1, 9, 12, -1, '0', false, "BIG IRON INN"),
        new Terminal.Item(1, 23, 17, -1, '0', false, "ROOM AVAILABILITY"),
        new Terminal.Item(1, 65, 5, -1, '0', false, "Date:"),
        new Terminal.Item(1, 71, 10, 12, '0', false, ""), // HDDATE
        new Terminal.Item(4, 2, 18, -1, '0', false, "Arrival date  .  :"),
        new Terminal.Item(4, 21, 10, 27, 'A', true, ""), // ARRIVAL
        new Terminal.Item(4, 40, 18, -1, '0', false, "Departure date   :"),
        new Terminal.Item(4, 59, 10, 42, 'A', false, ""), // DEPART
        new Terminal.Item(5, 2, 18, -1, '0', false, "Guests  . . . .  :"),
        new Terminal.Item(5, 21, 1, 57, 'A', false, ""), // GUESTS
        new Terminal.Item(5, 40, 18, -1, '0', false, "Nights  . . . .  :"),
        new Terminal.Item(5, 59, 2, 63, '0', false, ""), // NIGHTS
        new Terminal.Item(7, 2, 74, -1, '0', false, "S Type Description                    Beds Max      Rate  Free  Stay total"),
        new Terminal.Item(8, 2, 1, 70, 'A', false, ""), // SEL01
        new Terminal.Item(8, 4, 3, 76, '0', false, ""), // TYP01
        new Terminal.Item(8, 9, 30, 84, '0', false, ""), // DSC01
        new Terminal.Item(8, 41, 1, 119, '0', false, ""), // BED01
        new Terminal.Item(8, 46, 1, 125, '0', false, ""), // MAX01
        new Terminal.Item(8, 49, 9, 131, '0', false, ""), // RAT01
        new Terminal.Item(8, 60, 3, 145, '0', false, ""), // FRE01
        new Terminal.Item(8, 66, 10, 153, '0', false, ""), // TOT01
        new Terminal.Item(9, 2, 1, 168, 'A', false, ""), // SEL02
        new Terminal.Item(9, 4, 3, 174, '0', false, ""), // TYP02
        new Terminal.Item(9, 9, 30, 182, '0', false, ""), // DSC02
        new Terminal.Item(9, 41, 1, 217, '0', false, ""), // BED02
        new Terminal.Item(9, 46, 1, 223, '0', false, ""), // MAX02
        new Terminal.Item(9, 49, 9, 229, '0', false, ""), // RAT02
        new Terminal.Item(9, 60, 3, 243, '0', false, ""), // FRE02
        new Terminal.Item(9, 66, 10, 251, '0', false, ""), // TOT02
        new Terminal.Item(10, 2, 1, 266, 'A', false, ""), // SEL03
        new Terminal.Item(10, 4, 3, 272, '0', false, ""), // TYP03
        new Terminal.Item(10, 9, 30, 280, '0', false, ""), // DSC03
        new Terminal.Item(10, 41, 1, 315, '0', false, ""), // BED03
        new Terminal.Item(10, 46, 1, 321, '0', false, ""), // MAX03
        new Terminal.Item(10, 49, 9, 327, '0', false, ""), // RAT03
        new Terminal.Item(10, 60, 3, 341, '0', false, ""), // FRE03
        new Terminal.Item(10, 66, 10, 349, '0', false, ""), // TOT03
        new Terminal.Item(11, 2, 1, 364, 'A', false, ""), // SEL04
        new Terminal.Item(11, 4, 3, 370, '0', false, ""), // TYP04
        new Terminal.Item(11, 9, 30, 378, '0', false, ""), // DSC04
        new Terminal.Item(11, 41, 1, 413, '0', false, ""), // BED04
        new Terminal.Item(11, 46, 1, 419, '0', false, ""), // MAX04
        new Terminal.Item(11, 49, 9, 425, '0', false, ""), // RAT04
        new Terminal.Item(11, 60, 3, 439, '0', false, ""), // FRE04
        new Terminal.Item(11, 66, 10, 447, '0', false, ""), // TOT04
        new Terminal.Item(12, 2, 1, 462, 'A', false, ""), // SEL05
        new Terminal.Item(12, 4, 3, 468, '0', false, ""), // TYP05
        new Terminal.Item(12, 9, 30, 476, '0', false, ""), // DSC05
        new Terminal.Item(12, 41, 1, 511, '0', false, ""), // BED05
        new Terminal.Item(12, 46, 1, 517, '0', false, ""), // MAX05
        new Terminal.Item(12, 49, 9, 523, '0', false, ""), // RAT05
        new Terminal.Item(12, 60, 3, 537, '0', false, ""), // FRE05
        new Terminal.Item(12, 66, 10, 545, '0', false, ""), // TOT05
        new Terminal.Item(13, 2, 1, 560, 'A', false, ""), // SEL06
        new Terminal.Item(13, 4, 3, 566, '0', false, ""), // TYP06
        new Terminal.Item(13, 9, 30, 574, '0', false, ""), // DSC06
        new Terminal.Item(13, 41, 1, 609, '0', false, ""), // BED06
        new Terminal.Item(13, 46, 1, 615, '0', false, ""), // MAX06
        new Terminal.Item(13, 49, 9, 621, '0', false, ""), // RAT06
        new Terminal.Item(13, 60, 3, 635, '0', false, ""), // FRE06
        new Terminal.Item(13, 66, 10, 643, '0', false, ""), // TOT06
        new Terminal.Item(14, 2, 1, 658, 'A', false, ""), // SEL07
        new Terminal.Item(14, 4, 3, 664, '0', false, ""), // TYP07
        new Terminal.Item(14, 9, 30, 672, '0', false, ""), // DSC07
        new Terminal.Item(14, 41, 1, 707, '0', false, ""), // BED07
        new Terminal.Item(14, 46, 1, 713, '0', false, ""), // MAX07
        new Terminal.Item(14, 49, 9, 719, '0', false, ""), // RAT07
        new Terminal.Item(14, 60, 3, 733, '0', false, ""), // FRE07
        new Terminal.Item(14, 66, 10, 741, '0', false, ""), // TOT07
        new Terminal.Item(15, 2, 1, 756, 'A', false, ""), // SEL08
        new Terminal.Item(15, 4, 3, 762, '0', false, ""), // TYP08
        new Terminal.Item(15, 9, 30, 770, '0', false, ""), // DSC08
        new Terminal.Item(15, 41, 1, 805, '0', false, ""), // BED08
        new Terminal.Item(15, 46, 1, 811, '0', false, ""), // MAX08
        new Terminal.Item(15, 49, 9, 817, '0', false, ""), // RAT08
        new Terminal.Item(15, 60, 3, 831, '0', false, ""), // FRE08
        new Terminal.Item(15, 66, 10, 839, '0', false, ""), // TOT08
        new Terminal.Item(16, 2, 1, 854, 'A', false, ""), // SEL09
        new Terminal.Item(16, 4, 3, 860, '0', false, ""), // TYP09
        new Terminal.Item(16, 9, 30, 868, '0', false, ""), // DSC09
        new Terminal.Item(16, 41, 1, 903, '0', false, ""), // BED09
        new Terminal.Item(16, 46, 1, 909, '0', false, ""), // MAX09
        new Terminal.Item(16, 49, 9, 915, '0', false, ""), // RAT09
        new Terminal.Item(16, 60, 3, 929, '0', false, ""), // FRE09
        new Terminal.Item(16, 66, 10, 937, '0', false, ""), // TOT09
        new Terminal.Item(17, 2, 1, 952, 'A', false, ""), // SEL10
        new Terminal.Item(17, 4, 3, 958, '0', false, ""), // TYP10
        new Terminal.Item(17, 9, 30, 966, '0', false, ""), // DSC10
        new Terminal.Item(17, 41, 1, 1001, '0', false, ""), // BED10
        new Terminal.Item(17, 46, 1, 1007, '0', false, ""), // MAX10
        new Terminal.Item(17, 49, 9, 1013, '0', false, ""), // RAT10
        new Terminal.Item(17, 60, 3, 1027, '0', false, ""), // FRE10
        new Terminal.Item(17, 66, 10, 1035, '0', false, ""), // TOT10
        new Terminal.Item(23, 2, 79, 1050, '0', false, ""), // MSGLINE
        new Terminal.Item(24, 2, 55, -1, '0', false, "Enter=Search  F3=Menu  F6=Book selected type  F12=Clear"),
    };

    static final Terminal.Item[] BI02A = {
        new Terminal.Item(1, 2, 5, -1, '0', false, "BI02A"),
        new Terminal.Item(1, 9, 12, -1, '0', false, "BIG IRON INN"),
        new Terminal.Item(1, 23, 11, -1, '0', false, "RESERVATION"),
        new Terminal.Item(1, 65, 5, -1, '0', false, "Date:"),
        new Terminal.Item(1, 71, 10, 12, '0', false, ""), // HDDATE
        new Terminal.Item(4, 2, 18, -1, '0', false, "Action  . . . .  :"),
        new Terminal.Item(4, 21, 1, 27, 'A', true, ""), // ACTION
        new Terminal.Item(4, 25, 36, -1, '0', false, "N=New  C=Change  X=Cancel  I=Inquire"),
        new Terminal.Item(5, 2, 18, -1, '0', false, "Reservation no.  :"),
        new Terminal.Item(5, 21, 7, 33, 'A', false, ""), // RESNO
        new Terminal.Item(7, 2, 18, -1, '0', false, "Guest number  .  :"),
        new Terminal.Item(7, 21, 6, 45, 'A', false, ""), // GUESTNO
        new Terminal.Item(7, 30, 46, 56, '0', false, ""), // GNAME
        new Terminal.Item(8, 2, 18, -1, '0', false, "Loyalty level .  :"),
        new Terminal.Item(8, 21, 6, 107, '0', false, ""), // LOYALTY
        new Terminal.Item(9, 2, 18, -1, '0', false, "Room type . . .  :"),
        new Terminal.Item(9, 21, 3, 118, 'A', false, ""), // RTYPE
        new Terminal.Item(9, 30, 30, 126, '0', false, ""), // TDESC
        new Terminal.Item(10, 2, 18, -1, '0', false, "Arrival date  .  :"),
        new Terminal.Item(10, 21, 10, 161, 'A', false, ""), // ARRIVAL
        new Terminal.Item(10, 40, 18, -1, '0', false, "Departure date   :"),
        new Terminal.Item(10, 59, 10, 176, 'A', false, ""), // DEPART
        new Terminal.Item(11, 2, 18, -1, '0', false, "Guests  . . . .  :"),
        new Terminal.Item(11, 21, 1, 191, 'A', false, ""), // GUESTS
        new Terminal.Item(11, 40, 18, -1, '0', false, "Nights  . . . .  :"),
        new Terminal.Item(11, 59, 2, 197, '0', false, ""), // NIGHTS
        new Terminal.Item(12, 2, 18, -1, '0', false, "Deposit . . . .  :"),
        new Terminal.Item(12, 21, 10, 204, 'A', false, ""), // DEPOSIT
        new Terminal.Item(14, 2, 18, -1, '0', false, "Status  . . . .  :"),
        new Terminal.Item(14, 21, 11, 219, '0', false, ""), // RSTATUS
        new Terminal.Item(14, 40, 18, -1, '0', false, "Assigned room .  :"),
        new Terminal.Item(14, 59, 3, 235, '0', false, ""), // ROOM
        new Terminal.Item(15, 2, 18, -1, '0', false, "Rate per night   :"),
        new Terminal.Item(15, 21, 9, 243, '0', false, ""), // RATE
        new Terminal.Item(15, 40, 18, -1, '0', false, "Discount  . . .  :"),
        new Terminal.Item(15, 59, 3, 257, '0', false, ""), // DISC
        new Terminal.Item(16, 2, 18, -1, '0', false, "Estimated stay   :"),
        new Terminal.Item(16, 21, 10, 265, '0', false, ""), // ESTIMAT
        new Terminal.Item(16, 40, 18, -1, '0', false, "Of which tax  .  :"),
        new Terminal.Item(16, 59, 10, 280, '0', false, ""), // ESTTAX
        new Terminal.Item(17, 2, 18, -1, '0', false, "Folio balance .  :"),
        new Terminal.Item(17, 21, 11, 295, '0', false, ""), // BALANCE
        new Terminal.Item(23, 2, 79, 311, '0', false, ""), // MSGLINE
        new Terminal.Item(24, 2, 43, -1, '0', false, "Enter=Check  F3=Menu  F10=Confirm  F12=Back"),
    };

    static final Terminal.Item[] BI03A = {
        new Terminal.Item(1, 2, 5, -1, '0', false, "BI03A"),
        new Terminal.Item(1, 9, 12, -1, '0', false, "BIG IRON INN"),
        new Terminal.Item(1, 23, 16, -1, '0', false, "RESERVATION LIST"),
        new Terminal.Item(1, 65, 5, -1, '0', false, "Date:"),
        new Terminal.Item(1, 71, 10, 12, '0', false, ""), // HDDATE
        new Terminal.Item(4, 2, 18, -1, '0', false, "Guest number  .  :"),
        new Terminal.Item(4, 21, 6, 27, 'A', true, ""), // GUESTNO
        new Terminal.Item(4, 30, 46, 38, '0', false, ""), // GNAME
        new Terminal.Item(5, 2, 18, -1, '0', false, "Arrival date  .  :"),
        new Terminal.Item(5, 21, 10, 89, 'A', false, ""), // ARRIVAL
        new Terminal.Item(5, 40, 18, -1, '0', false, "Status filter .  :"),
        new Terminal.Item(5, 59, 1, 104, 'A', false, ""), // STATUS
        new Terminal.Item(7, 2, 8, -1, '0', false, "S Res no"),
        new Terminal.Item(7, 12, 5, -1, '0', false, "Guest"),
        new Terminal.Item(7, 35, 12, -1, '0', false, "Type Arrival"),
        new Terminal.Item(7, 51, 9, -1, '0', false, "Departure"),
        new Terminal.Item(7, 62, 13, -1, '0', false, "G Room Status"),
        new Terminal.Item(8, 2, 1, 110, 'A', false, ""), // SEL01
        new Terminal.Item(8, 4, 7, 116, '0', false, ""), // RES01
        new Terminal.Item(8, 12, 22, 128, '0', false, ""), // NAM01
        new Terminal.Item(8, 35, 3, 155, '0', false, ""), // TYP01
        new Terminal.Item(8, 40, 10, 163, '0', false, ""), // ARR01
        new Terminal.Item(8, 51, 10, 178, '0', false, ""), // DEP01
        new Terminal.Item(8, 62, 1, 193, '0', false, ""), // GST01
        new Terminal.Item(8, 64, 3, 199, '0', false, ""), // ROM01
        new Terminal.Item(8, 69, 11, 207, '0', false, ""), // STA01
        new Terminal.Item(9, 2, 1, 223, 'A', false, ""), // SEL02
        new Terminal.Item(9, 4, 7, 229, '0', false, ""), // RES02
        new Terminal.Item(9, 12, 22, 241, '0', false, ""), // NAM02
        new Terminal.Item(9, 35, 3, 268, '0', false, ""), // TYP02
        new Terminal.Item(9, 40, 10, 276, '0', false, ""), // ARR02
        new Terminal.Item(9, 51, 10, 291, '0', false, ""), // DEP02
        new Terminal.Item(9, 62, 1, 306, '0', false, ""), // GST02
        new Terminal.Item(9, 64, 3, 312, '0', false, ""), // ROM02
        new Terminal.Item(9, 69, 11, 320, '0', false, ""), // STA02
        new Terminal.Item(10, 2, 1, 336, 'A', false, ""), // SEL03
        new Terminal.Item(10, 4, 7, 342, '0', false, ""), // RES03
        new Terminal.Item(10, 12, 22, 354, '0', false, ""), // NAM03
        new Terminal.Item(10, 35, 3, 381, '0', false, ""), // TYP03
        new Terminal.Item(10, 40, 10, 389, '0', false, ""), // ARR03
        new Terminal.Item(10, 51, 10, 404, '0', false, ""), // DEP03
        new Terminal.Item(10, 62, 1, 419, '0', false, ""), // GST03
        new Terminal.Item(10, 64, 3, 425, '0', false, ""), // ROM03
        new Terminal.Item(10, 69, 11, 433, '0', false, ""), // STA03
        new Terminal.Item(11, 2, 1, 449, 'A', false, ""), // SEL04
        new Terminal.Item(11, 4, 7, 455, '0', false, ""), // RES04
        new Terminal.Item(11, 12, 22, 467, '0', false, ""), // NAM04
        new Terminal.Item(11, 35, 3, 494, '0', false, ""), // TYP04
        new Terminal.Item(11, 40, 10, 502, '0', false, ""), // ARR04
        new Terminal.Item(11, 51, 10, 517, '0', false, ""), // DEP04
        new Terminal.Item(11, 62, 1, 532, '0', false, ""), // GST04
        new Terminal.Item(11, 64, 3, 538, '0', false, ""), // ROM04
        new Terminal.Item(11, 69, 11, 546, '0', false, ""), // STA04
        new Terminal.Item(12, 2, 1, 562, 'A', false, ""), // SEL05
        new Terminal.Item(12, 4, 7, 568, '0', false, ""), // RES05
        new Terminal.Item(12, 12, 22, 580, '0', false, ""), // NAM05
        new Terminal.Item(12, 35, 3, 607, '0', false, ""), // TYP05
        new Terminal.Item(12, 40, 10, 615, '0', false, ""), // ARR05
        new Terminal.Item(12, 51, 10, 630, '0', false, ""), // DEP05
        new Terminal.Item(12, 62, 1, 645, '0', false, ""), // GST05
        new Terminal.Item(12, 64, 3, 651, '0', false, ""), // ROM05
        new Terminal.Item(12, 69, 11, 659, '0', false, ""), // STA05
        new Terminal.Item(13, 2, 1, 675, 'A', false, ""), // SEL06
        new Terminal.Item(13, 4, 7, 681, '0', false, ""), // RES06
        new Terminal.Item(13, 12, 22, 693, '0', false, ""), // NAM06
        new Terminal.Item(13, 35, 3, 720, '0', false, ""), // TYP06
        new Terminal.Item(13, 40, 10, 728, '0', false, ""), // ARR06
        new Terminal.Item(13, 51, 10, 743, '0', false, ""), // DEP06
        new Terminal.Item(13, 62, 1, 758, '0', false, ""), // GST06
        new Terminal.Item(13, 64, 3, 764, '0', false, ""), // ROM06
        new Terminal.Item(13, 69, 11, 772, '0', false, ""), // STA06
        new Terminal.Item(14, 2, 1, 788, 'A', false, ""), // SEL07
        new Terminal.Item(14, 4, 7, 794, '0', false, ""), // RES07
        new Terminal.Item(14, 12, 22, 806, '0', false, ""), // NAM07
        new Terminal.Item(14, 35, 3, 833, '0', false, ""), // TYP07
        new Terminal.Item(14, 40, 10, 841, '0', false, ""), // ARR07
        new Terminal.Item(14, 51, 10, 856, '0', false, ""), // DEP07
        new Terminal.Item(14, 62, 1, 871, '0', false, ""), // GST07
        new Terminal.Item(14, 64, 3, 877, '0', false, ""), // ROM07
        new Terminal.Item(14, 69, 11, 885, '0', false, ""), // STA07
        new Terminal.Item(15, 2, 1, 901, 'A', false, ""), // SEL08
        new Terminal.Item(15, 4, 7, 907, '0', false, ""), // RES08
        new Terminal.Item(15, 12, 22, 919, '0', false, ""), // NAM08
        new Terminal.Item(15, 35, 3, 946, '0', false, ""), // TYP08
        new Terminal.Item(15, 40, 10, 954, '0', false, ""), // ARR08
        new Terminal.Item(15, 51, 10, 969, '0', false, ""), // DEP08
        new Terminal.Item(15, 62, 1, 984, '0', false, ""), // GST08
        new Terminal.Item(15, 64, 3, 990, '0', false, ""), // ROM08
        new Terminal.Item(15, 69, 11, 998, '0', false, ""), // STA08
        new Terminal.Item(16, 2, 1, 1014, 'A', false, ""), // SEL09
        new Terminal.Item(16, 4, 7, 1020, '0', false, ""), // RES09
        new Terminal.Item(16, 12, 22, 1032, '0', false, ""), // NAM09
        new Terminal.Item(16, 35, 3, 1059, '0', false, ""), // TYP09
        new Terminal.Item(16, 40, 10, 1067, '0', false, ""), // ARR09
        new Terminal.Item(16, 51, 10, 1082, '0', false, ""), // DEP09
        new Terminal.Item(16, 62, 1, 1097, '0', false, ""), // GST09
        new Terminal.Item(16, 64, 3, 1103, '0', false, ""), // ROM09
        new Terminal.Item(16, 69, 11, 1111, '0', false, ""), // STA09
        new Terminal.Item(17, 2, 1, 1127, 'A', false, ""), // SEL10
        new Terminal.Item(17, 4, 7, 1133, '0', false, ""), // RES10
        new Terminal.Item(17, 12, 22, 1145, '0', false, ""), // NAM10
        new Terminal.Item(17, 35, 3, 1172, '0', false, ""), // TYP10
        new Terminal.Item(17, 40, 10, 1180, '0', false, ""), // ARR10
        new Terminal.Item(17, 51, 10, 1195, '0', false, ""), // DEP10
        new Terminal.Item(17, 62, 1, 1210, '0', false, ""), // GST10
        new Terminal.Item(17, 64, 3, 1216, '0', false, ""), // ROM10
        new Terminal.Item(17, 69, 11, 1224, '0', false, ""), // STA10
        new Terminal.Item(18, 2, 1, 1240, 'A', false, ""), // SEL11
        new Terminal.Item(18, 4, 7, 1246, '0', false, ""), // RES11
        new Terminal.Item(18, 12, 22, 1258, '0', false, ""), // NAM11
        new Terminal.Item(18, 35, 3, 1285, '0', false, ""), // TYP11
        new Terminal.Item(18, 40, 10, 1293, '0', false, ""), // ARR11
        new Terminal.Item(18, 51, 10, 1308, '0', false, ""), // DEP11
        new Terminal.Item(18, 62, 1, 1323, '0', false, ""), // GST11
        new Terminal.Item(18, 64, 3, 1329, '0', false, ""), // ROM11
        new Terminal.Item(18, 69, 11, 1337, '0', false, ""), // STA11
        new Terminal.Item(19, 2, 1, 1353, 'A', false, ""), // SEL12
        new Terminal.Item(19, 4, 7, 1359, '0', false, ""), // RES12
        new Terminal.Item(19, 12, 22, 1371, '0', false, ""), // NAM12
        new Terminal.Item(19, 35, 3, 1398, '0', false, ""), // TYP12
        new Terminal.Item(19, 40, 10, 1406, '0', false, ""), // ARR12
        new Terminal.Item(19, 51, 10, 1421, '0', false, ""), // DEP12
        new Terminal.Item(19, 62, 1, 1436, '0', false, ""), // GST12
        new Terminal.Item(19, 64, 3, 1442, '0', false, ""), // ROM12
        new Terminal.Item(19, 69, 11, 1450, '0', false, ""), // STA12
        new Terminal.Item(21, 2, 8, 1466, '0', false, ""), // PAGENO
        new Terminal.Item(21, 60, 20, 1479, '0', false, ""), // MORE
        new Terminal.Item(23, 2, 79, 1504, '0', false, ""), // MSGLINE
        new Terminal.Item(24, 2, 10, -1, '0', false, "Enter=List"),
        new Terminal.Item(24, 14, 7, -1, '0', false, "F3=Menu"),
        new Terminal.Item(24, 23, 7, -1, '0', false, "F7=Back"),
        new Terminal.Item(24, 32, 10, -1, '0', false, "F8=Forward"),
        new Terminal.Item(24, 44, 9, -1, '0', false, "F12=Clear"),
    };

    static final Terminal.Item[] BI04A = {
        new Terminal.Item(1, 2, 5, -1, '0', false, "BI04A"),
        new Terminal.Item(1, 9, 12, -1, '0', false, "BIG IRON INN"),
        new Terminal.Item(1, 23, 8, -1, '0', false, "CHECK-IN"),
        new Terminal.Item(1, 65, 5, -1, '0', false, "Date:"),
        new Terminal.Item(1, 71, 10, 12, '0', false, ""), // HDDATE
        new Terminal.Item(4, 2, 18, -1, '0', false, "Reservation no.  :"),
        new Terminal.Item(4, 21, 7, 27, 'A', true, ""), // RESNO
        new Terminal.Item(6, 2, 18, -1, '0', false, "Guest . . . . .  :"),
        new Terminal.Item(6, 21, 46, 39, '0', false, ""), // GNAME
        new Terminal.Item(7, 2, 18, -1, '0', false, "Room type . . .  :"),
        new Terminal.Item(7, 21, 3, 90, '0', false, ""), // RTYPE
        new Terminal.Item(7, 30, 30, 98, '0', false, ""), // TDESC
        new Terminal.Item(8, 2, 18, -1, '0', false, "Arrival date  .  :"),
        new Terminal.Item(8, 21, 10, 133, '0', false, ""), // ARRIVAL
        new Terminal.Item(8, 40, 18, -1, '0', false, "Departure date   :"),
        new Terminal.Item(8, 59, 10, 148, '0', false, ""), // DEPART
        new Terminal.Item(9, 2, 18, -1, '0', false, "Guests  . . . .  :"),
        new Terminal.Item(9, 21, 1, 163, '0', false, ""), // GUESTS
        new Terminal.Item(9, 40, 18, -1, '0', false, "Nights  . . . .  :"),
        new Terminal.Item(9, 59, 2, 169, '0', false, ""), // NIGHTS
        new Terminal.Item(10, 2, 18, -1, '0', false, "Status  . . . .  :"),
        new Terminal.Item(10, 21, 11, 176, '0', false, ""), // RSTATUS
        new Terminal.Item(12, 2, 18, -1, '0', false, "Room number . .  :"),
        new Terminal.Item(12, 21, 3, 192, 'A', false, ""), // ROOM
        new Terminal.Item(14, 2, 30, -1, '0', false, "Clean free rooms of this type:"),
        new Terminal.Item(15, 2, 79, 200, '0', false, ""), // FREE
        new Terminal.Item(23, 2, 79, 284, '0', false, ""), // MSGLINE
        new Terminal.Item(24, 2, 13, -1, '0', false, "Enter=Display"),
        new Terminal.Item(24, 17, 7, -1, '0', false, "F3=Menu"),
        new Terminal.Item(24, 26, 12, -1, '0', false, "F10=Check in"),
        new Terminal.Item(24, 40, 9, -1, '0', false, "F12=Clear"),
    };

    static final Terminal.Item[] BI05A = {
        new Terminal.Item(1, 2, 5, -1, '0', false, "BI05A"),
        new Terminal.Item(1, 9, 12, -1, '0', false, "BIG IRON INN"),
        new Terminal.Item(1, 23, 19, -1, '0', false, "FOLIO AND CHECK-OUT"),
        new Terminal.Item(1, 65, 5, -1, '0', false, "Date:"),
        new Terminal.Item(1, 71, 10, 12, '0', false, ""), // HDDATE
        new Terminal.Item(4, 2, 18, -1, '0', false, "Reservation no.  :"),
        new Terminal.Item(4, 21, 7, 27, 'A', true, ""), // RESNO
        new Terminal.Item(4, 40, 18, -1, '0', false, "Room  . . . . .  :"),
        new Terminal.Item(4, 59, 3, 39, '0', false, ""), // ROOM
        new Terminal.Item(5, 2, 18, -1, '0', false, "Guest . . . . .  :"),
        new Terminal.Item(5, 21, 46, 47, '0', false, ""), // GNAME
        new Terminal.Item(6, 2, 18, -1, '0', false, "Arrival date  .  :"),
        new Terminal.Item(6, 21, 10, 98, '0', false, ""), // ARRIVAL
        new Terminal.Item(6, 40, 18, -1, '0', false, "Departure date   :"),
        new Terminal.Item(6, 59, 10, 113, '0', false, ""), // DEPART
        new Terminal.Item(7, 2, 18, -1, '0', false, "Status  . . . .  :"),
        new Terminal.Item(7, 21, 11, 128, '0', false, ""), // RSTATUS
        new Terminal.Item(7, 40, 18, -1, '0', false, "Nights posted .  :"),
        new Terminal.Item(7, 59, 2, 144, '0', false, ""), // POSTED
        new Terminal.Item(9, 2, 3, -1, '0', false, "Seq"),
        new Terminal.Item(9, 7, 4, -1, '0', false, "Date"),
        new Terminal.Item(9, 18, 4, -1, '0', false, "Code"),
        new Terminal.Item(9, 24, 11, -1, '0', false, "Description"),
        new Terminal.Item(9, 60, 6, -1, '0', false, "Amount"),
        new Terminal.Item(9, 75, 3, -1, '0', false, "Tax"),
        new Terminal.Item(10, 2, 3, 151, '0', false, ""), // SEQ01
        new Terminal.Item(10, 7, 10, 159, '0', false, ""), // DAT01
        new Terminal.Item(10, 18, 4, 174, '0', false, ""), // COD01
        new Terminal.Item(10, 24, 30, 183, '0', false, ""), // DSC01
        new Terminal.Item(10, 56, 11, 218, '0', false, ""), // AMT01
        new Terminal.Item(10, 69, 11, 234, '0', false, ""), // TAX01
        new Terminal.Item(11, 2, 3, 250, '0', false, ""), // SEQ02
        new Terminal.Item(11, 7, 10, 258, '0', false, ""), // DAT02
        new Terminal.Item(11, 18, 4, 273, '0', false, ""), // COD02
        new Terminal.Item(11, 24, 30, 282, '0', false, ""), // DSC02
        new Terminal.Item(11, 56, 11, 317, '0', false, ""), // AMT02
        new Terminal.Item(11, 69, 11, 333, '0', false, ""), // TAX02
        new Terminal.Item(12, 2, 3, 349, '0', false, ""), // SEQ03
        new Terminal.Item(12, 7, 10, 357, '0', false, ""), // DAT03
        new Terminal.Item(12, 18, 4, 372, '0', false, ""), // COD03
        new Terminal.Item(12, 24, 30, 381, '0', false, ""), // DSC03
        new Terminal.Item(12, 56, 11, 416, '0', false, ""), // AMT03
        new Terminal.Item(12, 69, 11, 432, '0', false, ""), // TAX03
        new Terminal.Item(13, 2, 3, 448, '0', false, ""), // SEQ04
        new Terminal.Item(13, 7, 10, 456, '0', false, ""), // DAT04
        new Terminal.Item(13, 18, 4, 471, '0', false, ""), // COD04
        new Terminal.Item(13, 24, 30, 480, '0', false, ""), // DSC04
        new Terminal.Item(13, 56, 11, 515, '0', false, ""), // AMT04
        new Terminal.Item(13, 69, 11, 531, '0', false, ""), // TAX04
        new Terminal.Item(14, 2, 3, 547, '0', false, ""), // SEQ05
        new Terminal.Item(14, 7, 10, 555, '0', false, ""), // DAT05
        new Terminal.Item(14, 18, 4, 570, '0', false, ""), // COD05
        new Terminal.Item(14, 24, 30, 579, '0', false, ""), // DSC05
        new Terminal.Item(14, 56, 11, 614, '0', false, ""), // AMT05
        new Terminal.Item(14, 69, 11, 630, '0', false, ""), // TAX05
        new Terminal.Item(15, 2, 3, 646, '0', false, ""), // SEQ06
        new Terminal.Item(15, 7, 10, 654, '0', false, ""), // DAT06
        new Terminal.Item(15, 18, 4, 669, '0', false, ""), // COD06
        new Terminal.Item(15, 24, 30, 678, '0', false, ""), // DSC06
        new Terminal.Item(15, 56, 11, 713, '0', false, ""), // AMT06
        new Terminal.Item(15, 69, 11, 729, '0', false, ""), // TAX06
        new Terminal.Item(16, 2, 3, 745, '0', false, ""), // SEQ07
        new Terminal.Item(16, 7, 10, 753, '0', false, ""), // DAT07
        new Terminal.Item(16, 18, 4, 768, '0', false, ""), // COD07
        new Terminal.Item(16, 24, 30, 777, '0', false, ""), // DSC07
        new Terminal.Item(16, 56, 11, 812, '0', false, ""), // AMT07
        new Terminal.Item(16, 69, 11, 828, '0', false, ""), // TAX07
        new Terminal.Item(17, 2, 3, 844, '0', false, ""), // SEQ08
        new Terminal.Item(17, 7, 10, 852, '0', false, ""), // DAT08
        new Terminal.Item(17, 18, 4, 867, '0', false, ""), // COD08
        new Terminal.Item(17, 24, 30, 876, '0', false, ""), // DSC08
        new Terminal.Item(17, 56, 11, 911, '0', false, ""), // AMT08
        new Terminal.Item(17, 69, 11, 927, '0', false, ""), // TAX08
        new Terminal.Item(18, 2, 18, -1, '0', false, "Charges . . . .  :"),
        new Terminal.Item(18, 21, 13, 943, '0', false, ""), // CHARGES
        new Terminal.Item(18, 40, 18, -1, '0', false, "Tax . . . . . .  :"),
        new Terminal.Item(18, 59, 13, 961, '0', false, ""), // TAXTOT
        new Terminal.Item(19, 2, 18, -1, '0', false, "Payments  . . .  :"),
        new Terminal.Item(19, 21, 13, 979, '0', false, ""), // PAYMNTS
        new Terminal.Item(19, 40, 18, -1, '0', false, "Balance . . . .  :"),
        new Terminal.Item(19, 59, 13, 997, '0', false, ""), // BALANCE
        new Terminal.Item(21, 2, 18, -1, '0', false, "Post charge code :"),
        new Terminal.Item(21, 21, 4, 1015, 'A', false, ""), // PCODE
        new Terminal.Item(21, 26, 8, -1, '0', false, " Amount:"),
        new Terminal.Item(21, 35, 10, 1024, 'A', false, ""), // PAMOUNT
        new Terminal.Item(21, 46, 6, -1, '0', false, " Text:"),
        new Terminal.Item(21, 53, 28, 1039, 'A', false, ""), // PTEXT
        new Terminal.Item(22, 2, 18, -1, '0', false, "Pay method  . .  :"),
        new Terminal.Item(22, 21, 2, 1072, 'A', false, ""), // PAYMETH
        new Terminal.Item(22, 27, 7, -1, '0', false, "Amount:"),
        new Terminal.Item(22, 35, 11, 1079, 'A', false, ""), // PAYAMT
        new Terminal.Item(23, 2, 79, 1095, '0', false, ""), // MSGLINE
        new Terminal.Item(24, 2, 13, -1, '0', false, "Enter=Display"),
        new Terminal.Item(24, 17, 7, -1, '0', false, "F3=Menu"),
        new Terminal.Item(24, 26, 7, -1, '0', false, "F6=Post"),
        new Terminal.Item(24, 35, 7, -1, '0', false, "F7=Back"),
        new Terminal.Item(24, 44, 6, -1, '0', false, "F8=Fwd"),
        new Terminal.Item(24, 52, 13, -1, '0', false, "F10=Check out"),
        new Terminal.Item(24, 67, 9, -1, '0', false, "F12=Clear"),
    };

    static final Terminal.Item[] BI06A = {
        new Terminal.Item(1, 2, 5, -1, '0', false, "BI06A"),
        new Terminal.Item(1, 9, 12, -1, '0', false, "BIG IRON INN"),
        new Terminal.Item(1, 23, 17, -1, '0', false, "GUEST MAINTENANCE"),
        new Terminal.Item(1, 65, 5, -1, '0', false, "Date:"),
        new Terminal.Item(1, 71, 10, 12, '0', false, ""), // HDDATE
        new Terminal.Item(4, 2, 18, -1, '0', false, "Action  . . . .  :"),
        new Terminal.Item(4, 21, 1, 27, 'A', true, ""), // ACTION
        new Terminal.Item(4, 25, 36, -1, '0', false, "A=Add  C=Change  D=Delete  I=Inquire"),
        new Terminal.Item(5, 2, 18, -1, '0', false, "Guest number  .  :"),
        new Terminal.Item(5, 21, 6, 33, 'A', false, ""), // GUESTNO
        new Terminal.Item(7, 2, 18, -1, '0', false, "Last name . . .  :"),
        new Terminal.Item(7, 21, 25, 44, 'A', false, ""), // GLAST
        new Terminal.Item(8, 2, 18, -1, '0', false, "First name  . .  :"),
        new Terminal.Item(8, 21, 20, 74, 'A', false, ""), // GFIRST
        new Terminal.Item(9, 2, 18, -1, '0', false, "Address line 1   :"),
        new Terminal.Item(9, 21, 30, 99, 'A', false, ""), // ADDR1
        new Terminal.Item(10, 2, 18, -1, '0', false, "Address line 2   :"),
        new Terminal.Item(10, 21, 30, 134, 'A', false, ""), // ADDR2
        new Terminal.Item(11, 2, 18, -1, '0', false, "City  . . . . .  :"),
        new Terminal.Item(11, 21, 20, 169, 'A', false, ""), // CITY
        new Terminal.Item(11, 45, 18, -1, '0', false, "Postal code . .  :"),
        new Terminal.Item(11, 64, 10, 194, 'A', false, ""), // POSTAL
        new Terminal.Item(12, 2, 18, -1, '0', false, "Country . . . .  :"),
        new Terminal.Item(12, 21, 2, 209, 'A', false, ""), // COUNTRY
        new Terminal.Item(13, 2, 18, -1, '0', false, "Phone . . . . .  :"),
        new Terminal.Item(13, 21, 16, 216, 'A', false, ""), // PHONE
        new Terminal.Item(14, 2, 18, -1, '0', false, "Email . . . . .  :"),
        new Terminal.Item(14, 21, 40, 237, 'A', false, ""), // EMAIL
        new Terminal.Item(15, 2, 18, -1, '0', false, "Loyalty level .  :"),
        new Terminal.Item(15, 21, 1, 282, 'A', false, ""), // LOYALTY
        new Terminal.Item(15, 25, 24, -1, '0', false, "N=None  S=Silver  G=Gold"),
        new Terminal.Item(17, 2, 18, -1, '0', false, "Open bookings .  :"),
        new Terminal.Item(17, 21, 3, 288, '0', false, ""), // OPENBK
        new Terminal.Item(17, 40, 18, -1, '0', false, "Total bookings   :"),
        new Terminal.Item(17, 59, 3, 296, '0', false, ""), // TOTALBK
        new Terminal.Item(23, 2, 79, 304, '0', false, ""), // MSGLINE
        new Terminal.Item(24, 2, 11, -1, '0', false, "Enter=Check"),
        new Terminal.Item(24, 15, 7, -1, '0', false, "F3=Menu"),
        new Terminal.Item(24, 24, 11, -1, '0', false, "F10=Confirm"),
        new Terminal.Item(24, 37, 8, -1, '0', false, "F12=Back"),
    };

    static final Terminal.Item[] BI07A = {
        new Terminal.Item(1, 2, 5, -1, '0', false, "BI07A"),
        new Terminal.Item(1, 9, 12, -1, '0', false, "BIG IRON INN"),
        new Terminal.Item(1, 23, 16, -1, '0', false, "ROOM MAINTENANCE"),
        new Terminal.Item(1, 65, 5, -1, '0', false, "Date:"),
        new Terminal.Item(1, 71, 10, 12, '0', false, ""), // ADATE
        new Terminal.Item(4, 2, 18, -1, '0', false, "Action  . . . .  :"),
        new Terminal.Item(4, 21, 1, 27, 'A', true, ""), // AACTION
        new Terminal.Item(4, 25, 36, -1, '0', false, "A=Add  C=Change  D=Delete  I=Inquire"),
        new Terminal.Item(5, 2, 18, -1, '0', false, "Room number . .  :"),
        new Terminal.Item(5, 21, 3, 33, 'A', false, ""), // AROOMNO
        new Terminal.Item(7, 2, 18, -1, '0', false, "Room type . . .  :"),
        new Terminal.Item(7, 21, 3, 41, 'A', false, ""), // ATYPE
        new Terminal.Item(7, 30, 30, 49, '0', false, ""), // ATDESC
        new Terminal.Item(8, 2, 18, -1, '0', false, "Floor . . . . .  :"),
        new Terminal.Item(8, 21, 1, 84, '0', false, ""), // AFLOOR
        new Terminal.Item(9, 2, 18, -1, '0', false, "Status  . . . .  :"),
        new Terminal.Item(9, 21, 1, 90, 'A', false, ""), // ASTATUS
        new Terminal.Item(9, 25, 30, -1, '0', false, "S=In service  O=Out of service"),
        new Terminal.Item(10, 2, 18, -1, '0', false, "Housekeeping  .  :"),
        new Terminal.Item(10, 21, 1, 96, 'A', false, ""), // AHKEEP
        new Terminal.Item(10, 25, 16, -1, '0', false, "C=Clean  D=Dirty"),
        new Terminal.Item(11, 2, 18, -1, '0', false, "Occupied by . .  :"),
        new Terminal.Item(11, 21, 7, 102, '0', false, ""), // AOCCUP
        new Terminal.Item(23, 2, 79, 114, '0', false, ""), // AMSG
        new Terminal.Item(24, 2, 11, -1, '0', false, "Enter=Check"),
        new Terminal.Item(24, 15, 7, -1, '0', false, "F3=Menu"),
        new Terminal.Item(24, 24, 13, -1, '0', false, "F4=Room types"),
        new Terminal.Item(24, 39, 11, -1, '0', false, "F10=Confirm"),
        new Terminal.Item(24, 52, 8, -1, '0', false, "F12=Back"),
    };

    static final Terminal.Item[] BI07B = {
        new Terminal.Item(1, 2, 5, -1, '0', false, "BI07B"),
        new Terminal.Item(1, 9, 12, -1, '0', false, "BIG IRON INN"),
        new Terminal.Item(1, 23, 21, -1, '0', false, "ROOM TYPE MAINTENANCE"),
        new Terminal.Item(1, 65, 5, -1, '0', false, "Date:"),
        new Terminal.Item(1, 71, 10, 12, '0', false, ""), // BDATE
        new Terminal.Item(4, 2, 18, -1, '0', false, "Action  . . . .  :"),
        new Terminal.Item(4, 21, 1, 27, 'A', true, ""), // BACTION
        new Terminal.Item(4, 25, 36, -1, '0', false, "A=Add  C=Change  D=Delete  I=Inquire"),
        new Terminal.Item(5, 2, 18, -1, '0', false, "Room type . . .  :"),
        new Terminal.Item(5, 21, 3, 33, 'A', false, ""), // BCODE
        new Terminal.Item(7, 2, 18, -1, '0', false, "Description . .  :"),
        new Terminal.Item(7, 21, 30, 41, 'A', false, ""), // BDESC
        new Terminal.Item(8, 2, 18, -1, '0', false, "Beds  . . . . .  :"),
        new Terminal.Item(8, 21, 1, 76, 'A', false, ""), // BBEDS
        new Terminal.Item(9, 2, 18, -1, '0', false, "Max occupancy .  :"),
        new Terminal.Item(9, 21, 1, 82, 'A', false, ""), // BMAXOCC
        new Terminal.Item(10, 2, 18, -1, '0', false, "Nightly rate  .  :"),
        new Terminal.Item(10, 21, 9, 88, 'A', false, ""), // BRATE
        new Terminal.Item(12, 2, 18, -1, '0', false, "Rooms . . . . .  :"),
        new Terminal.Item(12, 21, 3, 102, '0', false, ""), // BROOMS
        new Terminal.Item(12, 40, 18, -1, '0', false, "In service  . .  :"),
        new Terminal.Item(12, 59, 3, 110, '0', false, ""), // BINSERV
        new Terminal.Item(23, 2, 79, 118, '0', false, ""), // BMSG
        new Terminal.Item(24, 2, 11, -1, '0', false, "Enter=Check"),
        new Terminal.Item(24, 15, 7, -1, '0', false, "F3=Menu"),
        new Terminal.Item(24, 24, 8, -1, '0', false, "F4=Rooms"),
        new Terminal.Item(24, 34, 11, -1, '0', false, "F10=Confirm"),
        new Terminal.Item(24, 47, 8, -1, '0', false, "F12=Back"),
    };

    static final Terminal.Item[] BI08A = {
        new Terminal.Item(1, 2, 5, -1, '0', false, "BI08A"),
        new Terminal.Item(1, 9, 12, -1, '0', false, "BIG IRON INN"),
        new Terminal.Item(1, 23, 18, -1, '0', false, "HOUSEKEEPING SWEEP"),
        new Terminal.Item(1, 65, 5, -1, '0', false, "Date:"),
        new Terminal.Item(1, 71, 10, 12, '0', false, ""), // HDDATE
        new Terminal.Item(4, 2, 18, -1, '0', false, "Scope . . . . .  :"),
        new Terminal.Item(4, 21, 1, 27, 'A', true, ""), // SCOPE
        new Terminal.Item(4, 25, 27, -1, '0', false, "A=All floors  1-9=One floor"),
        new Terminal.Item(6, 2, 5, -1, '0', false, "Floor"),
        new Terminal.Item(6, 9, 5, -1, '0', false, "Rooms"),
        new Terminal.Item(6, 16, 7, -1, '0', false, "Cleaned"),
        new Terminal.Item(6, 25, 10, -1, '0', false, "To service"),
        new Terminal.Item(6, 37, 14, -1, '0', false, "Out of service"),
        new Terminal.Item(6, 53, 5, -1, '0', false, "State"),
        new Terminal.Item(7, 4, 1, 33, '0', false, ""), // FLR01
        new Terminal.Item(7, 10, 3, 39, '0', false, ""), // RMS01
        new Terminal.Item(7, 18, 3, 47, '0', false, ""), // CLN01
        new Terminal.Item(7, 29, 3, 55, '0', false, ""), // SRV01
        new Terminal.Item(7, 43, 3, 63, '0', false, ""), // SKP01
        new Terminal.Item(7, 57, 11, 71, '0', false, ""), // STA01
        new Terminal.Item(8, 4, 1, 87, '0', false, ""), // FLR02
        new Terminal.Item(8, 10, 3, 93, '0', false, ""), // RMS02
        new Terminal.Item(8, 18, 3, 101, '0', false, ""), // CLN02
        new Terminal.Item(8, 29, 3, 109, '0', false, ""), // SRV02
        new Terminal.Item(8, 43, 3, 117, '0', false, ""), // SKP02
        new Terminal.Item(8, 57, 11, 125, '0', false, ""), // STA02
        new Terminal.Item(9, 4, 1, 141, '0', false, ""), // FLR03
        new Terminal.Item(9, 10, 3, 147, '0', false, ""), // RMS03
        new Terminal.Item(9, 18, 3, 155, '0', false, ""), // CLN03
        new Terminal.Item(9, 29, 3, 163, '0', false, ""), // SRV03
        new Terminal.Item(9, 43, 3, 171, '0', false, ""), // SKP03
        new Terminal.Item(9, 57, 11, 179, '0', false, ""), // STA03
        new Terminal.Item(10, 4, 1, 195, '0', false, ""), // FLR04
        new Terminal.Item(10, 10, 3, 201, '0', false, ""), // RMS04
        new Terminal.Item(10, 18, 3, 209, '0', false, ""), // CLN04
        new Terminal.Item(10, 29, 3, 217, '0', false, ""), // SRV04
        new Terminal.Item(10, 43, 3, 225, '0', false, ""), // SKP04
        new Terminal.Item(10, 57, 11, 233, '0', false, ""), // STA04
        new Terminal.Item(11, 4, 1, 249, '0', false, ""), // FLR05
        new Terminal.Item(11, 10, 3, 255, '0', false, ""), // RMS05
        new Terminal.Item(11, 18, 3, 263, '0', false, ""), // CLN05
        new Terminal.Item(11, 29, 3, 271, '0', false, ""), // SRV05
        new Terminal.Item(11, 43, 3, 279, '0', false, ""), // SKP05
        new Terminal.Item(11, 57, 11, 287, '0', false, ""), // STA05
        new Terminal.Item(12, 4, 1, 303, '0', false, ""), // FLR06
        new Terminal.Item(12, 10, 3, 309, '0', false, ""), // RMS06
        new Terminal.Item(12, 18, 3, 317, '0', false, ""), // CLN06
        new Terminal.Item(12, 29, 3, 325, '0', false, ""), // SRV06
        new Terminal.Item(12, 43, 3, 333, '0', false, ""), // SKP06
        new Terminal.Item(12, 57, 11, 341, '0', false, ""), // STA06
        new Terminal.Item(13, 4, 1, 357, '0', false, ""), // FLR07
        new Terminal.Item(13, 10, 3, 363, '0', false, ""), // RMS07
        new Terminal.Item(13, 18, 3, 371, '0', false, ""), // CLN07
        new Terminal.Item(13, 29, 3, 379, '0', false, ""), // SRV07
        new Terminal.Item(13, 43, 3, 387, '0', false, ""), // SKP07
        new Terminal.Item(13, 57, 11, 395, '0', false, ""), // STA07
        new Terminal.Item(14, 4, 1, 411, '0', false, ""), // FLR08
        new Terminal.Item(14, 10, 3, 417, '0', false, ""), // RMS08
        new Terminal.Item(14, 18, 3, 425, '0', false, ""), // CLN08
        new Terminal.Item(14, 29, 3, 433, '0', false, ""), // SRV08
        new Terminal.Item(14, 43, 3, 441, '0', false, ""), // SKP08
        new Terminal.Item(14, 57, 11, 449, '0', false, ""), // STA08
        new Terminal.Item(15, 4, 1, 465, '0', false, ""), // FLR09
        new Terminal.Item(15, 10, 3, 471, '0', false, ""), // RMS09
        new Terminal.Item(15, 18, 3, 479, '0', false, ""), // CLN09
        new Terminal.Item(15, 29, 3, 487, '0', false, ""), // SRV09
        new Terminal.Item(15, 43, 3, 495, '0', false, ""), // SKP09
        new Terminal.Item(15, 57, 11, 503, '0', false, ""), // STA09
        new Terminal.Item(17, 2, 5, -1, '0', false, "Total"),
        new Terminal.Item(17, 10, 3, 519, '0', false, ""), // TROOMS
        new Terminal.Item(17, 18, 3, 527, '0', false, ""), // TCLEAN
        new Terminal.Item(17, 29, 3, 535, '0', false, ""), // TSERV
        new Terminal.Item(17, 43, 3, 543, '0', false, ""), // TSKIP
        new Terminal.Item(19, 2, 18, -1, '0', false, "Progress  . . .  :"),
        new Terminal.Item(19, 21, 50, 551, '0', false, ""), // BAR
        new Terminal.Item(19, 73, 4, 606, '0', false, ""), // PCT
        new Terminal.Item(23, 2, 79, 615, '0', false, ""), // MSGLINE
        new Terminal.Item(24, 2, 11, -1, '0', false, "Enter=Start"),
        new Terminal.Item(24, 15, 7, -1, '0', false, "F3=Menu"),
    };
}
