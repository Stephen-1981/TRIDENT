"""Add only pinned already-locked Tokio runtime to isolated API example."""
from pathlib import Path
import re
root=Path("upstream")
manifest=root/"neptune-rpc/api/Cargo.toml"
lock=root/"Cargo.lock"
m=manifest.read_text()
assert m.count("[dependencies]\n")==1 and not re.search(r"(?m)^tokio\s*=",m)
manifest.write_text(m.replace("[dependencies]\n",'[dependencies]\ntokio = { version = "=1.54.1", features = ["rt-multi-thread", "time"] }\n',1))
old=lock.read_text()
assert 'name = "tokio"\nversion = "1.54.1"' in old
pattern=r'(?ms)(^name = "neptune-rpc-api"\nversion = "0\.21\.0"\ndependencies = \[\n)(.*?)(^\]\n)'
def insert(match):
    entries=match.group(2).splitlines()
    assert ' "tokio",' not in entries
    entries.append(' "tokio",')
    return match.group(1)+"\n".join(sorted(entries))+"\n"+match.group(3)
new,count=re.subn(pattern,insert,old)
assert count==1
lock.write_text(new)
print("TRIDENT_FULL_BLOCK_TOKIO_LOCK_ONLY_EXISTING_DEPENDENCY_ADDED")
