#!/usr/bin/env python3
from pathlib import Path
import runpy
root=Path(__file__).resolve().parent.parent
runpy.run_path(str(root/"mobile-full-proof"/"overlay.py"))
p=root/"mobile-send"/"send.rs"
s=p.read_text()
assert s.count("let mut mixed=pc;")==1
s=s.replace("let mut mixed=pc;","let mut mixed=pc.clone();")
marker='println!("TRIDENT_ANDROID_FULL_COLLECTION_PEAK_KIB={}",peak_kib());'
assert s.count(marker)==1
s=s.replace(marker,marker+"\n        recursive_probe(pc,consensus);")
assert s.rstrip().endswith("}")
s=s.rstrip()[:-1]+"\n"+(root/"mobile-recursive"/"probe.rs").read_text()+"\n}\n"
p.write_text(s)
p=root/"mobile-send"/"check.sh"
s=p.read_text()
needle='  ! grep -q TRIDENT_ANDROID_FULL_PROOF_RESOURCE_BOUND "$log"'
assert s.count(needle)==1
s=s.replace(needle,needle+'''
  if grep -Fx TRIDENT_RECURSIVE_VM_MEMORY_BOUND "$log"; then
    echo 'Recursive VM memory preflight stopped'
  else
    grep -Ex 'TRIDENT_RECURSIVE_VM_CYCLES=[0-9]+' "$log"
    grep -Ex 'TRIDENT_RECURSIVE_VM_PROCESSOR_PADDED_LOWER_BOUND=[0-9]+' "$log"
    grep -Ex 'TRIDENT_RECURSIVE_VM_(HALTED_AND_WRONG_KERNEL_REJECTED|CYCLE_BOUND)' "$log"
  fi
''')
# 67s measured proof collection plus bounded recursive VM execution.
s=s.replace("timeout 600 adb shell","timeout 720 adb shell")
p.write_text(s)
print("TRIDENT_RECURSIVE_VM_DISPOSABLE_VARIANT_GENERATED")
