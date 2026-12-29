<h1>
  <img src="fastlane/metadata/android/de-DE/images/icon.png" width="44" height="44" align="absmiddle" alt="App-Symbol: Sonnenschirm und Strandball im Sand">
  Urlaubsplaner
</h1>

[English version below](#english)

Eine Android-App, die dir zuerst zeigt, was du über dein Urlaubsjahr wissen willst: wie viele
Urlaubstage noch übrig sind, wann dein nächster Urlaub ist und wann der nächste Feiertag kommt.
Für Deutschland, mit Feiertagen und Schulferien aller 16 Bundesländer. Deine Daten bleiben auf
deinem Telefon.

<p>
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/1.png" width="23%" alt="Übersicht: übrige Tage, nächster Urlaub, Brückentage">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/2.png" width="23%" alt="Monatskalender mit Feiertagen, Schulferien und Urlaub">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/3.png" width="23%" alt="Jahresansicht">
  <img src="fastlane/metadata/android/de-DE/images/phoneScreenshots/4.png" width="23%" alt="Einstellungen">
</p>

## Was die App kann

- **Feiertage und Schulferien** für dein Bundesland, ohne Internet (die Schulferien stecken in
  der App und werden jedes Jahr erneuert, aktuell 2026 bis 2029).
- **Urlaubskonto** mit Jahresanspruch, Resturlaub samt Verfallsdatum, genommenen und geplanten
  Tagen, auch halben.
- **Tage eintragen** im Monatskalender, einzeln oder als Zeitraum; die Jahresansicht zeigt alles
  auf einen Blick. Auf Wunsch kennzeichnest du, was dein Arbeitgeber schon genehmigt hat.
- **Brückentage:** Vorschläge, wo sich ein Urlaubstag besonders lohnt.
- **Kalenderexport (ICS)**, **zwei Widgets** und **Sicherungsdateien**, die du speicherst,
  wohin du willst.
- Deutsch und Englisch, hell, dunkel und reines Schwarz.

## Installieren

Android 11 oder neuer. Die neueste signierte APK steht unter
[Releases](https://github.com/Remph/urlaubsplaner/releases); den Fingerabdruck des
Signaturschlüssels findest du in [docs/release.md](docs/release.md). F-Droid ist geplant, die
App ist dort noch nicht zu finden. Beide Versionen werden dieselbe Signatur haben, ein
Wechsel geht dann ohne Neuinstallation.

## Datenschutz

Keine Internetberechtigung, kein Konto, keine Werbung, keine Auswertung. Alles liegt lokal auf
dem Telefon; Sicherung und Kalenderexport gehen nur dorthin, wohin du sie selbst speicherst
oder schickst. Mehr, auch zur Google-Cloud-Sicherung: [docs/privacy.md](docs/privacy.md).

## Daten und Lizenzen

- Quelltext: **GPL-3.0 oder neuer** (`GPL-3.0-or-later`), siehe [LICENSE](LICENSE).
- Logo von Remph (Mond und Flamme): alle Rechte vorbehalten, siehe
  [LICENSE.txt](app/src/main/assets/logo/LICENSE.txt). In einer geänderten Version der App bitte
  entfernen: die beiden SVG-Dateien, `RemphLogo.kt` und den Aufruf in `AboutPage.kt`.
- **App-Symbol:** Sonnenschirm von Lorc und Strandball von Delapouite
  ([game-icons.net](https://game-icons.net), CC BY 3.0, für die App geändert). Alle Symbole mit
  Quelle und Lizenz: [artwork/CREDITS.md](artwork/CREDITS.md).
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

---

## English

Urlaubsplaner is an Android app that shows you first what you want to know about your vacation
year: how many vacation days are left, when your next vacation is, and when the next public
holiday comes. It is made for Germany, with the public holidays and school holidays of all 16
federal states, in German and English. Your data stays on your phone. (The screenshots above are
the German version.)

### Features

- **Public and school holidays** for your state, no internet needed (school holidays ship inside
  the app and are renewed every year, currently 2026 to 2029).
- **Vacation balance** with yearly entitlement, carry-over with an expiry date, days taken and
  planned, half days.
- **Marking days** in the month calendar, single days or a range; the year view shows everything
  at a glance. Optionally mark which days your employer has granted.
- **Bridge days:** suggestions for where one day off gets you the most days free.
- **Calendar export (ICS)**, **two home screen widgets** and **backup files** you save wherever
  you like.
- Light, dark and pure black themes.

### Install

Android 11 or newer. Download the signed APK from
[Releases](https://github.com/Remph/urlaubsplaner/releases); the signing key's fingerprint is in
[docs/release.md](docs/release.md). F-Droid is planned, not there yet. Both versions will
have the same signature, so you can switch without reinstalling.

### Privacy

No internet permission, no account, no ads, no tracking. Everything is stored on the phone;
backups and calendar exports go only where you save or send them. More, including Google's cloud
backup: [docs/privacy.md](docs/privacy.md).

### Data and licences

- Source code: **GPL-3.0 or later** (`GPL-3.0-or-later`), see [LICENSE](LICENSE).
- Remph's logo (moon and flame): all rights reserved, see
  [LICENSE.txt](app/src/main/assets/logo/LICENSE.txt). Please remove it from a changed version of
  the app: the two SVG files, `RemphLogo.kt` and its call in `AboutPage.kt`.
- App icon: umbrella by Lorc and beach ball by Delapouite ([game-icons.net](https://game-icons.net),
  CC BY 3.0, changed for the app). All icons with source and licence:
  [artwork/CREDITS.md](artwork/CREDITS.md).
- Public holidays are calculated by the app.
- School holidays are from the [OpenHolidays API](https://www.openholidaysapi.org) under the Open
  Database License (ODbL); the licence text is in [data/school-holidays/](data/school-holidays/),
  background in [docs/data-sources.md](docs/data-sources.md). Please check important dates with
  your state's ministry of education: the app is not an official source.

### Use of AI
Most of the code was written with an LLM (Claude).
I decide what gets built, read and review the source, 
test the app on my own devices and can change the code myself.

The icons and the logo are made by humans: they come from the artists named in
[artwork/CREDITS.md](artwork/CREDITS.md) or from me. Some are adapted, for example recoloured, but
none are AI-generated.

### Build and bugs

With JDK 17 or newer and the Android SDK (platform 37):
`./gradlew lint test assembleDebug spotlessCheck` (debug APK in `app/build/outputs/apk/debug/`).
Windows setup: [docs/dev-setup.md](docs/dev-setup.md); layout and plans:
[docs/plan.md](docs/plan.md).

Please open a [GitHub issue](https://github.com/Remph/urlaubsplaner/issues) for bugs and wishes.
This is a private, non-profit project without a contact e-mail.
