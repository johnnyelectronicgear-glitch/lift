package com.johnnyelectronicgear.workoutlog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton

/** All programs, with the active one marked. */
class ProgramsScreen(sealedActivity: SealedLightActivity) : AppScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        val data by repo.data.collectAsState()
        AppPage(
            title = "Programs",
            onBack = { goBack() },
            bottomItems = listOf(
                LightBarButton.Text(text = "NEW PROGRAM", onClick = {
                    askText("Program name", "") { name ->
                        if (name.isNotEmpty()) repo.addProgram(name)
                    }
                }),
            ),
        ) {
            if (data.visiblePrograms.isEmpty()) EmptyNote("No programs yet. Tap NEW PROGRAM to begin.")
            data.visiblePrograms.forEach { p ->
                ListRow(
                    title = p.name,
                    detail = listOfNotNull(
                        plural(p.workouts.size, "workout"),
                        p.weekLabel(java.time.LocalDate.now()),
                    ).joinToString(" · "),
                    trailing = if (p.id == data.activeProgramId) "ACTIVE" else null,
                    onClick = { navigateTo(screenFactory = { ProgramScreen(it, p.id) }) },
                )
            }
        }
    }
}
