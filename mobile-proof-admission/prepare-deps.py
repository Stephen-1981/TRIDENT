"""Add only existing locked serde_json and Tokio runtime to production mempool binary.
No dev/test-helper features, no cyclic rpc-api dependency, no claims cache injection."""
from pathlib import Path
import re
root=Path("upstream")
manifest=root/"neptune-mempool/Cargo.toml";lock=root/"Cargo.lock"
m=manifest.read_text()
assert m.count("[dependencies]\n")==1 and not re.search(r"(?m)^serde_json\s*=",m)
# Tokio already exists in dev-dependencies, add dependency for this non-test bin.
manifest.write_text(m.replace("[dependencies]\n",'[dependencies]\nserde_json = "=1.0.154"\ntokio = { version = "=1.54.1", features = ["rt-multi-thread", "time"] }\n',1)+'\n[[bin]]\nname = "trident_public_admit"\npath = "src/bin/trident_public_admit.rs"\n')
old=lock.read_text()
assert 'name = "serde_json"\nversion = "1.0.154"' in old and 'name = "tokio"\nversion = "1.54.1"' in old
pattern=r'(?ms)(^name = "neptune-mempool"\nversion = "0\.21\.0"\ndependencies = \[\n)(.*?)(^\]\n)'
def insert(match):
 entries=match.group(2).splitlines()
 assert ' "tokio",' in entries and ' "serde_json",' not in entries
 entries.append(' "serde_json",')
 return match.group(1)+"\n".join(sorted(entries))+"\n"+match.group(3)
new,count=re.subn(pattern,insert,old);assert count==1
lock.write_text(new)
print("TRIDENT_MEMPOOL_LOCK_ONLY_EXISTING_DEPENDENCY_ADDED")
