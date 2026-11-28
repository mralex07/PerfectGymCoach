package agdesigns.elevatefitness.data.db

import agdesigns.elevatefitness.data.PreferenceRepository
import agdesigns.elevatefitness.data.dataStore
import agdesigns.elevatefitness.data.db.entity.Exercise
import agdesigns.elevatefitness.data.db.entity.ExerciseRecord
import agdesigns.elevatefitness.data.db.entity.ProgramExercise
import agdesigns.elevatefitness.data.db.entity.WorkoutPlan
import agdesigns.elevatefitness.data.db.entity.WorkoutProgram
import agdesigns.elevatefitness.data.db.entity.WorkoutRecord
import agdesigns.elevatefitness.shared.Equipment
import agdesigns.elevatefitness.shared.SetType
import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime

/**
 * Auto-seeder for Oleksiy's ACDM v2.3 training program in Elevate Fitness.
 * Accurately reflects ACDM Full Body v2.3 routines from Hevy:
 *  - Day A: 12 exercises (Elliptical 5m, Lat Pulldown, Incline DB Press 30°, Seated Cable Row,
 *           Leg Press 45°, Seated Calf Raise, Face Pull, Hammer Curl, GHD Back Extension,
 *           Pallof Press, Cycling 12m, Dead Hang 84s).
 *  - Day B: 13 exercises (Elliptical 5m, Incline DB Press 30°, Chest Fly Pec Deck, Lat Pulldown,
 *           Seated Cable Row, Seated Leg Curl, Leg Extension, Cable Lateral Raise, Face Pull,
 *           Triceps Rope Pushdown, Hanging Knee Raise, Cycling 12m, Dead Hang 84s).
 *  - Historical November 2026 workout seeding (Nov 16, 19, 23, 26) so past logs and weights
 *    are pre-filled when starting workouts.
 */
object AcdmRoutineSeeder {
    private const val TAG = "AcdmRoutineSeeder"

    const val PLAN_NAME = "[AI] ACDM Full Body (Олексій v2.3)"
    const val PROGRAM_A_NAME = "[AI] ACDM Full Body A — Базовий v2.3"
    const val PROGRAM_B_NAME = "[AI] ACDM Full Body B — Плечі + Руки + Памп v2.3"

    suspend fun seedAcdmRoutinesIfMissing(database: WorkoutDatabase, context: Context? = null) {
        val existingPlans = database.workoutPlanDao.getPlans().first()
        var plan = existingPlans.find { it.name == PLAN_NAME }

        // Helper to find exercise by nameResKey
        suspend fun getExerciseId(resKey: String): Long? {
            return database.exerciseDao.getExerciseByNameResKey(resKey)?.exerciseId
        }

        // 1. Ensure custom exercises exist:
        // Cable Pallof Press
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

        // Elliptical Trainer (cardio warmup)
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

        // Stationary Bike / Cycling (cardio cooldown)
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

        // Dead Hang (decompression)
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

        // 2. Define Day A exercise specifications (12 exercises in exact Hevy order)
        val exercisesA = listOf(
            // 1. Орбітрек: 5 хв, ЧСС 115–125
            ProgramExerciseSpec(
                customExerciseId = ellipticalExercise.exerciseId,
                nameResKey = "",
                reps = listOf(300),
                weights = listOf(0.0f),
                rest = listOf(0),
                note = "Розминка: 5 хв на орбітреку, цільова ЧСС 115–125 уд/хв.",
                isDurationBased = true
            ),
            // 2. Lat Pulldown, нейтральний хват: 30 кг · 3×12, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_lat_pulldown_name",
                variationResKey = "exercise_variation_lat_pulldown_vbar",
                reps = listOf(12, 12, 12),
                weights = listOf(30.0f, 30.0f, 30.0f),
                rest = listOf(90, 90, 90),
                note = "Вага: 30.0 кг. Строго паралельний / нейтральний хват. Лікті тягнути до кишень."
            ),
            // 3. Жим гантелей на лаві 30°: 12.5 кг/гантеля · 3×10, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_dumbbell_bench_press_name",
                variationResKey = "exercise_variation_dumbbell_incline",
                reps = listOf(10, 10, 10),
                weights = listOf(12.5f, 12.5f, 12.5f),
                rest = listOf(90, 90, 90),
                note = "Вага: 12.5 кг (3×10). Лава 30°, нейтральний хват, лікті ~45°. Якщо RPE >= 9 — повернутися до 10 кг."
            ),
            // 4. Seated Cable Row, V Grip: 50 кг · 3×12, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_row_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                weights = listOf(50.0f, 50.0f, 50.0f),
                rest = listOf(90, 90, 90),
                note = "Вага: 50.0 кг. Паралельна рукоятка (V-хват), пауза лопаток ззаду на 1 сек (RPE 7.5)."
            ),
            // 5. Leg Press 45°: 45 кг × 12; 50 кг · 2×12, rest 120s
            ProgramExerciseSpec(
                nameResKey = "exercise_leg_press_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                weights = listOf(45.0f, 50.0f, 50.0f),
                rest = listOf(120, 120, 120),
                note = "Вага: 45 кг × 12, потім 50 кг 2×12. Стопи у верхній третині платформи, таз не відривати."
            ),
            // 6. Seated Calf Raise: 10 кг · 2×15, rest 60s
            ProgramExerciseSpec(
                nameResKey = "exercise_machine_calf_raises_name",
                variationResKey = "",
                reps = listOf(15, 15),
                weights = listOf(10.0f, 10.0f),
                rest = listOf(60, 60),
                note = "Вага: 10.0 кг (2×15). Повна амплітуда, розтягнення внизу, пауза вгорі 1 сек."
            ),
            // 7. Face Pull: 10 кг · 2×15, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_face_pull_name",
                variationResKey = "",
                reps = listOf(15, 15),
                weights = listOf(10.0f, 10.0f),
                rest = listOf(90, 90),
                note = "Вага: 10.0 кг строго (2×15). Канат до рівня скронь, великі пальці назад. Без автопідвищення!"
            ),
            // 8. Hammer Curl: 7.5 кг/гантеля · 3×12, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_dumbbell_curl_name",
                variationResKey = "exercise_variation_alternating",
                reps = listOf(12, 12, 12),
                weights = listOf(7.5f, 7.5f, 7.5f),
                rest = listOf(90, 90, 90),
                note = "Вага: 7.5 кг (3×12). Нейтральний хват (молоток), опускання 2 сек, лікті стабільні."
            ),
            // 9. Back Extension / GHD: Власна вага · 2×12, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_hyperextensions_name",
                variationResKey = "",
                reps = listOf(12, 12),
                weights = listOf(0.0f, 0.0f),
                rest = listOf(90, 90),
                note = "Власна вага (2×12). Рух від кульшових суглобів, без перерозгинання попереку."
            ),
            // 10. Pallof Press: 20 кг · 2×12, rest 75s
            ProgramExerciseSpec(
                customExerciseId = pallofExercise.exerciseId,
                nameResKey = "",
                reps = listOf(12, 12),
                weights = listOf(20.0f, 20.0f),
                rest = listOf(75, 75),
                note = "Вага: 20.0 кг (2×12). Блок на рівні грудей, стабілізація кору, видих на зусиллі."
            ),
            // 11. Велотренажер: 12 хв, ЧСС 115–128
            ProgramExerciseSpec(
                customExerciseId = bikeExercise.exerciseId,
                nameResKey = "",
                reps = listOf(720),
                weights = listOf(0.0f),
                rest = listOf(0),
                note = "Заминка: 12 хв на велотренажері в зоні 115–128 уд/хв. Не форсувати темп.",
                isDurationBased = true
            ),
            // 12. Dead Hang: 84 с
            ProgramExerciseSpec(
                customExerciseId = deadHangExercise.exerciseId,
                nameResKey = "",
                reps = listOf(84),
                weights = listOf(0.0f),
                rest = listOf(0),
                note = "Декомпресія: 84 сек пасивного вису. Лише без дискомфорту в плечах і ліктях.",
                isDurationBased = true
            )
        )

        // 3. Define Day B exercise specifications (13 exercises in exact Hevy order)
        val exercisesB = listOf(
            // 1. Орбітрек: 5 хв, ЧСС 115–125
            ProgramExerciseSpec(
                customExerciseId = ellipticalExercise.exerciseId,
                nameResKey = "",
                reps = listOf(300),
                weights = listOf(0.0f),
                rest = listOf(0),
                note = "Розминка: 5 хв на орбітреку, цільова ЧСС 115–125 уд/хв.",
                isDurationBased = true
            ),
            // 2. Жим гантелей на лаві 30°: 10 кг/гантеля · 3×12, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_dumbbell_bench_press_name",
                variationResKey = "exercise_variation_dumbbell_incline",
                reps = listOf(12, 12, 12),
                weights = listOf(10.0f, 10.0f, 10.0f),
                rest = listOf(90, 90, 90),
                note = "Вага: 10.0 кг (3×12). Лава 30°, нейтральний хват, лікті ~45° до корпусу."
            ),
            // 3. Chest Fly Machine / Pec Deck: 30 кг · 3×12, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_machine_fly_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                weights = listOf(30.0f, 30.0f, 30.0f),
                rest = listOf(90, 90, 90),
                note = "Вага: 30.0 кг (3×12). Плавне розведення, лікті злегка зігнуті й зафіксовані, без болю в плечах."
            ),
            // 4. Lat Pulldown, нейтральний хват: 30 кг · 3×12, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_lat_pulldown_name",
                variationResKey = "exercise_variation_lat_pulldown_vbar",
                reps = listOf(12, 12, 12),
                weights = listOf(30.0f, 30.0f, 30.0f),
                rest = listOf(90, 90, 90),
                note = "Вага: 30.0 кг (3×12). Тільки нейтральний/паралельний хват для захисту суглобів."
            ),
            // 5. Seated Cable Row, V Grip: 50 кг · 3×12, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_row_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                weights = listOf(50.0f, 50.0f, 50.0f),
                rest = listOf(90, 90, 90),
                note = "Вага: 50.0 кг (3×12). V-рукоятка, паралельний хват, фіксація лопаток."
            ),
            // 6. Seated Leg Curl: 30 кг · 3×12, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_machine_leg_curl_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                weights = listOf(30.0f, 30.0f, 30.0f),
                rest = listOf(90, 90, 90),
                note = "Вага: 30.0 кг (3×12). Біцепс стегна, плавний підконтрольний рух."
            ),
            // 7. Leg Extension: 20 кг × 12; 30 кг × 12, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_machine_leg_extension_name",
                variationResKey = "",
                reps = listOf(12, 12),
                weights = listOf(20.0f, 30.0f),
                rest = listOf(90, 90),
                note = "Вага: 20 кг × 12, 30 кг × 12. Плавно, без клацання та силового блокування колін. Не підвищувати."
            ),
            // 8. Single Arm Lateral Raise (Cable): 2.5 кг · 1×12–15, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_side_raise_name",
                variationResKey = "",
                reps = listOf(12),
                weights = listOf(2.5f),
                rest = listOf(90),
                note = "Вага: 2.5 кг (1×12–15 на руку). Слабша рука першою! RPE 5–6, у площині лопатки, без ривків."
            ),
            // 9. Face Pull: 10 кг · 2×15, rest 90s
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_face_pull_name",
                variationResKey = "",
                reps = listOf(15, 15),
                weights = listOf(10.0f, 10.0f),
                rest = listOf(90, 90),
                note = "Вага: строго 10.0 кг (2×15). Не компенсувати ним навантаження на дельту."
            ),
            // 10. Triceps Rope Pushdown: 15 кг · 3×12, rest 120s
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_pushdown_name",
                variationResKey = "exercise_variation_rope",
                reps = listOf(12, 12, 12),
                weights = listOf(15.0f, 15.0f, 15.0f),
                rest = listOf(120, 120, 120),
                note = "Вага: 15.0 кг (3×12). Канат розводити внизу, лікті притиснуті до корпусу."
            ),
            // 11. Hanging Knee Raise: Власна вага · 3×12, rest 75s
            ProgramExerciseSpec(
                nameResKey = "exercise_knee_raises_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                weights = listOf(0.0f, 0.0f, 0.0f),
                rest = listOf(75, 75, 75),
                note = "Власна вага (3×12). В упорі на ліктях (Captain's Chair), підкручувати таз до грудей."
            ),
            // 12. Велотренажер: 12 хв, ЧСС 115–128
            ProgramExerciseSpec(
                customExerciseId = bikeExercise.exerciseId,
                nameResKey = "",
                reps = listOf(720),
                weights = listOf(0.0f),
                rest = listOf(0),
                note = "Заминка: 12 хв на велотренажері в зоні 115–128 уд/хв. Заспокоєння пульсу.",
                isDurationBased = true
            ),
            // 13. Dead Hang: 84 с
            ProgramExerciseSpec(
                customExerciseId = deadHangExercise.exerciseId,
                nameResKey = "",
                reps = listOf(84),
                weights = listOf(0.0f),
                rest = listOf(0),
                note = "Декомпресія: 84 сек пасивного вису на турніку.",
                isDurationBased = true
            )
        )

        var programAId: Long = 0L
        var programBId: Long = 0L

        if (plan == null) {
            Log.i(TAG, "Creating ACDM Full Body v2.3 Plan...")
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

            // Populate Program A exercises
            exercisesA.forEachIndexed { index, spec ->
                val exerciseId = spec.customExerciseId ?: getExerciseId(spec.nameResKey)
                if (exerciseId != null) {
                    database.programExerciseDao.upsert(
                        ProgramExercise(
                            extProgramId = programAId,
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
                }
            }

            // Populate Program B exercises
            exercisesB.forEachIndexed { index, spec ->
                val exerciseId = spec.customExerciseId ?: getExerciseId(spec.nameResKey)
                if (exerciseId != null) {
                    database.programExerciseDao.upsert(
                        ProgramExercise(
                            extProgramId = programBId,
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
                }
            }
        } else {
            val existingPrograms = database.workoutProgramDao.getPrograms(plan.planId).first()
            programAId = existingPrograms.find { it.name == PROGRAM_A_NAME }?.programId ?: 0L
            programBId = existingPrograms.find { it.name == PROGRAM_B_NAME }?.programId ?: 0L

            // Ensure exercises in both programs are updated to 12 / 13 items
            if (programAId != 0L) {
                exercisesA.forEachIndexed { index, spec ->
                    val exerciseId = spec.customExerciseId ?: getExerciseId(spec.nameResKey)
                    if (exerciseId != null) {
                        database.programExerciseDao.upsert(
                            ProgramExercise(
                                extProgramId = programAId,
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
                    }
                }
            }
            if (programBId != 0L) {
                exercisesB.forEachIndexed { index, spec ->
                    val exerciseId = spec.customExerciseId ?: getExerciseId(spec.nameResKey)
                    if (exerciseId != null) {
                        database.programExerciseDao.upsert(
                            ProgramExercise(
                                extProgramId = programBId,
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
                    }
                }
            }
        }

        // 4. Seed all November 2026 workout history if not already present!
        val allHistoricRecords = database.exerciseRecordDao.getAll()
        val hasNovHistory = allHistoricRecords.any { it.date.year == 2026 && it.date.monthValue == 11 }

        if (!hasNovHistory && programAId != 0L) {
            Log.i(TAG, "Seeding November 2026 workouts (Nov 16, 19, 23, 26) with full sets and weights...")

            // Workout on 2026-11-16 (Day A)
            if (programAId != 0L) {
                val date_2026_11_16 = ZonedDateTime.parse("2026-11-16T20:06:00+02:00")
                val workoutRecord_2026_11_16 = WorkoutRecord(
                    extProgramId = programAId,
                    startDate = date_2026_11_16,
                    durationSeconds = 4380L,
                    intensityPercent = 75f
                )
                val wrId_2026_11_16 = database.workoutRecordDao.insert(workoutRecord_2026_11_16)

                getExerciseId("exercise_lat_pulldown_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_16,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 0,
                            date = date_2026_11_16,
                            reps = listOf(12, 12, 12),
                            weights = listOf(25.0f, 35.0f, 35.0f),
                            variation = "",
                            variationResKey = "exercise_variation_lat_pulldown_vbar",
                            rest = listOf(102, 133, 133),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_dumbbell_bench_press_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_16,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 1,
                            date = date_2026_11_16,
                            reps = listOf(12, 12, 12),
                            weights = listOf(10.0f, 10.0f, 10.0f),
                            variation = "",
                            variationResKey = "exercise_variation_dumbbell_incline",
                            rest = listOf(263, 123, 177),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_cable_row_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_16,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 2,
                            date = date_2026_11_16,
                            reps = listOf(15, 15, 15),
                            weights = listOf(40.0f, 50.0f, 50.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(118, 100, 158),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_leg_press_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_16,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 3,
                            date = date_2026_11_16,
                            reps = listOf(12, 12, 12),
                            weights = listOf(40.0f, 45.0f, 45.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(108, 199, 152),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_machine_calf_raises_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_16,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 4,
                            date = date_2026_11_16,
                            reps = listOf(15, 15),
                            weights = listOf(0.0f, 10.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(165, 108),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(2) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_cable_face_pull_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_16,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 5,
                            date = date_2026_11_16,
                            reps = listOf(15, 15, 15),
                            weights = listOf(20.0f, 30.0f, 30.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(244, 113, 82),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_dumbbell_curl_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_16,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 6,
                            date = date_2026_11_16,
                            reps = listOf(12, 12),
                            weights = listOf(7.5f, 7.5f),
                            variation = "",
                            variationResKey = "exercise_variation_alternating",
                            rest = listOf(230, 122),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(2) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_hyperextensions_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_16,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 7,
                            date = date_2026_11_16,
                            reps = listOf(12, 12),
                            weights = listOf(0.0f, 0.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(188, 165),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(2) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                pallofExercise.exerciseId?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_16,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 8,
                            date = date_2026_11_16,
                            reps = listOf(12, 15),
                            weights = listOf(30.0f, 30.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(53, 130),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(2) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
            }

            // Workout on 2026-11-19 (Day B)
            if (programBId != 0L) {
                val date_2026_11_19 = ZonedDateTime.parse("2026-11-19T19:49:00+02:00")
                val workoutRecord_2026_11_19 = WorkoutRecord(
                    extProgramId = programBId,
                    startDate = date_2026_11_19,
                    durationSeconds = 5100L,
                    intensityPercent = 78f
                )
                val wrId_2026_11_19 = database.workoutRecordDao.insert(workoutRecord_2026_11_19)

                ellipticalExercise.exerciseId?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_19,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 0,
                            date = date_2026_11_19,
                            reps = listOf(300),
                            weights = listOf(0.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(90),
                            tare = 0f,
                            overriddenDurationBased = true,
                            setTypes = List(1) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_dumbbell_bench_press_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_19,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 1,
                            date = date_2026_11_19,
                            reps = listOf(12, 12, 12),
                            weights = listOf(10.0f, 10.0f, 10.0f),
                            variation = "",
                            variationResKey = "exercise_variation_dumbbell_incline",
                            rest = listOf(58, 187, 74),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_machine_fly_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_19,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 2,
                            date = date_2026_11_19,
                            reps = listOf(12, 12, 12),
                            weights = listOf(25.0f, 30.0f, 30.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(60, 116, 105),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_lat_pulldown_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_19,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 3,
                            date = date_2026_11_19,
                            reps = listOf(12, 12, 12),
                            weights = listOf(25.0f, 30.0f, 30.0f),
                            variation = "",
                            variationResKey = "exercise_variation_lat_pulldown_vbar",
                            rest = listOf(160, 103, 158),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_cable_row_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_19,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 4,
                            date = date_2026_11_19,
                            reps = listOf(12, 12, 12),
                            weights = listOf(44.5f, 50.0f, 50.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(89, 115, 114),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_machine_leg_curl_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_19,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 5,
                            date = date_2026_11_19,
                            reps = listOf(12, 12, 12),
                            weights = listOf(25.0f, 30.0f, 30.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(115, 107, 68),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_cable_face_pull_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_19,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 6,
                            date = date_2026_11_19,
                            reps = listOf(10, 12, 12),
                            weights = listOf(15.0f, 10.0f, 10.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(149, 45, 86),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_dumbbell_lateral_raise_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_19,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 7,
                            date = date_2026_11_19,
                            reps = listOf(12, 10, 10),
                            weights = listOf(4.0f, 5.0f, 5.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(90, 114, 204),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_cable_pushdown_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_19,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 8,
                            date = date_2026_11_19,
                            reps = listOf(12, 12, 12),
                            weights = listOf(10.0f, 15.0f, 15.0f),
                            variation = "",
                            variationResKey = "exercise_variation_rope",
                            rest = listOf(70, 64, 191),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_knee_raises_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_19,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 9,
                            date = date_2026_11_19,
                            reps = listOf(12, 12, 12),
                            weights = listOf(0.0f, 0.0f, 0.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(80, 62, 101),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                ellipticalExercise.exerciseId?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_19,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 10,
                            date = date_2026_11_19,
                            reps = listOf(720),
                            weights = listOf(0.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(90),
                            tare = 0f,
                            overriddenDurationBased = true,
                            setTypes = List(1) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                deadHangExercise.exerciseId?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_19,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 11,
                            date = date_2026_11_19,
                            reps = listOf(84),
                            weights = listOf(0.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(90),
                            tare = 0f,
                            overriddenDurationBased = true,
                            setTypes = List(1) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
            }

            // Workout on 2026-11-23 (Day A)
            if (programAId != 0L) {
                val date_2026_11_23 = ZonedDateTime.parse("2026-11-23T19:52:00+02:00")
                val workoutRecord_2026_11_23 = WorkoutRecord(
                    extProgramId = programAId,
                    startDate = date_2026_11_23,
                    durationSeconds = 4980L,
                    intensityPercent = 77f
                )
                val wrId_2026_11_23 = database.workoutRecordDao.insert(workoutRecord_2026_11_23)

                ellipticalExercise.exerciseId?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_23,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 0,
                            date = date_2026_11_23,
                            reps = listOf(300),
                            weights = listOf(0.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(90),
                            tare = 0f,
                            overriddenDurationBased = true,
                            setTypes = List(1) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_lat_pulldown_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_23,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 1,
                            date = date_2026_11_23,
                            reps = listOf(12, 12, 12),
                            weights = listOf(30.0f, 30.0f, 30.0f),
                            variation = "",
                            variationResKey = "exercise_variation_lat_pulldown_vbar",
                            rest = listOf(40, 100, 123),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_dumbbell_bench_press_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_23,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 2,
                            date = date_2026_11_23,
                            reps = listOf(12, 12, 15),
                            weights = listOf(10.0f, 10.0f, 10.0f),
                            variation = "",
                            variationResKey = "exercise_variation_dumbbell_incline",
                            rest = listOf(254, 104, 138),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_cable_row_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_23,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 3,
                            date = date_2026_11_23,
                            reps = listOf(12, 12, 12),
                            weights = listOf(50.0f, 50.0f, 50.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(124, 110, 105),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_leg_press_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_23,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 4,
                            date = date_2026_11_23,
                            reps = listOf(12, 12, 12),
                            weights = listOf(50.0f, 50.0f, 50.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(122, 135, 188),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_machine_calf_raises_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_23,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 5,
                            date = date_2026_11_23,
                            reps = listOf(15, 15),
                            weights = listOf(10.0f, 10.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(125, 85),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(2) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_cable_face_pull_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_23,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 6,
                            date = date_2026_11_23,
                            reps = listOf(13, 15),
                            weights = listOf(10.0f, 10.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(121, 118),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(2) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_dumbbell_curl_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_23,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 7,
                            date = date_2026_11_23,
                            reps = listOf(12, 12, 12),
                            weights = listOf(7.5f, 7.5f, 7.5f),
                            variation = "",
                            variationResKey = "exercise_variation_alternating",
                            rest = listOf(83, 132, 115),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_hyperextensions_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_23,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 8,
                            date = date_2026_11_23,
                            reps = listOf(12, 12),
                            weights = listOf(0.0f, 0.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(236, 100),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(2) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                pallofExercise.exerciseId?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_23,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 9,
                            date = date_2026_11_23,
                            reps = listOf(12, 12),
                            weights = listOf(20.0f, 20.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(83, 114),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(2) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                ellipticalExercise.exerciseId?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_23,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 10,
                            date = date_2026_11_23,
                            reps = listOf(720),
                            weights = listOf(0.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(90),
                            tare = 0f,
                            overriddenDurationBased = true,
                            setTypes = List(1) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                deadHangExercise.exerciseId?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_23,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 11,
                            date = date_2026_11_23,
                            reps = listOf(84),
                            weights = listOf(0.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(90),
                            tare = 0f,
                            overriddenDurationBased = true,
                            setTypes = List(1) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
            }

            // Workout on 2026-11-26 (Day B)
            if (programBId != 0L) {
                val date_2026_11_26 = ZonedDateTime.parse("2026-11-26T19:16:00+02:00")
                val workoutRecord_2026_11_26 = WorkoutRecord(
                    extProgramId = programBId,
                    startDate = date_2026_11_26,
                    durationSeconds = 5280L,
                    intensityPercent = 76f
                )
                val wrId_2026_11_26 = database.workoutRecordDao.insert(workoutRecord_2026_11_26)

                ellipticalExercise.exerciseId?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_26,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 0,
                            date = date_2026_11_26,
                            reps = listOf(300),
                            weights = listOf(0.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(90),
                            tare = 0f,
                            overriddenDurationBased = true,
                            setTypes = List(1) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_dumbbell_bench_press_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_26,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 1,
                            date = date_2026_11_26,
                            reps = listOf(12, 12, 12),
                            weights = listOf(10.0f, 10.0f, 10.0f),
                            variation = "",
                            variationResKey = "exercise_variation_dumbbell_incline",
                            rest = listOf(43, 136, 135),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_machine_fly_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_26,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 2,
                            date = date_2026_11_26,
                            reps = listOf(12, 12, 12),
                            weights = listOf(30.0f, 30.0f, 30.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(115, 189, 98),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_lat_pulldown_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_26,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 3,
                            date = date_2026_11_26,
                            reps = listOf(12, 12, 12),
                            weights = listOf(25.0f, 30.0f, 30.0f),
                            variation = "",
                            variationResKey = "exercise_variation_lat_pulldown_vbar",
                            rest = listOf(217, 125, 127),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_cable_row_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_26,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 4,
                            date = date_2026_11_26,
                            reps = listOf(12, 12, 12),
                            weights = listOf(50.0f, 50.0f, 50.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(127, 132, 101),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_cable_face_pull_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_26,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 5,
                            date = date_2026_11_26,
                            reps = listOf(12, 15),
                            weights = listOf(10.0f, 10.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(154, 40),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(2) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_cable_pushdown_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_26,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 6,
                            date = date_2026_11_26,
                            reps = listOf(12, 12, 12),
                            weights = listOf(15.0f, 15.0f, 15.0f),
                            variation = "",
                            variationResKey = "exercise_variation_rope",
                            rest = listOf(88, 232, 106),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_machine_leg_curl_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_26,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 7,
                            date = date_2026_11_26,
                            reps = listOf(12, 12, 12),
                            weights = listOf(30.0f, 30.0f, 30.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(45, 205, 95),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_machine_leg_extension_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_26,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 8,
                            date = date_2026_11_26,
                            reps = listOf(12, 15),
                            weights = listOf(20.0f, 30.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(124, 195),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(2) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                getExerciseId("exercise_knee_raises_name")?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_26,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 9,
                            date = date_2026_11_26,
                            reps = listOf(12, 12, 12),
                            weights = listOf(0.0f, 0.0f, 0.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(105, 102, 88),
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(3) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                ellipticalExercise.exerciseId?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_26,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 10,
                            date = date_2026_11_26,
                            reps = listOf(720),
                            weights = listOf(0.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(90),
                            tare = 0f,
                            overriddenDurationBased = true,
                            setTypes = List(1) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
                deadHangExercise.exerciseId?.let { exId ->
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exId,
                            extWorkoutId = wrId_2026_11_26,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = 11,
                            date = date_2026_11_26,
                            reps = listOf(72),
                            weights = listOf(0.0f),
                            variation = "",
                            variationResKey = "",
                            rest = listOf(90),
                            tare = 0f,
                            overriddenDurationBased = true,
                            setTypes = List(1) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
            }

            Log.i(TAG, "Successfully seeded all 4 November 2026 workouts!")
        }

        // 5. If context provided, set as current active plan if no plan is currently chosen
        if (context != null && plan != null) {
            try {
                val pref = PreferenceRepository(context.dataStore, context)
                pref.setCurrentPlanIfNone(plan.planId, overrideValue = false)
            } catch (e: Exception) {
                Log.w(TAG, "Could not set default plan in preferences", e)
            }
        }

        Log.i(TAG, "Successfully processed ACDM Full Body v2.3 routines in Elevate Fitness!")
    }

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
