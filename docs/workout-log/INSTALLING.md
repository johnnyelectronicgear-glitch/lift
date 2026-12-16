# Installing and updating Workout Log on a Light Phone III

## What you need

- A Light Phone III on **LightOS 610 or newer** (Settings → About).
- **Developer mode** on for the phone in the [Light dashboard](https://dashboard.thelightphone.com)
  (Settings → Account → Developer Account).
- A computer with a browser, and a USB cable.

## One-time setup: trust the signing key

1. Download [`light_debug_signing_key.txt`](../sideloading/light_debug_signing_key.txt).
2. Plug in the phone, then open **Settings → Developer → Tool Manager** on it. It shows a web
   address (like `http://lightphone-XXXX.local:54448`) and a pairing code that changes every
   30 seconds.
3. Open that address in your computer's browser and enter the current code.
4. Go to **Developer → Developer Keys** and upload the `.txt` file.

## Install or update

1. Download the newest `Workout-Log-X.Y.Z.apk` from the [`latest` release](../../../../releases/tag/latest).
2. Connect to the Tool Manager as above, go to **Developer → Upload Tools**, and upload the `.apk`.
3. After about a minute, Workout Log appears in the Toolbox. The version number is at the bottom of its Settings screen (gear icon on home).

**Updating keeps your data.** Just upload the new version over the old one. **Don't uninstall
first.** Uninstalling deletes Workout Log's programs and log. Export a backup first if you ever do need
to uninstall (see below).

## Moving from LIFT (versions before 0.5.0)

0.5.0 changed the tool id from `com.johnnyelectronicgear.lift` to
`com.johnnyelectronicgear.workoutlog`, so the phone treats it as a new tool. Move your data
across once:

1. In the Tool Manager, open the old tool (**LIFT** or **Workout Log** 0.4.x) and download
   `programs.csv` and `workout-log.csv` from its **Export** folder.
2. Uninstall the old tool, then install `Workout-Log-0.5.0.apk` (or newer) as above.
3. In the Tool Manager, open the new **Workout Log**, go to its **Import** folder and upload both
   CSVs. Open the tool on the phone; a message lists what was imported.
4. Open your program and tap **Make active program**. Program lengths come back from the CSV;
   the week count starts again with your next workout. A workout that was in progress is not
   carried over.

## Backups, export and import

In the Tool Manager's main screen, open **Workout Log**:

- **Export**: always-current `programs.csv`, `workout-log.csv`, `programs.md` and
  `workout-log.md`. Download them to keep a backup or to look at your training in a spreadsheet.
- **Import**: upload a CSV (same format as the exports, described in [CSV_FORMAT.md](CSV_FORMAT.md)).
  It's merged the next time you open Workout Log's home screen, and a message shows what was added.

To restore after a reinstall, import `programs.csv` and then `workout-log.csv`.
