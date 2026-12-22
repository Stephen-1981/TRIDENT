"""Require actual native UI PASS and successful completion, not just a printed marker."""
import re
import sys
from pathlib import Path

def verify(log):
    lines = log.splitlines()
    codes = [line for line in lines if line.startswith("INSTRUMENTATION_CODE:")]
    results = [line for line in lines if line.startswith("INSTRUMENTATION_RESULT: trident_result=")]
    statuses = [line for line in lines if line.startswith("INSTRUMENTATION_RESULT: trident_status=")]
    return (
        codes == ["INSTRUMENTATION_CODE: -1"]
        and results == ["INSTRUMENTATION_RESULT: trident_result=TRIDENT_ANDROID_JNI_UI_PASS"]
        and len(statuses) == 1
        and bool(re.fullmatch(r"INSTRUMENTATION_RESULT: trident_status=PASS · native address and recovery checks \([0-9]+ ms\)", statuses[0]))
        and not any(line.startswith(("INSTRUMENTATION_FAILED:", "INSTRUMENTATION_ABORTED:", "INSTRUMENTATION_RESULT: shortMsg=")) for line in lines)
    )

if __name__ == "__main__":
    log = Path(sys.argv[1]).read_text()
    if not verify(log):
        sys.exit("Wallet Lab invocation lacked a complete successful raw result")
    print("TRIDENT_ANDROID_JNI_UI_RAW_RESULT_VERIFIED")
