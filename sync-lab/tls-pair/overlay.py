#!/usr/bin/env python3
"""Generate separate pinned HTTPS test-only gateway variant."""
from pathlib import Path
import runpy,shutil
root=Path(__file__).resolve().parents[2]
mobile=root/"mobile-native"
source=root/"sync-lab"/"tls-pair"
runpy.run_path(str(root/"sync-lab"/"submission"/"overlay.py"))
for name in ("build.gradle","verify-package.py","build-apk.sh"):
    p=mobile/name;p.write_text(p.read_text().replace("org.lionshare.trident.walletgateway","org.lionshare.trident.wallettls"))
p=mobile/"AndroidManifest.xml";s=p.read_text()
assert s.count('android:usesCleartextTraffic="true"')==1
p.write_text(s.replace('android:usesCleartextTraffic="true"','android:usesCleartextTraffic="false"').replace("TRIDENT Submit Lab","TRIDENT Pinned Test Wallet"))
shutil.copy(source/"SyncStore.java",mobile/"SyncStore.java")
p=mobile/"WalletLab.java";s=p.read_text()
p.write_text(s.replace("PAIRED LOOPBACK","PINNED ENCRYPTED LOOPBACK").replace("paired isolated submission relay","pinned encrypted test relay"))
p=mobile/"WalletLabInstrumentation.java";s=p.read_text()
# Extend all existing negative checkpoints with actual TLS certificate mismatch.
s=s.replace('"send_wrongkey","send_restore"','"send_wrongkey","send_tls_wrong","send_restore"')
s=s.replace('"send_forged","send_forged_before","send_wrongkey"','"send_forged","send_forged_before","send_wrongkey","send_tls_wrong"')
s=s.replace('"send_forged_before","send_forged","send_wrongkey"','"send_forged_before","send_forged","send_wrongkey","send_tls_wrong"')
s=s.replace("TRIDENT_ANDROID_EXPLICIT_SUBMIT_PHASE_OK","TRIDENT_ANDROID_PINNED_TLS_PHASE_OK")
p.write_text(s)
print("TRIDENT_DISPOSABLE_PINNED_TLS_VARIANT_GENERATED")
