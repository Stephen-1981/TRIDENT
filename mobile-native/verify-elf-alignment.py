#!/usr/bin/env python3
"""Require 16 KiB ELF load alignment in the actual signed Wallet Lab APK."""
import struct
import sys
import zipfile

PAGE = 16384
EXPECTED = {
    "lib/arm64-v8a/libtrident_android_jni.so": 183,
    "lib/x86_64/libtrident_android_jni.so": 62,
}


def verify(name, data, machine):
    if len(data) < 64 or data[:6] != b"\x7fELF\x02\x01":
        raise ValueError(f"{name}: expected little-endian ELF64")
    if struct.unpack_from("<H", data, 18)[0] != machine:
        raise ValueError(f"{name}: incorrect ELF machine")
    off = struct.unpack_from("<Q", data, 32)[0]
    size, count = struct.unpack_from("<HH", data, 54)
    if size != 56 or not count or off < 64 or off + size * count > len(data):
        raise ValueError(f"{name}: invalid program header table")
    loads = []
    for index in range(count):
        kind, _, offset, vaddr, _, filesz, memsz, align = struct.unpack_from(
            "<IIQQQQQQ", data, off + index * size
        )
        if kind != 1:  # PT_LOAD
            continue
        loads.append(align)
        if (align < PAGE or align & (align - 1) or
                (offset - vaddr) % PAGE or filesz > memsz or
                offset + filesz > len(data)):
            raise ValueError(f"{name}: PT_LOAD {index} invalid or unaligned (p_align={align:#x})")
    if not loads:
        raise ValueError(f"{name}: no PT_LOAD segments")
    print(f"{name}: {len(loads)} PT_LOAD segments, minimum alignment {min(loads):#x}")


def main(apk):
    with zipfile.ZipFile(apk) as z:
        libraries = [n for n in z.namelist() if n.endswith(".so")]
        if sorted(libraries) != sorted(EXPECTED):
            raise ValueError(f"Unexpected native libraries: {libraries}")
        for name, machine in EXPECTED.items():
            verify(name, z.read(name), machine)
    print("TRIDENT_APK_NATIVE_ELF_16K_ALIGNED")


if __name__ == "__main__":
    main(sys.argv[1])
