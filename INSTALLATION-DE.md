# Installation und Updates

## Voraussetzungen

Eine unterstützte Ottocast P3 mit funktionierenden originalen Bluetooth-Diensten. Entwicklung und Fahrzeugtest erfolgten auf P3/PCS46 mit Android 12. Andere Firmwarestände müssen gesondert geprüft werden.

Die P3 muss zunächst wieder regulär am Fahrzeug funktionieren. Nach Laptop-Diagnosen gegebenenfalls den herstellerspezifischen USB-Modus von kabelgebundenem ADB zurück auf den Fahrzeugbetrieb umstellen. Die im untersuchten P3-Menü vorhandene Option „drahtloses ADB“ wurde für die Rückkehr zum Fahrzeugbetrieb verwendet. Keinen Werksreset durchführen. [Dokumentierter P3-Praxisablauf](https://minkara.carview.co.jp/userid/2234897/car/3511674/7861655/note.aspx).

## Installieren

1. APKs nur aus dem angekündigten Projekt-Release beziehen. Die SHA-256-Prüfsummen mit der beigefügten Liste vergleichen.
2. APK auf die P3 kopieren und über den Dateimanager öffnen. Falls Android fragt, diesem Dateimanager das Installieren aus dieser Quelle erlauben.
3. **OC-P3-Dialer-1.2.apk** installieren.
4. App öffnen. Handy in der originalen P3-Geräteverwaltung koppeln; ein bereits verbundenes Handy kann in OC-P3 Dialer ausgewählt werden.
5. Bei Bedarf über Optionen die Android-Standardzuordnung anfordern. Diese Zuordnung alleine ersetzt nicht jede herstellerspezifische Telefontaste.
6. Für die eigene Anrufanzeige und die Tasten-Umleitung in Android unter Bedienungshilfen **OC-P3 Dialer – Anrufanzeige** einschalten. Die Oberfläche führt bei fehlender Freigabe zu diesen Einstellungen.
7. Bei einer frischen Installation sind OC-P3 Dialer-Anrufanzeige und Fahrzeug-Telefontaste bereits vorbelegt. Nach der Android-Freigabe funktionieren sie ohne weitere Schalter. Bestehende Entscheidungen bleiben bei Updates erhalten. Die separate Verknüpfung mit dem schwebenden Bedienungshilfe-Knopf bleibt aus; die Freigabe des Dienstes selbst muss bestehen bleiben.

Beim ersten Start erklärt die einmalige Einrichtung beide Funktionen und führt zu den Android-Bedienungshilfen. „Später einrichten“ verschiebt die Freigabe; unter Optionen lässt sie sich über „Einrichtung abschließen“ nachholen. Die App schaltet keine Android-Berechtigungen selbst ein.

## Automatische Rufannahme

Beim Einschalten zwischen **3 Sekunden** und **5 Sekunden** wählen und ausdrücklich bestätigen. Abbrechen lässt die Funktion aus. Nach bestätigter Wahl zeigen Beschreibung und Tooltip die Auswahl.

Das ist eine Einstellung des P3-Telefondienstes. Wenn sie nicht mehr gewünscht ist, vor dem Entfernen der App wieder ausschalten. Bei einer frischen OC-P3 Dialer-Installation ist die Verzögerung einer bereits zuvor aktivierten Hersteller-Einstellung nicht auslesbar; zum Festlegen der gewünschten Zeit aus- und mit passender Auswahl wieder einschalten. Die App merkt ihre zuletzt erfolgreich übergebene Auswahl.

## Wechsel von der privaten Testversion

Die öffentliche App hat die Kennung `org.ocp3.callpilot` und einen eigenen Veröffentlichungsschlüssel. Die bisherige Test-App `de.ottocast.connectiontest` wird weder deinstalliert noch überschrieben. Ihre Favoriten und Einstellungen bleiben in der Testinstallation; sie werden nicht automatisch in die öffentliche App kopiert.

Für die erste Prüfung können beide Installationen vorhanden sein. **Nur bei einer davon** die eigene Anrufanzeige und Telefontasten-Umleitung verwenden, damit nicht zwei Oberflächen gleichzeitig reagieren. Vor dem endgültigen Wechsel diese beiden Funktionen in der alten Test-App ausschalten und anschließend in OC-P3 Dialer einrichten. Die gewünschte Android-Standardzuordnung ebenfalls prüfen. Die originale Hersteller-Telefon-App bleibt aktiviert.


## Updates

Spätere öffentliche Updates werden mit derselben App-Kennung, demselben Veröffentlichungsschlüssel und höherem internem Versionscode installiert. Favoriten und Einstellungen bleiben bei normalen Updates erhalten. Keine Deinstallation als Update-Methode verwenden.

Wenn Android ein Update wegen einer anderen Signatur verweigert, Quelle und Paket prüfen. Der private Testschlüssel passt absichtlich nicht zum öffentlichen Release. [Android: App-Signierung und Updates](https://developer.android.com/studio/publish/app-signing).

## Prüfen im Fahrzeug

Im Stand: Anzeige und Seitentasten, Kontakte/Favoriten, Telefontaste aus einer anderen Ansicht, Zurück zur P3-Startseite, eingehender und ausgehender vereinbarter Testanruf, Ton in beide Richtungen und Auflegen. Danach Neustart und erneute Handyverbindung prüfen.
