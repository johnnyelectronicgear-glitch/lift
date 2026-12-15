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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@InitialScreen
class HomeScreen(sealedActivity: SealedLightActivity) : LiftScreen<Unit>(sealedActivity) {

    @Composable
    override fun Content() {
        val data by repo.data.collectAsState()
        var message by remember { mutableStateOf<String?>(null) }

        // pick up any CSV uploaded through the Tool Manager since we were last on screen
        LaunchedEffect(Unit) {
            val summary = withContext(Dispatchers.IO) {
                repo.refreshExports()
                repo.importPending()
            }
            if (summary != null) message = "Imported\n\n$summary"
        }

        LiftPage(
            title = "LIFT",
            onBack = null,
            bottomItems = listOf(
                LightBarButton.Text(text = "NEW PROGRAM", onClick = {
                    askText("Program name", "") { name ->
                        if (name.isNotEmpty()) repo.addProgram(name)
                    }
                }),
            ),
            message = message,
            onDismissMessage = { message = null },
        ) {
            SectionLabel("Workout log")
            val latest = data.log.firstOrNull()
            ListRow(
                title = "Workout log",
                detail = if (latest == null) "No completed workouts yet"
                else "${plural(data.log.size, "session")} · last ${prettyDate(latest.date)}",
                onClick = { navigateTo(screenFactory = { LogScreen(it) }) },
            )

            SectionLabel("Programs")
            if (data.programs.isEmpty()) {
                EmptyNote("No programs yet. Tap NEW PROGRAM to begin.")
            }
            data.programs.forEach { p ->
                ListRow(
                    title = p.name,
                    detail = plural(p.workouts.size, "workout"),
                    onClick = { navigateTo(screenFactory = { ProgramScreen(it, p.id) }) },
                )
            }
        }
    }
}
