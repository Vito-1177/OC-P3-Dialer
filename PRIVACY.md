# Technische Datenschutzhinweise / Privacy notes

OC-P3 Dialer verarbeitet für die Telefonoberfläche die von der P3 bereitgestellten Kontakte, Telefonnummern, Anruflisten, Gerätebezeichnungen und Gesprächszustände. Die gespeicherten Listen werden vom ausgewählten Handy bzw. dessen P3-Cache gelesen.

## Speicherung

- Favoriten, gewünschte lokale Einstellungen und die zuletzt in dieser Installation gesetzte Rufannahme-Verzögerung liegen im privaten App-Speicher.
- Die Kontakt- und Anruflisten werden durch die Herstellerdienste bereitgestellt. Ein ausdrücklich bestätigtes Aktualisieren der Anrufliste ersetzt den betreffenden P3-Cache; auf dem Handy wird dadurch nichts gelöscht.
- Android-Cloud-Backup ist für die Projekt-Apps abgeschaltet.
- Die App benötigt die Internetberechtigung für die Update-Prüfung und für ausdrücklich gestartete APK-Downloads. Sie enthält keinen Analyse- oder Werbedienst. Das Verhalten der Herstellerdienste, des Handys und anderer P3-Apps ist davon getrennt zu betrachten.

## Bedienungshilfe

Der Dienst zeichnet eine eigene Anrufansicht über anderen Apps. Er erhält den Gesprächszustand über die Telefonschnittstellen. In der Dienstkonfiguration sind Bildschirm-Inhaltsabfragen und Gesten deaktiviert; der Code liest keine fremden Fenster und führt keine automatischen Tippgesten aus.

Ein bekannter Hersteller-Menübefehl kann die Telefon-App öffnen. Telefonbefehle wie Wählen, Annehmen oder Auflegen werden nur über entsprechende Bedienaktionen ausgeführt; die optionale automatische Rufannahme wird ausdrücklich mit Zeitwahl aktiviert.

## Feedback per E-Mail

Unter Optionen → Kontakt wird ein lokal gespeicherter QR-Code angezeigt. Er enthält nur die öffentliche Feedback-Adresse und einen Betreff. Das Smartphone verarbeitet den Code und verfasst die E-Mail; OC-P3 Dialer versendet selbst nichts und überträgt keine Geräte-, Kontakt- oder Anrufdaten.

Der Empfänger sieht beim Absenden die vom E-Mail-Programm verwendete Absenderadresse und den vom Nutzer freigegebenen Inhalt. Für E-Mail-Übertragung und Postfachspeicherung gelten zusätzlich die Bedingungen und Datenschutzhinweise der jeweiligen Mailanbieter. Bitte personenbezogene Angaben in Screenshots vor dem Einsenden entfernen.

Projektkontakt: oc.p3.dialer@gmail.com. Diese Datei beschreibt das technische Datenverhalten der App; sie behauptet keine juristische Prüfung eines späteren öffentlichen Webauftritts oder eines Postfachbetriebs.

## English summary

Contacts, call history and call state come from the selected phone's P3 cache/service. Favourites and local preferences stay in private app storage. The app uses Internet permission for optional public GitHub release checks only, includes no analytics and disables Android cloud backup. The accessibility service does not retrieve screen content or perform gestures. Feedback displays an offline QR code containing only the public email address and subject. Composing and sending happen on the smartphone; OC-P3 Dialer transfers no device, contact or call data.

## Update-Prüfung

Die manuelle Suche wird durch den Nutzer ausgelöst. Die automatische Suche ist zunächst aus und kann unter Optionen aktiviert werden. Sie erfolgt höchstens alle 24 Stunden bei geöffneter App und bereitem Telefondienst ohne Gespräch. Während eines Gesprächs erscheinen keine Updatefenster. Ohne Internet bleibt die Telefonfunktion nutzbar.

Abgerufen wird ausschließlich `https://api.github.com/repos/P3-Callpilot/OC-P3-CallPilot/releases/latest`, ohne Anmeldung oder Zugangsschlüssel. Kontakte, Telefonnummern, Anruflisten, Gerätekennungen und persönliche Nutzungsdaten werden nicht übermittelt. GitHub erhält technisch notwendige Verbindungsdaten wie die öffentliche IP-Adresse und einen allgemeinen App-User-Agent. Es gelten ergänzend die Datenschutzhinweise von GitHub.

Lokal gespeichert werden die gewählte automatische Prüfung, der letzte Prüfzeitpunkt, eine übersprungene Version und der Erinnerungsaufschub. „Später“ verschiebt automatische Erinnerungen um sieben Tage, „überspringen“ unterdrückt nur diese Version. Manuelle Suchen zeigen verfügbare neuere Versionen trotzdem. Es gibt keine Hintergrundaktualisierung und keine automatischen APK-Downloads oder Installationen. „Jetzt aktualisieren“ lädt die zur Version passende APK von GitHub in den privaten App-Cache. Dabei erhält GitHub bzw. dessen Downloadhost die üblichen Verbindungsdaten. Dateigröße, gegebenenfalls GitHub-Prüfsumme, Paketkennung, Versionscode und Signierschlüssel werden vor der Weitergabe geprüft. Nur der Android-Installer erhält eine vorübergehende Lesefreigabe für diese Datei. Die Freigabe zur Installation aus dieser Quelle und jede Installation bestätigt der Nutzer selbst; eine stille Installation findet nicht statt.

Update checks are opt-in, at most daily while the app is open and the phone service is idle. Manual checks remain available. Public GitHub release metadata and, only after an explicit tap, the selected APK are fetched, without credentials or phone/device identifiers. GitHub necessarily receives standard connection information such as the public IP address. Reminder preferences remain local. APK downloads require an explicit tap. The package, version and signer are verified; only the Android installer receives a temporary read grant. The user authorizes the source and confirms each installation.
