# Releasing LIFT

## Checklist for a new version

1. **Bump the version** in *both* places (CI fails if they differ):
   - `tool/lighttool.toml`: `versionName = "X.Y.Z"` and `versionCode` + 1
   - `tool/src/main/kotlin/com/johnnyelectronicgear/lift/Version.kt`: `LIFT_VERSION = "X.Y.Z"`

   `versionCode` must always go up. The phone won't install a lower one over a higher one.
2. **Update [CHANGELOG.md](../../CHANGELOG.md).** Move items from *Unreleased* into a new
   `## [X.Y.Z] - date (versionCode N)` section and add the compare link at the bottom.
3. **Commit and push to `main`.**
4. **Wait for the build** under the repo's *Actions* tab (about 6 minutes). It runs the unit tests,
   builds the release APK and replaces the [`latest` release](../../../../releases/tag/latest)
   with `Workout-Log-X.Y.Z.apk` (`LIFT-X.Y.Z.apk` before 0.4.1).
5. **Point the changelog at the commit.** At the bottom of CHANGELOG.md, link the version to the
   compare view between the previous version's commit and this one. (Git tags like `vX.Y.Z`
   would be nicer. They haven't been used so far, so add them from a normal git setup if you
   like.)
6. **Install it on the phone.** See [INSTALLING.md](INSTALLING.md).

Choosing the number: PATCH for fixes, MINOR for new features, MAJOR if a change could lose
or reinterpret saved data.

## The build pipeline

`.github/workflows/build-lift.yml` runs on pushes to `main` that touch code (it skips pure
documentation changes) and can also be started by hand from the Actions tab
(*Run workflow*).

| Step | What it does |
| --- | --- |
| Check version numbers match | `lighttool.toml` against `Version.kt` |
| Unit tests | `./gradlew :tool:testDebugUnitTest -DlightSdk.toolOnly=true` |
| Build APK | `./gradlew :tool:assembleRelease -DlightSdk.toolOnly=true` |
| Publish | Deletes and recreates the `latest` pre-release with the renamed APK |

`-DlightSdk.toolOnly=true` tells the SDK's Gradle settings to configure only what `:tool`
needs. That's the same switch Light's build server uses.

## Pulling in a new Light SDK version

Light updates the SDK often. To bring those changes in:

```bash
git remote add upstream https://github.com/lightphone/light-sdk.git   # once
git fetch upstream
git merge upstream/main
```

Expect conflicts in the places LIFT changed: `README.md` (keep LIFT's version and copy any
new upstream README text into `LIGHT_SDK_README.md`), `tool/` (keep LIFT's files) and
`.github/workflows/` (keep only `build-lift.yml`; don't restore `release.yml`, which would try
to publish the SDK). Then push and check the build, because the SDK sometimes renames APIs or
tightens the allowed-API rules.

## Publishing to Light's Tool Library (later)

Not done yet. When it's time, see *Submitting Your Tool* in
[LIGHT_SDK_README.md](../../LIGHT_SDK_README.md). In short: Light dashboard → Settings →
Account → Developer Account → Manage Custom Tools → Submit New Tool, point it at this public
repo, add a screenshot, then *Submit build* with a git tag. Light builds and signs it from source.
Review [TOOL_GUIDELINES.md](../../TOOL_GUIDELINES.md) first. LIFT already meets the privacy and
offline expectations.
