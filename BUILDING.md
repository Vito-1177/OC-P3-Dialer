# Building the APKs

The project contains only Java and Android XML resources. It uses framework APIs and no external runtime dependency. Android SDK/JDK binaries are not included.

Prerequisites: JDK 17 or newer, Android SDK Platform 32, Android SDK Build Tools with `aapt2`, `zipalign`, D8 and `apksigner`, and PowerShell 7 (Windows or another supported host).

Set `JAVA_HOME` and `ANDROID_SDK_ROOT` (or `ANDROID_HOME`), and provide your keystore. The keystore password must be in the **current process environment**, for example via your local secret manager. Never commit it.

```powershell
./tools/build.ps1 -KeyStore /private/path/callpilot-release.p12
```

The default output directory is `../OC-P3-CallPilot-1.0` relative to the project root. Optional parameters: `-JavaHome`, `-AndroidJar`, `-BuildToolsDirectory`, `-OutputDirectory`, `-KeyAlias` and `-PasswordEnvironment` (default `CALLPILOT_STOREPASS`). Build Tools version is selected from the installed stable versions if the directory is not supplied.

The script compiles without Java debug information, uses D8 release mode, aligns the APKs, signs them and verifies the signatures and alignment. Intermediate files are written to a new `.build` subdirectory; no existing source directory is recursively deleted.

Only the maintainer's release key can produce updates to the official binaries. Forks must use their own key and should choose distinct package names if installed alongside the original project.

## Versioning

Version 1.0 uses versionCode 10000 in the app manifest. Future updates require a higher versionCode and the same release certificate. Update the APK output filenames in the build script and `app_version_title` resources when changing the version.

## Feedback address

`apps/phone/res/values/feedback_config.xml` contains the single, non-translated recipient address. Leave it empty until the address is owned and working; the feedback entry remains hidden. After configuring the address, rebuild all release artifacts and regenerate checksums. No example address should be presented as a real support mailbox.

## Signing reference

[Android app signing](https://developer.android.com/studio/publish/app-signing) · [apksigner](https://developer.android.com/tools/apksigner)

The private keystore, passwords, Windows-protected password blob and local signing wrapper are intentionally absent from this repository and source archive. The public release certificate may be shared for verification.

The bundled `drawable-nodpi/feedback_qr.png` encodes `mailto:oc.p3.callpilot@gmail.com?subject=OC-P3-CallPilot%201.0%20Feedback`. When changing the address or subject, regenerate this offline QR asset with a four-module quiet zone and verify its decoded content. No QR service or runtime QR library is used.

## Publishing an update

Use stable numeric tags `vMAJOR.MINOR` or `vMAJOR.MINOR.PATCH`, raise the Android versionCode, and set versionName to that numeric version. Sign with the same release certificate. Publish a regular (not draft/prerelease) release in `P3-Callpilot/OC-P3-CallPilot` with an uploaded `OC-P3-CallPilot-X.Y[.Z].apk` asset. Keep the release description short and readable: it appears as plain text in the update dialog (up to 1800 characters). GitHub must make the release available through `/releases/latest`; no token is embedded. The project must be public before checks work for users.

Update rules and JSON parsing can be checked with `tools/test-updates.ps1`. Supply a JDK, Android platform JAR and an external org.json JAR (e.g. Maven `org.json:json:20240303`); the library is for host tests only and is not included in the APK.
