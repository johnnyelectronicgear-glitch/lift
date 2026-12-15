# Changelog

All notable changes to LIFT are recorded here, newest first.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and LIFT uses
[semantic versioning](https://semver.org/): MAJOR.MINOR.PATCH.

Each version's `versionName` and `versionCode` live in [`tool/lighttool.toml`](tool/lighttool.toml).
The Tool Manager refuses to install a lower `versionCode` than the one on the phone, so it
must go up by one with every build you install.

## [Unreleased]

### Added
- Human-friendly docs: this changelog, a LIFT README, and architecture, decision, release,
  install and CSV-format notes in [`docs/lift/`](docs/lift).

### Changed
- The build no longer runs for documentation-only changes.

## [0.2.0] - 2026-12-15 (versionCode 3)

Feedback from the first week on the phone: starting a workout was confusing.

### Added
- **Home screen built around "what's next".** It shows the workout in progress with
  **RESUME**, or the next workout from the active program with **START**.
- **Active program**, chosen from a program's pencil menu (the first program created is
  active by default).
- **Weekday schedule** per workout (pencil menu, then *Set days*). The home screen shows
  today's workout, or "Rest day · next up Thursday". Workouts without days fall back to
  rotating in order.
- **Quick workout**: a workout without a program, logged as "Quick workout".
- **Calendar view for the workout log**, with a dot under each day trained, alongside the
  existing list view (top-right button switches between them).
- **Version number in the header** ("LIFT 0.2.0").
- *Stop without logging* for a workout in progress.
- A `days` column in `programs.csv`, which round-trips through import.

### Changed
- The program list moved from the home screen to its own **Programs** screen.
- Marking a set done now starts that workout if nothing else is in progress.
- The APK now ships only 64-bit ARM native libraries: **26 MB to 11 MB**.

## [0.1.1] - 2026-12-15 (versionCode 2)

### Changed
- Built as a minified release APK, the same way Light's build server does: **83 MB to 26 MB**.

## [0.1.0] - 2026-12-15 (versionCode 1)

First version on the phone, rebuilt from the summer 2025 HTML mockup.

### Added
- Programs, then workouts, then exercises, then sets. Each set has weight, reps, a rep range, RPE or RIR, and
  a done / failed / not-done mark.
- Straight sets: every set copies set 1.
- Reorder, rename and delete for programs, workouts and exercises.
- *Finish workout* copies the workout into a dated log entry and clears the marks.
- Read-only log entries, with delete.
- Data saved on the phone as JSON.
- Tool Manager integration: **Export** (`programs.csv`, `workout-log.csv`, plus Markdown
  versions) and **Import** (upload a CSV in the same format).
- GitHub Actions workflow that builds the APK and publishes it as the `latest` release.

[Unreleased]: https://github.com/johnnyelectronicgear-glitch/lift/compare/8fa2b3e...main
[0.2.0]: https://github.com/johnnyelectronicgear-glitch/lift/compare/d634dd0...8fa2b3e
[0.1.1]: https://github.com/johnnyelectronicgear-glitch/lift/compare/0a2e479...d634dd0
[0.1.0]: https://github.com/johnnyelectronicgear-glitch/lift/commit/0a2e479
