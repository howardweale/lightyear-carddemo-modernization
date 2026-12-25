/** Host operations in a single transaction. An uncommitted failure rolls back. */
public interface Port {
    /** Lock the merchant and selected item, returning their complete fresh images. */
    String lock();
    /** Stage a validated 110-character reply for an authorized write. */
    void stage(String reply);
    /** Commit once. The acknowledgment may be lost. */
    void commit();
}
