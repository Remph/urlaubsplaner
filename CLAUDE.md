# Urlaubsplaner (repo: urlaubsplaner): notes for Claude

Personal, non-profit Android app for planning the year's vacation in Germany: holidays, school
holidays, vacation balance and bridge days, status first. The maintainer's own phone, used on the go.
Local-first, no backend for the MVP. Gradle with `:core` and `:app`; the MVP is built and released
(1.0.0 on 2026-11-17, latest 1.0.3 on 2026-12-22). The plan and milestones are in `docs/plan.md`.

## Decided
- Android first; no web app for now. Distribution: F-Droid preferred, Google Play optional: no
  developer account for now, re-check Google's rules and fee on their own pages before that changes.
- Local-first; sync starts as a backup file chosen through the Android file picker.
- Holiday data: public holidays are computed by rules in `:core` (Easter rule plus Länder tables).
  Only school holidays come from a bundled, versioned yearly data file, built from an OpenHolidays
  export and cross-checked with KMK. No holiday API at runtime (works offline, reveals no region).
  Details and licence notes: `docs/data-sources.md`.
- MVP scope: Feiertage and Schulferien per Bundesland; vacation balance (annual entitlement, Resturlaub
  with a configurable expiry date, days taken and planned, half days); marking single days and showing
  Brückentage; year/month view with status first; ICS export; backup export/import; home screen widget.
- Not MVP, only when the maintainer asks: categories and trips, Austria and Switzerland, multi-person
  overlap, cloud sync.
- Stack: Kotlin, Jetpack Compose with Material 3, Room. minSdk 30 (Android 11), compileSdk and
  targetSdk 37; details in `docs/plan.md`.
- Licence of the app source: GPL-3.0-or-later (2026-11-16). Every source file starts with the two
  SPDX/copyright lines in `gradle/license-header.txt`; `spotlessApply` adds them to Kotlin files and
  `spotlessCheck` fails without them. Add them by hand to new `*.gradle.kts` and Python files.
- Remph's logo (`app/src/main/assets/logo/`): the author's own SVG files, never edited or converted,
  not GPL (own `LICENSE.txt` there). The app draws them as they are (`RemphLogo.kt`).
- Package name (application ID): `de.remph.urlaubsplaner`, permanent, do not change it. The app name
  (label) Urlaubsplaner is only a string resource, easy to change.

## Open decisions (ask the maintainer, don't assume)
- F-Droid: when to send the merge request; the draft of the metadata is in `docs/release.md`.
- Google's developer verification: register the app, take the free limited account, or neither.
  Facts with dates are in `docs/release.md`; read Google's pages again before asking.

## What to read
- `README.md`: what the app does and how to build it.
- `docs/`: `plan.md` (layout, build settings, milestones), `data-sources.md`, `release.md` (release
  steps, how an integration branch `release/<version>` works), `dev-setup.md`, `baseline-profile.md`.
- Check facts that change over time (store rules, data sources, API terms, Google's developer
  verification) with search and write the date next to what you found.

## Commands
Run from the repo root (JDK 17 or newer). All but the instrumented tests run in the cloud container.

- `./gradlew lint test assembleDebug spotlessCheck`: lint, unit tests, debug APK, format check.
  The standard check. `ApiLevelGuardTest` in `:core:test` fails when `:core` calls a `java.*` method
  that Android at minSdk (30) lacks, such as `LocalDate.datesUntil` (`:core` is plain JVM, so lint does
  not see these). It reads `api-versions.xml` from the Android SDK (`ANDROID_HOME` or `sdk.dir`) and is
  skipped with `-PcoreOnly`; prefer Kotlin stdlib over newer `java.*` calls.
- `./gradlew spotlessApply`: fix formatting (ktlint through Spotless).
- Robolectric runs offline (`app/build.gradle.kts`): its Android images (`android-all-instrumented`)
  are Gradle dependencies pinned in `gradle/libs.versions.toml`. Bump them together with Robolectric.
- `./gradlew :core:test --tests '*SomeTest'`: one class while working. Name the module: plain
  `test --tests` fails in a module that has no matching test.
- `./gradlew -PcoreOnly :core:test`: only the rules module, no Android SDK needed.
- `./gradlew assembleDebugAndroidTest`: compiles the instrumented tests (`app/src/androidTest`);
  works in the cloud. `./gradlew connectedDebugAndroidTest` runs them and needs an emulator: say "not
  run" in the PR, they run on the maintainer's PC during release prep. They empty the app's database and
  refuse to run on anything but an emulator (`docs/plan.md`, "Instrumented tests"). Names of test
  functions in backticks must not contain commas or dots (dex cannot represent them).
- On Windows one `:app` unit test is skipped on purpose (`assumeUnixPaths()`, see `docs/dev-setup.md`).

### Cloud containers and modules
- The environment's setup script `/mnt/project-files/ops/cloud-setup-script.sh` installs the Android SDK
  (platform 37.0, build-tools 37.0.0) into `/opt/android-sdk`; in a resumed thread without
  `$ANDROID_HOME` run it once by hand and `export ANDROID_HOME=/opt/android-sdk`.
- openholidaysapi.org, date.nager.at and www.kmk.org are reachable (2026-12-26). Probe a host with `curl`
  before relying on it. If one is blocked (`dl.google.com`: `$ANDROID_HOME/platforms` stays empty), tell
  the maintainer (Project settings > Cloud environment > Network access), don't work around it.
- Keep the app's rules (holidays, vacation balance, bridge days, ICS export, backup format) in
  the plain Kotlin/JVM module `:core` with no Android imports; it also builds without the SDK.
- `settings.gradle.kts` skips `:app` with `-PcoreOnly`; an Android plugin in the root build file would
  break that. Versions live in `gradle/libs.versions.toml`.

## Git
- Every change on its own `feature/<topic>` branch with a PR into `main`; the maintainer reviews and
  merges. `<topic>` names the change; a session that starts on a generated name (`project-thread-...`)
  creates a named branch before its first push. Commit names say what changed, never "WIP".
- Never commit or push to `main` or a `release/<version>` integration branch, never force-push, never
  rebase (merge the base in). Project cloud threads ignore the deny list and hooks in
  `.claude/settings.json`, and auto mode allows a push to `main`, so there this rule is the only guard.
- `git fetch origin main` before branching (a fresh clone's `origin/main` can be stale). After a merge,
  new work goes on a NEW branch and PR, also the fixes of a review that ended after the merge.
- PRs that touch the same files are stacked in merge order and merged with merge commits only.
- One thread pushes to a branch at a time: the review thread during the review, then the building thread.
- Never add two files whose names differ only in case (the maintainer builds on Windows), and never
  commit keystores, `local.properties`, tokens or Google service files.
- No tags or releases unless the maintainer asks. The repo has no deploy.
- The repo and its history are public: a pushed private word stays. Before each push, check the staged
  diff, commit messages, branch name and PR text (also screenshots, test data, file metadata) for private
  names, personal notes and real device or account details. The words to search for are in project memory,
  never in the repo. Commits carry a noreply address. If a private word was pushed, fix the file and write
  "squash-merge only" in the PR; if a secret was, stop and tell the maintainer, it has to be replaced.
- PRs and commits carry no links to Claude artifacts, threads or sessions: no visible "Requested by ...
  project thread" line, no session link in the PR footer, no `Claude-Session:` line in commits. The
  hidden attribution comment, "Generated with Claude Code" and `Co-Authored-By` stay.

## Checks
- GitHub runs the standard check on every pull request and on `main` (`.github/workflows/check.yml`, no
  secrets, no release build; Maven Central downloads go to Google's mirror through
  `gradle/ci-mirror.init.gradle.kts`, because Maven Central answers 429 to GitHub's runners now and then).
  A PR is ready only when that run is green on its last commit.
- A thread still runs the standard check itself before reporting ready and lists each command and the
  GitHub run with its result in the PR; say plainly which checks could not run and why. A review reads
  the GitHub run and runs the checks again. A docs-only PR says "no code, no checks".

## Reviews, by risk
- **Full review** in a new thread before the maintainer merges: logic and rules, data and migrations,
  security, scripts and config that touch a release, every UI change. When unsure, it is this one.
- **Checks only**, no review thread: test-only changes, dependency bumps that need no code change, CI
  config, docs and texts. The build thread names the class and the reason in the PR.
- A thread never reviews its own work: it reports "ready for review" and the coordinator starts one
  review thread per PR on the same branch. The review fixes what it judges worth fixing there without
  asking and asks the maintainer only about design choices, one question at a time.
- A small fix round (several small items) is one build thread, one branch, one PR and one review
  thread. Bigger features get a thread each.

## Skills
- Work done: `finish-feature`. Reviewing a PR: `branch-review`.
- UI: `ui-feature-design` for a feature or control inside the existing look (the usual case),
  `ui-design` for a new look, restyle or theme. Before a UI PR is reported ready, and in its review:
  `ui-checks`, plus `ui-animation-check` when something moves.
- The UI skills are written mostly for web. Here their checks run through Robolectric with native graphics
  (`LargeFontTest`, `WidgetSizesTest`) and an emulator: light, dark and pure black, German and English, a
  small screen, font size up to 200 %; for motion, step through a screen recording. What the system or a
  launcher draws (widget, shortcuts) needs a device. A UI PR has a "Not looked at" list.

## Code rules
- Design first and the maintainer's OK before building; no features beyond the agreed scope.
- Minimal UI, phone and touch first, nothing hover-only, touch targets of at least 48dp,
  TalkBack labels. A competing app felt cluttered to the maintainer: status first, few controls.
- German is the first language of the app and its texts, English second: every visible text is a
  string resource in both. Use everyday German words; ask when unsure.
- Every rule of the app (holiday dates, balance and carry-over expiry, half days, bridge days)
  gets a unit test. Use an injected clock, never `now()` in logic. Dates are `java.time` types.
- Verify each year's holiday data against official sources (KMK, Länder ministries).
- Room: a schema change needs a migration in `MIGRATIONS`, a migration test, a bumped
  `UrlaubsplanerDatabase.VERSION` and the exported schema (`app/schemas/`); the tests fail without them.
- Comments say only why the code is as it is, not what it does, for any later reader. No project
  history: no dates of decisions, no names of people, no milestone, step, option or mock-up labels, no
  PR, review, audit, finding or session references, no version labels ("since 1.4"). That lives in
  commits, PRs and notes. A bug a line guards against is told as the bug ("it used to fall to the top").
  Dates and versions that belong to the code stay (pinned versions, "checked on <date>" for a source,
  data snapshots, test data), and so do pointers to docs in the repo.
- Never edit a migration or a Room schema JSON that has run, comments included: they carry
  checksums and identity hashes, and an edit can break existing installs.
- Tests must pass on a CRLF checkout (Windows): split repo files with `lines()` or `\r?\n`, never on
  `\n` alone; the cloud (LF) does not show the mistake.
- Icons and drawings are made by people, never by AI. Source, artist and licence of each go into
  `artwork/CREDITS.md` and, where the licence asks for it, onto the about page.

## Dependencies
Well-known, maintained libraries may be added when they make development easier (name them in the
PR; ask the maintainer first only when unsure). No paid services, no premium features, nothing from Palantir
or tied in a major positive way to Peter Thiel. For F-Droid: no proprietary dependencies (no
Google Play Services, no tracking).
