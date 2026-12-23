#!/usr/bin/env bash
# Local owner entrypoint: explicitly disposable Linux test, loopback only.
set -euo pipefail
umask 077
cd "$(dirname "$0")/../.."
[[ $# == 1 && $(id -u) -ne 0 ]]
address_file="${1:?file containing only disposable Android regtest address required}"
test -s "$address_file"
root="$(mktemp -d /tmp/trident-device-send-owner-XXXXXXXX)"
trap 'rm -rf "$root"' EXIT
cp "$address_file" "$root/public-address.txt"
chmod 600 "$root/public-address.txt"
echo "Enrollment file after host console shows ready: $root/pair.envelope"
echo "Retain host console fingerprint for independent comparison; Ctrl+C to stop."
bash sync-lab/owner-service/session-runner.sh "$root"
