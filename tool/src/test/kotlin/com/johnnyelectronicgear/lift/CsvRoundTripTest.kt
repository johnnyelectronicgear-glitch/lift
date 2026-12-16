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
    fun straightSetsCopyOnlyChangedFieldToUnfinishedSets() {
        val ex = Exercise(
            id = 1, name = "Squat", straightSets = true,
            sets = listOf(
                WorkoutSet(225.0, 5, "5-8", 8.0),
                WorkoutSet(200.0, 3, "5-8", 9.0, status = SetStatus.DONE),
                WorkoutSet(185.0, 6, "8-10", 7.0),
            ),
        ).copiedDownFromFirstSet(weight = true, reps = false)
        assertEquals(200.0, ex.sets[1].weight) // done set keeps its numbers
        assertEquals(225.0, ex.sets[2].weight)
        assertEquals(6, ex.sets[2].reps) // reps not copied
        assertEquals("8-10", ex.sets[2].repRange) // range never copied
        assertEquals(7.0, ex.sets[2].intensity) // RPE never copied
    }

    @Test
    fun clearKeepsSetCountAndRanges() {
        val ex = Exercise(1, "Squat", sets = listOf(WorkoutSet(225.0, 5, "5-8", 8.0, SetStatus.DONE)), note = "felt heavy").cleared()
        assertEquals(listOf(WorkoutSet(repRange = "5-8")), ex.sets)
        assertEquals("", ex.note)
    }

    @Test
    fun lastTimeFindsNewestSessionInAnyProgram() {
        val data = LiftData(
            log = listOf(
                LogEntry(2, "2026-12-16", "Phase II", "Day 1", listOf(Exercise(5, "barbell squats", note = "new"))),
                LogEntry(1, "2026-12-10", "Phase I", "Day 1", listOf(Exercise(4, "Barbell Squats", note = "old"))),
            ),
        )
        assertEquals("new", data.lastTime("Barbell Squats")?.second?.note)
        assertEquals(null, data.lastTime("Deadlift"))
    }

    @Test
    fun logNoteRoundTripsThroughCsv() {
        val data = LiftData(
            log = listOf(LogEntry(1, "2026-12-16", "P", "W", listOf(Exercise(2, "E", sets = listOf(WorkoutSet(reps = 5), WorkoutSet(reps = 5)), note = "belt, \"slow\"")))),
        )
        val back = Imports.importCsv(LiftData(), Exports.logCsv(data)).data
        assertEquals("belt, \"slow\"", back.log.single().exercises.single().note)
    }
}

class NextUpTest {
    private fun program(vararg workouts: Workout) = Program(1, "P", workouts.toList())
    private val a = Workout(10, "A")
    private val b = Workout(11, "B")
    private val c = Workout(12, "C")
    private val tuesday = java.time.LocalDate.of(2026, 12, 15)

    @Test
    fun rotationStartsAtFirstAndLoops() {
        val p = program(a, b, c)
        assertEquals("A", LiftData(programs = listOf(p)).nextUp(p, tuesday)?.workout?.name)
        val logged = LiftData(
            programs = listOf(p),
            log = listOf(LogEntry(1, "2026-12-14", "P", "C", emptyList(), programId = 1, workoutId = 12)),
        )
        assertEquals("A", logged.nextUp(p, tuesday)?.workout?.name)
    }

    @Test
    fun scheduleUsesTodayThenUpcomingDays() {
        val p = program(a.copy(days = listOf(2)), b.copy(days = listOf(4)))
        val data = LiftData(programs = listOf(p))
        assertEquals(NextUp(p.workouts[0], "Today"), data.nextUp(p, tuesday))
        // once today's is logged, suggest Thursday's
        val done = data.copy(log = listOf(LogEntry(1, "2026-12-15", "P", "A", emptyList(), 1, 10)))
        assertEquals(NextUp(p.workouts[1], "Thursday"), done.nextUp(p, tuesday))
        // Wednesday is a rest day; Thursday is tomorrow
        val wednesday = tuesday.plusDays(1)
        assertTrue(p.isRestDay(wednesday))
        assertEquals("Tomorrow", data.nextUp(p, wednesday)?.whenLabel)
    }

    @Test
    fun daysSurviveCsvRoundTrip() {
        val p = program(a.copy(days = listOf(1, 4), exercises = listOf(Exercise(5, "Squat", sets = listOf(WorkoutSet(100.0, 5))))))
        val csv = Exports.programsCsv(LiftData(programs = listOf(p)))
        val back = Imports.importCsv(LiftData(), csv).data.programs.single().workouts.single()
        assertEquals(listOf(1, 4), back.days)
    }

    @Test
    fun quickProgramIsHiddenFromExports() {
        val q = Program(2, "Quick workout", listOf(Workout(3, "Quick workout")), quick = true)
        val csv = Exports.programsCsv(LiftData(programs = listOf(q)))
        assertEquals(1, csv.trim().lines().size)
    }
}

class ProgramWeeksTest {
    private val tuesday = java.time.LocalDate.of(2026, 12, 15)

    @Test
    fun notStartedIsWeekOne() {
        val w = Program(1, "P", weeks = 3).weekOn(tuesday)
        assertEquals(ProgramWeek(1, 3, started = false), w)
        assertEquals(false, w.finished)
    }

    @Test
    fun weeksCountCalendarWeeksFromFirstWorkout() {
        // started on a Thursday: the following Monday is week 2
        val p = Program(1, "P", weeks = 3, startedOn = "2026-12-10")
        assertEquals(1, p.weekOn(java.time.LocalDate.of(2026, 12, 13)).week)
        assertEquals(2, p.weekOn(tuesday).week)
        assertEquals("Week 2 of 3", p.weekLabel(tuesday))
        assertEquals(3, p.weekOn(java.time.LocalDate.of(2026, 12, 27)).week)
        assertTrue(p.weekOn(java.time.LocalDate.of(2026, 12, 28)).finished)
    }

    @Test
    fun programAfterFollowsListOrder() {
        val a = Program(1, "A"); val b = Program(2, "B"); val q = Program(3, "Quick", quick = true)
        val data = LiftData(programs = listOf(a, b, q))
        assertEquals("B", data.programAfter(a)?.name)
        assertEquals(null, data.programAfter(b))
    }

    @Test
    fun weeksRoundTripThroughCsv() {
        val data = LiftData(
            programs = listOf(
                Program(
                    1, "P",
                    listOf(Workout(2, "W", listOf(Exercise(3, "E", sets = listOf(WorkoutSet(reps = 5)))))),
                    weeks = 3,
                ),
            ),
            nextId = 4,
        )
        val back = Imports.importCsv(LiftData(), Exports.programsCsv(data)).data
        assertEquals(3, back.programs.single().weeks)
    }
}
