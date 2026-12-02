# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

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

[0.3.1]: https://github.com/bisman-automations/treadlink-console/compare/v0.3.0...v0.3.1
[0.3.0]: https://github.com/bisman-automations/treadlink-console/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/bisman-automations/treadlink-console/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/bisman-automations/treadlink-console/releases/tag/v0.1.0
