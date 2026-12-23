"""Read-only acceptance evidence for one exact disposable Android owner pilot."""
import argparse
import hashlib
import json
import re
import struct
import subprocess
import sys
import zipfile
from pathlib import Path

PACKAGE = "org.lionshare.trident.walletpilot"
DIGEST = "fba659650060b0d6f3f3e0c9a573d002ae4475ff54b79446cdee408afdff7fa1"
SIZE = 16822285
ABIS = ("arm64-v8a", "x86_64")


def require(ok, reason):
    if not ok:
        raise ValueError(reason)


def attributes(data):
    """Decode selected Android binary XML attributes after exact APK identification."""
    pos = 8
    strings = []
    while pos < len(data):
        tag, header, size = struct.unpack_from("<HHI", data, pos)
        require(8 <= header <= size <= len(data) - pos, "Invalid manifest chunk")
        if tag == 1:
            count, _, flags, start = struct.unpack_from("<4I", data, pos + 8)
            require(not flags & 256, "Expected pinned UTF16 string pool")
            for i in range(count):
                off = pos + start + struct.unpack_from("<I", data, pos + header + i * 4)[0]
                n = struct.unpack_from("<H", data, off)[0]
                strings.append(data[off + 2:off + 2 + 2 * n].decode("utf-16-le"))
        elif tag == 0x102:
            base = pos + header
            name, start, width, count = struct.unpack_from("<IHHH", data, base + 4)
            attrs = {}
            for i in range(count):
                off = base + start + i * width
                key, _, _, _, kind, val = struct.unpack_from("<IIHBBI", data, off + 4)
                attrs[strings[key]] = strings[val] if kind == 3 else bool(val) if kind == 18 else val
            yield strings[name], attrs
        pos += size


def inspect_apk(path):
    require(path.stat().st_size == SIZE, "APK size mismatch")
    require(hashlib.sha256(path.read_bytes()).hexdigest() == DIGEST, "APK digest mismatch")
    with zipfile.ZipFile(path) as apk:
        require(apk.testzip() is None, "Corrupt APK")
        tags = dict(attributes(apk.read("AndroidManifest.xml")))
        require(tags["manifest"]["package"] == PACKAGE, "Unexpected package")
        sdk, app = tags["uses-sdk"], tags["application"]
        for abi, arch in zip(ABIS, (183, 62)):
            elf = apk.read("lib/" + abi + "/libtrident_android_jni.so")
            require(elf[:6] == b"\x7fELF\x02\x01" and struct.unpack_from("<H", elf, 18)[0] == arch,
                    "Wrong native architecture")
            start = struct.unpack_from("<Q", elf, 32)[0]
            width, count = struct.unpack_from("<HH", elf, 54)
            segments = [struct.unpack_from("<II6Q", elf, start + i * width) for i in range(count)]
            loads = [s for s in segments if s[0] == 1]
            require(loads and all(s[-1] >= 16384 and (s[2] - s[3]) % 16384 == 0 for s in loads),
                    "Unaligned ELF")
    return dict(sha256=DIGEST, package=PACKAGE, min_sdk=sdk["minSdkVersion"],
                target_sdk=sdk["targetSdkVersion"], debuggable=app.get("debuggable", False),
                allow_backup=app.get("allowBackup", True), elf_16k=list(ABIS))


def adb(*args):
    # No device listing, app storage, screenshots, UI trees, wallet logs or shell interpolation.
    return subprocess.run(["adb", "-d", "shell", *args], check=True, timeout=20,
                          stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
                          stderr=subprocess.DEVNULL, text=True).stdout.strip()


def device(read=adb):
    package = read("pm", "path", PACKAGE)
    require(re.fullmatch(r"package:/data/app/[A-Za-z0-9._/+=~-]+/base\.apk", package),
            "Expected one installed pilot APK")
    path = package[8:]
    require(".." not in path.split("/") and read("sha256sum", path) == DIGEST + "  " + path,
            "Installed APK does not match checkpoint")
    def prop(key):
        return read("getprop", key)
    require(prop("ro.kernel.qemu") in ("", "0") and prop("ro.boot.qemu") in ("", "0"),
            "Emulator excluded")
    model = prop("ro.product.model")
    require(re.fullmatch(r"[A-Za-z0-9 ._()+-]{1,64}", model), "Unrecognised model")
    abi = prop("ro.product.cpu.abi")
    require(abi in ABIS, "Unsupported ABI")
    sdk = prop("ro.build.version.sdk")
    pages = read("getconf", "PAGE_SIZE")
    require(re.fullmatch(r"[0-9]{2}", sdk) and int(sdk) >= 26 and pages in ("4096", "16384"),
            "Unsupported runtime")
    ram = re.search(r"^MemTotal:\s+(\d+) kB$", read("cat", "/proc/meminfo"), re.M)
    require(ram, "Missing memory information")
    mem = read("dumpsys", "meminfo", PACKAGE)
    pss = re.search(r"TOTAL PSS:\s*(\d+)", mem) or re.search(r"^\s*TOTAL\s+(\d+)\s", mem, re.M)
    require(pss and int(pss[1]) > 0, "Open the pilot before measuring")
    return dict(model=model, api=int(sdk), abi=abi, page_bytes=int(pages),
                usable_ram_mib=int(ram[1]) // 1024, snapshot_pss_kib=int(pss[1]),
                evidence="USB snapshot only; operator must verify physical device and behaviour")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("apk", type=Path)
    parser.add_argument("--usb", action="store_true", help="also inspect one authorised USB phone")
    args = parser.parse_args()
    try:
        report = {"artifact": inspect_apk(args.apk)}
        if args.usb:
            report["runtime"] = device()
        print(json.dumps(report, indent=2))
    except ValueError as e:
        sys.exit(str(e) if type(e) is ValueError else "Malformed evidence")
    except (OSError, subprocess.SubprocessError, KeyError, struct.error, zipfile.BadZipFile):
        sys.exit("Check local APK, Android platform tools and USB authorisation")
