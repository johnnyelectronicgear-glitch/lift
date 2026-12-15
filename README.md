# LIFT

A simple, offline workout logger for the **Light Phone III**.

LIFT runs as a Light "tool". You set up programs made of workouts, the workouts hold exercises
and sets, and the home screen tells you what's next. You log sets at the gym, then finish the
workout to save it to a log you can browse as a calendar or a list. Everything stays on the
phone. Programs and history can be exported to CSV or Markdown, and imported from CSV, through
Light's Tool Manager.

> **Status:** personal-use tool, under active development. It isn't in Light's public Tool
> Library yet. See [CHANGELOG.md](CHANGELOG.md) for what's in each version.

---

## Where things are

This repository is a **fork of Light's SDK** ([lightphone/light-sdk](https://github.com/lightphone/light-sdk)).
Light builds community tools from a fork like this, so the SDK sources stay here unchanged and
LIFT lives in the `tool/` module.

| Path | What it is |
| --- | --- |
| [`tool/src/main/kotlin/com/johnnyelectronicgear/lift/`](tool/src/main/kotlin/com/johnnyelectronicgear/lift) | **All of LIFT's code** |
| [`tool/src/test/kotlin/…/lift/`](tool/src/test/kotlin/com/johnnyelectronicgear/lift) | Unit tests (CSV import/export, next-up logic) |
| [`tool/lighttool.toml`](tool/lighttool.toml) | Tool id, name, **version**, permissions |
| [`.github/workflows/build-lift.yml`](.github/workflows/build-lift.yml) | Builds the APK on every push to `main` |
| [`CHANGELOG.md`](CHANGELOG.md) | What changed in each version |
| [`docs/lift/`](docs/lift) | LIFT's own docs: architecture, decisions, releasing, CSV format |
| [`LIGHT_SDK_README.md`](LIGHT_SDK_README.md), `sdk/`, `plugin/`, `docs/` … | Light's SDK, unchanged from upstream |

## Documentation

- [**Installing & updating on the phone**](docs/lift/INSTALLING.md): for the person using it.
- [**Architecture**](docs/lift/ARCHITECTURE.md): how the code is organized and how data flows.
- [**Decisions**](docs/lift/DECISIONS.md): why things are the way they are, one entry per choice.
- [**Releasing**](docs/lift/RELEASING.md): bumping the version, the build pipeline, syncing with Light's SDK.
- [**CSV format**](docs/lift/CSV_FORMAT.md): the export and import file format.

## Quick start for a developer

You don't need a phone to work on the code, but you do need one (or Light's emulator) to try it.

1. Install [Android Studio](https://developer.android.com/studio) and open this repository's root folder.
2. Pick the **`tool`** run configuration. Code is in the LIFT folder listed above.
3. Run the unit tests: `./gradlew :tool:testDebugUnitTest -DlightSdk.toolOnly=true`
4. Build an APK: `./gradlew :tool:assembleRelease -DlightSdk.toolOnly=true`
   (output in `tool/build/outputs/apk/release/`).
5. Or just push to `main`. GitHub Actions builds it and publishes the APK as the
   [`latest` release](../../releases/tag/latest).

Light restricts which Android APIs and libraries a tool may use (no `Context`, no reflection,
an allow-list of dependencies). The build fails with a clear message if you cross a line. See
[LIGHT_SDK_README.md](LIGHT_SDK_README.md).

## License

MIT, same as Light's SDK. See [LICENSE](LICENSE).
