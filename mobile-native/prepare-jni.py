"""Enable only already-locked JNI dependencies on the isolated RPC example."""
from pathlib import Path
import re
root=Path("upstream")
manifest=root/"neptune-rpc/api/Cargo.toml"
lock=root/"Cargo.lock"
m=manifest.read_text()
deps={"jni":"0.22.4","rand":"0.10.4","sha3":"0.10.9","zeroize":"1.9.2","tokio":"1.54.1"}
assert m.count("[dependencies]\n")==1
for name in deps:
    assert not re.search(rf"(?m)^{name}\s*=",m)
manifest.write_text(m.replace("[dependencies]\n","[dependencies]\n"+"".join(('tokio = { version = "=1.54.1", features = ["rt-multi-thread", "time"] }\n' if name=="tokio" else f'{name} = "={version}"\n') for name,version in deps.items()),1))
old=lock.read_text()
for name,version in deps.items():
    assert f'name = "{name}"\nversion = "{version}"' in old
pattern=r'(?ms)(^name = "neptune-rpc-api"\nversion = "0\.21\.0"\ndependencies = \[\n)(.*?)(^\]\n)'
def insert(match):
    entries=match.group(2).splitlines()
    for dependency in ('jni','rand 0.10.4','sha3 0.10.9','zeroize','tokio'):
        entry=f' "{dependency}",'
        assert entry not in entries
        entries.append(entry)
    return match.group(1)+"\n".join(sorted(entries))+"\n"+match.group(3)
new,count=re.subn(pattern,insert,old)
assert count==1
lock.write_text(new)
print("TRIDENT_JNI_LOCK_ONLY_EXISTING_DEPENDENCY_ADDED")
