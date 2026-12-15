package com.johnnyelectronicgear.lift

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextField
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp

/** Confirms finishing a workout and picks the date. Returns true once saved to the log. */
class FinishScreen(
    sealedActivity: SealedLightActivity,
    private val programId: Long,
    private val workoutId: Long,
) : LiftScreen<Boolean>(sealedActivity) {

    private var date by mutableStateOf(todayIso())
    private var error by mutableStateOf<String?>(null)

    @Composable
    override fun Content() {
        val data by repo.data.collectAsState()
        val workout = data.programs.find { it.id == programId }?.workouts?.find { it.id == workoutId }
        if (workout == null) {
            LiftPage(title = "Finish", onBack = { goBack(false) }) { EmptyNote("This workout was deleted.") }
            return
        }

        LiftPage(
            title = "Finish workout",
            onBack = { goBack(false) },
            bottomItems = listOf(
                LightBarButton.Text(text = "SAVE TO LOG", onClick = {
                    repo.completeWorkout(programId, workoutId, date)
                    goBack(true)
                }),
            ),
            message = error,
            onDismissMessage = { error = null },
        ) {
            LightText(
                text = workout.name,
                variant = LightTextVariant.Copy,
                modifier = Modifier.padding(top = 1f.gridUnitsAsDp()),
            )
            LightText(
                text = "${plural(workout.exercises.size, "exercise")} · " +
                    "${workout.doneCount()}/${workout.setCount()} sets marked done",
                variant = LightTextVariant.Detail,
                lighten = true,
            )
            LightTextField(
                label = "Date:",
                value = prettyDate(date),
                placeholder = "yyyy-mm-dd",
                onClick = {
                    askText("Date (yyyy-mm-dd)", date, autoCapitalize = false) { text ->
                        if (isValidDate(text)) date = text.trim()
                        else error = "\"$text\" isn't a date LIFT understands.\n\nUse year-month-day, like ${todayIso()}."
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 1f.gridUnitsAsDp(), end = 1f.gridUnitsAsDp()),
            )
            EmptyNote("Saving copies this workout into your log and clears the done marks for next time.")
        }
    }
}

class LogScreen(sealedActivity: SealedLightActivity) : LiftScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        val data by repo.data.collectAsState()
        LiftPage(title = "Workout log", onBack = { goBack() }) {
            if (data.log.isEmpty()) EmptyNote("No completed workouts yet. Finish a workout to log it.")
            data.log.forEach { entry ->
                ListRow(
                    title = "${prettyDate(entry.date)} · ${entry.workoutName}",
                    detail = "${entry.programName} · ${entry.doneCount()}/${entry.setCount()} sets · " +
                        plural(entry.exercises.size, "exercise"),
                    onClick = { navigateTo(screenFactory = { LogEntryScreen(it, entry.id) }) },
                )
            }
        }
    }
}

/** Read-only view of one logged workout. */
class LogEntryScreen(
    sealedActivity: SealedLightActivity,
    private val entryId: Long,
) : LiftScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        val data by repo.data.collectAsState()
        val entry = data.log.find { it.id == entryId }
        if (entry == null) {
            LiftPage(title = "Log", onBack = { goBack() }) { EmptyNote("This log entry was deleted.") }
            return
        }
        LiftPage(
            title = entry.workoutName,
            onBack = { goBack() },
            rightButton = LightBarButton.LightIcon(icon = LightIcons.TRASH, onClick = {
                confirm("Delete this log entry from ${prettyDate(entry.date)}?", "DELETE") {
                    repo.deleteLogEntry(entryId)
                    goBack()
                }
            }),
        ) {
            SectionLabel("${prettyDate(entry.date)} · ${entry.programName}")
            if (entry.exercises.isEmpty()) EmptyNote("No exercises recorded.")
            entry.exercises.forEach { ex ->
                SectionLabel(ex.name.ifBlank { "Unnamed exercise" })
                ex.sets.forEachIndexed { i, set ->
                    SetRow(
                        number = i + 1,
                        set = set,
                        type = ex.intensityType,
                        locked = false,
                        onEdit = null,
                        onToggleStatus = null,
                    )
                }
            }
        }
    }
}
