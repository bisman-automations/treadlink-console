# TreadLink Console: notes for Claude and other coding agents

Android app (Kotlin, package `com.bismanautomations.treadlink.console`)
that runs on a touchscreen treadmill's console, follows the treadmill
software's log, and posts the live values to the Treadmill Mgmt Home
Assistant integration (bisman-automations/ha-treadmill-mgmt, 3.0 and newer)
through a webhook. Read this
before changing anything.

## Layout

- `app/src/main/java/.../console/`
  - Plain Kotlin, unit tested on the JVM: `LogParser` (log line ->
    `Reading`), `LogFinder` (which log is current), `LogTailer` (follows a
    file, read-only), `ConsoleState` (latest values, webhook JSON),
    `SendPolicy` (when to post), `HaProtocol` (request bodies, response
    meaning, address and code tidying).
  - Android: `TreadLinkService` (foreground service, worker thread,
    500 ms loop), `HaClient` (HttpURLConnection), `HaDiscovery` (NsdManager,
    `_home-assistant._tcp`), `Settings` (SharedPreferences), `Status`,
    `BootReceiver`, `MainActivity` (plain `Activity` and XML views, no
    AppCompat or Compose).
- `app/src/test/`: JUnit 4. `resources/vectors.json` holds log lines and
  the reading each should give (`expected` null for none). It started as
  the retired Python library's vectors and is now maintained
  here: add a vector with every parser change.
- `.github/workflows/ci.yml` (tests, lint, debug APK) and
  `draft-release.yml` (signed APK on a draft release).

## Conventions

- Never write to the treadmill software's files, and never talk to the motor
  controller or the serial/USB motor board directly. The app does not drive the
  motor.
- Control (optional, off by default) is an on-console floating panel
  (`OverlayController`) that presses the treadmill's own on-screen controls with
  calibrated taps run through Shizuku. The treadmill's own software still runs the
  motor and keeps every limit and the safety stop. Enforce the safety policy in
  `ControlPolicy` (stop/pause always; speed/incline only while the belt moves;
  start needs a confirming tap) and keep it covered by tests. Reading stays the
  default and must work with control off and with no Shizuku. There is no network
  control path on the console: nothing drives the belt from off-device.
- The contract with ha-treadmill-mgmt: the webhook JSON keys (`speed_kph`,
  `incline_percent`, `heart_rate`, `watts`, `cadence_rpm`, `resistance`),
  pairing (`POST /api/webhook/treadmill_mgmt_pair` with `{code, console_id, name}` ->
  `{webhook_id}`; 404 wrong code, 429 too many) and `{"ok": true}` from the
  treadmill's webhook, plus `app_version` on every reading (update
  entity). Change it only together with ha-treadmill-mgmt.
- Control is on-console only (the floating panel). It needs Shizuku (`dev.rikka.shizuku`),
  the `SYSTEM_ALERT_WINDOW` permission, and calibrated tap targets in `Settings`.
  The device must be reachable by ADB to start Shizuku; root is not used, and is
  not available on the target console (patched exploit, no USB for BROM).
- Every parser change comes with a new vector in `vectors.json`.
- minSdk 23: consoles run old Android, but Shizuku's provider requires 23+.
  Guard newer APIs with `Build.VERSION.SDK_INT` checks; lint's NewApi check is
  fatal.
- No dependencies beyond `androidx.core` and `dev.rikka.shizuku:api`/`:provider`
  (for the control feature) without a good reason; the APK is sideloaded onto
  small, old tablets.
- No treadmill or fitness-platform brand names in names, UI text, docs or
  comments; say "the treadmill's own software". File paths and package
  names the app must read (in `LogFinder`) are the only exception.
- Never commit signing keys or passwords. Release signing comes only from
  Actions secrets (see README, Releases).
- Never put personal details in the repo (addresses, device identifiers,
  real URLs of anyone's Home Assistant). Use placeholders.

## Releases and commits

- The version is `treadlink.versionName` in `gradle.properties`; bump
  `treadlink.versionCode` by one in the same commit. Semantic versioning.
- Every push to `main` ships as a release. In that same commit, named
  `Release X.Y.Z`, bump the version and write the notes directly under a new
  `## [X.Y.Z] - YYYY-MM-DD` heading in `CHANGELOG.md` (Keep a Changelog),
  with the compare link at the bottom. No `## [Unreleased]` section.
- Ask Donavan before every push. Push fast-forward only: never force-push,
  rebase or amend anything already pushed.
- Pushing to `main` refreshes the draft `vX.Y.Z`. **Donavan publishes the
  draft himself.** Never create or push tags, publish releases, or edit
  published releases.
- Author commits as `Donavan Becker <donavan.becker@icloud.com>`. Credit an
  AI assistant with a `Co-Authored-By:` trailer if you like, never as the
  author. Subject lines are plain and imperative; no `fix:`/`feat:`
  prefixes.
- Commit and push only when asked.
