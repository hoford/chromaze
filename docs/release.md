# Preparing a Chromaze release

The app ID is `game.chromaze`. The source and generated assets build without private credentials. Release APKs produced by Gradle are **unsigned**. Keep the signing key and passwords outside the checkout.

## Verify a clean checkout

1. Check the version name and incrementing version code in [build.gradle](../build.gradle). Use one build on both phones.
2. With the JDK and SDK configured, run the commands below. Check the lint report in `build/reports/`.
3. Test a solo round, Bluetooth host and join, rematch, sound, resolution settings, rotating the phone in landscape, and a Bluetooth interruption. Check the launcher on a light and dark background.

```sh
./gradlew clean assembleDebug assembleRelease lintDebug
./check.sh
```

The Java checks run with assertions enabled. They cover map invariants, simultaneous claims, captures, movement, timing, a draw and ten paired simulation runs with skipped snapshots. They do not exercise phone hardware.

## Sign for distribution

Use Android Studio’s **Generate Signed Bundle / APK** with the owner’s release key, or use the Android SDK build tools below. Point `BUILD_TOOLS` at the installed version and set `KEYSTORE` and `KEY_ALIAS` in your local shell. Let apksigner prompt for passwords. Reuse the same signing identity for every update.

```sh
APK=build/outputs/apk/release/Chromaze-release-unsigned.apk
OUT=build/Chromaze-0.2.0.apk
"$BUILD_TOOLS/zipalign" -c -P 16 -v 4 "$APK"
"$BUILD_TOOLS/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" --out "$OUT" "$APK"
"$BUILD_TOOLS/apksigner" verify --verbose --print-certs "$OUT"
shasum -a 256 "$OUT" > "$OUT.sha256"
```

Test the signed APK on a device without a conflicting debug signature. Use a separate device or test profile to preserve local history. Confirm the certificate matches the previous public release if there is one. Check the checksum again after downloading.

## GitHub checklist

- Review the tracked file list. Include Gradle wrapper files, generated assets, sources, checks, documentation and screenshots. Exclude keys, local SDK settings, caches, match histories and device identifiers.
- Confirm the project license and any redistribution notices for third-party dependencies before public distribution. No project license is assumed here.
- Tag the tested revision with the matching version, such as `v0.2.0`. Attach the signed APK and checksum to the GitHub release. Keep unsigned and development builds out of player downloads.
- Describe Android requirements, Bluetooth pairing, tested devices and known limitations. Link the [performance report](performance.md).

## Toolchain

The build resolves Android Gradle Plugin 9.2.1 and Google Filament 1.56.0 from the configured repositories. The wrapper selects Gradle 9.4.1. For asset provenance and regeneration commands see [the README](../README.md#regenerating-assets).
