# Big Iron Inn: `cobol-cics-vsam`
The COBOL, CICS TS and VSAM KSDS variant of Big Iron Inn, variant code `V`.
Its physical design is in [Variant `cobol-cics-vsam`](../docs/specs/big-iron-inn-technical-spec.md#variant-cobol-cics-vsam).
The install order follows the [Mainframe Install Outline](../docs/specs/big-iron-inn-technical-spec.md#mainframe-install-outline).

## Members
### `bms/`
- `bms/bivm00.bms`: mapset of `F00` main menu, screen `BI00A`.
- `bms/bivm01.bms`: mapset of `F01` room availability, screen `BI01A`.
- `bms/bivm02.bms`: mapset of `F02` reservation, screen `BI02A`.
- `bms/bivm03.bms`: mapset of `F03` reservation list, screen `BI03A`.
- `bms/bivm04.bms`: mapset of `F04` check-in, screen `BI04A`.
- `bms/bivm05.bms`: mapset of `F05` folio and check-out, screen `BI05A`.
- `bms/bivm06.bms`: mapset of `F06` guest maintenance, screen `BI06A`.
- `bms/bivm07.bms`: mapset of `F07` rooms and room types, screens `BI07A` and `BI07B`.
- `bms/bivm08.bms`: mapset of `F08` housekeeping sweep, screen `BI08A`.

### `cobol/`
- `cobol/bivb01.cbl`: batch job `BJ01` initial load; checks the seven seed files, then writes each empty cluster.
- `cobol/bivb02.cbl`: batch job `BJ02` night audit; `ACCESS DYNAMIC`, interval commits through the control record.
- `cobol/bivb03.cbl`: batch job `BJ03` arrivals and occupancy report; reads path `BIRSVP2`, then `SORT`.
- `cobol/bivb04.cbl`: batch job `BJ04` guest invoice print; rewrites each printed reservation as invoiced.
- `cobol/bivb05.cbl`: batch job `BJ05` canonical unload; each cluster in key order, then control totals.
- `cobol/bive00.cbl`: error handler, reached by `XCTL` with `BIVCERR` or as the `HANDLE ABEND PROGRAM` exit.
- `cobol/bivo00.cbl`: `F00` main menu, transaction `BV00`; `INQUIRE FILE` checks that the files are open.
- `cobol/bivo01.cbl`: `F01` room availability, transaction `BV01`.
- `cobol/bivo02.cbl`: `F02` reservation, transaction `BV02`.
- `cobol/bivo03.cbl`: `F03` reservation list, transaction `BV03`; forward and backward browses of two paths.
- `cobol/bivo04.cbl`: `F04` check-in, transaction `BV04`.
- `cobol/bivo05.cbl`: `F05` folio and check-out, transaction `BV05`.
- `cobol/bivo06.cbl`: `F06` guest maintenance, transaction `BV06`.
- `cobol/bivo07.cbl`: `F07` rooms and room types, transaction `BV07`.
- `cobol/bivo08.cbl`: `F08` housekeeping sweep, transaction `BV08`; one `SYNCPOINT` per floor.
- `cobol/bivr01.cbl`: stay pricing routine `R01`, called dynamically by online and batch programs.
- `cobol/bivr02.cbl`: edit services routine `R02` for dates, amounts and messages, called statically.
- `cobol/bivs00.cbl`: audit writer, started by trigger level 1 on TD queue `BVAU`; copies records to `BVAL`.

### `copybook/`
- `copybook/bivcattr.cpy`: 3270 attribute, color and highlight constants `BIVCATTR`.
- `copybook/bivccomm.cpy`: the context area `BIVCCOMM` and the 80-byte audit record `BIVCAUD`.
- `copybook/bivcctl.cpy`: record of the control file `BICTL`, 40 bytes.
- `copybook/bivcrty.cpy`: record of the room type file `BIRTY`, 48 bytes.
- `copybook/bivcrom.cpy`: record of the room file `BIROM`, 24 bytes.
- `copybook/bivcgst.cpy`: record of the guest file `BIGST`, 208 bytes.
- `copybook/bivcrsv.cpy`: record of the reservation file `BIRSV`, 96 bytes.
- `copybook/bivcfol.cpy`: record of the folio file `BIFOL`, 80 bytes.
- `copybook/bivcchg.cpy`: record of the charge code file `BICHG`, 48 bytes.
- `copybook/bivcedit.cpy`: the `R02` interface area `BIVCEDIT`.
- `copybook/bivcerr.cpy`: the error block `BIVCERR` passed to `BIVE00`, with the failed file and key.
- `copybook/bivcmsgs.cpy`: the message table `BIVCMSGS`, searched by `R02` with `SEARCH ALL`.
- `copybook/bivcpric.cpy`: the `R01` interface area `BIVCPRIC`.
- `copybook/bivcseq.cpy`: the seven canonical sequential layouts of the seed and unload files.

### Other Directories
- `csd/bivcsd.txt`: `DFHCSDUP` input for group `BIVGRP`: seven files, four paths, programs, TD queues, `BVAU`.
- `idcams/bivdef.txt`: IDCAMS input: seven clusters, four alternate indexes and paths, and nine GDG bases.

### `jcl/`
- `jcl/bivjdef.jcl`: runs member `BIVDEF` through IDCAMS, after deleting an earlier store.
- `jcl/bivjgdg.jcl`: defines each GDG base that `LISTCAT` does not find; reruns end with return code 0.
- `jcl/bivjmaps.jcl`: assembles each mapset into a physical map and a symbolic map copybook.
- `jcl/bivjcomp.jcl`: compiles and links every program through `BIVPCOB`; CICS programs include `DFHELII`.
- `jcl/bivjcsdu.jcl`: fills in the high-level qualifier of `csd/bivcsd.txt` with DFSORT, then runs `DFHCSDUP`.
- `jcl/bivjb01.jcl`: job of `BJ01` initial load, reading the seven seed data sets, then `BLDINDEX`.
- `jcl/bivjb02.jcl`: job of `BJ02` night audit.
- `jcl/bivjb03.jcl`: job of `BJ03`, writing a new report generation.
- `jcl/bivjb04.jcl`: job of `BJ04`, writing a new invoice generation.
- `jcl/bivjb05.jcl`: job of `BJ05`, writing a new generation of each unload file.
- `jcl/bivjclos.jcl`: switches `BICTL`, `BIRSV` and `BIFOL` to read-only in CICS before `BJ02` or `BJ04`.
- `jcl/bivjopen.jcl`: restores update access to the same files after the batch job.
- Each `BJnn` job runs its program through `BIVPRUN` and prints its job log.
- `jcl/bivpcob.prc`: compile and link procedure with the integrated CICS translator; symbolics `HLQ`, `PROG`, `PRMS`, `SYSOUT`.
- `jcl/bivprun.prc`: run procedure, `EXEC PGM=&PROG` with no attachment; the same symbolics; `PRMS` feeds DD `BIPARM`.

## Build Notes
- Compile `BIVR01` and `BIVR02` as plain COBOL subprograms; they use no CICS or VSAM statements.
- Both compile with `cobc -std=ibm` off the mainframe.
- The batch programs need neither the CICS translator nor an attachment stub.
- The online programs copy the symbolic maps `BIVM00` to `BIVM08`, which only the mapset assembly creates.
- `csd/bivcsd.txt` names the paths `{{hlq}}.BIV.ROM.PATH1` and `{{hlq}}.BIV.RSV.PATH1` to `PATH3`.
  The IDCAMS definitions use the same path names.
- Site names sit in the job and procedure comments: libraries `DFH610`, `IGY.V6R4M0`, `CEE`, CSD `CICSP.DFHCSD`.

## Install
> **Warning:** These steps have not been verified on a real z/OS system yet.
> Expect to adjust job cards, library names and product levels for your site.

Replace `BIDEMO` in each `SET HLQ=` statement and in the procedure defaults with the site high-level qualifier.
Run the steps in this order:
1. Allocate one library `{{hlq}}.BIV.{{directory}}` per directory, such as `{{hlq}}.BIV.COBOL`, plus `LOADLIB`,
   `PROCLIB` and `JCLLIB`; then upload each file as text into its library, named by its member name.
   Copy both procedures to `PROCLIB` and the jobs to `JCLLIB`.
2. Upload the seven `common/data/` files as text to `{{hlq}}.BI.SEED.CTL` to `{{hlq}}.BI.SEED.CHG`, `RECFM=FB`,
   with the record lengths of [common/README.md](../common/README.md).
3. Replace `{{hlq}}` in member `BIVDEF` of `{{hlq}}.BIV.IDCAMS` with the site qualifier.
   Then submit `BIVJDEF` to define the clusters, alternate indexes, paths and GDG bases.
   A rerun redefines the empty store and ends with return code 12, since the GDG bases exist.
4. Submit `BIVJGDG` to confirm the nine GDG bases; it defines any that are missing.
5. Submit `BIVJMAPS` to assemble the nine mapsets into `LOADLIB` and the symbolic maps into `COPYBOOK`.
6. Submit `BIVJCOMP` to compile and link every program into `LOADLIB`.
7. Submit `BIVJCSDU` to add group `BIVGRP` to the CSD. Before a rerun, delete the group first.
8. Submit `BIVJB01` to load the seed data; its last step builds the four alternate indexes with `BLDINDEX`.
9. Add the extrapartition DD `BIVAUDL` for queue `BVAL` to the CICS region.
   Then install the group with `CEDA INSTALL GROUP(BIVGRP)`, or add it to the start list.
10. Submit `BIVJB05` and compare each unload generation with `common/data/`.

- Wrap each later run of `BIVJB02` or `BIVJB04` in `BIVJCLOS` before and `BIVJOPEN` after.
- `BIVJGDG` runs after `BIVJDEF`, although the common steps define the GDG bases first.
  Member `BIVDEF` also defines them, so a fresh `BIVJDEF` would otherwise end with return code 12.
  `BIVJGDG` skips existing bases, so it ends cleanly in either order.
- `BIVJMAPS` runs before `BIVJCOMP`, as in the `cobol-cics-db2` variant.
  The online programs copy the symbolic maps, so the compile fails without them.
- `BIVJB01` runs before the group is installed, as the variant steps require.
  CICS must not hold the clusters open while the load writes them.
- The GDG names are `{{hlq}}.BIV.UNLOAD.{{file-code}}`, `{{hlq}}.BIV.BJ03.REPORT` and `{{hlq}}.BIV.BJ04.INVOICE`.
