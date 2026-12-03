# OC-P3-CallPilot 1.0

An independent phone interface for supported Ottocast P3 / PCS46 firmware. Large controls, contacts, favourites, a keypad, call history and an incoming/active-call screen designed for the car display.

[Deutsche Anleitung](README-DE.md) · [Installation](INSTALLATION-DE.md) · [Privacy](PRIVACY.md) · [Building](BUILDING.md) · [Licence](LICENSE)

## Features

- Contacts from the selected phone's P3 cache, with duplicate entries merged by name and complete set of numbers.
- Favourites: hold the star for **two seconds**. A wide blue progress bar and countdown appear below search.
- Search clears when switching sections. Selecting a contact fills the keypad; calling requires an explicit tap.
- Recent calls with outgoing, incoming and missed-call filters.
- Answer, reject and end-call controls, with a persistent overlay above the manufacturer's call window.
- Automatic connection and optional automatic answering after **3 or 5 seconds**.
- German, English, French, Turkish and Russian, following the P3's system language. English is the default fallback.

The original P3 Bluetooth service and phone app remain installed and enabled. CallPilot uses the manufacturer interfaces available on the tested device; compatibility with other firmware is not guaranteed.

## APKs

| File | Purpose |
| --- | --- |
| `OC-P3-CallPilot-1.0.apk` | Main phone app |

Install `OC-P3-CallPilot-1.0.apk`. A SHA-256 checksum list and the public certificate accompany the release.

## Compatibility and status

The development version was exercised on an Ottocast P3 / PCS46 running Android 12 and a Peugeot 5008 (2022, larger display). Those tests included real calls. Version 1.0 introduces a public package name and a dedicated release signature; its exact validation results are recorded in the accompanying release report.

Minimum declared Android version: Android 10 / API 29. This is a technical minimum, not a claim that arbitrary Android devices or other P3 firmware provide the required Bluetooth interface. Distribution is prepared for manual APK installation / GitHub releases.

## Getting started

Install the main APK, open it and check the connected phone. If desired, choose CallPilot as Android's default phone app. To show its call overlay and use the phone-key redirection, enable **CallPilot – Call screen** in Android accessibility settings, then enable the relevant switches under Options.

The accessibility service declares **no screen-content retrieval** and **no gesture capability**. It draws its own call screen from the phone service state.

Configure and test the app while parked. [Detailed installation and migration notes](INSTALLATION-DE.md).

## Feedback

Project feedback: **oc.p3.callpilot@gmail.com**. The confirmed recipient is configured in `apps/phone/res/values/feedback_config.xml`.

Open Options and choose Contact. Scan the offline QR code with a smartphone to compose an email there. No mail account is required on the P3; no contacts, phone numbers or logs are included.

For reports, include the app version, P3 firmware, vehicle/display and steps to reproduce. Remove personal contact details from screenshots.

## Project scope

This is a community project and is not affiliated with or endorsed by Ottocast or Peugeot. Manufacturer names identify compatibility. Original manufacturer APKs, decompiled source and signing keys are not distributed in this project. The MIT licence covers this project's own source and icons.

## Update checks

Options offers manual checks and an initially disabled, opt-in daily check while the app is open and the phone service is idle. New stable public GitHub releases show their version and release notes. The user can open the download page, snooze for seven days, or skip that version. Manual checks bypass snooze/skip. No APK is downloaded or installed automatically. Private repositories, drafts and prereleases are not update sources. See PRIVACY.md for network behaviour.
