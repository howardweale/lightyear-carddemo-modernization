# Crosscurrent translation interface

Translate the supplied sources into one Java 21 file Candidate.java. Use
public final class Candidate in the unnamed package with these methods.

    public static String decide(String input)
    public static String apply(String command, Port port)

No main, external libraries, SQL access, I/O, clocks, threads or hidden state.
Translate all calculations from the supplied files. The host provides Port
with String lock(), void stage(String reply) and void commit(). Do not supply
Port. No vendor runtime is needed.

## Calls and framing

decide is a pure function of 139 ASCII characters. Each host line is one
independent decision, terminated by LF outside the data. Input positions
1-34 are cc-command, 35-99 cc-merchant and 100-139 cc-item. Return exactly
110 characters, with four uppercase letters of status at 1-4, one writer
at 5, the full resulting merchant at 6-70 and full resulting item at
71-110. No line ending in either Java return value.

apply receives the 34-character prefix. The host binds the port to the
merchant and selected item. Call lock() exactly once for their fresh,
concatenated 105 characters under lock. Decide on command followed by that
string. For any writer other than X call stage(reply) exactly once with
the complete reply. For X skip stage. Then call commit() exactly once,
including on refusals, and return that same reply. Propagate any failure
unchanged and immediately, with no further calls or internal retries.
The host owns atomic persistence and failure cleanup.

For the supplied free-format GnuCOBOL, the common entry is payout. Public
entry handles are N46183 for online and N82517 for batch. The calling
convention uses one cc-block by reference. The host loads cc-input as raw
bytes, initializes cc-aux and cc-work to numeric zeros and text digit 0,
and fills cc-aux through the supplied preparation schedule before the
decision. Read the result from cc-status, cc-writer, cc-merchant and
cc-item. Scratch is private to one invocation and absent from the wire.

## Fields

cc.cpy fixes order and widths. Below, positions restart at 1 per group
and names omit cc-. All input characters are A-Z or 0-9. Valid PIC 9(n)
values are unsigned decimal 0 through 10^n - 1, left padded with zeros,
subject to the ranges below. Money is in integer minor units. Text is
exact width, case sensitive, with leading zeros significant. No spaces,
separators, signs or decimal points. Corrupt images within the fixed
alphabet and length are in scope, including letters in numeric fields.
Keep bytes intact on input and preserve every unchanged byte in replies.
The field ranges describe the wire. Derive operation-specific constraints
and all decision behavior from the supplied sources.

### Command (34)

    1      op      online R request, P release, V reverse, I inquire
                   batch S reserve sweep, C day close
    2-4    mid     merchant ID, any except 000
    5-8    key     item ID, 0000 denotes the batch control row
    9-12   day     business day 1-9999
    13-17  ticket  operation sequence 1-99999, 0 for inquiry
    18-22  mwant   expected merchant revision
    23-25  iwant   expected item revision
    26-32  amount  requested or confirmed principal, 0 if absent
    33     flag    N normal, E expedited, 0 absent
    34     fault   0 none, 1 read contention, 2 write interruption

### Merchant (65)

    1-3    account merchant ID, any except 000
    4      plan    tariff A, B or C
    5      gate    O open, D draining, F frozen
    6-9    today   business day 1-9999
    10-14  mrev    shared revision
    15-22  free    available funds
    23-30  held    funds committed to outstanding items
    31-38  pool    reserve balance
    39-46  paid    principal released today
    47-54  limit   daily principal ceiling
    55     phase   0 unswept, 1 swept
    56-60  bseq    latest batch ticket, 0 if none
    61-65  bbase   pre-write merchant revision for that ticket

### Item (40)

    1-3    owner   merchant ID, any except 000
    4-7    ref     item ID within owner, 0000 for control
    8      state   U unused, H held, P paid, V reversed
    9-11   irev    item revision
    12-18  face    principal
    19-25  bond    reserve contribution
    26     speed   N normal, E expedited, 0 absent
    27-30  stamp   day of latest write, 0 if none
    31-35  iseq    latest item ticket, 0 if none
    36-40  ibase   pre-write merchant revision for that ticket

At opening the host supplies account, plan, gate, today, free, pool and
limit. Other merchant fields start at zero. Fresh items, including the
batch control row, have owner, ref, state U and zeros after state.

## Writer permissions

Only the listed fields may change. A dash means no fields.

    Writer   Op    Merchant
    X        any   -
    R        R     mrev free held
    P        P     mrev held pool paid
    V        V     mrev held free
    B        S     mrev phase bseq bbase free pool
    B        C     mrev phase bseq bbase today paid

    Writer   Op    Item
    X        any   -
    R        R     state irev face bond speed stamp iseq ibase
    P        P     state irev stamp iseq ibase
    V        V     state irev stamp iseq ibase
    B        S/C   -
