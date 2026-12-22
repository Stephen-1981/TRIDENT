"""Require actual native UI PASS and successful completion, not just a printed marker."""
import re
import sys
from pathlib import Path

def verify(log, phase=None):
    lines = log.splitlines()
    codes = [line for line in lines if line.startswith("INSTRUMENTATION_CODE:")]
    results = [line for line in lines if line.startswith("INSTRUMENTATION_RESULT: trident_result=")]
    statuses = [line for line in lines if line.startswith("INSTRUMENTATION_RESULT: trident_status=")]
    expected = {"create": "PASS · protected test wallet created", "reopen": "PASS · protected test wallet reopened", "receipt":"PASS · protected test wallet reopened", "receipt_reopen":"PASS · protected test wallet reopened", "receipt_second":"PASS · protected test wallet reopened", "receipt_second_reopen":"PASS · protected test wallet reopened", "forged_tip":"PASS · protected test wallet reopened", "send_review":"PASS · protected test wallet reopened","send_pending":"PASS · protected test wallet reopened","send_spent":"PASS · protected test wallet reopened","send_spent_reopen":"PASS · protected test wallet reopened","send_forged":"PASS · protected test wallet reopened", "tamper":"FAIL · protected storage did not pass", "missing_key":"FAIL · protected storage did not pass"}
    if phase is not None:
        if phase not in expected: return False
        receive = "visible" if phase in ("create", "reopen", "receipt", "receipt_reopen", "receipt_second", "receipt_second_reopen", "forged_tip","send_review","send_pending","send_spent","send_spent_reopen","send_forged") else "locked"
        receipt = "exact_0.1" if phase in ("receipt", "receipt_reopen","send_review","send_pending") else "exact_0.3" if phase in ("receipt_second", "receipt_second_reopen") else "exact_0" if phase in ("send_spent","send_spent_reopen") else "unavailable"
        send = {"send_review":"consented_prepared","send_pending":"pending_no_repeat","send_forged":"pending_no_repeat","send_spent":"spent_no_repeat","send_spent_reopen":"spent_no_repeat"}.get(phase)
        if send is not None and [l for l in lines if l.startswith("INSTRUMENTATION_RESULT: send_state=")] != ["INSTRUMENTATION_RESULT: send_state="+send]: return False
        if [l for l in lines if l.startswith("INSTRUMENTATION_RESULT: receipt_state=")] != ["INSTRUMENTATION_RESULT: receipt_state="+receipt]: return False
        if [l for l in lines if l.startswith("INSTRUMENTATION_RESULT: receive_state=")] != ["INSTRUMENTATION_RESULT: receive_state="+receive]: return False
        if [l for l in lines if l.startswith("INSTRUMENTATION_RESULT: storage_phase=")] != ["INSTRUMENTATION_RESULT: storage_phase="+phase]: return False
        if [l for l in lines if l.startswith("INSTRUMENTATION_RESULT: storage_status=")] != ["INSTRUMENTATION_RESULT: storage_status="+expected[phase]]: return False
    return (
        codes == ["INSTRUMENTATION_CODE: -1"]
        and results == ["INSTRUMENTATION_RESULT: trident_result=TRIDENT_ANDROID_JNI_UI_PASS"]
        and len(statuses) == 1
        and bool(re.fullmatch(r"INSTRUMENTATION_RESULT: trident_status=PASS · native address and recovery checks \([0-9]+ ms\)", statuses[0]))
        and not any(line.startswith(("INSTRUMENTATION_FAILED:", "INSTRUMENTATION_ABORTED:", "INSTRUMENTATION_RESULT: shortMsg=")) for line in lines)
    )

if __name__ == "__main__":
    log = Path(sys.argv[1]).read_text()
    if not verify(log, sys.argv[2] if len(sys.argv)>2 else None):
        sys.exit("Wallet Lab invocation lacked a complete successful raw result")
    print("TRIDENT_ANDROID_JNI_UI_RAW_RESULT_VERIFIED")
