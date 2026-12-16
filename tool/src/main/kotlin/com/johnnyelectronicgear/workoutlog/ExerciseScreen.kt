package com.johnnyelectronicgear.workoutlog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant

/**
 * One exercise and its sets. Tap a number to edit just that field; tap the mark on the right
 * to cycle it: · (not done) → ✓ (done) → ✕ (failed). NEXT moves to the workout's next exercise
 * in place, so BACK still returns to the workout. Shows today's note and what was logged for
 * this exercise last time.
 */
class ExerciseScreen(
    sealedActivity: SealedLightActivity,
    private val programId: Long,
    private val workoutId: Long,
    firstExerciseId: Long,
) : AppScreen<Unit>(sealedActivity) {

    /** which exercise is showing; NEXT changes it without stacking another screen */
    private var exerciseId by mutableStateOf(firstExerciseId)

    @Composable
    override fun Content() {
        val data by repo.data.collectAsState()
        val program = data.programs.find { it.id == programId }
        val workout = program?.workouts?.find { it.id == workoutId }
        val ex = workout?.exercises?.find { it.id == exerciseId }
        if (workout == null || ex == null) {
            AppPage(title = "Exercise", onBack = { goBack() }) { EmptyNote("This exercise was deleted.") }
            return
        }
        val position = workout.exercises.indexOfFirst { it.id == exerciseId }

        AppPage(
            title = ex.name.ifBlank { "Exercise" },
            onBack = { goBack() },
            breadcrumb = listOfNotNull(program?.name?.takeUnless { program.quick }, workout.name).joinToString(" › "),
            rightButton = LightBarButton.LightIcon(
                icon = LightIcons.PENCIL,
                onClick = { showOptions(ex, position, workout.exercises.size) },
            ),
            bottomItems = listOfNotNull(
                LightBarButton.Text(text = "ADD SET", onClick = {
                    repo.addSet(programId, workoutId, exerciseId)
                }),
                workout.exercises.getOrNull(position + 1)?.let { nextEx ->
                    LightBarButton.Text(text = "NEXT ›", onClick = { exerciseId = nextEx.id })
                },
            ),
        ) {
            SetProgress(ex.doneCount(), ex.sets.size)
            LightText(
                text = "${ex.intensityType.name} · straight sets ${if (ex.straightSets) "on" else "off"} · weight in lbs",
                variant = LightTextVariant.Detail,
                lighten = true,
            )
            if (ex.sets.isEmpty()) {
                EmptyNote("No sets. Tap ADD SET.")
            } else {
                SetTable(
                    sets = ex.sets,
                    type = ex.intensityType,
                    onEditField = { i, field -> editField(ex, i, field) },
                    onOpenSet = { i -> navigateTo(screenFactory = { SetScreen(it, programId, workoutId, exerciseId, i) }) },
                    onToggleStatus = { i -> repo.cycleSetStatus(programId, workoutId, exerciseId, i) },
                )
                EmptyNote("Tap a number to change just that number. Tap the box to mark the set done, failed, or clear. Tap the set # to delete it.")
            }
            if (ex.straightSets && ex.sets.size > 1) {
                EmptyNote("Straight sets: weight or reps entered on set 1 copy down to the sets not done yet. Other sets can be changed on their own.")
            }

            SectionLabel("Today's note")
            ListRow(
                title = ex.note.ifBlank { "Add a note" },
                detail = if (ex.note.isBlank()) "Saved with today's workout only" else null,
                onClick = {
                    askText("Note for ${ex.name.ifBlank { "this exercise" }}", ex.note) { text ->
                        repo.setExerciseNote(programId, workoutId, exerciseId, text)
                    }
                },
            )

            val last = data.lastTime(ex.name)
            if (last != null) {
                val (entry, lastEx) = last
                SectionLabel("Last time · ${prettyDate(entry.date)}")
                LightText(
                    text = listOf(entry.workoutName, entry.programName).distinct().joinToString(" · "),
                    variant = LightTextVariant.Detail,
                    lighten = true,
                )
                SetTable(
                    sets = lastEx.sets,
                    type = lastEx.intensityType,
                    onEditField = null,
                    onOpenSet = null,
                    onToggleStatus = null,
                )
                if (lastEx.note.isNotBlank()) EmptyNote("Note: ${lastEx.note}")
            }
        }
    }

    /** opens the keyboard for one number of one set; straight sets edit set 1 (all sets follow) */
    private fun editField(ex: Exercise, index: Int, field: SetField) {
        val target = index
        val set = ex.sets.getOrNull(target) ?: return
        val name = if (field == SetField.INTENSITY) ex.intensityType.name else field.label
        val unit = if (field == SetField.WEIGHT) " (lbs)" else ""
        val copiesDown = ex.straightSets && index == 0 && ex.sets.size > 1 &&
            (field == SetField.WEIGHT || field == SetField.REPS)
        val title = "Set ${index + 1} · $name$unit" + if (copiesDown) " (copies down)" else ""
        val current = when (field) {
            SetField.WEIGHT -> set.weight?.trimmed()
            SetField.REPS -> set.reps?.toString()
            SetField.RANGE -> set.repRange
            SetField.INTENSITY -> set.intensity?.trimmed()
        }.orEmpty()
        askText(title, current, autoCapitalize = false) { text ->
            repo.updateSet(programId, workoutId, exerciseId, target) { s ->
                when (field) {
                    SetField.WEIGHT -> s.copy(weight = text.toNumberOrNull())
                    SetField.REPS -> s.copy(reps = text.toNumberOrNull()?.toInt())
                    SetField.RANGE -> s.copy(repRange = text)
                    SetField.INTENSITY -> s.copy(intensity = text.toNumberOrNull())
                }
            }
        }
    }

    private fun showOptions(ex: Exercise, position: Int, count: Int) {
        val other = if (ex.intensityType == IntensityType.RPE) IntensityType.RIR else IntensityType.RPE
        val options = mutableListOf(
            "Rename exercise",
            "Use ${other.name} instead of ${ex.intensityType.name}",
            "Turn straight sets ${if (ex.straightSets) "off" else "on"}",
        )
        val moveUp = position > 0
        val moveDown = position < count - 1
        if (moveUp) options += "Move up"
        if (moveDown) options += "Move down"
        options += "Clear exercise"
        options += "Delete exercise"

        chooseOption(ex.name.ifBlank { "Exercise" }, options) { choice ->
            when (options[choice]) {
                "Rename exercise" -> askText("Exercise name", ex.name) { name ->
                    if (name.isNotEmpty()) {
                        repo.updateExercise(programId, workoutId, exerciseId) { it.copy(name = name) }
                    }
                }
                "Move up" -> repo.moveExercise(programId, workoutId, exerciseId, -1)
                "Move down" -> repo.moveExercise(programId, workoutId, exerciseId, +1)
                "Clear exercise" -> confirm(
                    "Clear \"${ex.name}\"?\n\nBlanks the weight, reps, ${ex.intensityType.name} and done " +
                        "marks of all ${plural(ex.sets.size, "set")}, and today's note. The sets and rep ranges stay.",
                    "CLEAR",
                ) { repo.clearExercise(programId, workoutId, exerciseId) }
                "Delete exercise" -> confirm("Delete \"${ex.name}\" and its sets?", "DELETE") {
                    repo.deleteExercise(programId, workoutId, exerciseId)
                    goBack()
                }
                else -> when (choice) {
                    1 -> repo.updateExercise(programId, workoutId, exerciseId) { it.copy(intensityType = other) }
                    2 -> repo.updateExercise(programId, workoutId, exerciseId) {
                        it.copy(straightSets = !it.straightSets).copiedDownFromFirstSet()
                    }
                }
            }
        }
    }
}
