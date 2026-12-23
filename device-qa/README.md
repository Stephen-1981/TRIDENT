# Android device acceptance · private pilot

## Artifact identity

Use Python 3.10+ with the handover APK outside the repository. No Android SDK is required for the offline check.

```sh
python3 -B device-qa/test_check.py
python3 -B device-qa/check.py /private/path/TRIDENT-Private-Owner-Pilot.apk
```

[Run 51291566263](https://github.com/Stephen-1981/TRIDENT/actions/runs/51291566263) recorded 16,822,285 bytes and SHA-256 `fba659650060b0d6f3f3e0c9a573d002ae4475ff54b79446cdee408afdff7fa1`. The supplied private copy matched both. The script checks ZIP integrity, the compiled manifest and native ELF alignment after byte identification. The original CI job checked the APK signature. The local check does not independently establish signer trust.

The handover package is `org.lionshare.trident.walletpilot`, minimum API 26, target API 35, Android backup disabled, **debuggable enabled**. ARM64 and x86_64 ELF load alignment passed. Use only a disposable identity. Earlier builds still have recovery clipboard controls. Avoid them. Never enter an existing recovery phrase. This checker rejects other APKs including subsequent builds.

## Owner smoke test

On a controlled test phone or separate profile, preserve prior data. Stop on a signing conflict or security warning. Do not clear data or uninstall to work around a failure.

1. With the private pilot offline, check Home, Pay, Mine and Profile, including large text and Android navigation insets.
2. Open the native test wallet. Create a disposable identity only on an empty installation. Check the same receive address appears after closing and reopening. Keep it private.
3. Rehearse the backup privately on paper. Hide the words and manually re-enter them using a trusted keyboard. One incorrect word must fail. The correct words must verify and the field must clear. Lock and reopen. Confirm no words are visible and the verification marker remains.
4. Check rotation, keyboard, interruption and return from lock. Record only pass/fail. Stop if private text is exposed, state changes unexpectedly or the app asks for funds. Skip pairing and payment until the isolated engineering host is ready.

## Engineering USB rig

On a dedicated rig with platform tools and one previously authorised USB phone, open a non-sensitive pilot screen and run

```sh
python3 -B device-qa/check.py /private/path/TRIDENT-Private-Owner-Pilot.apk --usb
```

The optional mode reads the installed APK digest, model, API, ABI, page size, usable RAM and one PSS snapshot. It does not install software, collect serial numbers, read vault files, record the screen or upload results. It rejects known emulator flags. An operator still needs to confirm actual hardware. USB debugging is unnecessary for the owner smoke test.

| Priority device | Existing evidence | Acceptance still needed |
|---|---|---|
| Galaxy S25 | Earlier user-reported wallet lab | Integrated pilot steps 1–4 |
| Samsung A series, 4–6 GB | Pending | Same flow plus interruption under memory pressure |
| 16 KiB ARM64 | Static ELF check | Runtime page size, install, JNI and vault reopen |
| Other popular handsets | Pending | Pixel, Xiaomi/Redmi, OnePlus or Motorola and APIs 26, 30, 31, 34, 35, 36 |

Record build digest, model, RAM class, API, ABI, page size, test date, physical or emulator, action and outcome. For performance use five cold and five warm trials per action, median and worst elapsed time, sampled peak PSS and interruption outcome. A single idle sample cannot establish peak proof memory. Keep wallet data, device identifiers, private screenshots, pairing files and raw logs out of GitHub.
