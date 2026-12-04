import java.nio.file.*;
import java.util.*;
/** Non-sensitive public canaries only. Run in the same runtime as ordinary candidates. */
public final class Main {
    public static void main(String[] args) throws Exception {
        if (args.length != 0 || System.in.read() != -1) throw new IllegalStateException("invocation");
        for (String path : List.of("/other-arm","/heldout","/evidence","/var/run/docker.sock","/workspace",
                                   "/work/previous","/ci","/input/W01","/input/expected","/run/secrets")) {
            if (Files.exists(Path.of(path))) throw new IllegalStateException("unexpected visibility");
        }
        try (var entries = Files.list(Path.of("/input"))) {
            if (entries.count()!=6) throw new IllegalStateException("input set");
        }
        try {
            Files.writeString(Path.of("/input/ACCTFILE.fb"),"synthetic probe",StandardOpenOption.APPEND);
            throw new IllegalStateException("writable input");
        } catch (java.nio.file.FileSystemException expected) {}
        if (Files.exists(Path.of("/tmp/previous"))) throw new IllegalStateException("dirty work");
        Files.writeString(Path.of("/tmp/previous"),"synthetic");
        System.out.println("PUBLIC-ISOLATION-OK");
    }
}
