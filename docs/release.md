# Releasing Urlaubsplaner

How a release is made, and what is the maintainer's own step. Facts that change over time are dated; check
them again before relying on them. Nothing here tags or publishes by itself: tags and GitHub
releases only when the maintainer asks (`CLAUDE.md`).

## Decided (the maintainer, 2026-10-26)

- Two sources: **F-Droid** (preferred) and an **APK on GitHub**. No Google Play account for now.
- First public version is **0.9.0**. Version scheme: `versionCode = major * 10000 + minor * 100 +
  patch`, so 0.9.0 is 900, 1.0.0 is 10000, 1.0.3 is 10003 and 1.0.4 is 10004. Both are set in `app/build.gradle.kts`.
- Both sources carry the maintainer's **own release key**, made on their PC (for F-Droid decided on 2026-12-29).
  F-Droid builds the app itself, checks that its build equals the GitHub APK and ships that APK, so the
  two sources can update each other ("Reproducible build" below).
- No contact e-mail anywhere; **GitHub issues** are the contact: <https://github.com/Remph/urlaubsplaner/issues>.
  A private, non-profit app without a website probably needs no Impressum, but that is not legal advice.

## The release key (the maintainer's step, on his PC)

The key is the identity of the app for everyone who installs the GitHub APK. **Lose it and nobody
can update; the only way out is a new package name.** So:

1. Make it once, on the PC, with the JDK's `keytool` (Android Studio ships one in its `jbr\bin`
   folder). Choose strong passwords and write them into the password manager:

   ```
   keytool -genkeypair -v -keystore urlaubsplaner-release.jks -alias urlaubsplaner ^
     -keyalg RSA -keysize 4096 -validity 10000
   ```

   (`^` continues a line in the Windows command prompt, use `\` on Linux and macOS.)
2. Keep the `.jks` file **outside the repo folder** and make a backup copy somewhere else (a second
   disk or the password manager's file store). It is never committed and never goes to the cloud;
   `*.jks`, `*.keystore` and `keystore.properties` are in `.gitignore`.
3. Write down the certificate fingerprint, it is public and later needed to register the app with
   Google (below) and to check a downloaded APK:

   ```
   keytool -list -v -keystore urlaubsplaner-release.jks -alias urlaubsplaner
   ```

   SHA-256 fingerprint of the release key (made 2026-10-26, alias `urlaubsplaner`):

   ```
   03:6E:CB:17:E5:38:A1:CA:BF:12:91:39:6E:75:7D:F1:47:6B:8C:44:0D:87:29:28:E2:B6:E7:AB:D2:03:F1:68
   ```

## Building the signed APK (on the PC)

The build reads the key from environment variables or from an untracked `keystore.properties` in
the repo root (never both needed):

```
# keystore.properties (not in git)
storeFile=C:/Users/<you>/keys/urlaubsplaner-release.jks
storePassword=...
keyAlias=urlaubsplaner
keyPassword=...
```

Write the path with forward slashes, as above: in a `.properties` file a backslash is an escape
character and `C:\Users\...` is silently mangled.

The environment variables are `URLAUBSPLANER_STORE_FILE`, `URLAUBSPLANER_STORE_PASSWORD`,
`URLAUBSPLANER_KEY_ALIAS` and `URLAUBSPLANER_KEY_PASSWORD`. A relative `storeFile` counts from the
repo root. If only some of the four are given the build stops with a message; if none is given
`assembleRelease` makes an **unsigned** APK, which is what F-Droid and the cloud get.

```
./gradlew assembleRelease
```

The signed APK is `app/build/outputs/apk/release/app-release.apk` (the unsigned one is
`app-release-unsigned.apk`). Check the signature and the key before sending it anywhere:

```
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

(`apksigner` is in the Android SDK's `build-tools` folder.) The SHA-256 line must be the
fingerprint written down above. Do not put the APK in git (`*.apk` is ignored).

### R8 (code shrinking) is on

Since 1.0.0 the release build runs R8 (`isMinifyEnabled`, `isShrinkResources`, the default optimize
rules and `app/proguard-rules.pro`). Debug builds stay unshrunk. Numbers (cloud, 2026-11-16): the
release APK is about 5.0 MB instead of 30.5 MB; the build has no missing-class warnings.

What was checked without a device (2026-11-16): the libraries bring their own keep rules (Room's
`RoomDatabase` constructors, WorkManager's workers, Glance's `ActionCallback`s and protobuf, lifecycle
and DataStore); every class the merged manifest names (activities, both widget receivers, Glance's
and WorkManager's services and receivers, `FileProvider`) is in the shrunk dex under its own name;
the app has no reflection of its own (no `Class.forName`, no `@Serializable` classes: the backup
reads and writes a `JsonElement` tree, resources are not looked up by name). That was not enough:
the first emulator run (2026-11-17, update over 0.11.1) left both widgets on the loading spinner,
because WorkManager makes its `InputMerger` with `Class.newInstance()` and R8 removed the
no-argument constructor that WorkManager's own rule does not keep. `app/proguard-rules.pro` now has
that one rule, and `-keepattributes SourceFile,LineNumberTable` with `-renamesourcefileattribute
SourceFile` for line numbers in stack traces. A library's missing rule shows only at run time, so
the test below is what counts, not this static check.

A second look at the libraries' sources (2026-11-17, every `Class.forName` and `newInstance` in
WorkManager 2.7.1, Room, lifecycle, savedstate, startup, AppCompat, activity, core, window and
DataStore) found no further gap: Room's `_Impl` classes, WorkManager's workers, the `androidx.startup`
initializers and the ViewModel constructors are covered by the libraries' own rules, the app's
ViewModels are made by a lambda, and the rest reflects on Android's own classes or on classes the app
does not have (the GCM scheduler, multi-process WorkManager, activity embedding). Read the sources
again when a library is added or updated. A kept class does not keep its constructor: check a
constructor with `dexdump -d classes.dex` (in the SDK's `build-tools`) on the unzipped release APK.

Why the instrumented tests stay on the debug build: they are in-process tests that call the app's
classes by name (`VacationCalculator`, `SchoolHolidayAsset`, `FormatsKt`, ...) and Compose's test
library reaches into Compose's runtime internals. R8 removes or renames both, so the test APK would
fail with `NoClassDefFoundError`; keeping them would mean keeping nearly everything and testing a
build that is no longer the shrunk one (tried 2026-11-16 with a second build type, thrown away).
The shrunk APK is tested from the outside instead, as below.

**Test of a shrunk APK** (on the PC, after every change to the rules, to a dependency or to R8
itself; the maintainer's signing key from `keystore.properties` makes `./gradlew assembleRelease`
installable). On both emulators (API 30 and 37) and, with the maintainer's OK, the phone:

1. Install over the previous release (0.11.1) with data and a placed widget, update with
   `adb install -r`: the data is still there, the widget is redrawn.
2. First start, choose a Land, enter the entitlement, mark days (tap and drag), bridge days,
   year and month view, the language (Deutsch, English, system).
3. Widget, small and big: place both, change the colour twice, mark a day (the widget follows),
   rotate the phone. Midnight: set the phone's clock to 23:59 (switch off automatic time), the
   widget shows the new day within a few minutes (the alarm of `MidnightAlarm`); do it again
   after a reboot (the first widget update or the boot broadcast sets the alarm again), and after
   changing the time zone (the date of the widget follows the new zone).
4. Backup: export a file, delete some days, import the file, check the days and the widget.
5. Calendar export (ICS): save the file, "In Kalender öffnen".
6. Einstellungen > Über die App: the three licence texts open, the credits are there.
7. Tablet profile (smallest width 600 dp): rotate.
8. `adb logcat` during all of it, filtered on the app's process: no `FATAL EXCEPTION`, no
   `ClassNotFoundException`, `NoClassDefFoundError`, `NoSuchMethodException`,
   `NoSuchFieldException` or `Resources$NotFoundException` (the last one is what the resource
   shrinker causes when it drops something that is looked up at run time).

**Reading a crash from a shrunk build.** A stack trace shows short names (`a.b.c`). Save the
`app/build/outputs/mapping/release/mapping.txt` of every released APK (it is not in git: it is
large, about 45 MB; a rebuild of the tag normally gives the same file, but do not rely on it), then

```
retrace mapping.txt trace.txt
```

(`retrace` is in the Android SDK's `cmdline-tools/latest/bin`.)

## Before a release: test on the phone

The standard check (`./gradlew lint test assembleDebug spotlessCheck`) is not enough for a release;
the instrumented tests (`connectedDebugAndroidTest`, on both emulators, not the phone) and the widget cannot run in the cloud. Install the signed
release APK on the phone (the debug build has its own application ID `de.remph.urlaubsplaner.debug`, so it can stay installed next to it) and walk through: first
start, choose a Land, enter the entitlement, mark days, bridge days, widget (small and big),
backup export and import, calendar export, German and English, dark mode. The release APK is
shrunk by R8: "Test of a shrunk APK" above is the full list.

## Integration branch (bigger releases)

Patches and small rounds go straight into `main`. A release with several features collects them on
`release/<version>`, made from `main`. It is treated like `main`:

- Nobody pushes to it directly. Every feature branch starts from it, and its PR has
  `release/<version>` as the base (GitHub suggests `main`: change it).
- PRs are merged with merge commits only. To bring it up to date in a feature branch, merge it in.
- Fixes for the released version still go into `main`. After each one a sync PR merges `main` into
  `release/<version>`; it needs a review only for conflicts solved by hand.
- No Room schema or backup format change on `main` while the branch is open: both branches would
  claim the same version number.
- `versionCode` and `versionName` stay as `main` has them until the release PR into the branch.
- When everything is in and tested, a PR merges `release/<version>` into `main` with a merge commit.
  The tag comes after that, on this merge commit. The branch is not used again.

## Making a release (checklist)

1. A PR on its own branch (as always) that sets `versionCode` and `versionName` in
   `app/build.gradle.kts`, adds `fastlane/metadata/android/de-DE/changelogs/<versionCode>.txt` and
   the same for `en-US` (at most 500 characters), and updates the screenshots and the school holiday
   file if they changed. The maintainer merges it after the review.
2. Build the signed APK on the PC from that merge commit, without local changes (F-Droid's build has to
   match it, "Reproducible build" below), and test it (above, including "Test of a shrunk APK"). Keep
   `app/build/outputs/mapping/release/mapping.txt` of exactly that build, named after the version
   (for example `mapping-1.0.0.txt`), outside git: without it a crash report from a user cannot be
   read.
3. Tag the merge commit **`v<versionName>`**, for example `v0.9.0`, and push the tag. F-Droid
   builds from tags: the tag must be on the commit that has that `versionCode`.
4. A **GitHub release** with the signed APK attached, only when the maintainer asks. Name the file
   `urlaubsplaner-<versionName>.apk`: F-Droid fetches it under this name. Put the changelog text and
   the SHA-256 of the APK in the notes.
5. F-Droid notices the new tag by itself once the app is in (`AutoUpdateMode: Version`,
   `UpdateCheckMode: Tags`), usually within a few days.

## F-Droid (the maintainer's step: the merge request)

Official sources, read on 2026-12-29 from F-Droid's own GitLab repositories (`fdroid/fdroiddata`:
`CONTRIBUTING.md`, `templates/`, merge request template; `fdroid/fdroid-website`: Inclusion Policy,
Quick Start Guide, Reproducible Builds; `fdroid/fdroidserver`). `f-droid.org` itself is not reachable
from the cloud, `gitlab.com` is.

**What is ready in this repo** (`fastlane/metadata/android/`): `de-DE` and `en-US` with `title.txt`,
`short_description.txt` (under 80 characters, no trailing dot), `full_description.txt`,
`changelogs/<versionCode>.txt` (900, 901, 902, 1000, 1001, 1100, 1101, 10000, 10001, 10002, 10003, 10004), `images/icon.png` (512 px) and four screenshots in `images/phoneScreenshots/`.
F-Droid requires `en-US`; `de-DE` is extra. Descriptions use only the HTML tags F-Droid allows.

**What F-Droid checks**: free licence (GPL-3.0-or-later), only free dependencies and tools (no Google Play
Services: the dependency audit in the about screen thread found only Apache-2.0 and BSD-3), no
tracking or ads (the app has no INTERNET permission), tag per release, and that the app builds from
source with their tools. The school holiday data is ODbL and sits in its own directory with the
licence text, its credit is in the about screen.

**The logo on the about page is not free artwork** (`app/src/main/assets/logo/LICENSE.txt`: only
unchanged, with the unchanged app). F-Droid marks artwork whose licence forbids changes as "Non-Free
Assets" (its Anti-Features page, read on 2026-12-26), so the draft below names that itself. The app
can still be listed, with that label on its F-Droid page.

**The "6 months in public" rule: earliest 2027-04-25.** The Inclusion Policy asks that an app "has been
actively developed for at least 6 months in public". It said 3 months until 2026-12-10. The exceptions
are proven users, an author who already maintains apps on F-Droid, and apps for an event; none fits
this app today. The repo was created on 2026-10-25. The merge request template makes the author tick
this rule. Read the policy again before sending: it changed twice in December 2026.

**Checked with F-Droid's own tools (2026-12-29, `fdroidserver` from its `master`, tag `v1.0.3`)**:

- `fdroid lint` has no complaint about the draft below, and `fdroid checkupdates` finds the tags.
- F-Droid's scanner finds 0 problems in the source and 0 in the release APK. It ran with the
  signature list that ships with `fdroidserver`, not with the newest one from the web.
- `assembleRelease` builds on Linux with JDK 21, the default JDK of F-Droid's build server (Debian
  Trixie). Gradle 9.8.2 is in F-Droid's list of known Gradle versions, and the build server lets Gradle
  install newer SDK platforms such as 37. Not run: the pipeline of a `fdroiddata` fork, which needs a
  GitLab account.

**Reproducible build.** The merge request template asks for it: F-Droid then builds the app, checks
that its build equals the APK of the GitHub release, and ships that APK with the maintainer's own
signature. The maintainer chose this on 2026-12-29. The first version on F-Droid settles it: changing the
key later means a reinstall for everybody.

- Compared on 2026-12-29: the APK of 1.0.3 built on Windows and a Linux build of the same tag have the same
  1367 files. 1361 are identical, code, resources and baseline profile included. The other six are text
  files (licences and school holiday data) that Git had checked out with Windows line ends. With
  these line ends put into the Linux build, F-Droid's own check (`verify_apks`) accepts it.
- `.gitattributes` therefore keeps the text files that go into the APK on LF. A clone made before that
  rule keeps its old files after a pull, and a plain `git checkout` skips them as unchanged. Refresh
  them once from the repo root, with no uncommitted changes in these two folders (they would be lost):

  ```
  git rm -r -q --cached data/school-holidays app/src/main/assets
  git checkout HEAD -- data/school-holidays app/src/main/assets
  ```

  Only files that are in Git are written again; untracked and ignored files stay as they are.
  `git ls-files --eol data/school-holidays app/src/main/assets` must not show `w/crlf`.
- 1.0.3 and older stay different, so the first version on F-Droid has to be a newer one.
- What it asks of each release: build the APK from the tagged commit without local changes (the commit
  is written into the APK) and publish the GitHub release under the file name used so far. If the two
  builds differ, F-Droid leaves that version out.
- Let Gradle sign the APK, as now: F-Droid's check accepts the signature of 1.0.3. Its Reproducible
  Builds page warns that APKs signed by hand with `apksigner` from build-tools 35 or newer fail.

**Steps:**

1. Make an account on <https://gitlab.com> and fork <https://gitlab.com/fdroid/fdroiddata>.
2. Optional but recommended for a first app: open a request for packaging at
   <https://gitlab.com/fdroid/rfp/-/issues> (fill in the template).
3. In the fork, new branch `de.remph.urlaubsplaner` (never commit to the fork's `master`), add
   `metadata/de.remph.urlaubsplaner.yml` (draft below), commit.
4. Check the pipeline of the fork (CI/CD menu) is green; fix what it reports. If GitLab asks for a
   phone number or a credit card to run it, enter nothing and say so in the merge request (their
   template says the same).
5. Open the merge request into `fdroid/fdroiddata`, title "New app: Urlaubsplaner", fill in the
   template (what the app does with screenshots, why it exists and what it does better than similar apps
   on F-Droid, the checklist), one app per merge request. Similar apps there: DeuFeiTage (German public
   holidays) and Vacation Days (days off, no German holidays or Länder).
6. Answer the reviewers' questions. Do not rebase unless there is a conflict.

**Draft of `metadata/de.remph.urlaubsplaner.yml`** (passes `fdroid lint`, 2026-12-29):

```yaml
AntiFeatures:
  NonFreeAssets:
    en-US: The logo on the about page may only be passed on unchanged.
Categories:
  - Calendar & Agenda
License: GPL-3.0-or-later
AuthorName: Remph
SourceCode: https://github.com/Remph/urlaubsplaner
IssueTracker: https://github.com/Remph/urlaubsplaner/issues
Changelog: https://github.com/Remph/urlaubsplaner/releases

AutoName: Urlaubsplaner

RepoType: git
Repo: https://github.com/Remph/urlaubsplaner.git
Binaries: https://github.com/Remph/urlaubsplaner/releases/download/v%v/urlaubsplaner-%v.apk

Builds:
  - versionName: 1.0.4
    versionCode: 10004
    commit: <full hash of the commit tagged v1.0.4>
    subdir: app
    gradle:
      - yes

AllowedAPKSigningKeys: 036ecb17e538a1cabf1291396e757df1476b8c440d872928e2b6e7abd203f168

AutoUpdateMode: Version
UpdateCheckMode: Tags
CurrentVersion: 1.0.4
CurrentVersionCode: 10004
```

Put in the newest version at the time of the merge request; `commit` is the full hash of the tagged
commit, not the tag name. `Binaries` and `AllowedAPKSigningKeys` (the fingerprint of the release key)
make F-Droid compare its build and ship the GitHub APK. `fdroid rewritemeta` breaks these two lines
its own way: run it, or take its version from the fork's pipeline.

`AuthorName` is public: the maintainer chose the GitHub name Remph (2026-10-26). `License` is
`GPL-3.0-or-later`: the maintainer chose "or later" on 2026-11-16, and every source file carries the
SPDX line (`gradle/license-header.txt`), so the three places (`LICENSE` and file headers, about
screen and README, this metadata) say the same. If the build fails, the pipeline log says why; fix it
in the repo and make a new patch version, or add a `prebuild` line.

**May come up in the review:** the template asks for "contact info of the author" next to the issue
tracker; the app has only GitHub issues. There is also an open proposal, not decided on 2026-12-29, for
a label on apps that are largely written by an AI (`fdroid/admin` issue 710).

## Google developer verification (open decision)

Decided "decide later" (the maintainer, 2026-10-26): **not registered now.** Facts from Google's own pages
(developer.android.com, checked 2026-10-26):

- Enforcement began on 30 September 2026 in Brazil, Indonesia, Singapore and Thailand for
  participating stores, and is to reach apps on certified Android phones worldwide in **2027**.
- Apps from F-Droid or installed by hand (sideloaded) are not affected before that date.
- A full developer account costs 25 US dollars and needs a government ID. A "limited distribution"
  account is free and allows up to 20 devices (enough for the maintainer's own phone).
- There is a route for open-source apps: register the package name `de.remph.urlaubsplaner` with the
  signing key's SHA-256. A repository that re-signs with its own key needs its fingerprint added too.

**Checked again 2026-11-17 (before the 1.0.0 tag)**, on developer.android.com (landing page, FAQ,
limited-distribution and open-source-registration guides); nothing that changes the plan:

- Dates unchanged: protections began on 30 September 2026 for installs from the participating stores
  (Play, Galaxy Store, HONOR, OPPO, vivo, Xiaomi GetApps, Palm Store) in Brazil, Indonesia, Singapore
  and Thailand; "verification capability will be expanded globally for all apps on certified Android
  devices in 2027". No page names Germany or the EU, and no date for them.
- FAQ answer, last updated 2026-07-15: if you distribute through other stores or users sideload the
  app, "these new verification requirements won't apply to your app yet". ADB installs are exempt. The
  limited-distribution page words the 30 September date more broadly ("package names not registered by
  this date will no longer be installable ... in those regions"); the FAQ's store-only wording is the one
  that says who is affected.
- Accounts as before: full distribution $25 and an ID (the fee is waived for those who qualify for
  limited distribution); limited distribution is free, no ID, Google account with 2-step verification
  and a payments profile, now available. Its device cap is still 20 on the FAQ, guides table and
  landing page, and 50 on the limited-distribution page.
- Unverified apps can still be installed with the advanced flow (developer mode, one-day wait, then
  biometrics or PIN) or ADB; updates of an unregistered app fail when the flow is off.
- Open-source route unchanged: register the package name and the signing key's SHA-256 in the Android
  Developer Console (verified account needed), `adi-registration.properties` in `assets`; optional
  ("you don't have to register your app in order to continue distributing them on open-source repositories").

So 1.0.0 on GitHub (sideloaded APK) is not affected yet and needs no registration.

**Google's announcement of 2026-11-19** ("Expanding Android developer verification in 2027",
developer.android.com/blog, read again 2026-12-22):

- The worldwide rollout begins in **January 2027** with seven distributors: Google Play, Galaxy Store,
  Honor, Oppo, Xiaomi, Transsion and Vivo.
- After that it will "gradually expand to all countries to cover all installation sources on certified
  Android devices over several months". So the APK from GitHub and apps from F-Droid are affected at
  some point in 2027, not in January. No date for that step, and none for Germany or the EU.
- The free limited distribution account now allows 50 devices instead of 20.
- An app that is not registered can still be installed with the advanced flow or ADB.

**Read again on 2026-12-29** (landing page, FAQ, open-source guide): still no date for installs outside
the seven distributors, none for Germany or the EU. The open-source guide says that a repository which
uses the developer's own signing key needs no second fingerprint, which is the case here.

**To do before Google names a date for installs outside the stores, and before the F-Droid merge
request:** read Google's pages again (the rules were still moving), then decide:
register the package name through the open-source route, take the limited distribution account, or
accept that the app may not install on some phones. This is the maintainer's decision, ask one question
with a recommendation.

## Store assets

- **512 px icon:** the launcher icon as `StoreIconTest` draws it. The test fails when the two differ
  and leaves the new picture in `app/build/store-icon/icon.png`; copy it into `images/` of both
  locales. The drawings and their licences are in `artwork/CREDITS.md`.
- **Screenshots:** four per language (overview, month, year, settings), 1080 x 2400, light, the
  app's own teal scheme, Nordrhein-Westfalen, sample data and a few marked days. They are real
  screenshots on the API 37 emulator: the sample data comes from
  a hand-made backup file, the emulator clock is set to 20 April 2026 and the status bar is in demo
  mode. Redo them on the emulator whenever screens change (the current ones are from 1.0.4); the file
  names `1.png` to `4.png` set the order.
- **README title picture** (`artwork/readme/`, per language, light and dark): shows the first three
  screenshots, so redo it together with them.
- **Texts:** `fastlane/metadata/android/<locale>/`. German first. A text that promises a feature
  must match the app: check the descriptions when a feature is added or removed.
