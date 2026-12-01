# TreadLink Console

[![CI](https://github.com/bisman-automations/treadlink-console/actions/workflows/ci.yml/badge.svg)](https://github.com/bisman-automations/treadlink-console/actions/workflows/ci.yml)
[![GitHub Release](https://img.shields.io/github/v/release/bisman-automations/treadlink-console)](https://github.com/bisman-automations/treadlink-console/releases)
[![License](https://img.shields.io/github/license/bisman-automations/treadlink-console)](LICENSE)

An Android app for the console of iFIT touchscreen treadmills (ProForm,
NordicTrack). It follows iFIT's own log for the live speed, incline, heart
rate and so on, and sends them straight to Home Assistant on your network,
for the [iFIT Treadmill integration](https://github.com/bisman-automations/ha-ifit)
(2.0 and newer). No cloud, no iFIT account, nothing else on the network.

**Read-only by design.** The app reads iFIT's log and nothing else. It never
changes speed or incline, and never starts or stops the belt.

## Requirements

- An iFIT touchscreen treadmill whose console you can install apps on over
  ADB (privileged mode).
- Home Assistant with the [iFIT Treadmill](https://github.com/bisman-automations/ha-ifit)
  integration 2.0 or newer, on the same network as the treadmill.
- A computer with [ADB](https://developer.android.com/tools/adb).

## Install

1. **Enable ADB on the console.** Enter iFIT's privileged mode and turn on
   USB or network debugging. The steps depend on the console and iFIT
   version; the [QZ Companion README](https://github.com/cagnulein/QZCompanionNordictrackTreadmill#readme)
   describes them for most models.
2. **Download** `treadlink-console-<version>.apk` from the
   [latest release](https://github.com/bisman-automations/treadlink-console/releases/latest).
3. **Install it and let it read iFIT's log.** With the console connected
   (`adb connect <console-ip>:5555` for network debugging):

   ```sh
   adb install -r treadlink-console-<version>.apk

   # Android 11 and newer: read access to shared storage
   adb shell appops set com.bismanautomations.treadlink.console MANAGE_EXTERNAL_STORAGE allow
   # Android 10 and older
   adb shell pm grant com.bismanautomations.treadlink.console android.permission.READ_EXTERNAL_STORAGE

   # Keep it running when the console idles
   adb shell dumpsys deviceidle whitelist +com.bismanautomations.treadlink.console

   # Open it
   adb shell am start -n com.bismanautomations.treadlink.console/.MainActivity
   ```

4. **Pair.** In Home Assistant, go to **Settings > Devices & services > Add
   integration** and choose **iFIT Treadmill**. It shows a six-character
   code. On the console, TreadLink Console lists the Home Assistant it found
   on the network (or type its address, for example
   `http://homeassistant.local:8123`). Enter the code and select **Pair**.

That's it. The app starts by itself when the console boots, and Home
Assistant's **Connectivity** sensor shows whether the treadmill is sending.

iFIT software updates can remove sideloaded apps. If data stops after an
update, install the app again; it keeps its pairing only if it wasn't
removed, so you may need to pair again (Reconfigure in Home Assistant).

## What it sends

About once a second while something changes, and every 10 seconds
otherwise, the app posts the latest values as JSON to the treadmill's own
webhook in Home Assistant:

```json
{"speed_kph": 8.0, "incline_percent": 2.0, "heart_rate": 140.0}
```

Keys: `speed_kph`, `incline_percent`, `heart_rate`, `watts`, `cadence_rpm`,
`resistance`; only those the console has logged are included. Each post
also carries `app_version`, which the integration's TreadLink Console update
entity uses to tell you when a newer release is out. The webhook
address is private to the treadmill and only accepted from your home
network.

It reads the newest of iFIT's logs: `.valinorlogs/log.latest.txt` on
GlassOS consoles, or the newest `*_logs.txt` / `FitPro_*` file in
`.wolflogs` on older ones. When it starts on a log that hasn't changed for
two minutes, it reports the belt as stopped.

## Troubleshooting

- **"Can't read iFIT's log"**: run the `appops` / `pm grant` command above.
- **"iFIT log: not found yet"**: start a workout on the console; some
  consoles only create the log then.
- **"Home Assistant isn't waiting for a code"**: start adding iFIT Treadmill
  in Home Assistant first. Use Home Assistant's address on your home network,
  not a Home Assistant Cloud or reverse-proxy address.
- **"Home Assistant doesn't know this treadmill"**: it was deleted in Home
  Assistant. Select **Forget pairing** and pair again.

## Development

The log parser, log follower, send timing and Home Assistant protocol are
plain Kotlin with JVM unit tests. The parser's test vectors
(`app/src/test/resources/vectors.json`, log lines and the reading each one
gives) are maintained here; add a line whenever the parser learns a new
one.

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Needs JDK 17 and the Android SDK (Android Studio has both).

### Releases

Pushing to `main` runs **Draft release**: it builds the APK signed with the
release key and creates or refreshes the draft release for the version in
`gradle.properties`, with that version's CHANGELOG section as the notes. A
maintainer publishes the draft.

The release key lives only in the repository's Actions secrets. To create
one (once; keep a backup, since updates must be signed with the same key):

```sh
keytool -genkeypair -v -keystore release.jks -alias treadlink \
  -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 release.jks   # macOS: base64 -i release.jks
```

Then add the secrets `TREADLINK_KEYSTORE_BASE64` (the base64 output),
`TREADLINK_KEYSTORE_PASSWORD`, `TREADLINK_KEY_ALIAS` (`treadlink`) and
`TREADLINK_KEY_PASSWORD`.

## License

[GPL-3.0-or-later](LICENSE). The log markers it reads follow
[QZ Companion](https://github.com/cagnulein/QZCompanionNordictrackTreadmill)
by Roberto Viola (GPL-3.0); this project is not affiliated with or endorsed
by it. ProForm, NordicTrack and iFIT are trademarks of iFIT Inc.; this
project is not affiliated with or endorsed by them.
