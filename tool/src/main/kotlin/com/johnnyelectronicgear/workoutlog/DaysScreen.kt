package com.johnnyelectronicgear.workoutlog

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightIcon
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

/** Pick the weekdays a workout is scheduled on. Changes save as you tap. */
class DaysScreen(
    sealedActivity: SealedLightActivity,
    private val programId: Long,
    private val workoutId: Long,
) : AppScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        val data by repo.data.collectAsState()
        val workout = data.programs.find { it.id == programId }?.workouts?.find { it.id == workoutId }
        if (workout == null) {
            AppPage(title = "Days", onBack = { goBack() }) { EmptyNote("This workout was deleted.") }
            return
        }
        AppPage(title = "Schedule", onBack = { goBack() }, breadcrumb = workout.name) {
            EmptyNote("The home screen suggests this workout on the days you pick.")
            (1..7).forEach { day ->
                val on = day in workout.days
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .lightClickable {
                            val newDays = if (on) workout.days - day else workout.days + day
                            repo.setWorkoutDays(programId, workoutId, newDays)
                        }
                        .padding(vertical = 0.5f.gridUnitsAsDp()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LightIcon(
                        icon = if (on) LightIcons.SELECT_ON else LightIcons.SELECT_OFF,
                        modifier = Modifier.padding(end = 0.75f.gridUnitsAsDp()),
                    )
                    LightText(text = dayName(day), variant = LightTextVariant.Copy)
                }
                Rule()
            }
        }
    }
}
