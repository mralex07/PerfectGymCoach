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
 * Maps routines A & B to Elevate Fitness internal exercise dictionary and seeds
 * baseline history so weights (kg) are pre-filled when starting a workout.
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

        // 1. Ensure custom exercises exist (e.g. Cable Pallof Press)
        var pallofExercise = database.exerciseDao.getExerciseByName("Cable Pallof Press")
        if (pallofExercise == null) {
            val customPallof = Exercise(
                name = "Cable Pallof Press",
                nameResKey = "",
                equipment = Equipment.CABLES,
                primaryMuscle = Exercise.Muscle.ABS,
                secondaryMuscles = emptyList(),
                imageResKey = "cable_crunch",
                difficulty = Exercise.ExerciseDifficulty.BEGINNER,
                description = "Блок на рівні грудей, анти-ротація кору, видих на зусиллі без затримки дихання.",
                descriptionResKey = "",
                userDefined = true,
                muscleRegion = Exercise.MuscleRegion.OBLIQUES
            )
            val pallofId = database.exerciseDao.insert(customPallof)
            pallofExercise = customPallof.copy(exerciseId = pallofId)
        }

        // 2. Define Day A exercise specifications with exact weights
        val exercisesA = listOf(
            ProgramExerciseSpec(
                nameResKey = "exercise_lat_pulldown_name",
                variationResKey = "exercise_variation_lat_pulldown_vbar",
                reps = listOf(12, 12, 12),
                weights = listOf(30.0f, 30.0f, 30.0f),
                rest = listOf(90, 90, 90),
                note = "Вага: 30.0 кг. Строго паралельний хват. Лікті тягнути до кишень."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_dumbbell_bench_press_name",
                variationResKey = "exercise_variation_dumbbell_incline",
                reps = listOf(12, 12, 12),
                weights = listOf(12.5f, 12.5f, 12.5f),
                rest = listOf(90, 90, 90),
                note = "Вага: 12.5 кг (3×10–12). Кут 30°, нейтральний хват, лікті під ~45° до тіла. Якщо RPE >= 9 — повернутися до 10 кг."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_row_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                weights = listOf(50.0f, 50.0f, 50.0f),
                rest = listOf(90, 90, 90),
                note = "Вага: 50.0 кг. Паралельна рукоятка (V-хват), пауза лопаток ззаду на 1 сек (RPE 7.5)."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_leg_press_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                weights = listOf(45.0f, 50.0f, 50.0f),
                rest = listOf(120, 120, 120),
                note = "Вага: 45 кг × 12, потім 50 кг 2×12. Стопи у верхній третині платформи на ширині плечей, таз не відривати."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_machine_calf_raises_name",
                variationResKey = "",
                reps = listOf(15, 15),
                weights = listOf(10.0f, 10.0f),
                rest = listOf(60, 60),
                note = "Вага: 10.0 кг (2×15). Повна амплітуда, розтягнення внизу, пауза вгорі 1 сек."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_face_pull_name",
                variationResKey = "",
                reps = listOf(15, 15),
                weights = listOf(10.0f, 10.0f),
                rest = listOf(90, 90),
                note = "Вага: 10.0 кг (2×15). Канат розводити до рівня скронь, великі пальці назад. Фіксовані 10 кг без автопідвищення!"
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_dumbbell_curl_name",
                variationResKey = "exercise_variation_alternating",
                reps = listOf(12, 12, 12),
                weights = listOf(7.5f, 7.5f, 7.5f),
                rest = listOf(90, 90, 90),
                note = "Вага: 7.5 кг (3×12). Нейтральний хват (молоток), опускання 2 секунди, повний захист ліктів."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_hyperextensions_name",
                variationResKey = "",
                reps = listOf(12, 12),
                weights = listOf(0.0f, 0.0f),
                rest = listOf(90, 90),
                note = "Власна вага (2×12). На GHD, згинання в кульшових, без перерозгинання попереку."
            ),
            ProgramExerciseSpec(
                customExerciseId = pallofExercise.exerciseId,
                nameResKey = "",
                variationResKey = "",
                reps = listOf(12, 12),
                weights = listOf(20.0f, 20.0f),
                rest = listOf(75, 75),
                note = "Вага: 20.0 кг (2×12). Блок на рівні грудей, стабілізація кору, видих на зусиллі без затримки дихання."
            )
        )

        // 3. Define Day B exercise specifications with exact weights
        val exercisesB = listOf(
            ProgramExerciseSpec(
                nameResKey = "exercise_dumbbell_bench_press_name",
                variationResKey = "exercise_variation_dumbbell_incline",
                reps = listOf(12, 12, 12),
                weights = listOf(10.0f, 10.0f, 10.0f),
                rest = listOf(90, 90, 90),
                note = "Вага: 10.0 кг (3×12). Кут 30°, нейтральний хват (долоні одна до одної), лікті ~45° до корпусу."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_machine_fly_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                weights = listOf(30.0f, 30.0f, 30.0f),
                rest = listOf(90, 90, 90),
                note = "Вага: 30.0 кг (3×12). Плавне розведення, відчуття натягу грудних м'язів, лікті зафіксовані, без болю в дельті."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_lat_pulldown_name",
                variationResKey = "exercise_variation_lat_pulldown_vbar",
                reps = listOf(12, 12, 12),
                weights = listOf(30.0f, 30.0f, 30.0f),
                rest = listOf(90, 90, 90),
                note = "Вага: 30.0 кг (3×12). Паралельний хват для підтримки ліктів."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_machine_leg_curl_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                weights = listOf(30.0f, 30.0f, 30.0f),
                rest = listOf(90, 90, 90),
                note = "Вага: 30.0 кг (3×12). Біцепс стегна, плавний підконтрольний рух."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_machine_leg_extension_name",
                variationResKey = "",
                reps = listOf(12, 12),
                weights = listOf(20.0f, 30.0f),
                rest = listOf(90, 90),
                note = "Вага: 20 кг × 12, потім 30 кг × 12. Плавно, без ривків, пауза вгорі 1 сек, захист колін."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_side_raise_name",
                variationResKey = "",
                reps = listOf(12),
                weights = listOf(2.5f),
                rest = listOf(90),
                note = "Вага: 2.5 кг (1×12–15). Ліва рука ПЕРШОЮ! Кут 70–75° у площині лопатки."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_pushdown_name",
                variationResKey = "exercise_variation_rope",
                reps = listOf(12, 12, 12),
                weights = listOf(15.0f, 15.0f, 15.0f),
                rest = listOf(120, 120, 120),
                note = "Вага: 15.0 кг (3×12). Канат розводити внизу, лікті притиснуті до боків."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_knee_raises_name",
                variationResKey = "",
                reps = listOf(12, 12),
                weights = listOf(0.0f, 0.0f),
                rest = listOf(75, 75),
                note = "Власна вага (2×12–15). В упорі на ліктях (Captain's Chair), підкручувати таз до грудей."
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
                            overriddenDurationBased = false,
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
                            overriddenDurationBased = false,
                            setTypes = List(spec.reps.size) { SetType.NORMAL }
                        )
                    )
                }
            }
        } else {
            val existingPrograms = database.workoutProgramDao.getPrograms(plan.planId).first()
            programAId = existingPrograms.find { it.name == PROGRAM_A_NAME }?.programId ?: 0L
            programBId = existingPrograms.find { it.name == PROGRAM_B_NAME }?.programId ?: 0L
        }

        // 4. Seed baseline ExerciseRecord history so that Elevate Fitness pre-fills weights in workout sets!
        val allHistoricRecords = database.exerciseRecordDao.getAll()
        if (allHistoricRecords.isEmpty() && programAId != 0L) {
            Log.i(TAG, "Seeding baseline ExerciseRecords with target weights for Day A & Day B...")

            // Baseline session for Day A (dated 3 days ago)
            val baselineDateA = ZonedDateTime.now().minusDays(3)
            val workoutRecordA = WorkoutRecord(
                extProgramId = programAId,
                startDate = baselineDateA,
                durationSeconds = 3900L,
                intensityPercent = 75f
            )
            val workoutRecordAId = database.workoutRecordDao.insert(workoutRecordA)

            exercisesA.forEachIndexed { index, spec ->
                val exerciseId = spec.customExerciseId ?: getExerciseId(spec.nameResKey)
                if (exerciseId != null) {
                    database.exerciseRecordDao.insert(
                        ExerciseRecord(
                            extExerciseId = exerciseId,
                            extWorkoutId = workoutRecordAId,
                            extWorkoutExerciseId = 0L,
                            exerciseInWorkout = index,
                            date = baselineDateA,
                            reps = spec.reps,
                            weights = spec.weights,
                            variation = "",
                            variationResKey = spec.variationResKey,
                            rest = spec.rest,
                            tare = 0f,
                            overriddenDurationBased = false,
                            setTypes = List(spec.reps.size) { SetType.NORMAL },
                            trackingResults = emptyList()
                        )
                    )
                }
            }

            // Baseline session for Day B (dated 1 day ago)
            if (programBId != 0L) {
                val baselineDateB = ZonedDateTime.now().minusDays(1)
                val workoutRecordB = WorkoutRecord(
                    extProgramId = programBId,
                    startDate = baselineDateB,
                    durationSeconds = 3600L,
                    intensityPercent = 75f
                )
                val workoutRecordBId = database.workoutRecordDao.insert(workoutRecordB)

                exercisesB.forEachIndexed { index, spec ->
                    val exerciseId = spec.customExerciseId ?: getExerciseId(spec.nameResKey)
                    if (exerciseId != null) {
                        database.exerciseRecordDao.insert(
                            ExerciseRecord(
                                extExerciseId = exerciseId,
                                extWorkoutId = workoutRecordBId,
                                extWorkoutExerciseId = 0L,
                                exerciseInWorkout = index,
                                date = baselineDateB,
                                reps = spec.reps,
                                weights = spec.weights,
                                variation = "",
                                variationResKey = spec.variationResKey,
                                rest = spec.rest,
                                tare = 0f,
                                overriddenDurationBased = false,
                                setTypes = List(spec.reps.size) { SetType.NORMAL },
                                trackingResults = emptyList()
                            )
                        )
                    }
                }
            }
            Log.i(TAG, "Successfully seeded baseline ExerciseRecords with target weights!")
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
        val customExerciseId: Long? = null
    )
}
