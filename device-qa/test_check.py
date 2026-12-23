"""Synthetic Android shell responses. No handset or private APK required."""
import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import check

BASE = "/data/app/~~dummy-key/pilot/base.apk"


def fixture():
    return {
        ("pm", "path", check.PACKAGE): "package:" + BASE,
        ("sha256sum", BASE): check.DIGEST + "  " + BASE,
        ("getprop", "ro.kernel.qemu"): "",
        ("getprop", "ro.boot.qemu"): "0",
        ("getprop", "ro.product.model"): "Test midrange",
        ("getprop", "ro.product.cpu.abi"): "arm64-v8a",
        ("getprop", "ro.build.version.sdk"): "35",
        ("getconf", "PAGE_SIZE"): "16384",
        ("cat", "/proc/meminfo"): "MemTotal: 4194304 kB\nOther: private",
        ("dumpsys", "meminfo", check.PACKAGE): "hidden\n  TOTAL PSS: 123456 TOTAL RSS: 234567",
    }


class Acceptance(unittest.TestCase):
    def test_runtime(self):
        sample = fixture()
        result = check.device(lambda *args: sample[args])
        self.assertEqual((result["page_bytes"], result["usable_ram_mib"], result["snapshot_pss_kib"]),
                         (16384, 4096, 123456))
        for raw in ("private", "dummy-key", "hidden"):
            self.assertNotIn(raw, json.dumps(result))

    def test_older_format(self):
        sample = fixture()
        sample["getconf", "PAGE_SIZE"] = "4096"
        sample["getprop", "ro.build.version.sdk"] = "26"
        sample["dumpsys", "meminfo", check.PACKAGE] = "   TOTAL   9988   456"
        self.assertEqual(check.device(lambda *a: sample[a])["snapshot_pss_kib"], 9988)

    def test_reject_inconclusive_evidence(self):
        for command, value in [
            (("pm", "path", check.PACKAGE), "package:/data/app/../base.apk"),
            (("pm", "path", check.PACKAGE), "package:" + BASE + ";echo unsafe"),
            (("pm", "path", check.PACKAGE), "package:" + BASE + "\npackage:/another.apk"),
            (("sha256sum", BASE), "0" * 64 + "  " + BASE),
            (("getprop", "ro.kernel.qemu"), "1"),
            (("getprop", "ro.boot.qemu"), "1"),
            (("getprop", "ro.product.cpu.abi"), "armeabi-v7a"),
            (("getprop", "ro.build.version.sdk"), "25"),
            (("getconf", "PAGE_SIZE"), "unknown"),
            (("cat", "/proc/meminfo"), ""),
            (("dumpsys", "meminfo", check.PACKAGE), "No process found"),
        ]:
            with self.subTest(command=command):
                sample = fixture()
                sample[command] = value
                with self.assertRaises(ValueError):
                    check.device(lambda *a: sample[a])

    def test_mismatched_apk_never_parsed(self):
        with tempfile.TemporaryDirectory() as temp:
            f = Path(temp) / "fake.apk"
            f.write_bytes(b"changed")
            with patch.object(check, "SIZE", 7), patch.object(check.zipfile, "ZipFile") as archive:
                with self.assertRaisesRegex(ValueError, "digest"):
                    check.inspect_apk(f)
                archive.assert_not_called()

    def test_usb_only_no_raw_errors(self):
        with patch.object(check.subprocess, "run") as command:
            command.return_value.stdout = "16384\n"
            self.assertEqual(check.adb("getconf", "PAGE_SIZE"), "16384")
            args, kwargs = command.call_args
            self.assertEqual(args[0], ["adb", "-d", "shell", "getconf", "PAGE_SIZE"])
            self.assertEqual(kwargs["stderr"], check.subprocess.DEVNULL)
            self.assertNotIn("shell", kwargs)


if __name__ == "__main__":
    unittest.main()
