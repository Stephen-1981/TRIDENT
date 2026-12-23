#!/usr/bin/env python3
"""Separate owner lifecycle CI; never publish the generated APK."""
from pathlib import Path
import runpy
root=Path(__file__).resolve().parents[2]
mobile=root/"mobile-native"
runpy.run_path(str(root/"sync-lab"/"enrollment-device"/"overlay.py"))
for name in ("build.gradle","verify-package.py","build-apk.sh"):
    p=mobile/name
    text=p.read_text()
    assert "org.lionshare.trident.walletenroll" in text
    p.write_text(text.replace("org.lionshare.trident.walletenroll","org.lionshare.trident.walletowner"))
p=mobile/"device-send.cjs";s=p.read_text()
for old,new in [
    ('i<240&&!fs.existsSync(file)','i<900&&!fs.existsSync(file)'),
    ("fs.mkdtempSync(path.join(os.tmpdir(),'trident-mobile-regtest-'))","fs.mkdtempSync(path.join(destination,'trident-mobile-regtest-'))")
]:
    assert s.count(old)==1
    s=s.replace(old,new)
p.write_text(s)
print("TRIDENT_DISPOSABLE_OWNER_SERVICE_VARIANT_GENERATED")
