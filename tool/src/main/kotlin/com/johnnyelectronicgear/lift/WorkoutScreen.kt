package com.johnnyelectronicgear.lift

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons

class WorkoutScreen(
    sealedActivity: SealedLightActivity,
    private val programId: Long,
    private val workoutId: Long,
) : LiftScreen<Unit>(sealedActivity) {

    private var pendingMessage by mutableStateOf<String?>(null)

    @Composable
    override fun Content() {
        val data by repo.data.collectAsState()
        val program = data.programs.find { it.id == programId }
        val workout = program?.workouts?.find { it.id == workoutId }
        if (program == null || workout == null) {
            LiftPage(title = "Workout", onBack = { goBack() }) { EmptyNote("This workout was deleted.") }
            return
        }

        val inSession = data.session?.let { it.programId == programId && it.workoutId == workoutId } == true

        LiftPage(
            title = workout.name,
            onBack = { goBack() },
            rightButton = LightBarButton.LightIcon(
                icon = LightIcons.PENCIL,
                onClick = { showOptions(program, workout, inSession) },
            ),
            bottomItems = listOf(
                LightBarButton.Text(text = "ADD EXERCISE", onClick = {
                    askText("Exercise name", "") { name ->
                        if (name.isNotEmpty()) {
                            val id = repo.addExercise(programId, workoutId, name)
                            navigateTo(screenFactory = { ExerciseScreen(it, programId, workoutId, id) })
                        }
                    }
                }),
                if (inSession) {
                    LightBarButton.Text(text = "FINISH", enabled = workout.exercises.isNotEmpty(), onClick = {
                        navigateTo(
                            screenFactory = { FinishScreen(it, programId, workoutId) },
                            resultCallback = { saved ->
                                if (saved && program.quick) goBack()
                                else if (saved) pendingMessage = "Saved to your workout log."
                            },
                        )
                    })
                } else {
                    LightBarButton.Text(text = "START", onClick = { start() })
                },
            ),
            message = pendingMessage,
            onDismissMessage = { pendingMessage = null },
        ) {
            SectionLabel(
                listOfNotNull(
                    "In progress".takeIf { inSession },
                    program.name.takeUnless { program.quick },
                    "${workout.doneCount()}/${workout.setCount()} sets done",
                ).joinToString(" · "),
            )
            if (workout.exercises.isEmpty()) {
                EmptyNote("No exercises yet. Tap ADD EXERCISE.")
            }
            workout.exercises.forEach { ex ->
                ListRow(
                    title = ex.name.ifBlank { "Unnamed exercise" },
                    detail = exerciseSummary(ex),
                    onClick = { navigateTo(screenFactory = { ExerciseScreen(it, programId, workoutId, ex.id) }) },
                )
            }
        }
    }

    private fun start() {
        val current = repo.data.value.session
        if (current == null) {
            repo.startSession(programId, workoutId)
            return
        }
        val currentName = repo.data.value.programs.find { it.id == current.programId }
            ?.workouts?.find { it.id == current.workoutId }?.name ?: "another workout"
        confirm(
            "\"$currentName\" is still in progress.\n\nStop it without logging and start this one?",
            "START",
        ) {
            repo.cancelSession()
            repo.startSession(programId, workoutId)
        }
    }

    private fun showOptions(program: Program, workout: Workout, inSession: Boolean) {
        val options = listOfNotNull(
            "Stop without logging".takeIf { inSession },
            "Set days".takeUnless { program.quick },
            "Rename workout",
            "Delete workout".takeUnless { program.quick },
        )
        chooseOption(workout.name, options) { choice ->
            when (options[choice]) {
                "Stop without logging" -> confirm(
                    "Stop \"${workout.name}\" without saving it to the log?\n\nIts done marks are cleared.",
                    "STOP",
                ) {
                    repo.cancelSession()
                    if (program.quick) goBack()
                }
                "Set days" -> navigateTo(screenFactory = { DaysScreen(it, programId, workoutId) })
                "Rename workout" -> askText("Workout name", workout.name) { name ->
                    if (name.isNotEmpty()) repo.renameWorkout(programId, workoutId, name)
                }
                "Delete workout" -> confirm("Delete \"${workout.name}\"?\n\nYour workout log is kept.", "DELETE") {
                    repo.deleteWorkout(programId, workoutId)
                    goBack()
                }
            }
        }
    }
}

/** e.g. "4 sets · 2 done · 185 × 7 (6-8) RPE 8" */
fun exerciseSummary(ex: Exercise): String {
    val parts = mutableListOf(plural(ex.sets.size, "set"))
    if (ex.doneCount() > 0) parts += "${ex.doneCount()} done"
    ex.sets.firstOrNull()?.let { parts += it.describe(ex.intensityType) }
    return parts.joinToString(" · ")
}
