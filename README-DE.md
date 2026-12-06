# OC-P3 Dialer 1.2

*Die Kontaktaufnahme zeigt den aktuellen Namen; die übrigen Abbildungen zeigen noch die frühere Bezeichnung.*
![OC-P3 Dialer-Kontaktansicht im Peugeot-Touchscreen mit freien Klimabereichen links und rechts](docs/screenshots/00-peugeot-titelbild.png)

*Fotomontage mit Beispieldaten: OC-P3 Dialer im mittleren Displaybereich; die seitlichen Peugeot-Bedienflächen bleiben frei.*

**Telefonieren auf der Ottocast P3 – mit einer übersichtlichen Oberfläche, großen Schaltflächen und den wichtigsten Kontakten im direkten Zugriff.**

[English](README-EN.md) · [APK und Veröffentlichungen](https://github.com/Vito-1177/OC-P3-Dialer/releases) · [Installation](INSTALLATION-DE.md) · [Datenschutz](PRIVACY.md)

OC-P3 Dialer bündelt Kontakte, Favoriten, Tastenfeld und letzte Anrufe in einer gemeinsamen Oberfläche. Eine eigene Anrufanzeige bietet die Bedienelemente zum Annehmen, Ablehnen und Auflegen. Dunkle Flächen, deutliche Kontraste und farbige Symbole helfen dabei, die Bereiche schnell zu erkennen. Die Aufteilung passt sich an den verfügbaren Platz an.

Die originalen Bluetooth- und Telefon-Dienste der P3 arbeiten im Hintergrund weiter und müssen installiert und aktiviert bleiben. OC-P3 Dialer nutzt diese vorhandene Telefonfunktion.

## Ein Blick in die App

Die folgenden Aufnahmen stammen aus einer separaten Screenshot-Vorschau. Namen, Telefonnummern, Anrufliste und das angezeigte Handy sind erfunden. Die Gesprächsansicht ist simuliert; für diese Bilder wurde kein echter Anruf gestartet. Die Vorschau-App gehört nicht zum Downloadpaket.

| Kontakte | Favoriten |
| --- | --- |
| ![Kontaktübersicht mit erfundenen Namen und Nummern](docs/screenshots/01-kontakte.png) | ![Favoriten mit zwei Beispielkontakten](docs/screenshots/02-favoriten.png) |
| Kontakte suchen und eine Nummer ins Tastenfeld übernehmen. | Wichtige Kontakte schnell wiederfinden. |

| Tastenfeld | Letzte Anrufe |
| --- | --- |
| ![Tastenfeld mit großen Zifferntasten](docs/screenshots/03-tastenfeld.png) | ![Beispiel-Anrufliste mit farbigen Richtungssymbolen](docs/screenshots/04-anrufliste.png) |
| Große Zifferntasten und eine breite Anrufschaltfläche. | Nach ausgehenden, eingehenden oder verpassten Anrufen filtern. |

| Anrufanzeige | Optionen |
| --- | --- |
| ![Simulierter Anruf mit Anna Berger](docs/screenshots/05-anrufanzeige.png) | ![Optionen mit dem erfundenen Gerät Beispiel-Handy](docs/screenshots/06-optionen.png) |
| Gesprächspartner, Gesprächszustand und Dauer im Blick. | Telefon auswählen, Update-Prüfung einstellen und Kontakt aufnehmen. |

## Was Version 1.0 bietet

- **Kontakte und Suche:** Kontakte des ausgewählten Handys aus dem P3-Telefonbuch anzeigen. Gleichartige doppelte Einträge werden zusammengeführt. Beim Wechsel des Bereichs wird die Suche geleert.
- **Favoriten:** Zum Hinzufügen oder Entfernen den Stern zwei Sekunden halten. Ein breiter blauer Balken und ein Countdown zeigen den Fortschritt an.
- **Bewusst wählen:** Ein Tipp auf einen Kontakt übernimmt die Nummer ins Tastenfeld. Erst die Schaltfläche „Anrufen“ startet den Anruf.
- **Letzte Anrufe:** Übersicht mit Filtern für alle, ausgehende, eingehende und verpasste Anrufe sowie einer Aktualisierungsfunktion.
- **Eigene Anrufanzeige:** Annehmen, Ablehnen, Auflegen und Gesprächsdauer. Auf Wunsch liegt die OC-P3 Dialer-Anzeige über der originalen System-Anrufanzeige.
- **Fahrzeug-Telefontaste:** Kann OC-P3 Dialer öffnen, sofern das Fahrzeug beziehungsweise die P3-Firmware den unterstützten Befehl liefert. Die Funktion ist nicht für jedes Fahrzeugmodell bestätigt.
- **Verbindung und Rufannahme:** Automatische Verbindung und optional automatische Rufannahme mit drei oder fünf Sekunden Verzögerung.
- **Fünf Sprachen:** Deutsch, Englisch, Französisch, Türkisch und Russisch, automatisch anhand der Systemsprache. Englisch dient als Rückfall.
- **Freiwillige Update-Prüfung:** Manuell oder auf Wunsch einmal täglich. Neue Versionen werden mit Änderungsbeschreibung angeboten; Download und Installation bleiben Entscheidungen des Nutzers.
- **Feedback per Smartphone:** Unter „Optionen → Kontakt“ den QR-Code scannen und die Rückmeldung bequem am Smartphone verfassen.

## Herunterladen und einrichten

Die installierbare Datei heißt **`OC-P3-Dialer-1.2.apk`**. Sie gehört bei GitHub zu den **Assets** der [Veröffentlichung](https://github.com/Vito-1177/OC-P3-Dialer/releases). Die automatisch angebotenen Quellcode-ZIPs sind keine Installationsdateien.

1. APK auf die P3 kopieren und dort im Dateimanager öffnen.
2. OC-P3 Dialer starten und der einmaligen Einrichtung folgen. Bei einer frischen Installation sind die eigene Anrufanzeige und die Fahrzeug-Telefontasten-Verknüpfung in der App vorbereitet.
3. In Android **„OC-P3 Dialer – Anrufanzeige verwenden“** freigeben. **Die separate „Verknüpfung“ ausgeschaltet lassen** – sie würde nur einen zusätzlichen schwebenden Knopf erzeugen.
4. Zu OC-P3 Dialer zurückkehren und das verbundene Handy prüfen. Die originalen P3-Dienste bleiben aktiviert.
5. Falls gewünscht, OC-P3 Dialer als Android-Standard-Telefon-App auswählen. Die Zuordnung ersetzt nicht automatisch jeden herstellerspezifischen Tastenweg.
6. Einrichtung, Telefontaste und einen vereinbarten Testanruf im geparkten Fahrzeug prüfen.

Vorhandene bewusst gewählte Einstellungen bleiben bei Updates erhalten. Details und Hinweise zum Wechsel von der alten Entwicklungsversion stehen in der [Installationsanleitung](INSTALLATION-DE.md).

## Kompatibilität

Entwickelt und erprobt auf einer **Ottocast P3 / PCS46 mit Android 12**, im Fahrzeug auf einem **Peugeot 5008, Baujahr 2022, mit dem größeren Display**. Die Entwicklungsversion wurde dabei auch mit echten Telefonaten geprüft. Die konkreten Prüfungen des Veröffentlichungspakets sind im beigefügten Freigabebericht dokumentiert.

Andere Firmwarestände, P3-Varianten und Fahrzeugkombinationen wurden bislang nicht bestätigt. Die App benötigt die unterstützten Hersteller-Schnittstellen. Android 10 ist das deklarierte technische Minimum und allein keine Kompatibilitätszusage. [Technische Grenzen](COMPATIBILITY.md).

## Updates

Unter „Optionen → Nach Updates suchen“ lässt sich manuell prüfen, ob eine neuere öffentliche GitHub-Version vorliegt. Die automatische Prüfung ist bei neuen Installationen zunächst ausgeschaltet und kann freiwillig aktiviert werden. Sie prüft höchstens einmal täglich bei geöffneter App und ohne laufendes Gespräch.

Ein verfügbares Update zeigt Versionsnummer und Änderungsbeschreibung. Zur Auswahl stehen **„Jetzt aktualisieren“**, **„In 7 Tagen erinnern“** und **„Diese Version überspringen“**. Eine manuelle Suche berücksichtigt diese Ausnahmen nicht. Der Download startet nur nach Antippen. Die App prüft die APK und öffnet anschließend den Android-Installer. Beim ersten Mal ist die Android-Freigabe für Installationen aus dieser Quelle erforderlich. Jede Installation muss bestätigt werden. Während erkannter Gespräche erscheinen keine Updatefenster; laufende Downloads werden abgebrochen.

Für die Prüfung muss das Projekt öffentlich sein und eine reguläre Veröffentlichung mit passender APK bereitstehen. Private Projekte, Entwürfe und Vorabversionen werden nicht als Updates angeboten.

## Rückmeldungen

**Probleme? Anregungen? Lob?** Jede Rückmeldung hilft dabei, die App zu verbessern oder Fehler zu beseitigen. Vielen Dank für Ihre Mitwirkung!

Kontakt: **oc.p3.dialer@gmail.com**. Über den QR-Code unter „Optionen → Kontakt“ lässt sich die E-Mail auf dem Smartphone verfassen. Auf der P3 ist kein E-Mail-Konto erforderlich.

Hilfreich sind App-Version, P3-Firmware, Fahrzeugmodell, Bildschirm und eine kurze Beschreibung der Schritte, bei denen ein Problem auftritt. Bitte echte Kontaktdaten aus Screenshots entfernen. Die App übermittelt keine Kontakte, Telefonnummern oder Gerätekennungen an die Update-Prüfung. [Datenschutzhinweise](PRIVACY.md).

## Projekt und Quellcode

OC-P3 Dialer ist ein unabhängiges Communityprojekt und steht in keiner Verbindung zu Ottocast oder Peugeot. Der eigene Projektcode steht unter der [MIT-Lizenz](LICENSE). Hersteller-Apps und private Signaturschlüssel sind nicht Bestandteil dieses Projekts.

[Selbst bauen](BUILDING.md) · [Änderungen](CHANGELOG.md) · [Veröffentlichungsablauf](RELEASING.md)
