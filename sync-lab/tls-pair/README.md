# Pinned encrypted private test pairing

This is a separate isolated Android test variant of the verified explicit-submission wallet. The gateway generates an ephemeral TLS certificate with an IP SAN for loopback, and only the public DER certificate is provisioned independently with the existing signed-checkpoint public key, first anchor, test recipient and one-shot submission token. The certificate's private key stays in the disposable host fixture.

The Android client accepts only HTTPS, disables cleartext in its manifest, uses a private trust store and checks the exact leaf certificate before any application request or bearer token is transmitted. The standard HTTPS hostname verifier remains enabled. It never trusts a certificate received through an unverified connection. The gateway requires TLS 1.2+ and binds only to host loopback, with the emulator in airplane mode and ADB reverse.

CI repeats the actual receive, reviewed consent, explicit one-shot public mock transaction submission, duplicate rejection, payment confirmation, restart and signed-checkpoint negatives. It then substitutes a different valid-looking certificate while keeping the original pairing unchanged: Android must reject the TLS handshake, preserve the cursor and show unavailable, with no application request reaching the relay. Restoring the pinned certificate must restore the verified balance and keep duplicate submission locked. Local Node smoke testing is transport only; the Android gate is independent.

No real funds, mainnet, private wallet witness, externally exposed LAN service, production trust claim or APK upload. A future owner-accessible private gateway needs independently confirmed enrollment and private access; do not expose this test fixture or its token on the public internet.
