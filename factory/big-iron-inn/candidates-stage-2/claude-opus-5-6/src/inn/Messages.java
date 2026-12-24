package inn;

import java.util.HashMap;
import java.util.Map;

/** Copybook BIVCMSGS: the message table. Batch-only messages are left out. */
final class Messages {
    private Messages() {
    }

    private static final Map<String, String> TEXTS = new HashMap<>();

    private static void add(String id, String text) {
        TEXTS.put(id, text);
    }

    static {
        add("BI001E", "Selection must be a number from 1 to 8.");
        add("BI002E", "That key does nothing on this screen.");
        add("BI003I", "Session ended. Thank you for using Big Iron Inn.");
        add("BI004E", "The night audit is running; updates are on hold until it ends.");
        add("BI005E", "Another user changed this data meanwhile. Review it and try again.");
        add("BI006E", "Enter a valid calendar date as YYYY-MM-DD.");
        add("BI007I", "Nothing was changed.");
        add("BI008E", "Enter an amount with up to 7 digits and 2 decimals, without commas.");
        add("BI009E", "This field must not be empty.");
        add("BI010E", "The record no longer exists; another user removed it.");
        add("BI011E", "Reservation number not found.");
        add("BI012E", "Guest number not found.");
        add("BI013E", "Room type not found.");
        add("BI014W", "This is the first page.");
        add("BI015W", "This is the last page.");
        add("BI016E", "Action must be A, C, D or I.");
        add("BI017I", "Entries checked. Press F10 to save them or F12 to change them.");
        add("BI018W", "Press F10 to delete this record or F12 to keep it.");
        add("BI019E", "Nothing is waiting for confirmation; press Enter first.");
        add("BI020E", "The arrival date cannot be before the business date.");
        add("BI021E", "The departure date must be later than the arrival date.");
        add("BI022E", "A stay may last from 1 to 14 nights.");
        add("BI023E", "The arrival date may be at most 365 days after the business date.");
        add("BI024E", "Enter the number of guests as a digit from 1 to 9.");
        add("BI025E", "Enter a number in this field.");
        add("BI101I", "Free rooms for {{nights}} nights shown. Mark a type with S and press F6 to book.");
        add("BI102W", "No room type has a free room on every night of these dates.");
        add("BI103E", "Mark exactly one room type with S before pressing F6.");
        add("BI104E", "Only S is allowed in the selection column.");
        add("BI105E", "The selected room type has no free room for these dates.");
        add("BI106I", "Enter the guest number and any deposit, then press Enter.");
        add("BI201E", "Action must be N, C, X or I.");
        add("BI205E", "Room type {{type}} takes at most {{max}} guests.");
        add("BI206E", "No room of this type is free on every night of the stay.");
        add("BI207I", "Booking checked. Press F10 to confirm it or F12 to change the entries.");
        add("BI208I", "Reservation {{res-no}} is booked; estimated stay total {{amount}}.");
        add("BI209E", "Only booked reservations change or cancel; this one is {{status}}.");
        add("BI210I", "Change checked. Press F10 to save it or F12 to change the entries.");
        add("BI211I", "Reservation {{res-no}} is changed.");
        add("BI212I", "Canceling is free of charge. Press F10 to cancel the reservation.");
        add("BI213W", "A late fee of {{amount}} applies. Press F10 to cancel anyway.");
        add("BI214I", "Reservation {{res-no}} is canceled; the folio balance is {{amount}}.");
        add("BI215E", "The deposit cannot exceed the estimated stay total of {{amount}}.");
        add("BI216I", "Reservation shown.");
        add("BI217I", "Change the room type, dates or guests, then press Enter.");
        add("BI218E", "Nothing was changed; change a field or press F12.");
        add("BI301E", "Enter a guest number or an arrival date, but not both.");
        add("BI302E", "Status filter must be blank, B, I, O, C or N.");
        add("BI303W", "No reservation matches the selection.");
        add("BI304I", "Page {{page}} shown. Enter S beside a line to see the reservation.");
        add("BI305E", "Mark only one line with S.");
        add("BI306E", "Only S is allowed in the selection column.");
        add("BI401E", "Only a booked reservation can be checked in; this one is {{status}}.");
        add("BI402E", "Check-in is possible only on the arrival date, {{date}}.");
        add("BI403E", "Room {{room}} does not exist.");
        add("BI404E", "Room {{room}} is not of room type {{type}}.");
        add("BI405E", "Room {{room}} is out of service.");
        add("BI406E", "Room {{room}} is occupied.");
        add("BI407E", "Room {{room}} has not been cleaned yet.");
        add("BI408W", "No clean free room of this type yet; try again after housekeeping.");
        add("BI409I", "Check the reservation and room, then press F10 to check in.");
        add("BI410I", "The guest is checked in to room {{room}}.");
        add("BI501E", "Lines can be posted only while the guest is checked in.");
        add("BI502E", "Charge code not found.");
        add("BI503E", "Charge code {{code}} is posted by the system only.");
        add("BI504E", "The amount must be from 0.01 to 9999.99.");
        add("BI505I", "Line {{seq}} is posted; the balance is now {{amount}}.");
        add("BI506I", "Adds {{nights}} nights; due {{amount}}. Enter the payment and press F10.");
        add("BI507E", "Payment method must be CA for cash or CC for card.");
        add("BI508E", "The payment must equal the balance due of {{amount}}.");
        add("BI509I", "The guest left room {{room}}; the folio is closed with a zero balance.");
        add("BI510I", "Folio shown; the balance is {{amount}}.");
        add("BI511I", "Posting checked. Press F10 to post it or F12 to change it.");
        add("BI512E", "Only a checked-in guest can be checked out.");
        add("BI603E", "The last name must start with a letter.");
        add("BI604E", "Country must be a two-letter code such as US or NL.");
        add("BI605E", "Phone may hold only digits, spaces and the characters + - ( ).");
        add("BI606E", "Email must look like name@domain.tld, without spaces.");
        add("BI607E", "Loyalty level must be N, S or G.");
        add("BI609I", "Guest {{guest-no}} is added.");
        add("BI610I", "Guest {{guest-no}} is changed.");
        add("BI612I", "Guest {{guest-no}} is deleted.");
        add("BI613E", "The guest has open reservations and cannot be deleted.");
        add("BI614E", "The guest has stay history and cannot be deleted.");
        add("BI615I", "Guest shown.");
        add("BI702E", "Room number needs 3 digits: floor 1 to 9, then room 01 to 99.");
        add("BI703E", "Room {{room}} already exists.");
        add("BI704E", "Room not found.");
        add("BI705E", "Status must be S for in service or O for out of service.");
        add("BI706E", "Housekeeping state must be C for clean or D for dirty.");
        add("BI707E", "Room {{room}} is occupied; no service change, retype or delete now.");
        add("BI708E", "This change would overbook room type {{type}} on {{date}}.");
        add("BI709E", "Room {{room}} appears in reservations and cannot be deleted.");
        add("BI710E", "Room type code must be three letters from A to Z.");
        add("BI711E", "Room type {{type}} already exists.");
        add("BI712E", "Beds must be from 1 to 4, and maximum occupancy from the beds up to 6.");
        add("BI713E", "Nightly rate must be from 1.00 to 9999.99.");
        add("BI714E", "Room type {{type}} has rooms or reservations; it cannot be deleted.");
        add("BI715I", "Room {{room}} is added.");
        add("BI716I", "Room {{room}} is changed.");
        add("BI717I", "Room {{room}} is deleted.");
        add("BI718I", "Room type {{type}} is added.");
        add("BI719I", "Room type {{type}} is changed; a new rate applies to later bookings.");
        add("BI720I", "Room type {{type}} is deleted.");
        add("BI723E", "A booked reservation of this type has more guests than the new maximum.");
        add("BI801E", "Scope must be A for all floors or a floor digit from 1 to 9.");
        add("BI802E", "Floor {{floor}} has no rooms.");
        add("BI803I", "Sweep running: floor {{floor}} done, {{done}} of {{floors}} floors.");
        add("BI804I", "Sweep done: {{rooms}} rooms, {{cleaned}} cleaned, {{service}} set for service.");
    }

    /** The text of a message, or null when the table has no such identifier. */
    static String text(String id) {
        return TEXTS.get(id);
    }
}
