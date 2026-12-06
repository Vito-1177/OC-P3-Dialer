# OC-P3 Dialer 1.2

*The contacts screenshot shows the current name; the remaining illustrations still show the previous name.*
![OC-P3 Dialer contacts on a Peugeot touchscreen, with both climate-control areas visible](docs/screenshots/00-peugeot-titelbild.png)

*Photomontage with fictional data: OC-P3 Dialer occupies the centre of the display; the Peugeot controls on both sides remain visible.*

**A clear phone interface for the Ottocast P3, with large controls and quick access to important contacts.**

[Deutsch](README.md) · [APK downloads and releases](https://github.com/Vito-1177/OC-P3-Dialer/releases) · [Installation (German)](INSTALLATION-DE.md) · [Privacy](PRIVACY.md)

OC-P3 Dialer brings contacts, favourites, a keypad and recent calls together in one interface. Its call screen offers answer, reject and end-call controls. A dark theme, clear contrasts and coloured icons distinguish the different sections. The layout adapts to the available space.

The original P3 Bluetooth and phone services must remain installed and enabled. OC-P3 Dialer uses their existing phone functionality.

## Screenshots

These captures come from a separate screenshot preview with fictional contacts, phone numbers, call history and device name. The call screen is simulated; no real call was placed. The preview app is not part of the release download.

| Contacts | Favourites |
| --- | --- |
| ![Fictional contacts](docs/screenshots/01-kontakte.png) | ![Two example favourites](docs/screenshots/02-favoriten.png) |

| Keypad | Recent calls |
| --- | --- |
| ![Large phone keypad](docs/screenshots/03-tastenfeld.png) | ![Example call history and filters](docs/screenshots/04-anrufliste.png) |

| Call screen | Options |
| --- | --- |
| ![Simulated call](docs/screenshots/05-anrufanzeige.png) | ![Options and fictional connected phone](docs/screenshots/06-optionen.png) |

## Features

- Contacts from the selected phone’s P3 cache, with matching duplicate entries merged. Search clears when switching sections.
- Favourites changed by holding the star for two seconds, with a wide blue progress bar and countdown.
- Tapping a contact fills the keypad. An explicit tap on Call starts dialling.
- Recent-call filters for outgoing, incoming and missed calls, plus a refresh function.
- Answer, reject, end-call controls and duration in a call screen that can cover the original system call screen.
- Vehicle phone-button integration where the supported P3 menu command is available. Compatibility with every vehicle is not guaranteed.
- Automatic connection and optional automatic answering after three or five seconds.
- German, English, French, Turkish and Russian, following the system language; English is the fallback.
- Manual update checks and optional daily checks. Update notes, a seven-day reminder and per-version skip; downloads and installation remain user actions.
- An offline feedback QR code for composing email on a smartphone.

## Download and setup

Download **`OC-P3-Dialer-1.2.apk`** from the **Assets** section of the [release](https://github.com/Vito-1177/OC-P3-Dialer/releases). GitHub’s automatically generated source archives are not installable APKs.

Install on the P3 and follow first-run setup. A fresh installation prepares the recommended call-screen and vehicle-phone-button options. Android accessibility authorization must be granted by the user. Enable **OC-P3 Dialer – Call screen** itself and leave its separate floating accessibility shortcut off. Return to OC-P3 Dialer and check the connected phone. Existing explicit settings remain unchanged on updates.

If desired, select OC-P3 Dialer as Android’s default phone app. This role does not replace every manufacturer-specific phone-button path. Configure and test while parked. [Detailed installation and migration guide](INSTALLATION-DE.md).

## Compatibility

Development and testing used an **Ottocast P3 / PCS46 with Android 12** and a **Peugeot 5008, model year 2022, with the larger display**. The development version was also tested with real calls. The accompanying release report records the checks performed on the release artifact.

Other firmware, P3 variants and vehicle combinations remain unconfirmed. The app requires the supported manufacturer interfaces. Android 10 is the declared technical minimum, not a guarantee of compatibility with arbitrary Android devices. [Compatibility and limitations](COMPATIBILITY.md).

## Updates and privacy

Automatic checking is initially off. When enabled, it checks at most daily while the app is open and the phone service is idle. Manual checks remain available. No update dialog is shown during a call. Tapping Update now downloads the APK, verifies its package, version and signing certificate, then opens the Android installer. The source requires one-time Android authorization; each installation still requires confirmation. Downloads stop when a call is detected.

Checks use public GitHub release information without sending contacts, phone numbers or device identifiers. GitHub receives ordinary connection information, including the public IP address. The project must be public and provide a stable release with the matching APK. Drafts and prereleases are excluded. [Privacy notes](PRIVACY.md).

## Feedback

Problems, suggestions or praise are welcome at **oc.p3.dialer@gmail.com**. Open Options → Contact and scan the QR code with a smartphone. No email account is required on the P3.

For problem reports, include the app version, P3 firmware, vehicle/display and steps to reproduce. Remove personal contact details from screenshots.

## About the project

An independent community project, not affiliated with or endorsed by Ottocast or Peugeot. The project’s own source is available under the [MIT licence](LICENSE). Manufacturer APKs and private signing keys are not distributed.

[Building](BUILDING.md) · [Changelog](CHANGELOG.md) · [Release procedure](RELEASING.md)
