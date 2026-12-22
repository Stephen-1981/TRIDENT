"""Add already-pinned direct example dependencies, no transitive upgrades."""
from pathlib import Path
import re
root=Path("upstream");manifest=root/"neptune-rpc/api/Cargo.toml";lock=root/"Cargo.lock"
m=manifest.read_text();assert m.count("[dependencies]\n")==1
deps={"rand":"0.10.4","tokio":"1.54.1","zeroize":"1.9.2"}
for name in deps:assert not re.search(rf"(?m)^{name}\s*=",m)
manifest.write_text(m.replace("[dependencies]\n",'[dependencies]\nrand = "=0.10.4"\ntokio = { version = "=1.54.1", features = ["rt-multi-thread", "time"] }\nzeroize = "=1.9.2"\n',1))
old=lock.read_text()
for name,version in deps.items():assert f'name = "{name}"\nversion = "{version}"' in old
def add(match):
    entries=match.group(2).splitlines()
    for dep in ('rand 0.10.4','tokio','zeroize'):
        entry=f' "{dep}",';assert entry not in entries;entries.append(entry)
    return match.group(1)+"\n".join(sorted(entries))+"\n"+match.group(3)
new,count=re.subn(r'(?ms)(^name = "neptune-rpc-api"\nversion = "0\.21\.0"\ndependencies = \[\n)(.*?)(^\]\n)',add,old)
assert count==1;lock.write_text(new)
print("TRIDENT_SEND_ONLY_PINNED_DIRECT_DEPENDENCIES")
