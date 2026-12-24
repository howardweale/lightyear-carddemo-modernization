package inn;

import java.util.*;
import java.util.concurrent.Semaphore;

import static inn.Cobol.*;

final class Terminal {
    record Item(int row, int column, int size, int offset, char attr, boolean ic, String initial) {
        int start() { return (row - 1) * 80 + column - 1; }
    }

    static final class Cell {
        final Item item;
        char attr;
        String contents;
        boolean modified;
        Cell(Item item) {
            this.item = item;
            attr = item.attr();
            contents = item.initial();
        }
        boolean protectedField() { return " AHI<(&JQR".indexOf(attr) < 0; }
        boolean fset() { return "AI(JR/Z19".indexOf(attr) >= 0; }
        boolean dark() { return "<(%@".indexOf(attr) >= 0; }
    }

    final Store store;
    final String id;
    String transaction = "BV00";
    String area = "";
    String aid = "";
    private final char[] display = new char[1920];
    private final Map<Integer,Cell> cells = new HashMap<>();
    private int cursor;
    private boolean busy;
    private final Semaphore sent = new Semaphore(0);
    private final Semaphore resume = new Semaphore(0);

    Terminal(Store store, String id) {
        this.store = store;
        this.id = id;
        erase();
    }

    void erase() {
        Arrays.fill(display, ' ');
        cells.clear();
        cursor = 0;
    }

    boolean type(int row, int column, String value) {
        Cell cell = cells.get((row - 1) * 80 + column - 1);
        if (cell == null || cell.protectedField()) return false;
        cell.contents = value;
        cell.modified = true;
        render(cell);
        return true;
    }

    void render(Cell cell) {
        int start = cell.item.start();
        Arrays.fill(display, start, start + cell.item.size(), ' ');
        if (cell.dark()) return;
        String value = cell.contents;
        for (int j = 0; j < Math.min(value.length(), cell.item.size()); j++) {
            char c = value.charAt(j);
            display[start + j] = c >= ' ' && c <= '~' ? c : ' ';
        }
    }

    void send(Item[] map, Field source, boolean erase) {
        if (erase) erase();
        int symbolic = -1;
        for (Item item : map) {
            Cell cell = cells.computeIfAbsent(item.start(), k -> new Cell(item));
            if (item.ic() && erase) cursor = item.start();
            if (item.offset() >= 0) {
                int p = source.pos + item.offset();
                char[] buf = source.area;
                if (buf[p] == 255 && buf[p + 1] == 255) symbolic = item.start();
                if (buf[p + 2] != 0) cell.attr = buf[p + 2];
                String value = new String(buf, p + 5, item.size());
                if (!value.chars().allMatch(c -> c == 0)) cell.contents = value;
                cell.modified = false;
            }
            render(cell);
        }
        if (symbolic >= 0) cursor = symbolic;
    }

    boolean receive(Item[] map, Field target) {
        target.fill('\0');
        if (aid.equals("CLEAR") || aid.startsWith("PA")) return false;
        boolean got = false;
        for (Item item : map) {
            if (item.offset() < 0) continue;
            Cell cell = cells.get(item.start());
            if (cell == null || !(cell.modified || cell.fset())) continue;
            got = true;
            String value = cell.contents;
            int n = value.length();
            while (n > 0 && value.charAt(n - 1) == 0) n--;
            int p = target.pos + item.offset();
            target.area[p] = (char)(n >>> 8);
            target.area[p + 1] = (char)(n & 255);
            value.getChars(0, n, target.area, p + 5);
        }
        return got;
    }

    void sendText(String text) {
        erase();
        for (int i = 0; i < Math.min(text.length(), display.length - 1); i++) {
            char c = text.charAt(i);
            display[i + 1] = c >= ' ' && c <= '~' ? c : ' ';
        }
    }

    // A task that sends progress retains its Java call stack. The protocol
    // driver and the task alternate, so only one can touch the store.
    void progress() {
        busy = true;
        sent.release();
        resume.acquireUninterruptibly();
    }

    String key(String key) {
        aid = key;
        if (key.equals("CLEAR")) erase();
        Thread.startVirtualThread(() -> {
            try {
                Online.execute(this);
            } finally {
                busy = false;
                sent.release();
            }
        });
        return screen();
    }

    String proceed() {
        resume.release();
        return screen();
    }

    private String screen() {
        sent.acquireUninterruptibly();
        StringBuilder out = new StringBuilder("SCREEN\n");
        for (int row = 0; row < 24; row++)
            out.append('|').append(display, row * 80, 80).append("|\n");
        out.append("CURSOR ").append(cursor / 80 + 1).append(' ').append(cursor % 80 + 1).append('\n');
        return out.append(busy ? "BUSY" : transaction == null ? "ENDED" : "READY").toString();
    }
}
