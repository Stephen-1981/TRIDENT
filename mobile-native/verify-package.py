"""Fail early if any Android/JNI package declaration drifts."""
import re
from pathlib import Path
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parent
pkg = "org.lionshare.trident.walletlab"
java = (root / "WalletLab.java").read_text()
test = (root / "WalletLabInstrumentation.java").read_text()
rust = (root / "jni.rs").read_text()
gradle = (root / "build.gradle").read_text()
manifest = ET.parse(root / "AndroidManifest.xml").getroot()
name = "{http://schemas.android.com/apk/res/android}name"
assert re.findall(r"^package\s+([\w.]+);", java, re.M) == [pkg], "Activity Java package differs"
assert re.findall(r"^package\s+([\w.]+);", test, re.M) == [pkg], "Instrumentation Java package differs"
assert re.findall(r"namespace\s+'([^']+)'", gradle) == [pkg], "Gradle namespace differs"
assert re.findall(r"(?m)^\s*applicationId\s+'([^']+)'", gradle) == [pkg], "Application ID differs"
assert manifest.find("application/activity").get(name) == pkg + ".WalletLab", "Manifest launcher differs"
assert re.findall(r'fn\s+(Java_\w+)', rust) == ["Java_" + pkg.replace(".", "_") + "_WalletLab_" + suffix for suffix in ("nativeSelfTest","nativeFingerprint","nativeReceiveAddress","nativeScanReceipt","nativeBuildTestSend","nativeVerifyTestSendInclusion")], "JNI symbol differs"
assert re.findall(r"^package\s+([\w.]+);", (root / "LabVault.java").read_text(), re.M) == [pkg], "Vault Java package differs"
assert 'testInstrumentationRunner ' + repr(pkg + ".WalletLabInstrumentation") in gradle
print("TRIDENT_ANDROID_PACKAGE_DECLARATIONS_MATCH")
