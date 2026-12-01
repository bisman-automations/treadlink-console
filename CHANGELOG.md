# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.1.0] - 2026-12-01

### Added

- First release. Runs on the treadmill's console, follows iFIT's log for speed, incline, heart rate, power, cadence and resistance, and sends them to the iFIT Treadmill integration (2.0 and newer) in Home Assistant over your home network.
- Pairing: finds Home Assistant on the network (or takes its address) and pairs with the code Home Assistant shows.
- Starts by itself when the console boots.
- Read-only: never changes speed or incline, and never starts or stops the belt.

[0.1.0]: https://github.com/bisman-automations/treadlink-console/releases/tag/v0.1.0
