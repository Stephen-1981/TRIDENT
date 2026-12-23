#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
umask 077
for variant in leaf wrong; do
 host=127.0.0.1; [[ "$variant" == leaf ]] || host=127.0.0.2
 openssl req -x509 -newkey rsa:2048 -nodes -days 1 -subj "/CN=TRIDENT-Enrollment-$variant" \
   -addext "subjectAltName=IP:$host" -addext 'basicConstraints=critical,CA:TRUE' \
   -keyout "$tmp/$variant.key" -out "$tmp/$variant.pem" >/dev/null 2>&1
done
node sync-lab/enrollment/fixtures.cjs "$tmp"
javac --release 17 -d "$tmp/classes" sync-lab/enrollment/PairingEnvelope.java sync-lab/enrollment/PairingEnvelopeTest.java
java -cp "$tmp/classes" org.lionshare.trident.walletlab.PairingEnvelopeTest "$tmp"
