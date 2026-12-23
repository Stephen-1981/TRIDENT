#!/usr/bin/env python3
"""Produce a distinct disposable proof-transfer app from the proven local-only variant."""
from pathlib import Path
import runpy
root=Path(__file__).resolve().parents[1];mobile=root/"mobile-native"
runpy.run_path(str(root/"mobile-protected-proof"/"overlay.py"))
def edit(name,old,new):
    p=mobile/name;s=p.read_text()
    assert s.count(old)==1,(name,old[:90],s.count(old))
    p.write_text(s.replace(old,new))
# Genuine proof collection, preserve every existing positive/negative gate.
edit("jni.rs",'if full_proof::run(&witness,consensus).await {\n        b"TRIDENT_PROTECTED_GENUINE_COLLECTION_VERIFIED".to_vec()\n    } else { Vec::new() }',
     'full_proof::run(&witness,consensus).await.unwrap_or_default()')
edit("jni.rs",'pub async fn run(witness:&PrimitiveWitness,consensus:ConsensusRuleSet)->bool{','pub async fn run(witness:&PrimitiveWitness,consensus:ConsensusRuleSet)->Option<Vec<u8>>{')
edit("jni.rs",'                return false\n','                return None\n')
edit("jni.rs",'let mut mixed=pc;mixed.collect_lock_scripts=Proof::valid_mock();','let mut mixed=pc.clone();mixed.collect_lock_scripts=Proof::valid_mock();')
edit("jni.rs",'println!("TRIDENT_ANDROID_FULL_COLLECTION_PEAK_KIB={}",peak_kib());\n        true',
'''println!("TRIDENT_ANDROID_FULL_COLLECTION_PEAK_KIB={}",peak_kib());
        // Protocol's transferable type explicitly forbids PrimitiveWitness.
        // Only an already verified proof collection plus kernel is serialized.
        use neptune_rpc_api::model::wallet::transaction::RpcTransaction;
        let wire=RpcTransaction::try_from(Transaction{
            kernel:witness.kernel.clone(),proof:TransactionProof::ProofCollection(pc.clone())
        }).expect("transferable proof collection");
        let bytes=serde_json::to_vec(&wire).expect("public wire");
        assert!(!bytes.is_empty()&&bytes.len()<=16*1024*1024);
        let rpc:RpcTransaction=serde_json::from_slice(&bytes).expect("decode public wire");
        assert!(serde_json::to_vec(&rpc).expect("canonical wire")==bytes);
        let decoded:Transaction=rpc.into();
        assert!(decoded.kernel==witness.kernel);
        match &decoded.proof {
            TransactionProof::ProofCollection(roundtrip)=>assert!(roundtrip==&pc),
            _=>panic!("unexpected wire proof")
        }
        assert!(decoded.is_valid(strict,consensus).await);
        println!("TRIDENT_ANDROID_PUBLIC_COLLECTION_EXACT_ROUNDTRIP_BYTES={}",bytes.len());
        Some(bytes)''')
for name in ("build.gradle","verify-package.py","build-apk.sh","check.sh"):
    p=mobile/name;s=p.read_text();assert "org.lionshare.trident.walletproof" in s
    p.write_text(s.replace("org.lionshare.trident.walletproof","org.lionshare.trident.wallettransfer"))
edit("AndroidManifest.xml","TRIDENT Genuine Proof Lab","TRIDENT Public Proof Transfer Lab")
# File contains only canonical typed public protocol envelope, not a secret.
for name in ("LabVault.java","WalletLabInstrumentation.java"):
    p=mobile/name;s=p.read_text();p.write_text(s.replace("ci-genuine-proof-status.txt","ci-public-proof-transfer.json"))
p=mobile/"LabVault.java";s=p.read_text()
start=s.index("                if(pending.exists()){")
end=s.index("                // A send plan",start)
s=s[:start]+'''                if(pending.exists()){
                    require(pending.isFile()&&pending.length()>0&&pending.length()<=16*1024*1024);
                }
'''+s[end:]
s=s.replace('require("TRIDENT_PROTECTED_GENUINE_COLLECTION_VERIFIED".equals(tx));','require(tx!=null&&!tx.isEmpty()&&tx.length()<=16*1024*1024);')
s=s.replace("// Persist only a fixed local proof status; no transaction is retained.","// Persist only the bounded public wire returned after native exact verification.")
p.write_text(s)
p=mobile/"WalletLab.java";s=p.read_text().replace("Genuine local proof verified · nothing submitted","Public proof verified · nothing submitted").replace("Local proof previously verified","Public proof previously verified")
p.write_text(s)
p=mobile/"WalletLabInstrumentation.java";s=p.read_text().replace("Genuine local proof verified · nothing submitted","Public proof verified · nothing submitted")
old='require(prepared.get()&&pending.isFile()&&"TRIDENT_PROTECTED_GENUINE_COLLECTION_VERIFIED".equals(new String(Files.readAllBytes(pending.toPath()),StandardCharsets.US_ASCII)),"genuine proof not verified");'
new='require(prepared.get()&&pending.isFile()&&pending.length()>0&&pending.length()<=16*1024*1024,"public proof not verified");'
assert s.count(old)==1;s=s.replace(old,new).replace("TRIDENT_PROTECTED_GENUINE_COLLECTION_VERIFIED","TRIDENT_PROTECTED_PUBLIC_COLLECTION_ROUNDTRIP")
p.write_text(s)
p=mobile/"check.sh";s=p.read_text().replace("TRIDENT_PROTECTED_GENUINE_COLLECTION_VERIFIED","TRIDENT_PROTECTED_PUBLIC_COLLECTION_ROUNDTRIP")
needle='adb shell "run-as $package test ! -e no_backup/ci-public-send.json"'
assert s.count(needle)==1
s=s.replace(needle,'''# The shell verifier is a different OS process/UID; it receives only these
# bounded PUBLIC RPC bytes. The wallet is force stopped before verification.
adb shell am force-stop --user "$user" "$package"
umask 077
# Shell UID cannot read the wallet vault; no run-as invocation of verifier.
adb shell "test ! -r /data/user/$user/$package/no_backup/regtest-wallet-v1.enc"
adb exec-out run-as "$package" cat no_backup/ci-public-proof-transfer.json > "$fixture/public.json"
bytes="$(wc -c < "$fixture/public.json")"
test "$bytes" -gt 0 && test "$bytes" -le 16777216
adb shell 'mkdir -m 700 /data/local/tmp/trident-proof-transfer'
adb push "$fixture/public.json" /data/local/tmp/trident-proof-transfer/public.json
adb push upstream/target/x86_64-linux-android/debug/examples/trident_public_verify /data/local/tmp/trident-proof-transfer/verify
adb shell 'chmod 600 /data/local/tmp/trident-proof-transfer/public.json && chmod 700 /data/local/tmp/trident-proof-transfer/verify'
sha="$(sha256sum "$fixture/public.json" | cut -d ' ' -f 1)"
peer="$(adb shell sha256sum /data/local/tmp/trident-proof-transfer/public.json | tr -d '\\r' | cut -d ' ' -f 1)"
test "$sha" = "$peer"
timeout 240 adb shell 'RAYON_NUM_THREADS=2 /data/local/tmp/trident-proof-transfer/verify /data/local/tmp/trident-proof-transfer/public.json' | tr -d '\\r' | tee "$fixture/public-verify.log"
grep -Fx TRIDENT_PUBLIC_ONLY_ROUNDTRIP_AND_NEGATIVES_OK "$fixture/public-verify.log"
grep -Fx TRIDENT_PUBLIC_RECURSIVE_VM_HALTED_AND_WRONG_KERNEL_REJECTED "$fixture/public-verify.log"
adb shell 'rm -rf /data/local/tmp/trident-proof-transfer'
rm "$fixture/public.json"
adb shell "run-as $package test ! -e no_backup/ci-public-send.json"''')
s=s.replace("TRIDENT_ANDROID_PROTECTED_GENUINE_COLLECTION_OFFLINE_OK","TRIDENT_ANDROID_PROTECTED_PUBLIC_COLLECTION_TRANSFER_OK")
p.write_text(s)
print("TRIDENT_PROTECTED_PUBLIC_COLLECTION_TRANSFER_VARIANT_GENERATED")
