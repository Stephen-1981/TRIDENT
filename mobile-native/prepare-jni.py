"""Enable already-locked jni crate for only the disposable upstream example."""
from pathlib import Path
import re

root=Path("upstream")
manifest=root/"neptune-wallet/Cargo.toml"
lock=root/"Cargo.lock"
m=manifest.read_text()
assert m.count("[dependencies]\n")==1 and not re.search(r"(?m)^jni\s*=",m)
manifest.write_text(m.replace("[dependencies]\n",'[dependencies]\njni = "=0.22.4"\n',1))
old=lock.read_text()
assert re.search(r'(?m)^name = "jni"\nversion = "0\.22\.4"',old)
pattern=r'(?m)(^name = "neptune-wallet"\nversion = "0\.21\.0"\ndependencies = \[\n(?:(?!\[\[package\]\]).)*?^ "itertools 0\.14\.0",\n)(^ "k256",\n)'
new,count=re.subn(pattern,r'\g<1> "jni",\n\g<2>',old,flags=re.S)
assert count==1, "Pinned lock no longer matches expected dependency block"
lock.write_text(new)
print("TRIDENT_JNI_LOCK_ONLY_EXISTING_DEPENDENCY_ADDED")
