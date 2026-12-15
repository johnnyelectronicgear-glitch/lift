package com.johnnyelectronicgear.lift

import kotlinx.serialization.Serializable

/** Everything LIFT stores on the phone, saved as one JSON file. */
@Serializable
data class LiftData(
    val programs: List<Program> = emptyList(),
    /** completed workouts, newest date first */
    val log: List<LogEntry> = emptyList(),
    val nextId: Long = 1,
)

@Serializable
data class Program(
    val id: Long,
    val name: String,
    val workouts: List<Workout> = emptyList(),
)

@Serializable
data class Workout(
    val id: Long,
    val name: String,
    val exercises: List<Exercise> = emptyList(),
)

@Serializable
enum class IntensityType { RPE, RIR }

@Serializable
enum class SetStatus { NONE, DONE, FAILED }

@Serializable
data class Exercise(
    val id: Long,
    val name: String,
    val intensityType: IntensityType = IntensityType.RPE,
    /** when on, every set copies set 1's weight, reps, range and RPE/RIR */
    val straightSets: Boolean = false,
    val sets: List<WorkoutSet> = emptyList(),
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

/** e.g. "185 × 7  (6-8)  RPE 8" */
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

/** copies set 1's numbers onto every other set, keeping each set's own status */
fun Exercise.syncedToFirstSet(): Exercise {
    if (!straightSets || sets.size < 2) return this
    val first = sets.first()
    return copy(
        sets = sets.mapIndexed { i, s ->
            if (i == 0) s else first.copy(status = s.status)
        },
    )
}
