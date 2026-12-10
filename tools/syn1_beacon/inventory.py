"""Inventory a scorer-owned, closed runtime export in the declared logical layout."""
import os
from pathlib import Path
import stat

from tools.posttran_beacon.schema import digest, require
from .terminal import portable, runtime_path


def checked_stat(path):
    st = path.lstat()
    require(not stat.S_ISLNK(st.st_mode) and not (getattr(st, "st_file_attributes", 0) &
            stat.FILE_ATTRIBUTE_REPARSE_POINT), "runtime-link")
    return st


def runtime_members(root, retain):
    """Caller supplies a protected snapshot root outside the candidate workspace.

    Keep the source archive intact separately. Read the complete runnable copy twice.
    The storage boundary, including directory write permissions, belongs to the harness.
    """
    root = Path(root)
    def collect():
        require(stat.S_ISDIR(checked_stat(root).st_mode), "runtime-root")
        entries = []
        def visit(folder):
            for path in sorted(folder.iterdir()):
                name = path.relative_to(root).as_posix()
                portable(name)
                st = checked_stat(path)
                if stat.S_ISDIR(st.st_mode):
                    require(name in ("lib", "native"), "runtime-directory")
                    visit(path)
                else:
                    runtime_path(name)
                    require(stat.S_ISREG(st.st_mode) and st.st_nlink == 1, "runtime-file")
                    with path.open("rb") as stream:
                        require(os.path.samestat(st, os.fstat(stream.fileno())), "changed-file")
                        data = stream.read()
                    require(len(data) == st.st_size and os.path.samestat(st, checked_stat(path)), "changed-file")
                    sha = digest(data)
                    require(retain(data) == sha, "snapshot-storage")
                    entries.append((name, "regular", sha))
        visit(root)
        return sorted(entries)
    original = collect()
    require(collect() == original, "changed-inventory")
    return original
