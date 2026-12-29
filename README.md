<p>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="artwork/readme/banner-de-dark.png">
    <img src="artwork/readme/banner-de.png" width="100%" alt="Urlaubsplaner: Sonnenschirm und Strandball am Strand, im Sand stehen drei Telefone mit der Übersicht, dem Monatskalender und der Jahresansicht der App">
  </picture>
</p>

Urlaubsplaner zeigt dir zuerst, was du über dein Urlaubsjahr wissen willst: wie viele Tage noch
übrig sind, wann dein nächster Urlaub ist und wann der nächste Feiertag kommt. Für alle 16
Bundesländer, ohne Internet, ohne Konto.

**[APK laden](https://github.com/Remph/urlaubsplaner/releases/latest)** (Android 11 oder neuer) · [Read this in English](README.en.md)

## Was die App kann

- **Feiertage und Schulferien:** Für dein Bundesland, auch offline. Die Schulferien stecken in der
  App und werden jedes Jahr erneuert, aktuell 2026 bis 2029.
- **Urlaubskonto:** Jahresanspruch, Resturlaub samt Verfallsdatum, genommene und geplante Tage, auch
  halbe.
- **Brückentage:** Vorschläge, wo sich ein Urlaubstag besonders lohnt.
- **Kalender:** Tage einzeln oder als Zeitraum eintragen, das ganze Jahr auf einen Blick. Auf Wunsch
  siehst du, was schon genehmigt ist.
- **Widgets und Export:** Zwei Widgets, Kalenderexport (ICS) und Sicherungsdateien, die du
  speicherst, wohin du willst.
- **Aussehen:** Hell, dunkel und reines Schwarz, auf Deutsch und Englisch.

## Installieren

Die neueste signierte APK steht unter [Releases](https://github.com/Remph/urlaubsplaner/releases),
der Fingerabdruck des Signaturschlüssels in [docs/release.md](docs/release.md). F-Droid ist geplant,
die App ist dort noch nicht zu finden. Beide Versionen werden dieselbe Signatur haben, ein Wechsel
geht dann ohne Neuinstallation.

## Datenschutz

Keine Internetberechtigung, kein Konto, keine Werbung, keine Auswertung. Alles liegt lokal auf dem
Telefon; Sicherung und Kalenderexport gehen nur dorthin, wohin du sie selbst speicherst oder
schickst. Mehr, auch zur Google-Cloud-Sicherung: [docs/privacy.md](docs/privacy.md).

## Daten und Lizenzen

- Quelltext: **GPL-3.0 oder neuer** (`GPL-3.0-or-later`), siehe [LICENSE](LICENSE).
- Logo von Remph (Mond und Flamme): alle Rechte vorbehalten, siehe
  [LICENSE.txt](app/src/main/assets/logo/LICENSE.txt). In einer geänderten Version der App bitte
  entfernen: die beiden SVG-Dateien, `RemphLogo.kt` und den Aufruf in `AboutPage.kt`.
- **App-Symbol und Titelbild:** Sonnenschirm von Lorc und Strandball von Delapouite
  ([game-icons.net](https://game-icons.net), CC BY 3.0, angepasst). Alle Symbole und die
  Schrift des Titelbilds mit Quelle und Lizenz: [artwork/CREDITS.md](artwork/CREDITS.md).
- **Feiertage** berechnet die App selbst, nach den Gesetzen der Länder.
- **Schulferien** stammen von der [OpenHolidays API](https://www.openholidaysapi.org) unter der
  Open Database License (ODbL), mit Lizenztext in [data/school-holidays/](data/school-holidays/)
  und Hintergründen in [docs/data-sources.md](docs/data-sources.md). Wichtige Termine bitte beim
  Kultusministerium prüfen: Die App ist keine amtliche Quelle.

## Einsatz von KI
Der meiste Code wurde mit Hilfe eines LLM (Claude) geschrieben.
Ich entscheide, was gebaut wird, lese und prüfe den Quelltext,
teste die App auf meinen eigenen Geräten und kann den Code auch selbst ändern.

Die Symbole und das Logo sind von Menschen gemacht: Sie stammen von den Künstlern, die in
[artwork/CREDITS.md](artwork/CREDITS.md) stehen, oder von mir. Einige sind angepasst, zum Beispiel
umgefärbt, aber keines ist KI-generiert.

## Selbst bauen und Fehler melden

Mit JDK 17 oder neuer und dem Android SDK (Plattform 37):
`./gradlew lint test assembleDebug spotlessCheck` (Debug-APK in `app/build/outputs/apk/debug/`).
Anleitung für Windows: [docs/dev-setup.md](docs/dev-setup.md); Aufbau und Pläne:
[docs/plan.md](docs/plan.md).

Fehler und Wünsche bitte als [Issue auf GitHub](https://github.com/Remph/urlaubsplaner/issues).
Urlaubsplaner ist ein privates Projekt ohne Gewinnabsicht und hat keine Kontakt-E-Mail.
