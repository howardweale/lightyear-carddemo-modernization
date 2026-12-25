/** The host owns one transaction per call. A failure aborts any open transaction. */
public interface Port {
    /** Lock the shared sender before reading this payment. Return the 84-byte state. */
    String lock();
    /** Stage the 89-byte decision. The host persists only the named writer's fields. */
    void stage(String reply);
    /** Commit once, releasing the shared sender. The acknowledgment may be lost. */
    void commit();
}
