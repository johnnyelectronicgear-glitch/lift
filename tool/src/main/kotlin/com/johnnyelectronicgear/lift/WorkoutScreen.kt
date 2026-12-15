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

        LiftPage(
            title = workout.name,
            onBack = { goBack() },
            rightButton = LightBarButton.LightIcon(
                icon = LightIcons.PENCIL,
                onClick = { showOptions(workout) },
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
                LightBarButton.Text(text = "FINISH", enabled = workout.exercises.isNotEmpty(), onClick = {
                    navigateTo(
                        screenFactory = { FinishScreen(it, programId, workoutId) },
                        resultCallback = { saved ->
                            if (saved) pendingMessage = "Saved to your workout log."
                        },
                    )
                }),
            ),
            message = pendingMessage,
            onDismissMessage = { pendingMessage = null },
        ) {
            SectionLabel("${program.name} · ${workout.doneCount()}/${workout.setCount()} sets done")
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

    private fun showOptions(workout: Workout) {
        chooseOption(workout.name, listOf("Rename workout", "Delete workout")) { choice ->
            when (choice) {
                0 -> askText("Workout name", workout.name) { name ->
                    if (name.isNotEmpty()) repo.renameWorkout(programId, workoutId, name)
                }
                1 -> confirm("Delete \"${workout.name}\"?\n\nYour workout log is kept.", "DELETE") {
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
