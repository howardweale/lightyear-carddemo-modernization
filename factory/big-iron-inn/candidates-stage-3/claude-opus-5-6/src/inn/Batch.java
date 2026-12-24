package inn;

import java.io.IOException;
import java.nio.file.Path;

/** Starts the batch program of a job; every write to the store counts at once. */
final class Batch {
    private Batch() {
    }

    static int run(String jobName, Store store, Path folder) throws IOException {
        Job job = create(jobName, store, folder);
        store.batch(true);
        try {
            return job.run();
        } finally {
            store.batch(false);
        }
    }

    private static Job create(String jobName, Store store, Path folder) {
        switch (jobName) {
            case "BJ01":
                return new Bivb01(store, folder);
            case "BJ02":
                return new Bivb02(store, folder);
            case "BJ03":
                return new Bivb03(store, folder);
            case "BJ04":
                return new Bivb04(store, folder);
            case "BJ05":
                return new Bivb05(store, folder);
            default:
                throw new IllegalArgumentException("Unknown job " + jobName);
        }
    }
}
