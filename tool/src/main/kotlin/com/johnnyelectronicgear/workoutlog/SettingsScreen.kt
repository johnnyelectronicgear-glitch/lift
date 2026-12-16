package com.johnnyelectronicgear.workoutlog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp

/**
 * Opened from the gear on the home screen. Holds the app's name and version (moved off the
 * home screen in 0.4.0) and a few data facts.
 */
class SettingsScreen(sealedActivity: SealedLightActivity) : AppScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        val data by repo.data.collectAsState()
        var message by remember { mutableStateOf<String?>(null) }

        AppPage(
            title = "Settings",
            onBack = { goBack() },
            message = message,
            onDismissMessage = { message = null },
        ) {
            SectionLabel("Your data")
            ListRow(
                title = "Programs",
                detail = "${plural(data.visiblePrograms.size, "program")}, " +
                    plural(data.visiblePrograms.sumOf { it.workouts.size }, "workout"),
            )
            ListRow(
                title = "Workout log",
                detail = plural(data.log.size, "logged workout"),
            )

            SectionLabel("Export & import")
            EmptyNote(
                "Connect the phone to Tool Manager. $APP_NAME's Export folder always has your programs " +
                    "and log as CSV and Markdown. CSVs uploaded to its Import folder are added the " +
                    "next time you open the home screen.",
            )
            ListRow(
                title = "Refresh export files",
                detail = "Rewrite them now",
                onClick = {
                    repo.refreshExports()
                    message = "Export files updated."
                },
            )

            LightText(
                text = "$APP_NAME\nVersion $APP_VERSION",
                variant = LightTextVariant.Superfine,
                lighten = true,
                align = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 3f.gridUnitsAsDp()),
            )
        }
    }
}
