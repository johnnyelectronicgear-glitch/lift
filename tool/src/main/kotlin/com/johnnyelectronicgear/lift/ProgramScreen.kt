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
            val nextId = if (program.id == data.activeProgramId) data.nextUp(program, java.time.LocalDate.now())?.workout?.id else null
            if (program.id == data.activeProgramId) EmptyNote("This is your active program. The home screen follows it.")
            SectionLabel("Workouts")
            if (program.workouts.isEmpty()) {
                EmptyNote("No workouts yet. Tap NEW WORKOUT to add one.")
            }
            program.workouts.forEach { w ->
                ListRow(
                    title = w.name,
                    detail = listOfNotNull(
                        w.daysLabel().ifEmpty { null },
                        plural(w.exercises.size, "exercise"),
                        plural(w.setCount(), "set"),
                    ).joinToString(" · "),
                    trailing = if (w.id == nextId) "NEXT" else null,
                    onClick = { navigateTo(screenFactory = { WorkoutScreen(it, programId, w.id) }) },
                )
            }
        }
    }

    private fun showOptions(program: Program) {
        val isActive = repo.data.value.activeProgramId == program.id
        val options = listOfNotNull(
            "Make active program".takeUnless { isActive },
            "Rename program",
            "Delete program",
        )
        chooseOption(program.name, options) { choice ->
            when (options[choice]) {
                "Make active program" -> repo.setActiveProgram(programId)
                "Rename program" -> askText("Program name", program.name) { name ->
                    if (name.isNotEmpty()) repo.renameProgram(programId, name)
                }
                "Delete program" -> confirm(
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
