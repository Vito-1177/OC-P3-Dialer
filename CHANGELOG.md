# Changelog

## 1.2 — 2026-12-06

**Verbesserung der Updatefunktion**

- Explicit APK download within the app, progress display and cancellation.
- Verify size, optional GitHub SHA-256 digest, package, higher version code and identical signing certificate before offering installation.
- Temporary read-only APK grant to Android installer; source authorization and each installation remain user-confirmed.
- Download cancellation on detected calls; no installer launch during detected calls.
- Complete app name on two lines in narrow navigation rails.
- All five languages and privacy notices updated. Existing favourites and settings retained by in-place updates.
- Local device test with separate test package passed; this test does not perform phone calls or alter the installed phone app.

## 1.1 — 2026-12-06

- Renamed the visible app and all five language versions to **OC-P3 Dialer**.
- New feedback address: **oc.p3.dialer@gmail.com**, with an updated offline QR code.
- Preserved the package identifier and release signing key for in-place updates with settings and favourites retained.
- Update lookup accepts both new and legacy APK names; version 1.0 requires the legacy filename alias in release 1.1.
- No new phone-control features.


## 1.0 — 2026-12-03

First public release (previous project name).

- Contacts, favourites, keypad, call history and custom call screen based on the vehicle-tested development version.
- Two-second favourite hold with visible blue progress bar and countdown.
- Search reset on section changes and a direct Home return after phone-menu-key launches.
- Cleaned-up options; auto-answer delay selectable as 3 or 5 seconds.
- German, English, French, Turkish and Russian.
- Dedicated public package identifiers and a dedicated release certificate.
- Public builds ignore the development demo/protocol-check intent extras.
- Offline contact QR code for smartphone feedback to oc.p3.dialer@gmail.com.
- Manual update check and optional daily public GitHub release check; release notes, seven-day reminder and per-version skip. Downloads and installation require user action.
- Private test companion apps, exported bridges and unused overlay preview excluded.
- Clearer overlay and vehicle-phone-button labels; explanations on activation, without long-press help.
- One-time setup with recommended defaults for missing preferences only; explicit disabled settings are preserved. Android accessibility authorization remains manual; setup can be resumed from Options.

See the release validation report for what was checked on the actual 1.0 artifacts. This preparation does not itself publish a GitHub release.
