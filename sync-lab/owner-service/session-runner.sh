#!/usr/bin/env bash
# Common owner/CI supervisor. Requires an explicitly disposable checkout.
set -euo pipefail
umask 077
cd "$(dirname "$0")/../.."
root="${1:?private fixture directory required}"
host="${2:-127.0.0.1}"
peer="${3:-127.0.0.1}"
# CI and first practical owner USB test are deliberately loopback-only.
[[ $# -le 3 && $(id -u) -ne 0 && "$host" == 127.0.0.1 && "$peer" == 127.0.0.1 ]]
[[ "$root" == /tmp/trident-device-send-* && -d "$root" && ! -L "$root" && $(stat -c '%u:%a' "$root") == "$(id -u):700" ]]
test -s "$root/public-address.txt"
test -x tools-bin/neptune-core && test -x tools-bin/neptune-cli
grep -q TRIDENT_INTEGRATED_SYNC_INDEPENDENT_NODE_BYTES_HEIGHT_ mobile-native/device-send.cjs
grep -q 'i<900&&!fs.existsSync(file)' mobile-native/device-send.cjs
grep -Fq "fs.mkdtempSync(path.join(destination,'trident-mobile-regtest-'))" mobile-native/device-send.cjs
nodepid=""; relaypid=""
supervisor_stage=WORKER_SPAWN
trap 'echo "TRIDENT_OWNER_SUPERVISOR_FAILED_${supervisor_stage}"' ERR
cleanup(){
    trap - EXIT INT TERM
    [[ -z "$relaypid" ]] || { kill "$relaypid" 2>/dev/null || true; wait "$relaypid" 2>/dev/null || true; }
    [[ -z "$nodepid" ]] || { kill "$nodepid" 2>/dev/null || true; wait "$nodepid" 2>/dev/null || true; }
    rm -rf "$root"
    echo TRIDENT_OWNER_SESSION_DISPOSED
}
trap cleanup EXIT
trap 'exit 0' INT TERM
timeout --kill-after=10 1800 sudo unshare --net --pid --fork --mount-proc --kill-child=SIGKILL   bash -c 'ip link set lo up; exec runuser -u "$1" -- "$2" mobile-native/device-send.cjs "$3"'   owner "$(id -un)" "$(command -v node)" "$root" &
nodepid=$!
for i in {1..420}; do
    [[ ! -s "$root/checkpoint-2.json" ]] || break
    kill -0 "$nodepid"
    sleep 1
done
test -s "$root/checkpoint-2.json"
echo TRIDENT_OWNER_SUPERVISOR_CHECKPOINT_READY
supervisor_stage=TLS_CREATE
openssl req -x509 -newkey rsa:2048 -nodes -days 1 -subj '/CN=TRIDENT-Disposable-Owner-Test'   -addext "subjectAltName=IP:$host" -addext 'basicConstraints=critical,CA:TRUE'   -keyout "$root/tls-good.key" -out "$root/tls-good.crt" >/dev/null 2>&1
supervisor_stage=TLS_PERMISSIONS
chmod 600 "$root/tls-good.key" "$root/tls-good.crt"
echo TRIDENT_OWNER_SUPERVISOR_CERT_READY
supervisor_stage=RELAY_SPAWN
node sync-lab/owner-service/relay.cjs "$root" "$host" "$peer" &
relaypid=$!
echo TRIDENT_OWNER_SUPERVISOR_RELAY_STARTED
supervisor_stage=RELAY_WAIT
while kill -0 "$relaypid" 2>/dev/null; do
    if [[ -n "$nodepid" ]] && ! kill -0 "$nodepid" 2>/dev/null; then
        if wait "$nodepid"; then
            nodepid=""
            test -s "$root/checkpoint-3.json"
            printf 'verified\n' > "$root/session.frozen"
            echo TRIDENT_OWNER_WORKER_FINISHED_FROZEN
        else
            nodepid=""
            echo TRIDENT_OWNER_WORKER_FAILED
            exit 1
        fi
    fi
    sleep 1
done
wait "$relaypid"; relaypid=""
