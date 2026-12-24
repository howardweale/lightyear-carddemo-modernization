package inn;

/** Browses that several programs use to count rooms and booked nights. */
final class Rooms {
    private Rooms() {
    }

    /** Browse of BIROMP1 with the generic type key: all rooms [0] and rooms in service [1]. */
    static int[] count(Region region, String type) {
        int[] counts = new int[2];
        Ksds.Browse<Rec.Rom> browse = region.romByType.startBrowse(type);
        Rec.Rom room = browse == null ? null : browse.next();
        while (room != null && room.type.equals(type)) {
            counts[0]++;
            if (room.inService()) {
                counts[1]++;
            }
            room = browse.next();
        }
        return counts;
    }

    /**
     * Browse of BIRSVP3 from the type and the first arrival that may matter up to the departure: the
     * open stays of each night of the checked stay, without reservation exclude.
     */
    static int[] bookedNights(Region region, String type, int arrivalDay, int departDay,
            int daysBack, int exclude) {
        int[] booked = new int[departDay - arrivalDay];
        int departDate = Cobol.dateOfInteger(departDay);
        String start = type + Cobol.digits(Cobol.dateOfInteger(arrivalDay - daysBack), 8);
        Ksds.Browse<Rec.Rsv> browse = region.rsvByType.startBrowse(start);
        Rec.Rsv stay = browse == null ? null : browse.next();
        while (stay != null && stay.type.equals(type) && stay.arrival < departDate) {
            if (stay.open() && stay.number != exclude) {
                int from = Math.max(Cobol.integerOfDate(stay.arrival), arrivalDay);
                int to = Math.min(Cobol.integerOfDate(stay.depart), departDay);
                for (int day = from; day < to; day++) {
                    booked[day - arrivalDay]++;
                }
            }
            stay = browse.next();
        }
        return booked;
    }
}
