package com.johnnyelectronicgear.lift

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CsvRoundTripTest {

    private val sample = LiftData(
        programs = listOf(
            Program(
                id = 1, name = "Hypertrophy, Upper/Lower",
                workouts = listOf(
                    Workout(
                        id = 2, name = "Upper A",
                        exercises = listOf(
                            Exercise(
                                id = 3, name = "Bench \"Press\"", straightSets = true,
                                sets = List(3) { WorkoutSet(185.0, 7, "6-8", 8.0) },
                            ),
                            Exercise(
                                id = 4, name = "Incline DB", intensityType = IntensityType.RIR,
                                sets = listOf(WorkoutSet(62.5, 10, "8-12", 2.0), WorkoutSet(60.0, 11, "8-12", 2.0)),
                            ),
                        ),
                    ),
                ),
            ),
        ),
        log = listOf(
            LogEntry(
                id = 5, date = "2026-12-14", programName = "Hypertrophy, Upper/Lower", workoutName = "Upper A",
                exercises = listOf(
                    Exercise(
                        id = 6, name = "Bench \"Press\"",
                        sets = listOf(
                            WorkoutSet(185.0, 7, "6-8", 8.0, SetStatus.DONE),
                            WorkoutSet(185.0, 5, "6-8", 9.5, SetStatus.FAILED),
                        ),
                    ),
                ),
            ),
        ),
        nextId = 7,
    )

    @Test
    fun programsRoundTrip() {
        val csv = Exports.programsCsv(sample)
        val imported = Imports.importCsv(LiftData(), csv)
        val program = imported.data.programs.single()
        assertEquals("Hypertrophy, Upper/Lower", program.name)
        val workout = program.workouts.single()
        assertEquals("Upper A", workout.name)
        assertEquals(listOf("Bench \"Press\"", "Incline DB"), workout.exercises.map { it.name })
        assertEquals(sample.programs[0].workouts[0].exercises.map { it.sets }, workout.exercises.map { it.sets })
        assertTrue(workout.exercises[0].straightSets)
        assertEquals(IntensityType.RIR, workout.exercises[1].intensityType)
        assertEquals("added 1 workout", imported.summary)
    }

    @Test
    fun reimportingProgramsReplacesWorkout() {
        val csv = Exports.programsCsv(sample)
        val again = Imports.importCsv(sample, csv)
        assertEquals(1, again.data.programs.size)
        assertEquals(1, again.data.programs[0].workouts.size)
        assertEquals("updated 1 workout", again.summary)
    }

    @Test
    fun logRoundTripAndDuplicateSkip() {
        val csv = Exports.logCsv(sample)
        val imported = Imports.importCsv(LiftData(), csv)
        val entry = imported.data.log.single()
        assertEquals("2026-12-14", entry.date)
        assertEquals(sample.log[0].exercises[0].sets, entry.exercises[0].sets)

        val again = Imports.importCsv(sample, csv)
        assertEquals(1, again.data.log.size)
        assertTrue(again.summary.contains("skipped 1"))
    }

    @Test
    fun hand_written_csv_with_missing_columns() {
        val csv = "Program,Workout,Exercise,Weight,Reps\nPPL,Push,Bench,135,10\nPPL,Push,Bench,135,8\nPPL,Pull,Rows,,\n"
        val result = Imports.importCsv(LiftData(), csv)
        val ppl = result.data.programs.single()
        assertEquals(listOf("Push", "Pull"), ppl.workouts.map { it.name })
        assertEquals(2, ppl.workouts[0].exercises[0].sets.size)
        assertEquals(1, ppl.workouts[1].exercises[0].sets.size)
    }

    @Test
    fun rejectsFileWithoutRequiredColumns() {
        val result = Imports.importCsv(sample, "foo,bar\n1,2\n")
        assertTrue(result.summary.startsWith("skipped"))
        assertEquals(sample, result.data)
    }

    @Test
    fun straightSetsSyncKeepsStatus() {
        val ex = Exercise(
            id = 1, name = "Squat", straightSets = true,
            sets = listOf(WorkoutSet(225.0, 5), WorkoutSet(200.0, 3, status = SetStatus.DONE)),
        ).syncedToFirstSet()
        assertEquals(225.0, ex.sets[1].weight)
        assertEquals(SetStatus.DONE, ex.sets[1].status)
    }
}
