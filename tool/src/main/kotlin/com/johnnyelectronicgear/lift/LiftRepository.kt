package com.johnnyelectronicgear.lift

import android.util.Log
import com.thelightphone.sdk.LightFileShare
import com.thelightphone.sdk.SealedLightContext
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/**
 * Holds all of LIFT's data in memory and saves it to a JSON file in the tool's private storage
 * after every change. Nothing leaves the phone.
 */
class LiftRepository private constructor(
    private val file: File,
    private val fileShare: LightFileShare,
) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val saveScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val saveLock = Mutex()

    private val _data = MutableStateFlow(load())
    val data: StateFlow<LiftData> = _data.asStateFlow()

    private fun load(): LiftData = try {
        if (file.exists()) json.decodeFromString(LiftData.serializer(), file.readText()) else LiftData()
    } catch (e: Exception) {
        Log.e(TAG, "Could not read saved data, keeping a backup and starting fresh", e)
        file.copyTo(File(file.parentFile, "$FILE_NAME.broken"), overwrite = true)
        LiftData()
    }

    private fun update(transform: (LiftData) -> LiftData) {
        val newData = synchronized(this) {
            transform(_data.value).also { _data.value = it }
        }
        saveScope.launch {
            saveLock.withLock {
                // only write the newest state; skip if a later change already superseded this one
                if (_data.value !== newData) return@withLock
                val tmp = File(file.parentFile, "$FILE_NAME.tmp")
                tmp.writeText(json.encodeToString(LiftData.serializer(), newData))
                if (!tmp.renameTo(file)) {
                    file.writeText(tmp.readText())
                    tmp.delete()
                }
                writeExports(newData)
            }
        }
    }

    /** refreshes the CSV / Markdown files that the Tool Manager offers for download */
    private fun writeExports(data: LiftData) {
        try {
            Exports.files(data).forEach { (name, content) ->
                fileShare.write("${Exports.DIR}/$name") { it.write(content) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Could not write export files", e)
        }
    }

    /** imports every CSV waiting in the Tool Manager import folder; returns a summary or null */
    fun importPending(): String? {
        val files = fileShare.list(Imports.DIR).filter { it.isFile }
        if (files.isEmpty()) return null
        val messages = mutableListOf<String>()
        files.forEach { f ->
            val path = "${Imports.DIR}/${f.name}"
            val text = fileShare.read(path) { it.readText() }
            if (text != null) {
                var summary = ""
                update { d ->
                    val result = Imports.importCsv(d, text)
                    summary = result.summary
                    result.data
                }
                messages += "${f.name}: $summary"
            }
            fileShare.delete(path)
        }
        return messages.joinToString("\n")
    }

    /** writes the export files once, e.g. on first launch before anything changed */
    fun refreshExports() {
        saveScope.launch {
            saveLock.withLock { writeExports(_data.value) }
        }
    }

    // ── lookups ──────────────────────────────────────────────────────

    fun program(programId: Long): Program? = _data.value.programs.find { it.id == programId }

    fun workout(programId: Long, workoutId: Long): Workout? =
        program(programId)?.workouts?.find { it.id == workoutId }

    fun exercise(programId: Long, workoutId: Long, exerciseId: Long): Exercise? =
        workout(programId, workoutId)?.exercises?.find { it.id == exerciseId }

    // ── programs ─────────────────────────────────────────────────────

    fun addProgram(name: String) = update { d ->
        d.copy(programs = d.programs + Program(d.nextId, name), nextId = d.nextId + 1)
    }

    fun renameProgram(programId: Long, name: String) = updateProgram(programId) { it.copy(name = name) }

    fun deleteProgram(programId: Long) = update { d ->
        d.copy(programs = d.programs.filterNot { it.id == programId })
    }

    private fun updateProgram(programId: Long, transform: (Program) -> Program) = update { d ->
        d.copy(programs = d.programs.map { if (it.id == programId) transform(it) else it })
    }

    // ── workouts ─────────────────────────────────────────────────────

    fun addWorkout(programId: Long, name: String) = update { d ->
        d.copy(
            programs = d.programs.map { p ->
                if (p.id == programId) p.copy(workouts = p.workouts + Workout(d.nextId, name)) else p
            },
            nextId = d.nextId + 1,
        )
    }

    fun renameWorkout(programId: Long, workoutId: Long, name: String) =
        updateWorkout(programId, workoutId) { it.copy(name = name) }

    fun deleteWorkout(programId: Long, workoutId: Long) = updateProgram(programId) { p ->
        p.copy(workouts = p.workouts.filterNot { it.id == workoutId })
    }

    private fun updateWorkout(programId: Long, workoutId: Long, transform: (Workout) -> Workout) =
        updateProgram(programId) { p ->
            p.copy(workouts = p.workouts.map { if (it.id == workoutId) transform(it) else it })
        }

    // ── exercises ────────────────────────────────────────────────────

    /** adds an exercise with one empty set and returns its id */
    fun addExercise(programId: Long, workoutId: Long, name: String): Long {
        var newId = 0L
        update { d ->
            newId = d.nextId
            val exercise = Exercise(id = newId, name = name, sets = listOf(WorkoutSet(repRange = "8-12")))
            d.copy(
                programs = d.programs.map { p ->
                    if (p.id != programId) p
                    else p.copy(
                        workouts = p.workouts.map { w ->
                            if (w.id == workoutId) w.copy(exercises = w.exercises + exercise) else w
                        },
                    )
                },
                nextId = d.nextId + 1,
            )
        }
        return newId
    }

    fun updateExercise(
        programId: Long,
        workoutId: Long,
        exerciseId: Long,
        transform: (Exercise) -> Exercise,
    ) = updateWorkout(programId, workoutId) { w ->
        w.copy(exercises = w.exercises.map { if (it.id == exerciseId) transform(it) else it })
    }

    fun deleteExercise(programId: Long, workoutId: Long, exerciseId: Long) =
        updateWorkout(programId, workoutId) { w ->
            w.copy(exercises = w.exercises.filterNot { it.id == exerciseId })
        }

    /** moves an exercise one place up (-1) or down (+1) */
    fun moveExercise(programId: Long, workoutId: Long, exerciseId: Long, direction: Int) =
        updateWorkout(programId, workoutId) { w ->
            val list = w.exercises.toMutableList()
            val from = list.indexOfFirst { it.id == exerciseId }
            val to = from + direction
            if (from < 0 || to !in list.indices) return@updateWorkout w
            list.add(to, list.removeAt(from))
            w.copy(exercises = list)
        }

    // ── sets ─────────────────────────────────────────────────────────

    fun addSet(programId: Long, workoutId: Long, exerciseId: Long) =
        updateExercise(programId, workoutId, exerciseId) { ex ->
            val template = if (ex.straightSets) ex.sets.firstOrNull() else ex.sets.lastOrNull()
            val newSet = template?.copy(status = SetStatus.NONE) ?: WorkoutSet(repRange = "8-12")
            ex.copy(sets = ex.sets + newSet)
        }

    fun updateSet(
        programId: Long,
        workoutId: Long,
        exerciseId: Long,
        index: Int,
        transform: (WorkoutSet) -> WorkoutSet,
    ) = updateExercise(programId, workoutId, exerciseId) { ex ->
        ex.copy(sets = ex.sets.mapIndexed { i, s -> if (i == index) transform(s) else s })
            .let { if (index == 0) it.syncedToFirstSet() else it }
    }

    fun cycleSetStatus(programId: Long, workoutId: Long, exerciseId: Long, index: Int) =
        updateExercise(programId, workoutId, exerciseId) { ex ->
            ex.copy(sets = ex.sets.mapIndexed { i, s -> if (i == index) s.copy(status = s.status.next()) else s })
        }

    fun deleteSet(programId: Long, workoutId: Long, exerciseId: Long, index: Int) =
        updateExercise(programId, workoutId, exerciseId) { ex ->
            ex.copy(sets = ex.sets.filterIndexed { i, _ -> i != index })
        }

    // ── log ──────────────────────────────────────────────────────────

    /**
     * Saves a copy of the workout (with each set's done/failed mark) to the log, then clears the
     * marks so the workout is ready for next time.
     */
    fun completeWorkout(programId: Long, workoutId: Long, date: String) = update { d ->
        val program = d.programs.find { it.id == programId } ?: return@update d
        val workout = program.workouts.find { it.id == workoutId } ?: return@update d
        val entry = LogEntry(
            id = d.nextId,
            date = date,
            programName = program.name,
            workoutName = workout.name,
            exercises = workout.exercises,
        )
        // newest date first; same-day entries keep the latest on top
        val insertAt = d.log.indexOfFirst { it.date <= date }.let { if (it < 0) d.log.size else it }
        val newLog = d.log.toMutableList().apply { add(insertAt, entry) }
        val cleared = workout.copy(
            exercises = workout.exercises.map { ex ->
                ex.copy(sets = ex.sets.map { it.copy(status = SetStatus.NONE) })
            },
        )
        d.copy(
            programs = d.programs.map { p ->
                if (p.id != programId) p
                else p.copy(workouts = p.workouts.map { if (it.id == workoutId) cleared else it })
            },
            log = newLog,
            nextId = d.nextId + 1,
        )
    }

    fun deleteLogEntry(entryId: Long) = update { d ->
        d.copy(log = d.log.filterNot { it.id == entryId })
    }

    companion object {
        private const val TAG = "LiftRepository"
        private const val FILE_NAME = "lift-data.json"

        @Volatile
        private var instance: LiftRepository? = null

        fun get(context: SealedLightContext): LiftRepository =
            instance ?: synchronized(this) {
                instance ?: LiftRepository(File(context.filesDir, FILE_NAME), context.fileShare)
                    .also { instance = it }
            }
    }
}
