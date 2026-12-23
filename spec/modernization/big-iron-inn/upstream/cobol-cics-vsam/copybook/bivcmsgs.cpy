      * BIVCMSGS: MESSAGE TABLE OF BIG IRON INN, VARIANT V.
      * One 90-byte entry per message of the functional
      * specification, in identifier order: a 6-byte identifier and
      * an 84-byte text. BIVR02 finds an entry with SEARCH ALL and
      * replaces each {{placeholder}} of its text with a value.
      * This member holds no literal other than the message table.
       01  BIVCMSGS.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI001E'.
               10  FILLER          PIC X(39) VALUE
                   'Selection must be a number from 1 to 8.'.
               10  FILLER          PIC X(45) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI002E'.
               10  FILLER          PIC X(37) VALUE
                   'That key does nothing on this screen.'.
               10  FILLER          PIC X(47) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI003I'.
               10  FILLER          PIC X(48) VALUE
                   'Session ended. Thank you for using Big Iron Inn.'.
               10  FILLER          PIC X(36) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI004E'.
               10  FILLER          PIC X(48) VALUE
                   'The night audit is running; updates are on hold '.
               10  FILLER          PIC X(14) VALUE
                   'until it ends.'.
               10  FILLER          PIC X(22) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI005E'.
               10  FILLER          PIC X(49) VALUE
                   'Another user changed this data meanwhile. Review '.
               10  FILLER          PIC X(17) VALUE
                   'it and try again.'.
               10  FILLER          PIC X(18) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI006E'.
               10  FILLER          PIC X(42) VALUE
                   'Enter a valid calendar date as YYYY-MM-DD.'.
               10  FILLER          PIC X(42) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI007I'.
               10  FILLER          PIC X(20) VALUE
                   'Nothing was changed.'.
               10  FILLER          PIC X(64) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI008E'.
               10  FILLER          PIC X(42) VALUE
                   'Enter an amount with up to 7 digits and 2 '.
               10  FILLER          PIC X(25) VALUE
                   'decimals, without commas.'.
               10  FILLER          PIC X(17) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI009E'.
               10  FILLER          PIC X(29) VALUE
                   'This field must not be empty.'.
               10  FILLER          PIC X(55) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI010E'.
               10  FILLER          PIC X(50) VALUE
                   'The record no longer exists; another user removed '.
               10  FILLER          PIC X(3) VALUE
                   'it.'.
               10  FILLER          PIC X(31) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI011E'.
               10  FILLER          PIC X(29) VALUE
                   'Reservation number not found.'.
               10  FILLER          PIC X(55) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI012E'.
               10  FILLER          PIC X(23) VALUE
                   'Guest number not found.'.
               10  FILLER          PIC X(61) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI013E'.
               10  FILLER          PIC X(20) VALUE
                   'Room type not found.'.
               10  FILLER          PIC X(64) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI014W'.
               10  FILLER          PIC X(23) VALUE
                   'This is the first page.'.
               10  FILLER          PIC X(61) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI015W'.
               10  FILLER          PIC X(22) VALUE
                   'This is the last page.'.
               10  FILLER          PIC X(62) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI016E'.
               10  FILLER          PIC X(28) VALUE
                   'Action must be A, C, D or I.'.
               10  FILLER          PIC X(56) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI017I'.
               10  FILLER          PIC X(50) VALUE
                   'Entries checked. Press F10 to save them or F12 to '.
               10  FILLER          PIC X(12) VALUE
                   'change them.'.
               10  FILLER          PIC X(22) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI018W'.
               10  FILLER          PIC X(50) VALUE
                   'Press F10 to delete this record or F12 to keep it.'.
               10  FILLER          PIC X(34) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI019E'.
               10  FILLER          PIC X(49) VALUE
                   'Nothing is waiting for confirmation; press Enter '.
               10  FILLER          PIC X(6) VALUE
                   'first.'.
               10  FILLER          PIC X(29) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI020E'.
               10  FILLER          PIC X(47) VALUE
                   'The arrival date cannot be before the business '.
               10  FILLER          PIC X(5) VALUE
                   'date.'.
               10  FILLER          PIC X(32) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI021E'.
               10  FILLER          PIC X(50) VALUE
                   'The departure date must be later than the arrival '.
               10  FILLER          PIC X(5) VALUE
                   'date.'.
               10  FILLER          PIC X(29) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI022E'.
               10  FILLER          PIC X(36) VALUE
                   'A stay may last from 1 to 14 nights.'.
               10  FILLER          PIC X(48) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI023E'.
               10  FILLER          PIC X(47) VALUE
                   'The arrival date may be at most 365 days after '.
               10  FILLER          PIC X(18) VALUE
                   'the business date.'.
               10  FILLER          PIC X(19) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI024E'.
               10  FILLER          PIC X(50) VALUE
                   'Enter the number of guests as a digit from 1 to 9.'.
               10  FILLER          PIC X(34) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI025E'.
               10  FILLER          PIC X(29) VALUE
                   'Enter a number in this field.'.
               10  FILLER          PIC X(55) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI101I'.
               10  FILLER          PIC X(47) VALUE
                   'Free rooms for {{nights}} nights shown. Mark a '.
               10  FILLER          PIC X(33) VALUE
                   'type with S and press F6 to book.'.
               10  FILLER          PIC X(4) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI102W'.
               10  FILLER          PIC X(47) VALUE
                   'No room type has a free room on every night of '.
               10  FILLER          PIC X(12) VALUE
                   'these dates.'.
               10  FILLER          PIC X(25) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI103E'.
               10  FILLER          PIC X(50) VALUE
                   'Mark exactly one room type with S before pressing '.
               10  FILLER          PIC X(3) VALUE
                   'F6.'.
               10  FILLER          PIC X(31) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI104E'.
               10  FILLER          PIC X(42) VALUE
                   'Only S is allowed in the selection column.'.
               10  FILLER          PIC X(42) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI105E'.
               10  FILLER          PIC X(50) VALUE
                   'The selected room type has no free room for these '.
               10  FILLER          PIC X(6) VALUE
                   'dates.'.
               10  FILLER          PIC X(28) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI106I'.
               10  FILLER          PIC X(45) VALUE
                   'Enter the guest number and any deposit, then '.
               10  FILLER          PIC X(12) VALUE
                   'press Enter.'.
               10  FILLER          PIC X(27) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI201E'.
               10  FILLER          PIC X(28) VALUE
                   'Action must be N, C, X or I.'.
               10  FILLER          PIC X(56) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI205E'.
               10  FILLER          PIC X(48) VALUE
                   'Room type {{type}} takes at most {{max}} guests.'.
               10  FILLER          PIC X(36) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI206E'.
               10  FILLER          PIC X(47) VALUE
                   'No room of this type is free on every night of '.
               10  FILLER          PIC X(9) VALUE
                   'the stay.'.
               10  FILLER          PIC X(28) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI207I'.
               10  FILLER          PIC X(48) VALUE
                   'Booking checked. Press F10 to confirm it or F12 '.
               10  FILLER          PIC X(22) VALUE
                   'to change the entries.'.
               10  FILLER          PIC X(14) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI208I'.
               10  FILLER          PIC X(49) VALUE
                   'Reservation {{res-no}} is booked; estimated stay '.
               10  FILLER          PIC X(17) VALUE
                   'total {{amount}}.'.
               10  FILLER          PIC X(18) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI209E'.
               10  FILLER          PIC X(48) VALUE
                   'Only booked reservations change or cancel; this '.
               10  FILLER          PIC X(18) VALUE
                   'one is {{status}}.'.
               10  FILLER          PIC X(18) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI210I'.
               10  FILLER          PIC X(47) VALUE
                   'Change checked. Press F10 to save it or F12 to '.
               10  FILLER          PIC X(19) VALUE
                   'change the entries.'.
               10  FILLER          PIC X(18) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI211I'.
               10  FILLER          PIC X(34) VALUE
                   'Reservation {{res-no}} is changed.'.
               10  FILLER          PIC X(50) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI212I'.
               10  FILLER          PIC X(49) VALUE
                   'Canceling is free of charge. Press F10 to cancel '.
               10  FILLER          PIC X(16) VALUE
                   'the reservation.'.
               10  FILLER          PIC X(19) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI213W'.
               10  FILLER          PIC X(47) VALUE
                   'A late fee of {{amount}} applies. Press F10 to '.
               10  FILLER          PIC X(14) VALUE
                   'cancel anyway.'.
               10  FILLER          PIC X(23) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI214I'.
               10  FILLER          PIC X(46) VALUE
                   'Reservation {{res-no}} is canceled; the folio '.
               10  FILLER          PIC X(22) VALUE
                   'balance is {{amount}}.'.
               10  FILLER          PIC X(16) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI215E'.
               10  FILLER          PIC X(45) VALUE
                   'The deposit cannot exceed the estimated stay '.
               10  FILLER          PIC X(20) VALUE
                   'total of {{amount}}.'.
               10  FILLER          PIC X(19) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI216I'.
               10  FILLER          PIC X(18) VALUE
                   'Reservation shown.'.
               10  FILLER          PIC X(66) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI217I'.
               10  FILLER          PIC X(50) VALUE
                   'Change the room type, dates or guests, then press '.
               10  FILLER          PIC X(6) VALUE
                   'Enter.'.
               10  FILLER          PIC X(28) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI218E'.
               10  FILLER          PIC X(49) VALUE
                   'Nothing was changed; change a field or press F12.'.
               10  FILLER          PIC X(35) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI301E'.
               10  FILLER          PIC X(49) VALUE
                   'Enter a guest number or an arrival date, but not '.
               10  FILLER          PIC X(5) VALUE
                   'both.'.
               10  FILLER          PIC X(30) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI302E'.
               10  FILLER          PIC X(45) VALUE
                   'Status filter must be blank, B, I, O, C or N.'.
               10  FILLER          PIC X(39) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI303W'.
               10  FILLER          PIC X(37) VALUE
                   'No reservation matches the selection.'.
               10  FILLER          PIC X(47) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI304I'.
               10  FILLER          PIC X(50) VALUE
                   'Page {{page}} shown. Enter S beside a line to see '.
               10  FILLER          PIC X(16) VALUE
                   'the reservation.'.
               10  FILLER          PIC X(18) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI305E'.
               10  FILLER          PIC X(26) VALUE
                   'Mark only one line with S.'.
               10  FILLER          PIC X(58) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI306E'.
               10  FILLER          PIC X(42) VALUE
                   'Only S is allowed in the selection column.'.
               10  FILLER          PIC X(42) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI401E'.
               10  FILLER          PIC X(50) VALUE
                   'Only a booked reservation can be checked in; this '.
               10  FILLER          PIC X(18) VALUE
                   'one is {{status}}.'.
               10  FILLER          PIC X(16) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI402E'.
               10  FILLER          PIC X(47) VALUE
                   'Check-in is possible only on the arrival date, '.
               10  FILLER          PIC X(9) VALUE
                   '{{date}}.'.
               10  FILLER          PIC X(28) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI403E'.
               10  FILLER          PIC X(29) VALUE
                   'Room {{room}} does not exist.'.
               10  FILLER          PIC X(55) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI404E'.
               10  FILLER          PIC X(43) VALUE
                   'Room {{room}} is not of room type {{type}}.'.
               10  FILLER          PIC X(41) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI405E'.
               10  FILLER          PIC X(32) VALUE
                   'Room {{room}} is out of service.'.
               10  FILLER          PIC X(52) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI406E'.
               10  FILLER          PIC X(26) VALUE
                   'Room {{room}} is occupied.'.
               10  FILLER          PIC X(58) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI407E'.
               10  FILLER          PIC X(39) VALUE
                   'Room {{room}} has not been cleaned yet.'.
               10  FILLER          PIC X(45) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI408W'.
               10  FILLER          PIC X(47) VALUE
                   'No clean free room of this type yet; try again '.
               10  FILLER          PIC X(19) VALUE
                   'after housekeeping.'.
               10  FILLER          PIC X(18) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI409I'.
               10  FILLER          PIC X(50) VALUE
                   'Check the reservation and room, then press F10 to '.
               10  FILLER          PIC X(9) VALUE
                   'check in.'.
               10  FILLER          PIC X(25) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI410I'.
               10  FILLER          PIC X(41) VALUE
                   'The guest is checked in to room {{room}}.'.
               10  FILLER          PIC X(43) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI501E'.
               10  FILLER          PIC X(44) VALUE
                   'Lines can be posted only while the guest is '.
               10  FILLER          PIC X(11) VALUE
                   'checked in.'.
               10  FILLER          PIC X(29) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI502E'.
               10  FILLER          PIC X(22) VALUE
                   'Charge code not found.'.
               10  FILLER          PIC X(62) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI503E'.
               10  FILLER          PIC X(50) VALUE
                   'Charge code {{code}} is posted by the system only.'.
               10  FILLER          PIC X(34) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI504E'.
               10  FILLER          PIC X(40) VALUE
                   'The amount must be from 0.01 to 9999.99.'.
               10  FILLER          PIC X(44) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI505I'.
               10  FILLER          PIC X(43) VALUE
                   'Line {{seq}} is posted; the balance is now '.
               10  FILLER          PIC X(11) VALUE
                   '{{amount}}.'.
               10  FILLER          PIC X(30) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI506I'.
               10  FILLER          PIC X(50) VALUE
                   'Adds {{nights}} nights; due {{amount}}. Enter the '.
               10  FILLER          PIC X(22) VALUE
                   'payment and press F10.'.
               10  FILLER          PIC X(12) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI507E'.
               10  FILLER          PIC X(50) VALUE
                   'Payment method must be CA for cash or CC for card.'.
               10  FILLER          PIC X(34) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI508E'.
               10  FILLER          PIC X(42) VALUE
                   'The payment must equal the balance due of '.
               10  FILLER          PIC X(11) VALUE
                   '{{amount}}.'.
               10  FILLER          PIC X(31) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI509I'.
               10  FILLER          PIC X(50) VALUE
                   'The guest left room {{room}}; the folio is closed '.
               10  FILLER          PIC X(20) VALUE
                   'with a zero balance.'.
               10  FILLER          PIC X(14) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI510I'.
               10  FILLER          PIC X(39) VALUE
                   'Folio shown; the balance is {{amount}}.'.
               10  FILLER          PIC X(45) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI511I'.
               10  FILLER          PIC X(48) VALUE
                   'Posting checked. Press F10 to post it or F12 to '.
               10  FILLER          PIC X(10) VALUE
                   'change it.'.
               10  FILLER          PIC X(26) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI512E'.
               10  FILLER          PIC X(43) VALUE
                   'Only a checked-in guest can be checked out.'.
               10  FILLER          PIC X(41) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI603E'.
               10  FILLER          PIC X(39) VALUE
                   'The last name must start with a letter.'.
               10  FILLER          PIC X(45) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI604E'.
               10  FILLER          PIC X(48) VALUE
                   'Country must be a two-letter code such as US or '.
               10  FILLER          PIC X(3) VALUE
                   'NL.'.
               10  FILLER          PIC X(33) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI605E'.
               10  FILLER          PIC X(43) VALUE
                   'Phone may hold only digits, spaces and the '.
               10  FILLER          PIC X(19) VALUE
                   'characters + - ( ).'.
               10  FILLER          PIC X(22) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI606E'.
               10  FILLER          PIC X(46) VALUE
                   'Email must look like name@domain.tld, without '.
               10  FILLER          PIC X(7) VALUE
                   'spaces.'.
               10  FILLER          PIC X(31) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI607E'.
               10  FILLER          PIC X(32) VALUE
                   'Loyalty level must be N, S or G.'.
               10  FILLER          PIC X(52) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI609I'.
               10  FILLER          PIC X(28) VALUE
                   'Guest {{guest-no}} is added.'.
               10  FILLER          PIC X(56) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI610I'.
               10  FILLER          PIC X(30) VALUE
                   'Guest {{guest-no}} is changed.'.
               10  FILLER          PIC X(54) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI612I'.
               10  FILLER          PIC X(30) VALUE
                   'Guest {{guest-no}} is deleted.'.
               10  FILLER          PIC X(54) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI613E'.
               10  FILLER          PIC X(46) VALUE
                   'The guest has open reservations and cannot be '.
               10  FILLER          PIC X(8) VALUE
                   'deleted.'.
               10  FILLER          PIC X(30) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI614E'.
               10  FILLER          PIC X(49) VALUE
                   'The guest has stay history and cannot be deleted.'.
               10  FILLER          PIC X(35) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI615I'.
               10  FILLER          PIC X(12) VALUE
                   'Guest shown.'.
               10  FILLER          PIC X(72) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI702E'.
               10  FILLER          PIC X(47) VALUE
                   'Room number needs 3 digits: floor 1 to 9, then '.
               10  FILLER          PIC X(14) VALUE
                   'room 01 to 99.'.
               10  FILLER          PIC X(23) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI703E'.
               10  FILLER          PIC X(29) VALUE
                   'Room {{room}} already exists.'.
               10  FILLER          PIC X(55) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI704E'.
               10  FILLER          PIC X(15) VALUE
                   'Room not found.'.
               10  FILLER          PIC X(69) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI705E'.
               10  FILLER          PIC X(48) VALUE
                   'Status must be S for in service or O for out of '.
               10  FILLER          PIC X(8) VALUE
                   'service.'.
               10  FILLER          PIC X(28) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI706E'.
               10  FILLER          PIC X(48) VALUE
                   'Housekeeping state must be C for clean or D for '.
               10  FILLER          PIC X(6) VALUE
                   'dirty.'.
               10  FILLER          PIC X(30) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI707E'.
               10  FILLER          PIC X(46) VALUE
                   'Room {{room}} is occupied; no service change, '.
               10  FILLER          PIC X(21) VALUE
                   'retype or delete now.'.
               10  FILLER          PIC X(17) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI708E'.
               10  FILLER          PIC X(49) VALUE
                   'This change would overbook room type {{type}} on '.
               10  FILLER          PIC X(9) VALUE
                   '{{date}}.'.
               10  FILLER          PIC X(26) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI709E'.
               10  FILLER          PIC X(49) VALUE
                   'Room {{room}} appears in reservations and cannot '.
               10  FILLER          PIC X(11) VALUE
                   'be deleted.'.
               10  FILLER          PIC X(24) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI710E'.
               10  FILLER          PIC X(49) VALUE
                   'Room type code must be three letters from A to Z.'.
               10  FILLER          PIC X(35) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI711E'.
               10  FILLER          PIC X(34) VALUE
                   'Room type {{type}} already exists.'.
               10  FILLER          PIC X(50) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI712E'.
               10  FILLER          PIC X(48) VALUE
                   'Beds must be from 1 to 4, and maximum occupancy '.
               10  FILLER          PIC X(22) VALUE
                   'from the beds up to 6.'.
               10  FILLER          PIC X(14) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI713E'.
               10  FILLER          PIC X(42) VALUE
                   'Nightly rate must be from 1.00 to 9999.99.'.
               10  FILLER          PIC X(42) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI714E'.
               10  FILLER          PIC X(49) VALUE
                   'Room type {{type}} has rooms or reservations; it '.
               10  FILLER          PIC X(18) VALUE
                   'cannot be deleted.'.
               10  FILLER          PIC X(17) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI715I'.
               10  FILLER          PIC X(23) VALUE
                   'Room {{room}} is added.'.
               10  FILLER          PIC X(61) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI716I'.
               10  FILLER          PIC X(25) VALUE
                   'Room {{room}} is changed.'.
               10  FILLER          PIC X(59) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI717I'.
               10  FILLER          PIC X(25) VALUE
                   'Room {{room}} is deleted.'.
               10  FILLER          PIC X(59) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI718I'.
               10  FILLER          PIC X(28) VALUE
                   'Room type {{type}} is added.'.
               10  FILLER          PIC X(56) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI719I'.
               10  FILLER          PIC X(50) VALUE
                   'Room type {{type}} is changed; a new rate applies '.
               10  FILLER          PIC X(18) VALUE
                   'to later bookings.'.
               10  FILLER          PIC X(16) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI720I'.
               10  FILLER          PIC X(30) VALUE
                   'Room type {{type}} is deleted.'.
               10  FILLER          PIC X(54) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI723E'.
               10  FILLER          PIC X(50) VALUE
                   'A booked reservation of this type has more guests '.
               10  FILLER          PIC X(21) VALUE
                   'than the new maximum.'.
               10  FILLER          PIC X(13) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI801E'.
               10  FILLER          PIC X(48) VALUE
                   'Scope must be A for all floors or a floor digit '.
               10  FILLER          PIC X(12) VALUE
                   'from 1 to 9.'.
               10  FILLER          PIC X(24) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI802E'.
               10  FILLER          PIC X(29) VALUE
                   'Floor {{floor}} has no rooms.'.
               10  FILLER          PIC X(55) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI803I'.
               10  FILLER          PIC X(49) VALUE
                   'Sweep running: floor {{floor}} done, {{done}} of '.
               10  FILLER          PIC X(18) VALUE
                   '{{floors}} floors.'.
               10  FILLER          PIC X(17) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI804I'.
               10  FILLER          PIC X(50) VALUE
                   'Sweep done: {{rooms}} rooms, {{cleaned}} cleaned, '.
               10  FILLER          PIC X(28) VALUE
                   '{{service}} set for service.'.
               10  FILLER          PIC X(6) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI901I'.
               10  FILLER          PIC X(39) VALUE
                   'Loaded {{count}} records into {{file}}.'.
               10  FILLER          PIC X(45) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI902E'.
               10  FILLER          PIC X(40) VALUE
                   'Record {{number}} of {{file}} rejected: '.
               10  FILLER          PIC X(11) VALUE
                   '{{reason}}.'.
               10  FILLER          PIC X(33) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI903S'.
               10  FILLER          PIC X(48) VALUE
                   'The application store is not empty; the load is '.
               10  FILLER          PIC X(8) VALUE
                   'stopped.'.
               10  FILLER          PIC X(28) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI904I'.
               10  FILLER          PIC X(47) VALUE
                   'Night audit started for business date {{date}}.'.
               10  FILLER          PIC X(37) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI905I'.
               10  FILLER          PIC X(45) VALUE
                   'Night audit resumed in phase {{phase}} after '.
               10  FILLER          PIC X(23) VALUE
                   'reservation {{res-no}}.'.
               10  FILLER          PIC X(16) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI907I'.
               10  FILLER          PIC X(47) VALUE
                   'Night audit finished; the business date is now '.
               10  FILLER          PIC X(9) VALUE
                   '{{date}}.'.
               10  FILLER          PIC X(28) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI908S'.
               10  FILLER          PIC X(48) VALUE
                   'Stopped after {{count}} commits as requested by '.
               10  FILLER          PIC X(10) VALUE
                   'STOPAFTER.'.
               10  FILLER          PIC X(26) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI909E'.
               10  FILLER          PIC X(28) VALUE
                   'Invalid parameter: {{text}}.'.
               10  FILLER          PIC X(56) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI910I'.
               10  FILLER          PIC X(28) VALUE
                   'Invoices printed: {{count}}.'.
               10  FILLER          PIC X(56) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI911E'.
               10  FILLER          PIC X(46) VALUE
                   'Reservation {{res-no}} is not checked out; no '.
               10  FILLER          PIC X(19) VALUE
                   'invoice is printed.'.
               10  FILLER          PIC X(19) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI912I'.
               10  FILLER          PIC X(41) VALUE
                   'Unloaded {{count}} records from {{file}}.'.
               10  FILLER          PIC X(43) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI913E'.
               10  FILLER          PIC X(47) VALUE
                   'The period must start on or after the business '.
               10  FILLER          PIC X(35) VALUE
                   'date and end on or after its start.'.
               10  FILLER          PIC X(2) VALUE SPACES.
           05  FILLER.
               10  FILLER          PIC X(6)  VALUE 'BI914I'.
               10  FILLER          PIC X(48) VALUE
                   'Control totals: folio net {{amount}}, folio tax '.
               10  FILLER          PIC X(32) VALUE
                   '{{amount}}, deposits {{amount}}.'.
               10  FILLER          PIC X(4) VALUE SPACES.
       01  BIVCMSGS-R REDEFINES BIVCMSGS.
           05  BIVCMSGS-E OCCURS 122 TIMES
                   ASCENDING KEY IS BIVCMSGS-ID
                   INDEXED BY BIVCMSGS-X.
               10  BIVCMSGS-ID     PIC X(6).
               10  BIVCMSGS-TEXT   PIC X(84).
