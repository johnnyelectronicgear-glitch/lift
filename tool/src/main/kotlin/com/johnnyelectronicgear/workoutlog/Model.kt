package com.johnnyelectronicgear.workoutlog

import kotlinx.serialization.Serializable

/** Everything Workout Log stores on the phone, saved as one JSON file. */
@Serializable
data class AppData(
    val programs: List<Program> = emptyList(),
    /** completed workouts, newest date first */
    val log: List<LogEntry> = emptyList(),
    val nextId: Long = 1,
    /** the program the home screen suggests the next workout from */
    val activeProgramId: Long? = null,
    /** the workout currently being done, if any */
    val session: ActiveSession? = null,
    val settings: Settings = Settings(),
    /**
     * true once program exercises were switched to RIR only (0.6.0). RPE numbers in programs
     * were blanked then because they can't be converted; logged workouts keep theirs.
     */
    val rirOnly: Boolean = false,
)

/** switches in Settings (0.6.0) */
@Serializable
data class Settings(
    /** rest timer starts when a set is marked done */
    val restTimer: Boolean = true,
    /** buzz and bring the tool forward when rest is over */
    val restBuzz: Boolean = true,
    /** show warm-up sets for exercises that have them on */
    val warmups: Boolean = true,
    /** "Last time" only looks at the same program (off = any program with that exercise) */
    val lastTimeSameProgram: Boolean = false,
)

@Serializable
data class ActiveSession(
    val programId: Long,
    val workoutId: Long,
    /** yyyy-MM-dd */
    val startedOn: String,
)

@Serializable
data class Program(
    val id: Long,
    val name: String,
    val workouts: List<Workout> = emptyList(),
    /** true for the hidden program that holds quick workouts */
    val quick: Boolean = false,
    /** how many weeks the program runs; null = no set length */
    val weeks: Int? = null,
    /** yyyy-MM-dd of the first workout logged in this run of the program; null = not started */
    val startedOn: String? = null,
)

@Serializable
data class Workout(
    val id: Long,
    val name: String,
    val exercises: List<Exercise> = emptyList(),
    /** weekdays this workout is scheduled on, 1 = Monday ... 7 = Sunday */
    val days: List<Int> = emptyList(),
)

@Serializable
enum class IntensityType { RPE, RIR }

@Serializable
enum class SetStatus { NONE, DONE, FAILED }

@Serializable
data class Exercise(
    val id: Long,
    val name: String,
    /** RIR from 0.6.0 on; RPE only remains on workouts logged before then */
    val intensityType: IntensityType = IntensityType.RIR,
    /**
     * When on, a weight or reps entered on set 1 is copied down to the sets not yet marked
     * done/failed. Every set can still be edited on its own (0.4.3).
     */
    val straightSets: Boolean = false,
    val sets: List<WorkoutSet> = emptyList(),
    /** a note for today's session; saved with the logged workout, then cleared (0.4.3) */
    val note: String = "",
    /** rest after each set in seconds; null = 3:00 for compounds, 1:30 otherwise (0.6.0) */
    val restSeconds: Int? = null,
    /** warm-up sets on or off; null = on for compounds only (0.6.0) */
    val warmups: Boolean? = null,
    /** which of today's warm-up sets are ticked off, by position (0.6.0) */
    val warmupsDone: List<Int> = emptyList(),
)

@Serializable
data class WorkoutSet(
    val weight: Double? = null,
    val reps: Int? = null,
    val repRange: String = "",
    val intensity: Double? = null,
    val status: SetStatus = SetStatus.NONE,
)

@Serializable
data class LogEntry(
    val id: Long,
    /** yyyy-MM-dd */
    val date: String,
    val programName: String,
    val workoutName: String,
    val exercises: List<Exercise>,
    /** set for entries logged from 0.2.0 on; used to work out the next workout */
    val programId: Long? = null,
    val workoutId: Long? = null,
)

// ── helpers ──────────────────────────────────────────────────────────

fun SetStatus.next(): SetStatus = when (this) {
    SetStatus.NONE -> SetStatus.DONE
    SetStatus.DONE -> SetStatus.FAILED
    SetStatus.FAILED -> SetStatus.NONE
}

fun SetStatus.symbol(): String = when (this) {
    SetStatus.NONE -> "·"
    SetStatus.DONE -> "✓"
    SetStatus.FAILED -> "✕"
}

/** 185.0 -> "185", 92.5 -> "92.5" */
fun Double.trimmed(): String =
    if (this % 1.0 == 0.0) toLong().toString() else toString()

fun String.toNumberOrNull(): Double? = trim().replace(',', '.').toDoubleOrNull()

/** e.g. "185 × 7  (6-8)  RIR 2" */
fun WorkoutSet.describe(type: IntensityType): String = buildString {
    append(weight?.trimmed() ?: "–")
    append(" × ")
    append(reps?.toString() ?: "–")
    if (repRange.isNotBlank()) append("  ($repRange)")
    intensity?.let { append("  ${type.name} ${it.trimmed()}") }
}

fun Exercise.doneCount(): Int = sets.count { it.status == SetStatus.DONE }

fun Workout.setCount(): Int = exercises.sumOf { it.sets.size }

fun Workout.doneCount(): Int = exercises.sumOf { it.doneCount() }

fun LogEntry.setCount(): Int = exercises.sumOf { it.sets.size }

fun LogEntry.doneCount(): Int = exercises.sumOf { it.doneCount() }

fun plural(n: Int, word: String) = "$n $word${if (n == 1) "" else "s"}"

/**
 * Straight sets: copies set 1's weight and/or reps to the later sets that aren't marked done
 * or failed yet. Range and RPE/RIR are never copied, and finished sets keep their numbers.
 */
fun Exercise.copiedDownFromFirstSet(weight: Boolean = true, reps: Boolean = true): Exercise {
    if (!straightSets || sets.size < 2) return this
    val first = sets.first()
    return copy(
        sets = sets.mapIndexed { i, s ->
            if (i == 0 || s.status != SetStatus.NONE) s
            else s.copy(
                weight = if (weight) first.weight else s.weight,
                reps = if (reps) first.reps else s.reps,
            )
        },
    )
}

/** blanks weight, reps, RPE/RIR, marks and today's note; keeps the number of sets and ranges */
fun Exercise.cleared(): Exercise = copy(
    sets = sets.map { WorkoutSet(repRange = it.repRange) },
    note = "",
    warmupsDone = emptyList(),
)

/**
 * The most recent logged session of an exercise with this name: from any program, or only from
 * [program] when Settings says "this program only" (0.6.0).
 */
fun AppData.lastTime(exerciseName: String, program: Program? = null): Pair<LogEntry, Exercise>? {
    val name = exerciseName.trim()
    if (name.isEmpty()) return null
    val sameProgramOnly = settings.lastTimeSameProgram && program != null && !program.quick
    for (entry in log) {
        if (sameProgramOnly && !entry.isFrom(program!!)) continue
        val ex = entry.exercises.firstOrNull { it.name.trim().equals(name, ignoreCase = true) } ?: continue
        return entry to ex
    }
    return null
}

/** programs the person made, without the hidden quick-workout holder */
val AppData.visiblePrograms: List<Program> get() = programs.filterNot { it.quick }

val AppData.activeProgram: Program?
    get() = programs.find { it.id == activeProgramId && !it.quick }

/** what the home screen suggests doing next */
data class NextUp(val workout: Workout, val whenLabel: String)

/**
 * The workout to suggest from [program] on [today].
 *
 * If any workout has weekdays set, this follows the schedule: today's workout (unless it's
 * already logged today), otherwise the next scheduled day. Without a schedule it loops through
 * the workouts in order, after the last one logged.
 */
fun AppData.nextUp(program: Program, today: java.time.LocalDate): NextUp? {
    if (program.workouts.isEmpty()) return null
    val scheduled = program.workouts.filter { it.days.isNotEmpty() }
    if (scheduled.isNotEmpty()) {
        for (offset in 0..7) {
            val day = today.plusDays(offset.toLong())
            val todays = scheduled.filter { day.dayOfWeek.value in it.days }
            val pick = todays.firstOrNull { offset > 0 || lastDone(it) != today.toString() } ?: continue
            val label = when (offset) {
                0 -> "Today"
                1 -> "Tomorrow"
                else -> dayName(day.dayOfWeek.value)
            }
            return NextUp(pick, label)
        }
    }
    val last = log.firstOrNull { e ->
        e.programId == program.id || (e.programId == null && e.programName == program.name)
    } ?: return NextUp(program.workouts.first(), "Next in rotation")
    val index = program.workouts.indexOfFirst { w ->
        w.id == last.workoutId || (last.workoutId == null && w.name == last.workoutName)
    }
    return NextUp(program.workouts[(index + 1).mod(program.workouts.size)], "Next in rotation")
}

/** is anything in [program] scheduled for [today]? */
fun Program.isRestDay(today: java.time.LocalDate): Boolean =
    workouts.any { it.days.isNotEmpty() } && workouts.none { today.dayOfWeek.value in it.days }

private val DAY_NAMES = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

fun dayName(isoDay: Int): String = DAY_NAMES[isoDay - 1]

/** e.g. "Mon, Thu" */
fun Workout.daysLabel(): String =
    days.sorted().joinToString(", ") { dayName(it).take(3) }

/** most recent log date for a workout, or null */
fun AppData.lastDone(workout: Workout): String? =
    log.firstOrNull { it.workoutId == workout.id || (it.workoutId == null && it.workoutName == workout.name) }?.date

fun Workout.clearedMarks(): Workout = copy(
    exercises = exercises.map { ex ->
        ex.copy(sets = ex.sets.map { it.copy(status = SetStatus.NONE) }, note = "", warmupsDone = emptyList())
    },
)

/** was this log entry done from [program]? Entries from before 0.2.0 match by name */
fun LogEntry.isFrom(program: Program): Boolean =
    programId == program.id || (programId == null && programName.equals(program.name, ignoreCase = true))

/**
 * One-time switch to RIR only (0.6.0): every program exercise becomes RIR, and RPE numbers in
 * programs are blanked because they can't be turned into RIR. The log keeps what was recorded.
 */
fun AppData.migratedToRirOnly(): AppData {
    if (rirOnly) return this
    return copy(
        programs = programs.map { p ->
            p.copy(
                workouts = p.workouts.map { w ->
                    w.copy(exercises = w.exercises.map { it.asRir() })
                },
            )
        },
        rirOnly = true,
    )
}

/** an exercise switched to RIR; RPE numbers are dropped */
fun Exercise.asRir(): Exercise =
    if (intensityType == IntensityType.RIR) this
    else copy(intensityType = IntensityType.RIR, sets = sets.map { it.copy(intensity = null) })

// ── program length (weeks) ───────────────────────────────────────────

/** where a program is in its run, counted in calendar weeks (Monday to Sunday) */
data class ProgramWeek(val week: Int, val total: Int?, val started: Boolean) {
    val finished: Boolean get() = total != null && week > total
}

private fun mondayOf(day: java.time.LocalDate): java.time.LocalDate =
    day.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))

/**
 * Week 1 is the calendar week of the first workout logged in this run, week 2 the next
 * Monday-to-Sunday, and so on. Before the first workout the program is in week 1, not started.
 */
fun Program.weekOn(today: java.time.LocalDate): ProgramWeek {
    val start = startedOn?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }
        ?: return ProgramWeek(1, weeks, started = false)
    val days = java.time.temporal.ChronoUnit.DAYS.between(mondayOf(start), mondayOf(today))
    return ProgramWeek((days / 7).toInt().coerceAtLeast(0) + 1, weeks, started = true)
}

/** e.g. "Week 2 of 3", "3 weeks · starts with your first workout", "Week 4", or null */
fun Program.weekLabel(today: java.time.LocalDate): String? {
    val w = weekOn(today)
    return when {
        w.finished -> "Finished · ${plural(weeks ?: 0, "week")}"
        weeks != null && !w.started -> "${plural(weeks, "week")} · starts with your first workout"
        weeks != null -> "Week ${w.week} of $weeks"
        w.started -> "Week ${w.week}"
        else -> null
    }
}

/** the program after [program] in the programs list, used when a program finishes */
fun AppData.programAfter(program: Program): Program? {
    val list = visiblePrograms
    val i = list.indexOfFirst { it.id == program.id }
    return if (i >= 0) list.getOrNull(i + 1) else null
}
