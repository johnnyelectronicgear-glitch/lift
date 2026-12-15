# LIFT for Light Phone III

LIFT is a simple, offline workout logger built as a Light Phone III tool with the
[Light SDK](https://github.com/lightphone/light-sdk). This repository is a fork of the SDK; the
tool's code lives in [`tool/`](tool) (`tool/src/main/kotlin/com/johnnyelectronicgear/lift`).

## What it does

- **Home screen: what's next.** Mark one program as active (pencil menu → Make active program).
  Give its workouts weekdays (workout pencil menu → Set days) and the home screen shows today's
  workout, or the next scheduled one on rest days. Without days set, it loops through the
  workouts in order. **START** begins it; while it's going the home screen shows **RESUME**.
- **Quick workout** for a session without a program; it's logged as "Quick workout" (or whatever
  you rename it to).
- **Workout log** as a month calendar (a dot under each day you trained) or a list.
- **Programs → workouts → exercises → sets.** Each set has weight, reps, a rep range and an
  RPE or RIR value. Tap a set's mark to cycle it: `·` not done, `✓` done, `✕` failed.
- **Straight sets.** Turn it on for an exercise and every set copies set 1.
- **Finish a workout** to copy it into the workout log with a date. The done marks then reset
  for next time.
- **Export / import.** In the Tool Manager, LIFT offers `programs.csv`, `workout-log.csv` and
  Markdown versions of both. Upload a CSV in the same format to the Import folder and LIFT adds
  it the next time it opens.
- Everything stays on the phone. LIFT asks for no permissions and never uses the internet.

## Installing a build on your Light Phone III

Every push to `main` builds the app (a minified release build, the same kind Light's build server makes) and publishes it as the
[`latest` release](../../releases/tag/latest).

One-time setup:

1. Turn on developer mode for your LP3 in the [dashboard](https://dashboard.thelightphone.com)
   (Settings → Account → Developer Account). The phone needs LightOS 610 or newer.
2. Download [`light_debug_signing_key.txt`](docs/sideloading/light_debug_signing_key.txt)
   (the fingerprint of the SDK's development key, which signs these builds).
3. Plug the phone into your computer with USB, open **Settings → Developer → Tool Manager** on
   the phone, open the `.local` address it shows in your computer's browser and enter the
   pairing code.
4. In the Tool Manager, open **Developer → Developer Keys** and upload
   `light_debug_signing_key.txt`.

Each new version:

1. Download the `.apk` from the [`latest` release](../../releases/tag/latest).
2. Open the Tool Manager as above, go to **Developer → Upload Tools**, and upload the `.apk`.
3. LIFT appears in your Toolbox shortly after.

## CSV format

`programs.csv` columns: `program, workout, exercise, intensity_type, straight_sets, set, weight,
reps, rep_range, intensity, days` (days like `Mon, Thu`). `workout-log.csv` has `date` (yyyy-mm-dd) and `status`
(`none` / `done` / `failed`). Only `program`, `workout` and `exercise` are required, and column
order doesn't matter. Importing a workout that already exists replaces its exercises; logged
workouts already in the log (same date, program and workout) are skipped.
