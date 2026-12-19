# Workout Log CSV format

Workout Log exports two CSV files and accepts either one back as an import. Files are UTF-8 with
Windows line endings and a header row. Quote a field if it contains a comma, a quote or a
line break, and double any quotes inside it (standard CSV, the way Excel and Google Sheets
save it).

Columns can be in **any order** and header names are case-insensitive. Only `program`,
`workout` and `exercise` are required. Missing number columns are left blank.

## programs.csv: programs and their workouts

One row per **set**.

| Column | Example | Notes |
| --- | --- | --- |
| `program` | `Hypertrophy Block` | |
| `workout` | `Upper A` | |
| `exercise` | `Bench Press` | |
| `intensity_type` | `RIR` | `RIR` (default). From 0.6.0 programs are RIR only: a program row marked `RPE` is imported as RIR with its number left blank. Log rows keep `RPE` for workouts recorded that way |
| `straight_sets` | `yes` | yes/no, true/false, 1/0 |
| `set` | `1` | set number. Rows are sorted by it |
| `weight` | `185` | decimals allowed (`92.5`) |
| `reps` | `7` | |
| `rep_range` | `6-8` | free text |
| `intensity` | `2` | reps in reserve (RIR) |
| `days` | `Mon, Thu` | weekdays the workout is scheduled. Any spelling that starts with mo/tu/we/th/fr/sa/su |
| `weeks` | `3` | how many weeks the program runs (blank = no set length). Read from the first row of the program that has it |

**Import rules:** programs are matched by name (case-insensitive) and created if missing. A
workout that already exists in that program **has its exercises replaced** by the file's
(and its days, if the file has any). New workouts are added. A row with only
program, workout and exercise creates an exercise with one empty set.

## workout-log.csv: the workout log

One row per **set** of a logged workout. It has the same columns as above minus `straight_sets`
and `days`, plus:

| Column | Example | Notes |
| --- | --- | --- |
| `date` | `2026-12-15` | **required for log import**, year-month-day |
| `status` | `done` | `done` / `failed` / `none` (also ✓ ✕ yes x) |
| `note` | `belt on set 3` | that day's note for the exercise, on its first set row |

**Import rules:** a file that has a `date` column is treated as a log import. Rows are grouped
into workouts by date + program + workout. A group that's already in the log (same date,
program and workout) is skipped, so re-uploading the same file is safe. Rows with a badly
formatted date are ignored.

## Markdown exports

`programs.md` and `workout-log.md` show the same data as readable tables, for viewing on a
computer or pasting into notes. They're export-only.
