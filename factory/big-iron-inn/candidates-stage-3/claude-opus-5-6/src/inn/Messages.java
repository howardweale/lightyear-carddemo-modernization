package inn;

import java.util.HashMap;
import java.util.Map;

/** The message table BIVCMSGS. */
final class Messages {
    private static final Map<String, String> TEXT = new HashMap<>();

    private Messages() {
    }

    static String text(String id) {
        return TEXT.get(id);
    }

    private static void m(String id, String text) {
        TEXT.put(id, text);
    }

    static {
        m("BI001E", "Selection must be a number from 1 to 8.");
        m("BI002E", "That key does nothing on this screen.");
        m("BI003I", "Session ended. Thank you for using Big Iron Inn.");
        m("BI004E", "The night audit is running; updates are on hold until it ends.");
        m("BI005E", "Another user changed this data meanwhile. Review it and try again.");
        m("BI006E", "Enter a valid calendar date as YYYY-MM-DD.");
        m("BI007I", "Nothing was changed.");
        m("BI008E", "Enter an amount with up to 7 digits and 2 decimals, without commas.");
        m("BI009E", "This field must not be empty.");
        m("BI010E", "The record no longer exists; another user removed it.");
        m("BI011E", "Reservation number not found.");
        m("BI012E", "Guest number not found.");
        m("BI013E", "Room type not found.");
        m("BI014W", "This is the first page.");
        m("BI015W", "This is the last page.");
        m("BI016E", "Action must be A, C, D or I.");
        m("BI017I", "Entries checked. Press F10 to save them or F12 to change them.");
        m("BI018W", "Press F10 to delete this record or F12 to keep it.");
        m("BI019E", "Nothing is waiting for confirmation; press Enter first.");
        m("BI020E", "The arrival date cannot be before the business date.");
        m("BI021E", "The departure date must be later than the arrival date.");
        m("BI022E", "A stay may last from 1 to 14 nights.");
        m("BI023E", "The arrival date may be at most 365 days after the business date.");
        m("BI024E", "Enter the number of guests as a digit from 1 to 9.");
        m("BI025E", "Enter a number in this field.");
        m("BI101I", "Free rooms for {{nights}} nights shown. Mark a type with S and press F6 to book.");
        m("BI102W", "No room type has a free room on every night of these dates.");
        m("BI103E", "Mark exactly one room type with S before pressing F6.");
        m("BI104E", "Only S is allowed in the selection column.");
        m("BI105E", "The selected room type has no free room for these dates.");
        m("BI106I", "Enter the guest number and any deposit, then press Enter.");
        m("BI201E", "Action must be N, C, X or I.");
        m("BI205E", "Room type {{type}} takes at most {{max}} guests.");
        m("BI206E", "No room of this type is free on every night of the stay.");
        m("BI207I", "Booking checked. Press F10 to confirm it or F12 to change the entries.");
        m("BI208I", "Reservation {{res-no}} is booked; estimated stay total {{amount}}.");
        m("BI209E", "Only booked reservations change or cancel; this one is {{status}}.");
        m("BI210I", "Change checked. Press F10 to save it or F12 to change the entries.");
        m("BI211I", "Reservation {{res-no}} is changed.");
        m("BI212I", "Canceling is free of charge. Press F10 to cancel the reservation.");
        m("BI213W", "A late fee of {{amount}} applies. Press F10 to cancel anyway.");
        m("BI214I", "Reservation {{res-no}} is canceled; the folio balance is {{amount}}.");
        m("BI215E", "The deposit cannot exceed the estimated stay total of {{amount}}.");
        m("BI216I", "Reservation shown.");
        m("BI217I", "Change the room type, dates or guests, then press Enter.");
        m("BI218E", "Nothing was changed; change a field or press F12.");
        m("BI301E", "Enter a guest number or an arrival date, but not both.");
        m("BI302E", "Status filter must be blank, B, I, O, C or N.");
        m("BI303W", "No reservation matches the selection.");
        m("BI304I", "Page {{page}} shown. Enter S beside a line to see the reservation.");
        m("BI305E", "Mark only one line with S.");
        m("BI306E", "Only S is allowed in the selection column.");
        m("BI401E", "Only a booked reservation can be checked in; this one is {{status}}.");
        m("BI402E", "Check-in is possible only on the arrival date, {{date}}.");
        m("BI403E", "Room {{room}} does not exist.");
        m("BI404E", "Room {{room}} is not of room type {{type}}.");
        m("BI405E", "Room {{room}} is out of service.");
        m("BI406E", "Room {{room}} is occupied.");
        m("BI407E", "Room {{room}} has not been cleaned yet.");
        m("BI408W", "No clean free room of this type yet; try again after housekeeping.");
        m("BI409I", "Check the reservation and room, then press F10 to check in.");
        m("BI410I", "The guest is checked in to room {{room}}.");
        m("BI501E", "Lines can be posted only while the guest is checked in.");
        m("BI502E", "Charge code not found.");
        m("BI503E", "Charge code {{code}} is posted by the system only.");
        m("BI504E", "The amount must be from 0.01 to 9999.99.");
        m("BI505I", "Line {{seq}} is posted; the balance is now {{amount}}.");
        m("BI506I", "Adds {{nights}} nights; due {{amount}}. Enter the payment and press F10.");
        m("BI507E", "Payment method must be CA for cash or CC for card.");
        m("BI508E", "The payment must equal the balance due of {{amount}}.");
        m("BI509I", "The guest left room {{room}}; the folio is closed with a zero balance.");
        m("BI510I", "Folio shown; the balance is {{amount}}.");
        m("BI511I", "Posting checked. Press F10 to post it or F12 to change it.");
        m("BI512E", "Only a checked-in guest can be checked out.");
        m("BI603E", "The last name must start with a letter.");
        m("BI604E", "Country must be a two-letter code such as US or NL.");
        m("BI605E", "Phone may hold only digits, spaces and the characters + - ( ).");
        m("BI606E", "Email must look like name@domain.tld, without spaces.");
        m("BI607E", "Loyalty level must be N, S or G.");
        m("BI609I", "Guest {{guest-no}} is added.");
        m("BI610I", "Guest {{guest-no}} is changed.");
        m("BI612I", "Guest {{guest-no}} is deleted.");
        m("BI613E", "The guest has open reservations and cannot be deleted.");
        m("BI614E", "The guest has stay history and cannot be deleted.");
        m("BI615I", "Guest shown.");
        m("BI702E", "Room number needs 3 digits: floor 1 to 9, then room 01 to 99.");
        m("BI703E", "Room {{room}} already exists.");
        m("BI704E", "Room not found.");
        m("BI705E", "Status must be S for in service or O for out of service.");
        m("BI706E", "Housekeeping state must be C for clean or D for dirty.");
        m("BI707E", "Room {{room}} is occupied; no service change, retype or delete now.");
        m("BI708E", "This change would overbook room type {{type}} on {{date}}.");
        m("BI709E", "Room {{room}} appears in reservations and cannot be deleted.");
        m("BI710E", "Room type code must be three letters from A to Z.");
        m("BI711E", "Room type {{type}} already exists.");
        m("BI712E", "Beds must be from 1 to 4, and maximum occupancy from the beds up to 6.");
        m("BI713E", "Nightly rate must be from 1.00 to 9999.99.");
        m("BI714E", "Room type {{type}} has rooms or reservations; it cannot be deleted.");
        m("BI715I", "Room {{room}} is added.");
        m("BI716I", "Room {{room}} is changed.");
        m("BI717I", "Room {{room}} is deleted.");
        m("BI718I", "Room type {{type}} is added.");
        m("BI719I", "Room type {{type}} is changed; a new rate applies to later bookings.");
        m("BI720I", "Room type {{type}} is deleted.");
        m("BI723E", "A booked reservation of this type has more guests than the new maximum.");
        m("BI801E", "Scope must be A for all floors or a floor digit from 1 to 9.");
        m("BI802E", "Floor {{floor}} has no rooms.");
        m("BI803I", "Sweep running: floor {{floor}} done, {{done}} of {{floors}} floors.");
        m("BI804I", "Sweep done: {{rooms}} rooms, {{cleaned}} cleaned, {{service}} set for service.");
        m("BI901I", "Loaded {{count}} records into {{file}}.");
        m("BI902E", "Record {{number}} of {{file}} rejected: {{reason}}.");
        m("BI903S", "The application store is not empty; the load is stopped.");
        m("BI904I", "Night audit started for business date {{date}}.");
        m("BI905I", "Night audit resumed in phase {{phase}} after reservation {{res-no}}.");
        m("BI907I", "Night audit finished; the business date is now {{date}}.");
        m("BI908S", "Stopped after {{count}} commits as requested by STOPAFTER.");
        m("BI909E", "Invalid parameter: {{text}}.");
        m("BI910I", "Invoices printed: {{count}}.");
        m("BI911E", "Reservation {{res-no}} is not checked out; no invoice is printed.");
        m("BI912I", "Unloaded {{count}} records from {{file}}.");
        m("BI913E", "The period must start on or after the business date and end on or after its start.");
        m("BI914I", "Control totals: folio net {{amount}}, folio tax {{amount}}, deposits {{amount}}.");
    }
}
