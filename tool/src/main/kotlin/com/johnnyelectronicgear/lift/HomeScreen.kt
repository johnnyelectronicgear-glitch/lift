package com.johnnyelectronicgear.lift

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * "What am I doing today?": the workout in progress, or the next workout from the active
 * program, with one button to start it.
 */
@InitialScreen
class HomeScreen(sealedActivity: SealedLightActivity) : LiftScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        val data by repo.data.collectAsState()
        var message by remember { mutableStateOf<String?>(null) }
        val today = LocalDate.now()

        // pick up any CSV uploaded through the Tool Manager since we were last on screen
        LaunchedEffect(Unit) {
            val summary = withContext(Dispatchers.IO) {
                repo.refreshExports()
                repo.importPending()
            }
            if (summary != null) message = "Imported\n\n$summary"
        }

        val session = data.session
        val sessionProgram = session?.let { s -> data.programs.find { it.id == s.programId } }
        val sessionWorkout = session?.let { s -> sessionProgram?.workouts?.find { it.id == s.workoutId } }
        val active = data.activeProgram
        val next = active?.let { data.nextUp(it, today) }

        val bottom: LightBarButton? = when {
            session != null && sessionWorkout != null -> LightBarButton.Text(text = "RESUME", onClick = {
                openWorkout(session.programId, session.workoutId)
            })
            active != null && next != null -> LightBarButton.Text(text = "START", onClick = {
                start(active.id, next.workout.id)
            })
            else -> null
        }

        LiftPage(
            title = "LIFT  $LIFT_VERSION",
            onBack = null,
            bottomItems = listOfNotNull(bottom),
            message = message,
            onDismissMessage = { message = null },
        ) {
            when {
                sessionWorkout != null && sessionProgram != null -> {
                    SectionLabel("In progress")
                    ListRow(
                        title = sessionWorkout.name,
                        detail = listOfNotNull(
                            sessionProgram.name.takeUnless { sessionProgram.quick },
                            "${sessionWorkout.doneCount()}/${sessionWorkout.setCount()} sets done",
                        ).joinToString(" · "),
                        onClick = { openWorkout(sessionProgram.id, sessionWorkout.id) },
                    )
                }

                active != null && next != null -> {
                    SectionLabel(
                        if (active.isRestDay(today)) "Rest day · next up ${next.whenLabel.lowercase()}"
                        else "Next up · ${next.whenLabel.lowercase()}",
                    )
                    ListRow(
                        title = next.workout.name,
                        detail = listOfNotNull(
                            active.name,
                            plural(next.workout.exercises.size, "exercise"),
                            data.lastDone(next.workout)?.let { "last ${prettyDate(it)}" },
                        ).joinToString(" · "),
                        onClick = { openWorkout(active.id, next.workout.id) },
                    )
                    if (active.workouts.size > 1) {
                        ListRow(
                            title = "Other workouts",
                            detail = "Pick a different workout from ${active.name}",
                            onClick = { pickOtherWorkout(active) },
                        )
                    }
                }

                active != null -> {
                    SectionLabel("Next up")
                    ListRow(
                        title = "Add a workout to ${active.name}",
                        onClick = { navigateTo(screenFactory = { ProgramScreen(it, active.id) }) },
                    )
                }

                else -> {
                    SectionLabel("Next up")
                    EmptyNote(
                        if (data.visiblePrograms.isEmpty()) "No programs yet. Create one in Programs, or just do a quick workout."
                        else "Choose an active program: open Programs, pick one, and use its pencil menu.",
                    )
                }
            }

            if (sessionWorkout == null) {
                ListRow(
                    title = "Quick workout",
                    detail = "Log a workout without a program",
                    onClick = {
                        val (programId, workoutId) = repo.startQuickWorkout()
                        openWorkout(programId, workoutId)
                    },
                )
            }

            SectionLabel("More")
            val weekStart = today.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)).toString()
            val thisWeek = data.log.count { it.date >= weekStart && it.date <= today.toString() }
            ListRow(
                title = "Workout log",
                detail = if (data.log.isEmpty()) "No completed workouts yet"
                else "$thisWeek this week · ${data.log.size} total",
                onClick = { navigateTo(screenFactory = { LogScreen(it) }) },
            )
            ListRow(
                title = "Programs",
                detail = active?.let { "Active: ${it.name}" } ?: plural(data.visiblePrograms.size, "program"),
                onClick = { navigateTo(screenFactory = { ProgramsScreen(it) }) },
            )
        }
    }

    private fun openWorkout(programId: Long, workoutId: Long) {
        navigateTo(screenFactory = { WorkoutScreen(it, programId, workoutId) })
    }

    private fun start(programId: Long, workoutId: Long) {
        repo.startSession(programId, workoutId)
        openWorkout(programId, workoutId)
    }

    private fun pickOtherWorkout(program: Program) {
        val labels = program.workouts.map { w ->
            if (w.days.isEmpty()) w.name else "${w.name} (${w.daysLabel()})"
        }
        chooseOption("Start which workout?", labels) { i ->
            start(program.id, program.workouts[i].id)
        }
    }
}
