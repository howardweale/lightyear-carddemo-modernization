package inn;

/** The 3270 field attributes that the two maps and BIVCATTR use in this stage. */
enum Attr {
    ASKIP(true, false),
    ASKIP_BRT(true, false),
    ASKIP_FSET(true, true),
    UNPROT_FSET(false, true),
    UNPROT_BRT_FSET(false, true);

    final boolean isProtected;
    /** The modified-data tag: the field returns at every key that sends data. */
    final boolean fset;

    Attr(boolean isProtected, boolean fset) {
        this.isProtected = isProtected;
        this.fset = fset;
    }
}
