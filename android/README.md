# TRIDENT Android demo

This is an offline WebView test shell for the same simulation as [the browser demo](https://stephen-1981.github.io/TRIDENT/). It has no permissions, native wallet, JavaScript bridge or external navigation. Mining cards may leave the app via an explicit Android share action. Only the two public PNGs can be shared with temporary read access. Save progress explicitly before rotating or closing the app. This installation uses its own storage.

[Test 6 archive](https://github.com/Stephen-1981/TRIDENT/actions/runs/50967657534/artifacts/17508593026) · [Build and emulator results](https://github.com/Stephen-1981/TRIDENT/actions/runs/50967657534)

The archive expires on 5 January 2027. Extract it and verify the APK against [the published checksum](../CHANGELOG.md) before testing. Test 6 installs separately from Test 5 and starts with its own demo progress.

## Test 6 invitations

Share my voyage offers a public progress image and invitation. Only the start, ready, crossed and gold actions are handled by the native share sheet. The emulator test uses a QR reader against the rendered preview, then opens and dismisses the chooser without posting.

## Android navigation regression

Demo 1 applied padding inside the WebView. On a reported 720-class phone the three-button bar intercepted the lower tab targets. Demo 2 uses a parent frame and handles system bars, cutouts and keyboard insets together on API 30 and later. Older devices use system window fitting. The separate package ID preserves demo 1 and its progress.

The GitHub runner launches a disposable Android 15 emulator at 720 × 1536, selects three-button navigation, taps each label and checks the active highlight against the system bar. Review the screenshot archive alongside manual testing in gesture mode and landscape.

## Build

On Linux with JDK 17, Node 24, zip, Android platform 35 and build tools 35.0.0 installed, set ANDROID_HOME and run `bash android/build.sh` from the root. The script rebuilds Voyage, tests it, prepares a local HTML page, packages the launcher and verifies its signature and permission list. Check the digest with `cd android/out && sha256sum -c SHA256SUMS`.

Each build creates a disposable signing key. When two builds use the same package ID and different signing keys, Android requires uninstalling the old build before installing its replacement. Removing the app erases its saved demo progress. Never use this process to distribute a production wallet.

## Device checks still open

Use two phones including a lower-spec model. Record Android and WebView versions, build digest and observed outcomes without personal data.

1. Launch in airplane mode. Check for the Demo label and unobstructed navigation above the system bar.
2. Open Pay, then help. Back should dismiss help first and then return to Home.
3. Confirm a simulated receipt and save progress. Relaunch and check the balance and rank once. Resume twice and check for duplicate receipts.
4. Complete the three checks and preview a rank card. Back should close the preview first. Verify hidden amounts remain hidden.
5. Reset and restart. Expect a fresh Pollywog session. Test large text, rotation and keyboard access.
