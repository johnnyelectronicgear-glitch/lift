package com.johnnyelectronicgear.lift

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons

class ProgramScreen(
    sealedActivity: SealedLightActivity,
    private val programId: Long,
) : LiftScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        val data by repo.data.collectAsState()
        val program = data.programs.find { it.id == programId }
        if (program == null) {
            // deleted
            LiftPage(title = "Program", onBack = { goBack() }) { EmptyNote("This program was deleted.") }
            return
        }

        LiftPage(
            title = program.name,
            onBack = { goBack() },
            rightButton = LightBarButton.LightIcon(
                icon = LightIcons.PENCIL,
                onClick = { showOptions(program) },
            ),
            bottomItems = listOf(
                LightBarButton.Text(text = "NEW WORKOUT", onClick = {
                    askText("Workout name", "") { name ->
                        if (name.isNotEmpty()) repo.addWorkout(programId, name)
                    }
                }),
            ),
        ) {
            SectionLabel("Workouts")
            if (program.workouts.isEmpty()) {
                EmptyNote("No workouts yet. Tap NEW WORKOUT to add one.")
            }
            program.workouts.forEach { w ->
                ListRow(
                    title = w.name,
                    detail = "${plural(w.exercises.size, "exercise")} · ${plural(w.setCount(), "set")}",
                    onClick = { navigateTo(screenFactory = { WorkoutScreen(it, programId, w.id) }) },
                )
            }
        }
    }

    private fun showOptions(program: Program) {
        chooseOption(program.name, listOf("Rename program", "Delete program")) { choice ->
            when (choice) {
                0 -> askText("Program name", program.name) { name ->
                    if (name.isNotEmpty()) repo.renameProgram(programId, name)
                }
                1 -> confirm(
                    "Delete \"${program.name}\" and its ${plural(program.workouts.size, "workout")}?\n\n" +
                        "Your workout log is kept.",
                    "DELETE",
                ) {
                    repo.deleteProgram(programId)
                    goBack()
                }
            }
        }
    }
}
