<p>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="artwork/readme/banner-en-dark.png">
    <img src="artwork/readme/banner-en.png" width="100%" alt="Urlaubsplaner: umbrella and beach ball on a beach, three phones standing in the sand show the overview, the month calendar and the year view of the app">
  </picture>
</p>

Urlaubsplaner shows you first what you want to know about your vacation year: how many days are
left, when your next vacation is, and when the next public holiday comes. Made for Germany, for all
16 federal states, with no internet and no account.

**[Download the APK](https://github.com/Remph/urlaubsplaner/releases/latest)** (Android 11 or newer) · [Auf Deutsch lesen](README.md)

## What the app does

- **Public and school holidays:** For your state, also offline. School holidays ship inside the app
  and are renewed every year, currently 2026 to 2029.
- **Vacation balance:** Yearly entitlement, carry-over with an expiry date, days taken and planned,
  half days too.
- **Bridge days:** Suggestions for where one day off gets you the most days free.
- **Calendar:** Mark single days or a range, see the whole year at a glance. Optionally see which
  days are already granted.
- **Widgets and export:** Two widgets, calendar export (ICS) and backup files you save wherever you
  like.
- **Looks:** Light, dark and pure black, in German and English.

## Install

The newest signed APK is under [Releases](https://github.com/Remph/urlaubsplaner/releases), the
signing key's fingerprint is in [docs/release.md](docs/release.md). F-Droid is planned,
not there yet. Both versions will have the same signature, so you can switch without reinstalling.

## Privacy

No internet permission, no account, no ads, no tracking. Everything is stored on the phone;
backups and calendar exports go only where you save or send them. More, including Google's cloud
backup: [docs/privacy.md](docs/privacy.md).

## Data and licences

- Source code: **GPL-3.0 or later** (`GPL-3.0-or-later`), see [LICENSE](LICENSE).
- Remph's logo (moon and flame): all rights reserved, see
  [LICENSE.txt](app/src/main/assets/logo/LICENSE.txt). Please remove it from a changed version of
  the app: the two SVG files, `RemphLogo.kt` and its call in `AboutPage.kt`.
- App icon and title picture: umbrella by Lorc and beach ball by Delapouite
  ([game-icons.net](https://game-icons.net), CC BY 3.0, adapted). All icons and the title picture's font with source and licence:
  [artwork/CREDITS.md](artwork/CREDITS.md).
- Public holidays are calculated by the app.
- School holidays are from the [OpenHolidays API](https://www.openholidaysapi.org) under the Open
  Database License (ODbL); the licence text is in [data/school-holidays/](data/school-holidays/),
  background in [docs/data-sources.md](docs/data-sources.md). Please check important dates with
  your state's ministry of education: the app is not an official source.

## Use of AI
Most of the code was written with an LLM (Claude).
I decide what gets built, read and review the source,
test the app on my own devices and can change the code myself.

The icons and the logo are made by humans: they come from the artists named in
[artwork/CREDITS.md](artwork/CREDITS.md) or from me. Some are adapted, for example recoloured, but
none are AI-generated.

## Build and bugs

With JDK 17 or newer and the Android SDK (platform 37):
`./gradlew lint test assembleDebug spotlessCheck` (debug APK in `app/build/outputs/apk/debug/`).
Windows setup: [docs/dev-setup.md](docs/dev-setup.md); layout and plans:
[docs/plan.md](docs/plan.md).

Please open a [GitHub issue](https://github.com/Remph/urlaubsplaner/issues) for bugs and wishes.
This is a private, non-profit project without a contact e-mail.
