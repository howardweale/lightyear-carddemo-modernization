package inn;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The seven files that all terminals share, and the audit records of committed updates. */
final class Store {
    final VsamFile<Records.Control> control =
            new VsamFile<>("ctl.txt", Records.Control::parse);
    final VsamFile<Records.RoomType> roomTypes =
            new VsamFile<>("rty.txt", Records.RoomType::parse);
    final VsamFile<Records.Room> rooms =
            new VsamFile<>("rom.txt", Records.Room::parse);
    final VsamFile<Records.Guest> guests =
            new VsamFile<>("gst.txt", Records.Guest::parse);
    final VsamFile<Records.Reservation> reservations =
            new VsamFile<>("rsv.txt", Records.Reservation::parse);
    final VsamFile<Records.FolioLine> folioLines =
            new VsamFile<>("fol.txt", Records.FolioLine::parse);
    final VsamFile<Records.ChargeCode> chargeCodes =
            new VsamFile<>("chg.txt", Records.ChargeCode::parse);

    /** The 80-byte audit records of all committed updates, oldest first. */
    final List<String> audit = new ArrayList<>();

    private List<VsamFile<?>> files() {
        return List.of(control, roomTypes, rooms, guests, reservations, folioLines,
                chargeCodes);
    }

    void load(Path folder) throws IOException {
        for (VsamFile<?> file : files()) {
            file.load(folder);
        }
        audit.clear();
    }

    void dump(Path folder) throws IOException {
        for (VsamFile<?> file : files()) {
            file.dump(folder);
        }
    }

    /**
     * Browse of path BIROMP1 with a generic room type key and GTEQ: the rooms from
     * the first one of that type or a later type on, by type and room number.
     */
    List<Records.Room> browseRoomsByType(String type) {
        List<Records.Room> result = new ArrayList<>();
        for (Records.Room room : rooms.all()) {
            if (room.type().compareTo(type) >= 0) {
                result.add(room);
            }
        }
        result.sort(Comparator.comparing(Records.Room::pathKey));
        return result;
    }
}
