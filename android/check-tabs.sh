#!/usr/bin/env bash
# Runs on a disposable GitHub-hosted Linux runner only.
set -euo pipefail
cd android/out
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
image="system-images;android-35;google_apis;x86_64"
sdkmanager "emulator" "$image" > sdk.log
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
echo no | avdmanager create avd -n tabs -k "$image" -d pixel_5 -p "$ANDROID_AVD_HOME/tabs.avd"
printf 'avd.ini.encoding=UTF-8\npath=%s/tabs.avd\ntarget=android-35\n' "$ANDROID_AVD_HOME" > "$ANDROID_AVD_HOME/tabs.ini"
emulator -list-avds
sudo chown "$(whoami)" /dev/kvm
emulator -avd tabs -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader > emulator.log 2>&1 &
pid=$!
trap 'kill "$pid" || true' EXIT
for i in {1..100}; do
  if ! kill -0 "$pid"; then tail -30 emulator.log; exit 1; fi
  if [[ $(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r') == 1 ]]; then break; fi
  sleep 2
done
adb shell input keyevent 82
adb shell wm size 720x1536
adb shell wm density 320
adb shell cmd overlay enable-exclusive --user 0 --category com.android.internal.systemui.navbar.threebutton
adb shell cmd overlay enable --user 0 com.android.internal.systemui.navbar.threebutton
sleep 6
adb shell settings get secure navigation_mode
adb shell cmd overlay list | grep navbar || true
adb shell input keyevent 82
adb shell wm dismiss-keyguard
adb install TRIDENT-demo.apk
adb shell am start -W -n org.lionsshare.trident.demo6/.Voyage
sleep 8
python3 -m pip install --quiet Pillow zxing-cpp==2.3.0
python3 - <<'PY'
import io, subprocess, time
from PIL import Image
def check(index, name):
    image = Image.open(io.BytesIO(subprocess.check_output(['adb','exec-out','screencap','-p']))).convert('RGB')
    image.save('tabs-'+name+'.png')
    w,h=image.size
    assert (w,h)==(720,1536),image.size
    if name=='launch':
        # Check for the three distinct clusters of navigation icons.
        print('System bar pixel ranges',[(x,sum(1 for u in range(x,x+120) for y in range(h-80,h-12,2) if min(image.getpixel((u,y)))>150)) for x in range(0,w,120)])
    # Active tab has a gold horizontal line across its upper edge.
    x=90+180*index
    def gold(rgb):
        r,g,b=rgb
        return r>230 and 190<g<240 and b<180
    rows=[y for y in range(h-350,h) if all(gold(image.getpixel((x+dx,y))) for dx in range(-60,61,10))]
    print('Highlight rows',rows[:8],flush=True)
    assert rows and h-300 <= min(rows) <= h-96-136+2, (name,rows)  # 1 dp raster rounding at 2x
    print(name, 'active at row',min(rows),'above 96px system controls')
    return min(rows)
top=check(0,'launch')
for i,name in [(1,'Pay'),(2,'Mine'),(3,'Profile'),(0,'Home')]:
    subprocess.run(['adb','shell','input','tap',str(90+180*i),str(top+104)],check=True)
    time.sleep(1)
    check(i,name)

def tap(x,y):
    subprocess.run(['adb','shell','input','tap',str(x),str(y)],check=True)
    time.sleep(2.5)
def locate(name):
    img=Image.open(io.BytesIO(subprocess.check_output(['adb','exec-out','screencap','-p']))).convert('RGB')
    img.save('tabs-'+name+'.png')
    def highlighted(x,y):
        r,g,b=img.getpixel((x,y))
        return r>=238 and 160<g<245 and b<190
    ys=[y for y in range(440,top) if sum(highlighted(x,y) for x in range(80,640,10))>=28]
    assert ys,name
    if name=='share': ys=[y for y in ys if y>=max(ys)-92]
    return (min(ys)+max(ys))//2
tap(450,top+104)
tap(210,locate('rent'))
tap(310,locate('running'))
claim=locate('ready')
print('Payout control at',claim)
for attempt in range(3):
    tap(342,claim+110)
    y=locate('share')
    print('Share button at',y)
    if abs(y-claim)>35: break
assert abs(y-claim)>35,'Missing share preview'
import zxingcpp
invites=zxingcpp.read_barcodes(Image.open('tabs-share.png').convert('RGB'))
assert any(code.text=='https://stephen-1981.github.io/TRIDENT/join/' for code in invites),'QR invitation not readable'
print('Scanned the public invitation directly from the card preview')
tap(340,y)
for i in range(10):
    activity=subprocess.check_output(['adb','shell','dumpsys','activity','activities']).decode()
    if 'ChooserActivity' in activity: break
    time.sleep(1)
open('tabs-system.png','wb').write(subprocess.check_output(['adb','exec-out','screencap','-p']))
print([line for line in activity.splitlines() if 'mResumedActivity' in line or 'topResumedActivity' in line][:3])
assert 'ChooserActivity' in activity,'Expected Android share sheet'
print('Android share sheet opened without posting')
subprocess.run(['adb','shell','input','keyevent','4'],check=True)
time.sleep(1)
PY
