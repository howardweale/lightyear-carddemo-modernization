from pathlib import Path
from zipfile import ZipFile
from reference_ci import KIT, OUTPUT, digest, fault_probe, read_catalog, require

def main():
    base=OUTPUT/"observations/W02/first/after"
    base.mkdir(parents=True)
    for name,pin in {"TCATBALF.ascii.fb":"7efe5fa107e93767df61a97073956e005349fec0851f10baf264d104dcb32b18",
                     "TRANFILE.ascii.fb":"07083b397e557c318c0613d9e5dae5c05af0fb0c43e6dae8d76cf647e67c8704"}.items():
        value=(Path("/prior-control")/name).read_bytes()
        require(digest(value)==pin,"unaltered-W02-control")
        (base/name).write_bytes(value)
    with ZipFile(KIT/"public-fixtures.zip") as archive:
        fault_probe(archive,read_catalog(archive))
    print("KF-005 instrumented GNU disposition measured against preserved W02 control",flush=True)

if __name__=="__main__":
    main()
