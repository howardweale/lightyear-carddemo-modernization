package inn;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** BIVB05, job BJ05: unloads the seven files in their canonical layouts. It only reads. */
final class Bivb05 extends Job {
    private final int[] counts = new int[8];

    Bivb05(Store store, Path folder) {
        super("BIVB05", store, folder);
    }

    @Override
    void execute() throws IOException {
        String parameter = parameterText();
        if (!parameter.isEmpty()) {
            rejectParameter(parameter);
            return;
        }
        unload(1, "UNLDCTL", store.ctl);
        unload(2, "UNLDRTY", store.rty);
        unload(3, "UNLDROM", store.rom);
        unload(4, "UNLDGST", store.gst);
        unload(5, "UNLDRSV", store.rsv);
        unload(6, "UNLDFOL", store.fol);
        unload(7, "UNLDCHG", store.chg);
        writeControlTotals();
    }

    private <T extends Rec<T>> void unload(int fileNo, String ddName, KFile<T> file) throws IOException {
        List<String> lines = new ArrayList<>();
        for (T r : file.all()) {
            lines.add(r.line());
        }
        counts[fileNo] = lines.size();
        Store.writeRecords(folder.resolve(ddName), lines);
    }

    private void writeControlTotals() {
        for (int i = 1; i <= 7; i++) {
            message("BI912I", Integer.toString(counts[i]), Bivb01.FILE_NAME[i]);
        }
        long net = 0;
        long tax = 0;
        long deposit = 0;
        for (Rec.Fol f : store.fol.all()) {
            net += f.amount;
            tax += f.tax;
        }
        for (Rec.Rsv r : store.rsv.all()) {
            deposit += r.deposit;
        }
        message("BI914I", Cob.amount(net), Cob.amount(tax), Cob.amount(deposit));
    }
}
