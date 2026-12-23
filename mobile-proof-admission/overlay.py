"""Separate admission variant; preserve entire prior protected proof-transfer checks."""
from pathlib import Path
import runpy
root=Path(__file__).resolve().parents[1];mobile=root/"mobile-native"
runpy.run_path(str(root/"mobile-proof-transfer"/"overlay.py"))
for name in ("build.gradle","verify-package.py","build-apk.sh","check.sh"):
 p=mobile/name;s=p.read_text();assert "org.lionshare.trident.wallettransfer" in s
 p.write_text(s.replace("org.lionshare.trident.wallettransfer","org.lionshare.trident.walletadmission"))
p=mobile/"AndroidManifest.xml";s=p.read_text();assert s.count("TRIDENT Public Proof Transfer Lab")==1
p.write_text(s.replace("TRIDENT Public Proof Transfer Lab","TRIDENT Public Admission Lab"))
p=mobile/"device-send.cjs";s=p.read_text()
old="'--rpc-port','9899','--peer-port'";assert s.count(old)==1
s=s.replace(old,"'--listen-rpc','127.0.0.1:9897','--rpc-modules','Node,Chain,Wallet,Archival','--rpc-port','9899','--peer-port'")
assert s.count("'Node,Chain,Wallet'")==1
s=s.replace("'Node,Chain,Wallet'","'Node,Chain,Wallet,Archival'")
needle="  console.log('TRIDENT_PROTECTED_PROOF_FIXTURE_READY');"
assert s.count(needle)==1
s=s.replace(needle,"""  stage='export full native disposable blocks';
  const stable=()=>{net();check(cli('a','tip-digest')===tip2&&cli('b','tip-digest')===tip2&&cli('a','block-height')==='Block height: 2'&&cli('b','block-height')==='Block height: 2')};
  const bounded=async(port,id,method,params)=>{
    const request={jsonrpc:'2.0',id,method,params};
    const response=await fetch('http://127.0.0.1:'+port+'/',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(request),redirect:'error',signal:AbortSignal.timeout(30000)});
    check(response.ok&&response.body);
    const reader=response.body.getReader(),chunks=[];let bytes=0;
    for(;;){const {done,value}=await reader.read();if(done)break;bytes+=value.length;check(bytes<=16*1024*1024);chunks.push(Buffer.from(value))}
    const raw=Buffer.concat(chunks),env=JSON.parse(raw.toString('utf8'));check(env.jsonrpc==='2.0'&&env.id===id&&!env.error&&env.result);
    return raw;
  };
  stable();
  const peerWallet=await bounded(9897,73,'wallet_getBlocks',[1,2]);
  check(peerWallet.equals(fs.readFileSync(path.join(destination,'blocks-2.json'))));
  for(const [h,id] of [[1,first],[2,tip2]]){
    check(digest.test(id));stable();
    const a=await bounded(9797,75,'archival_getBlock',[id]),b=await bounded(9897,75,'archival_getBlock',[id]);
    check(a.equals(b)&&JSON.parse(a.toString('utf8')).result?.block?.proof!=null);stable();
    fs.writeFileSync(path.join(destination,'full-'+h+'.json'),a,{mode:0o600,flag:'wx'});
    console.log('TRIDENT_ADMISSION_FULL_ARCHIVAL_BYTES_AGREE_HEIGHT_'+h);
  }
  stable();
  console.log('TRIDENT_PROTECTED_PROOF_FIXTURE_READY');""")
p.write_text(s)
p=mobile/"check.sh";s=p.read_text()
# Android reports boot_completed before the phone service is always registered.
# Gate the same network-isolation operations on a bounded service-readiness wait.
boot='adb shell cmd connectivity airplane-mode enable\nadb shell svc wifi disable\nadb shell svc data disable'
assert s.count(boot)==1
s=s.replace(boot,'''ready=0
for i in {1..30}; do
  kill -0 "$pid"
  if adb shell service check phone | grep -Fq 'Service phone: found' && adb shell service check connectivity | grep -Fq 'Service connectivity: found'; then
    ready=1
    break
  fi
  sleep 2
done
test "$ready" = 1
echo TRIDENT_ADMISSION_ANDROID_SERVICES_READY
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable''')
awake='adb shell pm list instrumentation | grep -F "$runner"'
assert s.count(awake)==1
s=s.replace(awake,awake+'''
# Test emulator only: keep display awake after exact APK installation.
adb shell svc power stayon true
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
sleep 1''')
needle='rm "$fixture/public.json"';assert s.count(needle)==1
s=s.replace(needle,'''# Native host receives only public transaction + disposable public block fixtures;
# nodes were stopped before proof generation. No seed, witness or private files.
timeout 180 env RAYON_NUM_THREADS=2 upstream/target/debug/trident_public_admit "$fixture/public.json" "$send_fixture" | tee "$fixture/admission.log"
grep -Fx TRIDENT_FULL_WALLET_PROJECTION_BOUND_AND_TAMPER_REJECTED "$fixture/admission.log"
grep -Fx TRIDENT_GENUINE_PUBLIC_COLLECTION_STRICT_ADMISSION_OK "$fixture/admission.log"
grep -Fx TRIDENT_STRICT_ADMISSION_REJECTED_MOCK_WRONG_STATE_DUPLICATE_AND_REGTEST_POLICY "$fixture/admission.log"
grep -Fx TRIDENT_OFFLINE_GENUINE_ADMISSION_DISPOSABLE_STATE_OK "$fixture/admission.log"
rm "$fixture/public.json"''')
p.write_text(s)
print("TRIDENT_PROTECTED_ADMISSION_VARIANT_GENERATED")
