package agdesigns.elevatefitness.data.db

import agdesigns.elevatefitness.data.PreferenceRepository
import agdesigns.elevatefitness.data.dataStore
import agdesigns.elevatefitness.data.db.entity.Exercise
import agdesigns.elevatefitness.data.db.entity.ExerciseRecord
import agdesigns.elevatefitness.data.db.entity.ProgramExercise
import agdesigns.elevatefitness.data.db.entity.WorkoutExercise
import agdesigns.elevatefitness.data.db.entity.WorkoutPlan
import agdesigns.elevatefitness.data.db.entity.WorkoutProgram
import agdesigns.elevatefitness.data.db.entity.WorkoutRecord
import agdesigns.elevatefitness.shared.Equipment
import agdesigns.elevatefitness.shared.SetType
import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SeederEntryPoint {
    fun preferenceRepository(): PreferenceRepository
}

/**
 * Auto-seeder for Oleksiy's ACDM v2.3 training program in Elevate Fitness.
 * Accurately reflects ACDM Full Body v2.3 routines from Hevy:
 *  - Day A: 12 exercises (Elliptical 5m, Lat Pulldown, Incline DB Press 30°, Seated Cable Row,
 *           Leg Press 45°, Seated Calf Raise, Face Pull, Hammer Curl, GHD Back Extension,
 *           Pallof Press, Cycling 12m, Dead Hang 84s).
 *  - Day B: 13 exercises (Elliptical 5m, Incline DB Press 30°, Chest Fly Pec Deck, Lat Pulldown,
 *           Seated Cable Row, Seated Leg Curl, Leg Extension, Cable Lateral Raise, Face Pull,
 *           Triceps Rope Pushdown, Hanging Knee Raise, Cycling 12m, Dead Hang 84s).
 *  - Clean wipe & reload: clears old plans, programs, and records, re-inserting accurate routines
 *    and complete November 2026 workout history.
 */
object AcdmRoutineSeeder {
    private const val TAG = "AcdmRoutineSeeder"

    const val PLAN_NAME = "[AI] ACDM Full Body (Олексій v2.3)"
    const val PROGRAM_A_NAME = "[AI] ACDM Full Body A — Базовий v2.3"
    const val PROGRAM_B_NAME = "[AI] ACDM Full Body B — Плечі + Руки + Памп v2.3"

    // Incrementing forces a clean wipe of old duplicate/corrupted routines & history
    private const val SEEDER_VERSION = 5

    suspend fun seedAcdmRoutinesIfMissing(database: WorkoutDatabase, context: Context? = null) {
        // 0. Check preference if this seeder version has already cleanly wiped & seeded
        var needsCleanWipe = false
        if (context != null) {
            val currentSeededVersion = context.dataStore.data.first()[intPreferencesKey("acdm_seeder_version")] ?: 0
            if (currentSeededVersion < SEEDER_VERSION) {
                needsCleanWipe = true
            }
        }

        if (needsCleanWipe) {
            Log.i(TAG, "Clean wipe requested (v$SEEDER_VERSION): clearing old plans, programs, and workout history...")
            try {
                val db = database.openHelper.writableDatabase
                db.execSQL("DELETE FROM WorkoutAchievement")
                db.execSQL("DELETE FROM ExerciseRecord")
                db.execSQL("DELETE FROM WorkoutExercise")
                db.execSQL("DELETE FROM WorkoutRecord")
                db.execSQL("DELETE FROM programexercise")
                db.execSQL("DELETE FROM program")
                db.execSQL("DELETE FROM plan")
            } catch (e: Exception) {
                Log.e(TAG, "Error during clean wipe: ", e)
            }
        }

        val existingPlans = database.workoutPlanDao.getPlans().first()
        var plan = existingPlans.find { it.name == PLAN_NAME }

        // Helper to find exercise by nameResKey or custom name
        suspend fun getExerciseId(resKey: String, customName: String = ""): Long? {
            if (resKey.isNotEmpty()) {
                val byRes = database.exerciseDao.getExerciseByNameResKey(resKey)?.exerciseId
                if (byRes != null) return byRes
            }
            if (customName.isNotEmpty()) {
                val byName = database.exerciseDao.getExerciseByName(customName)?.exerciseId
                if (byName != null) return byName
            }
            return null
        }

        // 1. Ensure custom exercises exist:
        var pallofExercise = database.exerciseDao.getExerciseByName("Cable Pallof Press")
        if (pallofExercise == null) {
            val customPallof = Exercise(
                name = "Cable Pallof Press",
                nameResKey = "exercise_cable_pallof_press_name",
                equipment = Equipment.CABLES,
                primaryMuscle = Exercise.Muscle.ABS,
                secondaryMuscles = emptyList(),
                imageResKey = "cable_crunch",
                difficulty = Exercise.ExerciseDifficulty.BEGINNER,
                description = "Блок на рівні грудей, анти-ротація кору, видих на зусиллі без затримки дихання.",
                descriptionResKey = "exercise_cable_pallof_press_desc",
                userDefined = true,
                muscleRegion = Exercise.MuscleRegion.OBLIQUES
            )
            val pallofId = database.exerciseDao.insert(customPallof)
            pallofExercise = customPallof.copy(exerciseId = pallofId)
        }

        var ellipticalExercise = database.exerciseDao.getExerciseByName("Elliptical Trainer")
        if (ellipticalExercise == null) {
            val customElliptical = Exercise(
                name = "Elliptical Trainer",
                nameResKey = "exercise_elliptical_trainer_name",
                equipment = Equipment.MACHINE,
                primaryMuscle = Exercise.Muscle.EVERYTHING,
                secondaryMuscles = listOf(Exercise.Muscle.QUADRICEPS, Exercise.Muscle.CALVES),
                imageResKey = "sit_ups",
                difficulty = Exercise.ExerciseDifficulty.BEGINNER,
                description = "Орбітрек (кардіо / розминка / зона 2 ЧСС 115–125).",
                descriptionResKey = "exercise_elliptical_trainer_desc",
                userDefined = true,
                isDurationBased = true,
                muscleRegion = Exercise.MuscleRegion.PRIMARY
            )
            val elId = database.exerciseDao.insert(customElliptical)
            ellipticalExercise = customElliptical.copy(exerciseId = elId)
        }

        var bikeExercise = database.exerciseDao.getExerciseByName("Stationary Bike")
        if (bikeExercise == null) {
            val customBike = Exercise(
                name = "Stationary Bike",
                nameResKey = "exercise_stationary_bike_name",
                equipment = Equipment.MACHINE,
                primaryMuscle = Exercise.Muscle.QUADRICEPS,
                secondaryMuscles = listOf(Exercise.Muscle.CALVES, Exercise.Muscle.GLUTES),
                imageResKey = "sit_ups",
                difficulty = Exercise.ExerciseDifficulty.BEGINNER,
                description = "Велотренажер (заминка 12 хв, ЧСС 115–128).",
                descriptionResKey = "exercise_stationary_bike_desc",
                userDefined = true,
                isDurationBased = true,
                muscleRegion = Exercise.MuscleRegion.PRIMARY
            )
            val bikeId = database.exerciseDao.insert(customBike)
            bikeExercise = customBike.copy(exerciseId = bikeId)
        }

        var deadHangExercise = database.exerciseDao.getExerciseByName("Dead Hang")
        if (deadHangExercise == null) {
            val customDeadHang = Exercise(
                name = "Dead Hang",
                nameResKey = "exercise_dead_hang_name",
                equipment = Equipment.BODY_WEIGHT,
                primaryMuscle = Exercise.Muscle.BACK,
                secondaryMuscles = listOf(Exercise.Muscle.ABS, Exercise.Muscle.BICEPS),
                imageResKey = "pull_up",
                difficulty = Exercise.ExerciseDifficulty.BEGINNER,
                description = "Пасивний вис на турніку (декомпресія хребта 84 сек) без дискомфорту в плечах.",
                descriptionResKey = "exercise_dead_hang_desc",
                userDefined = true,
                isDurationBased = true,
                muscleRegion = Exercise.MuscleRegion.LATS
            )
            val hangId = database.exerciseDao.insert(customDeadHang)
            deadHangExercise = customDeadHang.copy(exerciseId = hangId)
        }

        // 2. Define Day A & B specs
        val exercisesA = getDayAExercises(ellipticalExercise.exerciseId, pallofExercise.exerciseId, bikeExercise.exerciseId, deadHangExercise.exerciseId)
        val exercisesB = getDayBExercises(ellipticalExercise.exerciseId, bikeExercise.exerciseId, deadHangExercise.exerciseId)

        var programAId: Long = 0L
        var programBId: Long = 0L

        if (plan == null) {
            Log.i(TAG, "Creating clean ACDM Full Body v2.3 Plan...")
            val newPlan = WorkoutPlan(
                name = PLAN_NAME,
                creationDate = ZonedDateTime.now(),
                currentProgram = 0,
                archived = false
            )
            val newPlanId = database.workoutPlanDao.insert(newPlan)
            plan = newPlan.copy(planId = newPlanId)

            val programA = WorkoutProgram(
                extPlanId = newPlanId,
                orderInWorkoutPlan = 0,
                name = PROGRAM_A_NAME
            )
            programAId = database.workoutProgramDao.insert(programA)

            val programB = WorkoutProgram(
                extPlanId = newPlanId,
                orderInWorkoutPlan = 1,
                name = PROGRAM_B_NAME
            )
            programBId = database.workoutProgramDao.insert(programB)
        } else {
            val existingPrograms = database.workoutProgramDao.getPrograms(plan.planId).first()
            programAId = existingPrograms.find { it.name == PROGRAM_A_NAME }?.programId ?: 0L
            programBId = existingPrograms.find { it.name == PROGRAM_B_NAME }?.programId ?: 0L

            if (programAId == 0L) {
                val programA = WorkoutProgram(
                    extPlanId = plan.planId,
                    orderInWorkoutPlan = 0,
                    name = PROGRAM_A_NAME
                )
                programAId = database.workoutProgramDao.insert(programA)
            }
            if (programBId == 0L) {
                val programB = WorkoutProgram(
                    extPlanId = plan.planId,
                    orderInWorkoutPlan = 1,
                    name = PROGRAM_B_NAME
                )
                programBId = database.workoutProgramDao.insert(programB)
            }
        }

        // 2b. Always ensure Program A and Program B exercises are cleanly populated in order
        insertProgramExercises(database, programAId, exercisesA) { getExerciseId(it) }
        insertProgramExercises(database, programBId, exercisesB) { getExerciseId(it) }

        // 3. Seed complete November 2026 workout history
        val allHistoricRecords = database.exerciseRecordDao.getAll()
        val hasNovHistory = allHistoricRecords.any { it.date.year == 2026 && it.date.monthValue == 11 }

        if (!hasNovHistory && programAId != 0L) {
            Log.i(TAG, "Seeding all November 2026 workouts with full records and history...")
            seedNovemberHistory(database, programAId, programBId) { resKey, name -> getExerciseId(resKey, name) }
            Log.i(TAG, "Successfully seeded all 4 November 2026 workouts!")
        }

        // 4. Update preferences: set active plan and save seeded version
        if (context != null && plan != null) {
            try {
                val appContext = context.applicationContext ?: context
                val entryPoint = EntryPointAccessors.fromApplication(appContext, SeederEntryPoint::class.java)
                val pref = entryPoint.preferenceRepository()
                pref.setCurrentPlanIfNone(plan.planId, overrideValue = true)
                Log.i(TAG, "Successfully set active plan to ${plan.planId} in PreferenceRepository")
            } catch (e: Exception) {
                Log.w(TAG, "Could not update preferences via EntryPoint: ", e)
                try {
                    val pref = PreferenceRepository(context.dataStore, context)
                    pref.setCurrentPlanIfNone(plan.planId, overrideValue = true)
                } catch (e2: Exception) {
                    Log.w(TAG, "Fallback preference update failed: ", e2)
                }
            }
            try {
                context.dataStore.edit { settings ->
                    settings[intPreferencesKey("acdm_seeder_version")] = SEEDER_VERSION
                }
            } catch (e: Exception) {
                Log.w(TAG, "Could not update seeder version", e)
            }
        }

        Log.i(TAG, "Successfully processed ACDM Full Body v2.3 routines in Elevate Fitness!")
    }

    private suspend fun insertProgramExercises(
        database: WorkoutDatabase,
        programId: Long,
        specs: List<ProgramExerciseSpec>,
        getExId: suspend (String) -> Long?
    ) {
        database.programExerciseDao.deleteForProgram(programId)

        specs.forEachIndexed { index, spec ->
            val exerciseId = spec.customExerciseId ?: getExId(spec.nameResKey)
            if (exerciseId != null) {
                val peId = database.programExerciseDao.upsert(
                    ProgramExercise(
                        extProgramId = programId,
                        extExerciseId = exerciseId,
                        orderInProgram = index,
                        reps = spec.reps,
                        rest = spec.rest,
                        note = spec.note,
                        variationResKey = spec.variationResKey,
                        overriddenDurationBased = spec.isDurationBased,
                        setTypes = List(spec.reps.size) { SetType.NORMAL }
                    )
                )
                Log.d(TAG, "Program $programId: inserted exercise #${index + 1} (id=$exerciseId, peId=$peId, nameResKey=${spec.nameResKey})")
            } else {
                Log.e(TAG, "Program $programId: FAILED to resolve exercise for spec index $index (nameResKey=${spec.nameResKey})")
            }
        }
    }

    private suspend fun seedNovemberHistory(
        database: WorkoutDatabase,
        programAId: Long,
        programBId: Long,
        getExId: suspend (String, String) -> Long?
    ) {
        val sessions = getNovemberHistoricSessions()
        sessions.forEach { session ->
            val targetProgramId = if (session.isDayA) programAId else programBId
            if (targetProgramId != 0L) {
                val sessionDate = ZonedDateTime.parse(session.dateIso)
                val workoutRecord = WorkoutRecord(
                    extProgramId = targetProgramId,
                    startDate = sessionDate,
                    durationSeconds = session.durationSeconds,
                    activeTimeSeconds = session.durationSeconds - 600L,
                    intensityPercent = session.intensityPercent,
                    volume = session.volume,
                    calories = session.calories
                )
                val workoutId = database.workoutRecordDao.insert(workoutRecord)

                session.exercises.forEachIndexed { index, exData ->
                    val exId = getExId(exData.resKey, exData.name)
                    if (exId != null) {
                        val weId = database.workoutExerciseDao.insert(
                            WorkoutExercise(
                                extWorkoutId = workoutId,
                                extExerciseId = exId,
                                name = exData.name,
                                nameResKey = exData.resKey,
                                image = 0,
                                imageResKey = "",
                                description = "",
                                descriptionResKey = "",
                                equipment = exData.equipment,
                                orderInProgram = index,
                                reps = exData.reps,
                                rest = exData.rests,
                                note = "",
                                variation = "",
                                variationResKey = exData.varKey,
                                overriddenDurationBased = exData.isDurationBased,
                                setTypes = List(exData.reps.size) { SetType.NORMAL }
                            )
                        )
                        database.exerciseRecordDao.insert(
                            ExerciseRecord(
                                extExerciseId = exId,
                                extWorkoutId = workoutId,
                                extWorkoutExerciseId = weId,
                                exerciseInWorkout = index,
                                date = sessionDate,
                                reps = exData.reps,
                                weights = exData.weights,
                                variation = "",
                                variationResKey = exData.varKey,
                                rest = exData.rests,
                                tare = 0f,
                                overriddenDurationBased = exData.isDurationBased,
                                setTypes = List(exData.reps.size) { SetType.NORMAL },
                                trackingResults = emptyList()
                            )
                        )
                    }
                }
            }
        }
    }

    private fun getDayAExercises(ellipticalId: Long, pallofId: Long, bikeId: Long, deadHangId: Long): List<ProgramExerciseSpec> = listOf(
        ProgramExerciseSpec(customExerciseId = ellipticalId, nameResKey = "", reps = listOf(300), weights = listOf(0.0f), rest = listOf(0), note = "Розминка: 5 хв на орбітреку, цільова ЧСС 115–125 уд/хв.", isDurationBased = true),
        ProgramExerciseSpec(nameResKey = "exercise_lat_pulldown_name", variationResKey = "exercise_variation_lat_pulldown_vbar", reps = listOf(12, 12, 12), weights = listOf(30.0f, 30.0f, 30.0f), rest = listOf(90, 90, 90), note = "Вага: 30.0 кг. Строго паралельний / нейтральний хват. Лікті тягнути до кишень."),
        ProgramExerciseSpec(nameResKey = "exercise_dumbbell_bench_press_name", variationResKey = "exercise_variation_dumbbell_incline", reps = listOf(10, 10, 10), weights = listOf(12.5f, 12.5f, 12.5f), rest = listOf(90, 90, 90), note = "Вага: 12.5 кг (3×10). Лава 30°, нейтральний хват, лікті ~45°. Якщо RPE >= 9 — повернутися до 10 кг."),
        ProgramExerciseSpec(nameResKey = "exercise_cable_row_name", variationResKey = "", reps = listOf(12, 12, 12), weights = listOf(50.0f, 50.0f, 50.0f), rest = listOf(90, 90, 90), note = "Вага: 50.0 кг. Паралельна рукоятка (V-хват), пауза лопаток ззаду на 1 сек (RPE 7.5)."),
        ProgramExerciseSpec(nameResKey = "exercise_leg_press_name", variationResKey = "", reps = listOf(12, 12, 12), weights = listOf(45.0f, 50.0f, 50.0f), rest = listOf(120, 120, 120), note = "Вага: 45 кг × 12, потім 50 кг 2×12. Стопи у верхній третині платформи, таз не відривати."),
        ProgramExerciseSpec(nameResKey = "exercise_machine_calf_raises_name", variationResKey = "", reps = listOf(15, 15), weights = listOf(10.0f, 10.0f), rest = listOf(60, 60), note = "Вага: 10.0 кг (2×15). Повна амплітуда, розтягнення внизу, пауза вгорі 1 сек."),
        ProgramExerciseSpec(nameResKey = "exercise_cable_face_pull_name", variationResKey = "", reps = listOf(15, 15), weights = listOf(10.0f, 10.0f), rest = listOf(90, 90), note = "Вага: 10.0 кг строго (2×15). Канат до рівня скронь, великі пальці назад. Без автопідвищення!"),
        ProgramExerciseSpec(nameResKey = "exercise_dumbbell_curl_name", variationResKey = "exercise_variation_alternating", reps = listOf(12, 12, 12), weights = listOf(7.5f, 7.5f, 7.5f), rest = listOf(90, 90, 90), note = "Вага: 7.5 кг (3×12). Нейтральний хват (молоток), опускання 2 сек, лікті стабільні."),
        ProgramExerciseSpec(nameResKey = "exercise_hyperextensions_name", variationResKey = "", reps = listOf(12, 12), weights = listOf(0.0f, 0.0f), rest = listOf(90, 90), note = "Власна вага (2×12). Рух від кульшових суглобів, без перерозгинання попереку."),
        ProgramExerciseSpec(customExerciseId = pallofId, nameResKey = "", reps = listOf(12, 12), weights = listOf(20.0f, 20.0f), rest = listOf(75, 75), note = "Вага: 20.0 кг (2×12). Блок на рівні грудей, стабілізація кору, видих на зусиллі."),
        ProgramExerciseSpec(customExerciseId = bikeId, nameResKey = "", reps = listOf(720), weights = listOf(0.0f), rest = listOf(0), note = "Заминка: 12 хв на велотренажері в зоні 115–128 уд/хв. Не форсувати темп.", isDurationBased = true),
        ProgramExerciseSpec(customExerciseId = deadHangId, nameResKey = "", reps = listOf(84), weights = listOf(0.0f), rest = listOf(0), note = "Декомпресія: 84 сек пасивного вису. Лише без дискомфорту в плечах і ліктях.", isDurationBased = true)
    )

    private fun getDayBExercises(ellipticalId: Long, bikeId: Long, deadHangId: Long): List<ProgramExerciseSpec> = listOf(
        ProgramExerciseSpec(customExerciseId = ellipticalId, nameResKey = "", reps = listOf(300), weights = listOf(0.0f), rest = listOf(0), note = "Розминка: 5 хв на орбітреку, цільова ЧСС 115–125 уд/хв.", isDurationBased = true),
        ProgramExerciseSpec(nameResKey = "exercise_dumbbell_bench_press_name", variationResKey = "exercise_variation_dumbbell_incline", reps = listOf(12, 12, 12), weights = listOf(10.0f, 10.0f, 10.0f), rest = listOf(90, 90, 90), note = "Вага: 10.0 кг (3×12). Лава 30°, нейтральний хват, лікті ~45° до корпусу."),
        ProgramExerciseSpec(nameResKey = "exercise_machine_fly_name", variationResKey = "", reps = listOf(12, 12, 12), weights = listOf(30.0f, 30.0f, 30.0f), rest = listOf(90, 90, 90), note = "Вага: 30.0 кг (3×12). Плавне розведення, лікті злегка зігнуті й зафіксовані, без болю в плечах."),
        ProgramExerciseSpec(nameResKey = "exercise_lat_pulldown_name", variationResKey = "exercise_variation_lat_pulldown_vbar", reps = listOf(12, 12, 12), weights = listOf(30.0f, 30.0f, 30.0f), rest = listOf(90, 90, 90), note = "Вага: 30.0 кг (3×12). Тільки нейтральний/паралельний хват для захисту суглобів."),
        ProgramExerciseSpec(nameResKey = "exercise_cable_row_name", variationResKey = "", reps = listOf(12, 12, 12), weights = listOf(50.0f, 50.0f, 50.0f), rest = listOf(90, 90, 90), note = "Вага: 50.0 кг (3×12). V-рукоятка, паралельний хват, фіксація лопаток."),
        ProgramExerciseSpec(nameResKey = "exercise_machine_leg_curl_name", variationResKey = "", reps = listOf(12, 12, 12), weights = listOf(30.0f, 30.0f, 30.0f), rest = listOf(90, 90, 90), note = "Вага: 30.0 кг (3×12). Біцепс стегна, плавний підконтрольний рух."),
        ProgramExerciseSpec(nameResKey = "exercise_machine_leg_extension_name", variationResKey = "", reps = listOf(12, 12), weights = listOf(20.0f, 30.0f), rest = listOf(90, 90), note = "Вага: 20 кг × 12, 30 кг × 12. Плавно, без клацання та силового блокування колін. Не підвищувати."),
        ProgramExerciseSpec(nameResKey = "exercise_cable_side_raise_name", variationResKey = "", reps = listOf(12), weights = listOf(2.5f), rest = listOf(90), note = "Вага: 2.5 кг (1×12–15 на руку). Слабша рука першою! RPE 5–6, у площині лопатки, без ривків."),
        ProgramExerciseSpec(nameResKey = "exercise_cable_face_pull_name", variationResKey = "", reps = listOf(15, 15), weights = listOf(10.0f, 10.0f), rest = listOf(90, 90), note = "Вага: строго 10.0 кг (2×15). Не компенсувати ним навантаження на дельту."),
        ProgramExerciseSpec(nameResKey = "exercise_cable_pushdown_name", variationResKey = "exercise_variation_rope", reps = listOf(12, 12, 12), weights = listOf(15.0f, 15.0f, 15.0f), rest = listOf(120, 120, 120), note = "Вага: 15.0 кг (3×12). Канат розводити внизу, лікті притиснуті до корпусу."),
        ProgramExerciseSpec(nameResKey = "exercise_knee_raises_name", variationResKey = "", reps = listOf(12, 12, 12), weights = listOf(0.0f, 0.0f, 0.0f), rest = listOf(75, 75, 75), note = "Власна вага (3×12). В упорі на ліктях (Captain's Chair), підкручувати таз до грудей."),
        ProgramExerciseSpec(customExerciseId = bikeId, nameResKey = "", reps = listOf(720), weights = listOf(0.0f), rest = listOf(0), note = "Заминка: 12 хв на велотренажері в зоні 115–128 уд/хв. Заспокоєння пульсу.", isDurationBased = true),
        ProgramExerciseSpec(customExerciseId = deadHangId, nameResKey = "", reps = listOf(84), weights = listOf(0.0f), rest = listOf(0), note = "Декомпресія: 84 сек пасивного вису на турніку.", isDurationBased = true)
    )


    private data class HistoricSessionData(
        val isDayA: Boolean,
        val dateIso: String,
        val durationSeconds: Long,
        val intensityPercent: Float,
        val volume: Double,
        val calories: Float,
        val exercises: List<HistoricExerciseData>
    )

    private data class HistoricExerciseData(
        val name: String,
        val resKey: String,
        val varKey: String = "",
        val equipment: Equipment,
        val isDurationBased: Boolean,
        val reps: List<Int>,
        val weights: List<Float>,
        val rests: List<Int>
    )

    private fun getNovemberHistoricSessions(): List<HistoricSessionData> = listOf(
        HistoricSessionData(
            isDayA = true,
            dateIso = "2026-11-16T20:06:00+02:00",
            durationSeconds = 4380L,
            intensityPercent = 75f,
            volume = 7500.0,
            calories = 486.7f,
            exercises = listOf(
                HistoricExerciseData(
                    name = "Lat Pulldown (Cable)",
                    resKey = "exercise_lat_pulldown_name",
                    varKey = "exercise_variation_lat_pulldown_vbar",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(25.0f, 35.0f, 35.0f),
                    rests = listOf(102, 133, 133)
                ),
                HistoricExerciseData(
                    name = "Incline Bench Press (Dumbbell)",
                    resKey = "exercise_dumbbell_bench_press_name",
                    varKey = "exercise_variation_dumbbell_incline",
                    equipment = Equipment.DUMBBELL,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(10.0f, 10.0f, 10.0f),
                    rests = listOf(263, 123, 177)
                ),
                HistoricExerciseData(
                    name = "Seated Cable Row - V Grip (Cable)",
                    resKey = "exercise_cable_row_name",
                    varKey = "",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(15, 15, 15),
                    weights = listOf(40.0f, 50.0f, 50.0f),
                    rests = listOf(118, 100, 158)
                ),
                HistoricExerciseData(
                    name = "Leg Press (Machine)",
                    resKey = "exercise_leg_press_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(40.0f, 45.0f, 45.0f),
                    rests = listOf(108, 199, 152)
                ),
                HistoricExerciseData(
                    name = "Seated Calf Raise",
                    resKey = "exercise_machine_calf_raises_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = false,
                    reps = listOf(15, 15),
                    weights = listOf(0.0f, 10.0f),
                    rests = listOf(165, 108)
                ),
                HistoricExerciseData(
                    name = "Face Pull",
                    resKey = "exercise_cable_face_pull_name",
                    varKey = "",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(15, 15, 15),
                    weights = listOf(20.0f, 30.0f, 30.0f),
                    rests = listOf(244, 113, 82)
                ),
                HistoricExerciseData(
                    name = "Hammer Curl (Dumbbell)",
                    resKey = "exercise_dumbbell_curl_name",
                    varKey = "exercise_variation_alternating",
                    equipment = Equipment.DUMBBELL,
                    isDurationBased = false,
                    reps = listOf(12, 12),
                    weights = listOf(7.5f, 7.5f),
                    rests = listOf(230, 122)
                ),
                HistoricExerciseData(
                    name = "Back Extension (Hyperextension)",
                    resKey = "exercise_hyperextensions_name",
                    varKey = "",
                    equipment = Equipment.BODY_WEIGHT,
                    isDurationBased = false,
                    reps = listOf(12, 12),
                    weights = listOf(0.0f, 0.0f),
                    rests = listOf(188, 165)
                ),
                HistoricExerciseData(
                    name = "Cable Core Pallof Press",
                    resKey = "exercise_cable_pallof_press_name",
                    varKey = "",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(12, 15),
                    weights = listOf(30.0f, 30.0f),
                    rests = listOf(53, 130)
                ),
            )
        ),
        HistoricSessionData(
            isDayA = false,
            dateIso = "2026-11-19T19:49:00+02:00",
            durationSeconds = 5100L,
            intensityPercent = 78f,
            volume = 6172.0,
            calories = 589.3f,
            exercises = listOf(
                HistoricExerciseData(
                    name = "Elliptical Trainer",
                    resKey = "exercise_elliptical_trainer_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = true,
                    reps = listOf(300),
                    weights = listOf(0.0f),
                    rests = listOf(90)
                ),
                HistoricExerciseData(
                    name = "Incline Bench Press (Dumbbell)",
                    resKey = "exercise_dumbbell_bench_press_name",
                    varKey = "exercise_variation_dumbbell_incline",
                    equipment = Equipment.DUMBBELL,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(10.0f, 10.0f, 10.0f),
                    rests = listOf(58, 187, 74)
                ),
                HistoricExerciseData(
                    name = "Chest Fly (Machine)",
                    resKey = "exercise_machine_fly_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(25.0f, 30.0f, 30.0f),
                    rests = listOf(60, 116, 105)
                ),
                HistoricExerciseData(
                    name = "Lat Pulldown (Cable)",
                    resKey = "exercise_lat_pulldown_name",
                    varKey = "exercise_variation_lat_pulldown_vbar",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(25.0f, 30.0f, 30.0f),
                    rests = listOf(160, 103, 158)
                ),
                HistoricExerciseData(
                    name = "Seated Cable Row - V Grip (Cable)",
                    resKey = "exercise_cable_row_name",
                    varKey = "",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(44.5f, 50.0f, 50.0f),
                    rests = listOf(89, 115, 114)
                ),
                HistoricExerciseData(
                    name = "Seated Leg Curl (Machine)",
                    resKey = "exercise_machine_leg_curl_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(25.0f, 30.0f, 30.0f),
                    rests = listOf(115, 107, 68)
                ),
                HistoricExerciseData(
                    name = "Face Pull",
                    resKey = "exercise_cable_face_pull_name",
                    varKey = "",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(10, 12, 12),
                    weights = listOf(15.0f, 10.0f, 10.0f),
                    rests = listOf(149, 45, 86)
                ),
                HistoricExerciseData(
                    name = "Lateral Raise (Dumbbell)",
                    resKey = "exercise_dumbbell_lateral_raise_name",
                    varKey = "",
                    equipment = Equipment.DUMBBELL,
                    isDurationBased = false,
                    reps = listOf(12, 10, 10),
                    weights = listOf(4.0f, 5.0f, 5.0f),
                    rests = listOf(90, 114, 204)
                ),
                HistoricExerciseData(
                    name = "Triceps Rope Pushdown",
                    resKey = "exercise_cable_pushdown_name",
                    varKey = "exercise_variation_rope",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(10.0f, 15.0f, 15.0f),
                    rests = listOf(70, 64, 191)
                ),
                HistoricExerciseData(
                    name = "Hanging Knee Raise",
                    resKey = "exercise_knee_raises_name",
                    varKey = "",
                    equipment = Equipment.BODY_WEIGHT,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(0.0f, 0.0f, 0.0f),
                    rests = listOf(80, 62, 101)
                ),
                HistoricExerciseData(
                    name = "Elliptical Trainer",
                    resKey = "exercise_elliptical_trainer_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = true,
                    reps = listOf(720),
                    weights = listOf(0.0f),
                    rests = listOf(90)
                ),
                HistoricExerciseData(
                    name = "Dead Hang",
                    resKey = "exercise_dead_hang_name",
                    varKey = "",
                    equipment = Equipment.BODY_WEIGHT,
                    isDurationBased = true,
                    reps = listOf(84),
                    weights = listOf(0.0f),
                    rests = listOf(90)
                ),
            )
        ),
        HistoricSessionData(
            isDayA = true,
            dateIso = "2026-11-23T19:52:00+02:00",
            durationSeconds = 4980L,
            intensityPercent = 77f,
            volume = 6400.0,
            calories = 568.1f,
            exercises = listOf(
                HistoricExerciseData(
                    name = "Elliptical Trainer",
                    resKey = "exercise_elliptical_trainer_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = true,
                    reps = listOf(300),
                    weights = listOf(0.0f),
                    rests = listOf(90)
                ),
                HistoricExerciseData(
                    name = "Lat Pulldown (Cable)",
                    resKey = "exercise_lat_pulldown_name",
                    varKey = "exercise_variation_lat_pulldown_vbar",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(30.0f, 30.0f, 30.0f),
                    rests = listOf(40, 100, 123)
                ),
                HistoricExerciseData(
                    name = "Incline Bench Press (Dumbbell)",
                    resKey = "exercise_dumbbell_bench_press_name",
                    varKey = "exercise_variation_dumbbell_incline",
                    equipment = Equipment.DUMBBELL,
                    isDurationBased = false,
                    reps = listOf(12, 12, 15),
                    weights = listOf(10.0f, 10.0f, 10.0f),
                    rests = listOf(254, 104, 138)
                ),
                HistoricExerciseData(
                    name = "Seated Cable Row - V Grip (Cable)",
                    resKey = "exercise_cable_row_name",
                    varKey = "",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(50.0f, 50.0f, 50.0f),
                    rests = listOf(124, 110, 105)
                ),
                HistoricExerciseData(
                    name = "Leg Press (Machine)",
                    resKey = "exercise_leg_press_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(50.0f, 50.0f, 50.0f),
                    rests = listOf(122, 135, 188)
                ),
                HistoricExerciseData(
                    name = "Seated Calf Raise",
                    resKey = "exercise_machine_calf_raises_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = false,
                    reps = listOf(15, 15),
                    weights = listOf(10.0f, 10.0f),
                    rests = listOf(125, 85)
                ),
                HistoricExerciseData(
                    name = "Face Pull",
                    resKey = "exercise_cable_face_pull_name",
                    varKey = "",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(13, 15),
                    weights = listOf(10.0f, 10.0f),
                    rests = listOf(121, 118)
                ),
                HistoricExerciseData(
                    name = "Hammer Curl (Dumbbell)",
                    resKey = "exercise_dumbbell_curl_name",
                    varKey = "exercise_variation_alternating",
                    equipment = Equipment.DUMBBELL,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(7.5f, 7.5f, 7.5f),
                    rests = listOf(83, 132, 115)
                ),
                HistoricExerciseData(
                    name = "Back Extension (Hyperextension)",
                    resKey = "exercise_hyperextensions_name",
                    varKey = "",
                    equipment = Equipment.BODY_WEIGHT,
                    isDurationBased = false,
                    reps = listOf(12, 12),
                    weights = listOf(0.0f, 0.0f),
                    rests = listOf(236, 100)
                ),
                HistoricExerciseData(
                    name = "Cable Core Pallof Press",
                    resKey = "exercise_cable_pallof_press_name",
                    varKey = "",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(12, 12),
                    weights = listOf(20.0f, 20.0f),
                    rests = listOf(83, 114)
                ),
                HistoricExerciseData(
                    name = "Elliptical Trainer",
                    resKey = "exercise_elliptical_trainer_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = true,
                    reps = listOf(720),
                    weights = listOf(0.0f),
                    rests = listOf(90)
                ),
                HistoricExerciseData(
                    name = "Dead Hang",
                    resKey = "exercise_dead_hang_name",
                    varKey = "",
                    equipment = Equipment.BODY_WEIGHT,
                    isDurationBased = true,
                    reps = listOf(84),
                    weights = listOf(0.0f),
                    rests = listOf(90)
                ),
            )
        ),
        HistoricSessionData(
            isDayA = false,
            dateIso = "2026-11-26T19:16:00+02:00",
            durationSeconds = 5280L,
            intensityPercent = 76f,
            volume = 6840.0,
            calories = 594.5f,
            exercises = listOf(
                HistoricExerciseData(
                    name = "Elliptical Trainer",
                    resKey = "exercise_elliptical_trainer_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = true,
                    reps = listOf(300),
                    weights = listOf(0.0f),
                    rests = listOf(90)
                ),
                HistoricExerciseData(
                    name = "Incline Bench Press (Dumbbell)",
                    resKey = "exercise_dumbbell_bench_press_name",
                    varKey = "exercise_variation_dumbbell_incline",
                    equipment = Equipment.DUMBBELL,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(10.0f, 10.0f, 10.0f),
                    rests = listOf(43, 136, 135)
                ),
                HistoricExerciseData(
                    name = "Chest Fly (Machine)",
                    resKey = "exercise_machine_fly_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(30.0f, 30.0f, 30.0f),
                    rests = listOf(115, 189, 98)
                ),
                HistoricExerciseData(
                    name = "Lat Pulldown (Cable)",
                    resKey = "exercise_lat_pulldown_name",
                    varKey = "exercise_variation_lat_pulldown_vbar",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(25.0f, 30.0f, 30.0f),
                    rests = listOf(217, 125, 127)
                ),
                HistoricExerciseData(
                    name = "Seated Cable Row - V Grip (Cable)",
                    resKey = "exercise_cable_row_name",
                    varKey = "",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(50.0f, 50.0f, 50.0f),
                    rests = listOf(127, 132, 101)
                ),
                HistoricExerciseData(
                    name = "Face Pull",
                    resKey = "exercise_cable_face_pull_name",
                    varKey = "",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(12, 15),
                    weights = listOf(10.0f, 10.0f),
                    rests = listOf(154, 40)
                ),
                HistoricExerciseData(
                    name = "Triceps Rope Pushdown",
                    resKey = "exercise_cable_pushdown_name",
                    varKey = "exercise_variation_rope",
                    equipment = Equipment.CABLES,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(15.0f, 15.0f, 15.0f),
                    rests = listOf(88, 232, 106)
                ),
                HistoricExerciseData(
                    name = "Seated Leg Curl (Machine)",
                    resKey = "exercise_machine_leg_curl_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(30.0f, 30.0f, 30.0f),
                    rests = listOf(45, 205, 95)
                ),
                HistoricExerciseData(
                    name = "Leg Extension (Machine)",
                    resKey = "exercise_machine_leg_extension_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = false,
                    reps = listOf(12, 15),
                    weights = listOf(20.0f, 30.0f),
                    rests = listOf(124, 195)
                ),
                HistoricExerciseData(
                    name = "Hanging Knee Raise",
                    resKey = "exercise_knee_raises_name",
                    varKey = "",
                    equipment = Equipment.BODY_WEIGHT,
                    isDurationBased = false,
                    reps = listOf(12, 12, 12),
                    weights = listOf(0.0f, 0.0f, 0.0f),
                    rests = listOf(105, 102, 88)
                ),
                HistoricExerciseData(
                    name = "Elliptical Trainer",
                    resKey = "exercise_elliptical_trainer_name",
                    varKey = "",
                    equipment = Equipment.MACHINE,
                    isDurationBased = true,
                    reps = listOf(720),
                    weights = listOf(0.0f),
                    rests = listOf(90)
                ),
                HistoricExerciseData(
                    name = "Dead Hang",
                    resKey = "exercise_dead_hang_name",
                    varKey = "",
                    equipment = Equipment.BODY_WEIGHT,
                    isDurationBased = true,
                    reps = listOf(72),
                    weights = listOf(0.0f),
                    rests = listOf(90)
                ),
            )
        ),
    )


    private data class ProgramExerciseSpec(
        val nameResKey: String,
        val variationResKey: String = "",
        val reps: List<Int>,
        val weights: List<Float>,
        val rest: List<Int>,
        val note: String,
        val customExerciseId: Long? = null,
        val isDurationBased: Boolean = false
    )
}
