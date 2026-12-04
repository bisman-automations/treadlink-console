# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.4.0] - 2026-12-04

### Added

- Optional on-console control panel, off by default. When turned on, a small floating panel sits over the treadmill's own screen with speed, incline, start and stop controls, plus screen-off and volume. It presses the treadmill's own controls, so the treadmill's software still runs the motor and keeps its limits and safety stop; the console never drives the motor directly.
- Control uses [Shizuku](https://shizuku.rikka.app/) for shell-level taps without root, and the "draw over other apps" permission for the panel. You grant both once from the app.
- Calibration: from the "Calibrate controls" action in the TreadLink notification, the app captures the treadmill's screen and you tap each control once to record where the panel should tap.

### Safety

- Stop and pause always work. Speed and incline only work while the belt is already moving. Start takes a second confirming tap. The panel is draggable so it can sit clear of the controls it taps.

## [0.3.1] - 2026-12-01

### Fixed

- Reads speed and incline on consoles whose treadmill log gives the old and new value, like `Changed KPH from 1.6 kph to 0.0 kph`. Before, those lines were skipped, so the speed stayed at 0.

## [0.3.0] - 2026-12-01

### Changed

- Pairs with the renamed **Treadmill Mgmt** Home Assistant integration (3.0 and newer). Earlier versions of the integration can't pair with this version; an existing pairing keeps sending until you pair with Treadmill Mgmt.
- Screen text and documentation no longer name a treadmill brand.

## [0.2.0] - 2026-12-01

### Added

- Sends its version with each reading, so the iFIT Treadmill integration (2.1 and newer) can show when a newer TreadLink Console is available.

### Changed

- Built with Android Gradle plugin 9.5, Gradle 9.9 and Kotlin 2.4.

## [0.1.0] - 2026-12-01

### Added

- First release. Runs on the treadmill's console, follows iFIT's log for speed, incline, heart rate, power, cadence and resistance, and sends them to the iFIT Treadmill integration (2.0 and newer) in Home Assistant over your home network.
- Pairing: finds Home Assistant on the network (or takes its address) and pairs with the code Home Assistant shows.
- Starts by itself when the console boots.
- Read-only: never changes speed or incline, and never starts or stops the belt.

[0.4.0]: https://github.com/bisman-automations/treadlink-console/compare/v0.3.1...v0.4.0
[0.3.1]: https://github.com/bisman-automations/treadlink-console/compare/v0.3.0...v0.3.1
[0.3.0]: https://github.com/bisman-automations/treadlink-console/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/bisman-automations/treadlink-console/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/bisman-automations/treadlink-console/releases/tag/v0.1.0
