package agdesigns.elevatefitness.data.db

import agdesigns.elevatefitness.data.PreferenceRepository
import agdesigns.elevatefitness.data.dataStore
import agdesigns.elevatefitness.data.db.entity.Exercise
import agdesigns.elevatefitness.data.db.entity.ProgramExercise
import agdesigns.elevatefitness.data.db.entity.WorkoutPlan
import agdesigns.elevatefitness.data.db.entity.WorkoutProgram
import agdesigns.elevatefitness.shared.Equipment
import agdesigns.elevatefitness.shared.SetType
import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime

/**
 * Auto-seeder for Oleksiy's ACDM v2.3 training program in Elevate Fitness.
 * Maps routines A & B to Elevate Fitness internal exercise dictionary and ensures
 * exact sets, reps, rest intervals, variations, and biomechanical safety cues.
 */
object AcdmRoutineSeeder {
    private const val TAG = "AcdmRoutineSeeder"

    const val PLAN_NAME = "[AI] ACDM Full Body (Олексій v2.3)"
    const val PROGRAM_A_NAME = "[AI] ACDM Full Body A — Базовий v2.3"
    const val PROGRAM_B_NAME = "[AI] ACDM Full Body B — Плечі + Руки + Памп v2.3"

    suspend fun seedAcdmRoutinesIfMissing(database: WorkoutDatabase, context: Context? = null) {
        val existingPlans = database.workoutPlanDao.getPlans().first()
        if (existingPlans.any { it.name == PLAN_NAME }) {
            Log.d(TAG, "Plan '$PLAN_NAME' already exists in Elevate Fitness. Skipping auto-seeding.")
            return
        }

        Log.i(TAG, "Auto-seeding ACDM Full Body v2.3 routines into Elevate Fitness database...")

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

        // 2. Create the WorkoutPlan
        val plan = WorkoutPlan(
            name = PLAN_NAME,
            creationDate = ZonedDateTime.now(),
            currentProgram = 0,
            archived = false
        )
        val planId = database.workoutPlanDao.insert(plan)

        // 3. Create Program A
        val programA = WorkoutProgram(
            extPlanId = planId,
            orderInWorkoutPlan = 0,
            name = PROGRAM_A_NAME
        )
        val programAId = database.workoutProgramDao.insert(programA)

        // 4. Create Program B
        val programB = WorkoutProgram(
            extPlanId = planId,
            orderInWorkoutPlan = 1,
            name = PROGRAM_B_NAME
        )
        val programBId = database.workoutProgramDao.insert(programB)

        // Helper to find exercise by nameResKey
        suspend fun getExerciseId(resKey: String): Long? {
            return database.exerciseDao.getExerciseByNameResKey(resKey)?.exerciseId
        }

        // Populate Program A exercises
        val exercisesA = listOf(
            ProgramExerciseSpec(
                nameResKey = "exercise_lat_pulldown_name",
                variationResKey = "exercise_variation_lat_pulldown_vbar",
                reps = listOf(12, 12, 12),
                rest = listOf(90, 90, 90),
                note = "Вага: 30.0 кг. Строго паралельний хват. Лікті тягнути до кишень."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_dumbbell_bench_press_name",
                variationResKey = "exercise_variation_dumbbell_incline",
                reps = listOf(12, 12, 12),
                rest = listOf(90, 90, 90),
                note = "Вага: 12.5 кг (3×10–12). Кут 30°, нейтральний хват, лікті під ~45° до тіла. Якщо RPE >= 9 — повернутися до 10 кг."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_row_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                rest = listOf(90, 90, 90),
                note = "Вага: 50.0 кг. Паралельна рукоятка (V-хват), пауза лопаток ззаду на 1 сек (RPE 7.5)."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_leg_press_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                rest = listOf(120, 120, 120),
                note = "Вага: 45 кг × 12, потім 50 кг 2×12. Стопи у верхній третині платформи на ширині плечей, таз не відривати."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_machine_calf_raises_name",
                variationResKey = "",
                reps = listOf(15, 15),
                rest = listOf(60, 60),
                note = "Вага: 10.0 кг (2×15). Повна амплітуда, розтягнення внизу, пауза вгорі 1 сек."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_face_pull_name",
                variationResKey = "",
                reps = listOf(15, 15),
                rest = listOf(90, 90),
                note = "Вага: 10.0 кг (2×15). Канат розводити до рівня скронь, великі пальці назад. Фіксовані 10 кг без автопідвищення!"
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_dumbbell_curl_name",
                variationResKey = "exercise_variation_alternating",
                reps = listOf(12, 12, 12),
                rest = listOf(90, 90, 90),
                note = "Вага: 7.5 кг (3×12). Нейтральний хват (молоток), опускання 2 секунди, повний захист ліктів."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_hyperextensions_name",
                variationResKey = "",
                reps = listOf(12, 12),
                rest = listOf(90, 90),
                note = "Власна вага (2×12). На GHD, згинання в кульшових, без перерозгинання попереку."
            ),
            ProgramExerciseSpec(
                customExerciseId = pallofExercise.exerciseId,
                nameResKey = "",
                variationResKey = "",
                reps = listOf(12, 12),
                rest = listOf(75, 75),
                note = "Вага: 20.0 кг (2×12). Блок на рівні грудей, стабілізація кору, видих на зусиллі без затримки дихання."
            )
        )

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
        val exercisesB = listOf(
            ProgramExerciseSpec(
                nameResKey = "exercise_dumbbell_bench_press_name",
                variationResKey = "exercise_variation_dumbbell_incline",
                reps = listOf(12, 12, 12),
                rest = listOf(90, 90, 90),
                note = "Вага: 10.0 кг (3×12). Кут 30°, нейтральний хват (долоні одна до одної), лікті ~45° до корпусу."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_machine_fly_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                rest = listOf(90, 90, 90),
                note = "Вага: 30.0 кг (3×12). Плавне розведення, відчуття натягу грудних м'язів, лікті зафіксовані, без болю в дельті."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_lat_pulldown_name",
                variationResKey = "exercise_variation_lat_pulldown_vbar",
                reps = listOf(12, 12, 12),
                rest = listOf(90, 90, 90),
                note = "Вага: 30.0 кг (3×12). Паралельний хват для підтримки ліктів."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_machine_leg_curl_name",
                variationResKey = "",
                reps = listOf(12, 12, 12),
                rest = listOf(90, 90, 90),
                note = "Вага: 30.0 кг (3×12). Біцепс стегна, плавний підконтрольний рух."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_machine_leg_extension_name",
                variationResKey = "",
                reps = listOf(12, 12),
                rest = listOf(90, 90),
                note = "Вага: 20 кг × 12, потім 30 кг × 12. Плавно, без ривків, пауза вгорі 1 сек, захист колін."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_side_raise_name",
                variationResKey = "",
                reps = listOf(12),
                rest = listOf(90),
                note = "Вага: 2.5 кг (1×12–15). Ліва рука ПЕРШОЮ! Кут 70–75° у площині лопатки."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_cable_pushdown_name",
                variationResKey = "exercise_variation_rope",
                reps = listOf(12, 12, 12),
                rest = listOf(120, 120, 120),
                note = "Вага: 15.0 кг (3×12). Канат розводити внизу, лікті притиснуті до боків."
            ),
            ProgramExerciseSpec(
                nameResKey = "exercise_knee_raises_name",
                variationResKey = "",
                reps = listOf(12, 12),
                rest = listOf(75, 75),
                note = "Власна вага (2×12–15). В упорі на ліктях (Captain's Chair), підкручувати таз до грудей."
            )
        )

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

        // If context provided, set as current active plan if no plan is currently chosen
        if (context != null) {
            try {
                val pref = PreferenceRepository(context.dataStore, context)
                pref.setCurrentPlanIfNone(planId, overrideValue = false)
            } catch (e: Exception) {
                Log.w(TAG, "Could not set default plan in preferences", e)
            }
        }

        Log.i(TAG, "Successfully auto-seeded ACDM Full Body v2.3 routines into Elevate Fitness!")
    }

    private data class ProgramExerciseSpec(
        val nameResKey: String,
        val variationResKey: String = "",
        val reps: List<Int>,
        val rest: List<Int>,
        val note: String,
        val customExerciseId: Long? = null
    )
}
