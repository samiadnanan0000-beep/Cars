package com.example.domain

enum class AppLanguage { AR, EN }

enum class GameMode {
    DRIVING_SCHOOL,
    TRAINING_YARD,
    OPEN_CITY,
    HIGHWAY,
    HARSH_CONDITIONS,
    FINAL_TEST
}

enum class TransmissionType { MANUAL, AUTOMATIC }

enum class SteeringMode { WHEEL, ARROWS, GYROSCOPE }

enum class GraphicsQuality { LOW, MEDIUM, HIGH }

enum class WeatherType { CLEAR, RAIN, FOG }

enum class TimeOfDay { DAY, NIGHT, DYNAMIC }

enum class CameraAngle {
    COCKPIT,
    CHASE,
    HOOD,
    TOP_DOWN,
    SIDE_WHEEL,
    REVERSE
}

enum class ViolationType(val penaltyPoints: Int, val isDisqualifyingOnExam: Boolean = false) {
    RED_LIGHT(15, true),
    SPEEDING(10),
    NO_INDICATOR(6),
    STOP_SIGN(12),
    WRONG_WAY(18, true),
    VEHICLE_COLLISION(20, true),
    PEDESTRIAN_COLLISION(35, true),
    FAILURE_TO_GIVE_WAY(10),
    CROSSWALK_VIOLATION(12),
    DANGEROUS_LANE_CHANGE(8),
    ILLEGAL_PARKING(8),
    UNSAFE_FOLLOWING_DISTANCE(7)
}

enum class UpgradePart { ENGINE, BRAKES, SUSPENSION }

data class PaintSwatch(
    val index: Int,
    val nameAr: String,
    val nameEn: String,
    val r: Float,
    val g: Float,
    val b: Float
)

data class VehicleTuning(
    val vehicleId: String,
    val owned: Boolean = false,
    val paintColorIndex: Int = -1, // -1 = factory color
    val engineLevel: Int = 1,      // 1..3
    val brakeLevel: Int = 1,       // 1..3
    val suspensionLevel: Int = 1   // 1..3
)

data class VehicleSpec(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val categoryAr: String,
    val categoryEn: String,
    val transmission: TransmissionType,
    val massKg: Float,
    val maxTorqueNm: Float,
    val maxSpeedKmh: Float,
    val brakeForceN: Float,
    val steeringRateDeg: Float,
    val suspensionStiffness: Float,
    val dragCoeff: Float,
    val lengthM: Float,
    val widthM: Float,
    val heightM: Float,
    val bodyR: Float,
    val bodyG: Float,
    val bodyB: Float,
    val unlockLevel: Int,
    val priceCoins: Int,
    val isDrivingSchoolCar: Boolean = false
)

data class LessonStepSpec(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val instructionAr: String,
    val instructionEn: String,
    val targetX: Float = 0f,
    val targetZ: Float = 0f,
    val radiusM: Float = 8f,
    val requireEngineOn: Boolean = false,
    val requireGear: Int? = null, // -1=R, 0=N, 1..5=Drive/gears
    val requireIndicator: Int = 0, // -1=Left, 1=Right
    val requireFullStop: Boolean = false,
    val requireMinSpeedKmh: Float = 0f,
    val requireParkingAlignment: Boolean = false,
    val targetHeadingRad: Float = 0f,
    val requireWipers: Boolean = false,
    val requireHeadlights: Boolean = false
)

data class LevelSpec(
    val levelNumber: Int,
    val mode: GameMode,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val worldType: WorldType,
    val defaultWeather: WeatherType,
    val defaultTimeOfDay: TimeOfDay,
    val speedLimitKmh: Float,
    val passingScore: Int = 70,
    val recommendedTransmission: TransmissionType? = null,
    val steps: List<LessonStepSpec>
)

enum class WorldType {
    SCHOOL_YARD,
    OPEN_CITY,
    MOTORWAY,
    MOUNTAIN_HARSH
}

data class ViolationEvent(
    val type: ViolationType,
    val timestampMs: Long,
    val speedKmh: Float,
    val detailAr: String,
    val detailEn: String
)

data class ExaminerCheckItem(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val passed: Boolean,
    val failed: Boolean = false
)

data class SimulationResult(
    val levelNumber: Int,
    val mode: GameMode,
    val vehicleId: String,
    val score: Int,
    val masteryPercent: Int,
    val passed: Boolean,
    val durationSec: Int,
    val distanceMeters: Float,
    val coinsEarned: Int,
    val violations: List<ViolationEvent>,
    val strengthsAr: List<String>,
    val strengthsEn: List<String>,
    val improvementsAr: List<String>,
    val improvementsEn: List<String>
)

enum class ControlElementId {
    STEERING,
    THROTTLE,
    BRAKE,
    CLUTCH,
    GEAR_PANEL,
    HANDBRAKE,
    IGNITION,
    INDICATORS,
    LIGHTS_WIPERS,
    CAMERA_BTN
}

data class ControlPlacement(
    val id: ControlElementId,
    val offsetXFraction: Float,
    val offsetYFraction: Float,
    val scale: Float = 1.0f,
    val alpha: Float = 0.88f
)

object CurriculumCatalog {

    val paintSwatches: List<PaintSwatch> = listOf(
        PaintSwatch(0, "أزرق سماوي", "Cyan Blue", 0.14f, 0.68f, 0.85f),
        PaintSwatch(1, "أبيض لؤلؤي", "Pearl White", 0.90f, 0.92f, 0.95f),
        PaintSwatch(2, "أحمر رياضي", "Crimson Red", 0.80f, 0.16f, 0.18f),
        PaintSwatch(3, "كحلي ملكي", "Royal Navy", 0.14f, 0.28f, 0.56f),
        PaintSwatch(4, "ذهبي رملي", "Amber Gold", 0.88f, 0.58f, 0.14f),
        PaintSwatch(5, "أخضر زيتوني", "Forest Green", 0.18f, 0.48f, 0.30f),
        PaintSwatch(6, "رمادي معدني", "Gunmetal Grey", 0.30f, 0.34f, 0.40f),
        PaintSwatch(7, "أسود مطفي", "Obsidian Black", 0.10f, 0.12f, 0.15f)
    )

    val vehicles: List<VehicleSpec> = listOf(
        VehicleSpec(
            id = "school_hatch",
            nameAr = "سيارة تعليم القيادة (مانيوال)",
            nameEn = "Driving School Hatch (Manual)",
            categoryAr = "هاتشباك تدريب • قير يدوي",
            categoryEn = "School Hatchback • Manual",
            transmission = TransmissionType.MANUAL,
            massKg = 1150f,
            maxTorqueNm = 165f,
            maxSpeedKmh = 135f,
            brakeForceN = 9200f,
            steeringRateDeg = 38f,
            suspensionStiffness = 1.0f,
            dragCoeff = 0.32f,
            lengthM = 4.1f,
            widthM = 1.8f,
            heightM = 1.48f,
            bodyR = 0.14f,
            bodyG = 0.68f,
            bodyB = 0.85f,
            unlockLevel = 1,
            priceCoins = 0,
            isDrivingSchoolCar = true
        ),
        VehicleSpec(
            id = "compact_sedan",
            nameAr = "سيدان صغيرة (أوتوماتيك)",
            nameEn = "Compact City Sedan (Auto)",
            categoryAr = "سيدان خفيفة • أوتوماتيك",
            categoryEn = "Compact Sedan • Automatic",
            transmission = TransmissionType.AUTOMATIC,
            massKg = 1240f,
            maxTorqueNm = 180f,
            maxSpeedKmh = 150f,
            brakeForceN = 9600f,
            steeringRateDeg = 37f,
            suspensionStiffness = 1.05f,
            dragCoeff = 0.30f,
            lengthM = 4.35f,
            widthM = 1.82f,
            heightM = 1.45f,
            bodyR = 0.86f,
            bodyG = 0.88f,
            bodyB = 0.92f,
            unlockLevel = 1,
            priceCoins = 250
        ),
        VehicleSpec(
            id = "mid_sedan",
            nameAr = "سيدان متوسطة مريحة",
            nameEn = "Mid-Size Touring Sedan",
            categoryAr = "سيدان متوسطة • أوتوماتيك",
            categoryEn = "Mid Sedan • Automatic",
            transmission = TransmissionType.AUTOMATIC,
            massKg = 1480f,
            maxTorqueNm = 235f,
            maxSpeedKmh = 175f,
            brakeForceN = 10800f,
            steeringRateDeg = 34f,
            suspensionStiffness = 0.92f,
            dragCoeff = 0.28f,
            lengthM = 4.7f,
            widthM = 1.86f,
            heightM = 1.46f,
            bodyR = 0.18f,
            bodyG = 0.34f,
            bodyB = 0.62f,
            unlockLevel = 3,
            priceCoins = 550
        ),
        VehicleSpec(
            id = "urban_suv",
            nameAr = "سيارة SUV حضرية",
            nameEn = "Urban Crossover SUV",
            categoryAr = "SUV عائلية • أوتوماتيك",
            categoryEn = "Family SUV • Automatic",
            transmission = TransmissionType.AUTOMATIC,
            massKg = 1820f,
            maxTorqueNm = 290f,
            maxSpeedKmh = 170f,
            brakeForceN = 12200f,
            steeringRateDeg = 32f,
            suspensionStiffness = 0.84f,
            dragCoeff = 0.36f,
            lengthM = 4.68f,
            widthM = 1.94f,
            heightM = 1.68f,
            bodyR = 0.72f,
            bodyG = 0.22f,
            bodyB = 0.22f,
            unlockLevel = 5,
            priceCoins = 950
        ),
        VehicleSpec(
            id = "offroad_4x4",
            nameAr = "سيارة دفع رباعي 4x4",
            nameEn = "All-Terrain 4x4 (Manual)",
            categoryAr = "دفع رباعي ثقيل • قير يدوي",
            categoryEn = "Heavy 4x4 • Manual",
            transmission = TransmissionType.MANUAL,
            massKg = 2150f,
            maxTorqueNm = 360f,
            maxSpeedKmh = 155f,
            brakeForceN = 13400f,
            steeringRateDeg = 30f,
            suspensionStiffness = 0.76f,
            dragCoeff = 0.42f,
            lengthM = 4.82f,
            widthM = 1.98f,
            heightM = 1.85f,
            bodyR = 0.22f,
            bodyG = 0.46f,
            bodyB = 0.32f,
            unlockLevel = 7,
            priceCoins = 1400
        ),
        VehicleSpec(
            id = "manual_sport",
            nameAr = "كوبيه بناقل حركة يدوي",
            nameEn = "Manual Precision Coupe",
            categoryAr = "استجابة سريعة • قير يدوي",
            categoryEn = "Sport Manual • 5-Speed",
            transmission = TransmissionType.MANUAL,
            massKg = 1320f,
            maxTorqueNm = 285f,
            maxSpeedKmh = 195f,
            brakeForceN = 12600f,
            steeringRateDeg = 40f,
            suspensionStiffness = 1.25f,
            dragCoeff = 0.26f,
            lengthM = 4.42f,
            widthM = 1.88f,
            heightM = 1.36f,
            bodyR = 0.90f,
            bodyG = 0.56f,
            bodyB = 0.12f,
            unlockLevel = 8,
            priceCoins = 1900
        ),
        VehicleSpec(
            id = "exec_auto",
            nameAr = "صالون أوتوماتيكية متقدمة",
            nameEn = "Executive Auto Saloon",
            categoryAr = "فخامة وثبات • أوتوماتيك",
            categoryEn = "Executive Auto • Smooth Drive",
            transmission = TransmissionType.AUTOMATIC,
            massKg = 1690f,
            maxTorqueNm = 315f,
            maxSpeedKmh = 190f,
            brakeForceN = 12800f,
            steeringRateDeg = 35f,
            suspensionStiffness = 0.96f,
            dragCoeff = 0.27f,
            lengthM = 4.92f,
            widthM = 1.90f,
            heightM = 1.48f,
            bodyR = 0.26f,
            bodyG = 0.29f,
            bodyB = 0.35f,
            unlockLevel = 9,
            priceCoins = 2500
        )
    )

    fun applyTuning(spec: VehicleSpec, tuning: VehicleTuning?): VehicleSpec {
        if (tuning == null) return spec
        val swatch = paintSwatches.find { it.index == tuning.paintColorIndex }
        val engMul = 1f + (tuning.engineLevel - 1) * 0.14f
        val brkMul = 1f + (tuning.brakeLevel - 1) * 0.15f
        val suspMul = 1f + (tuning.suspensionLevel - 1) * 0.15f
        return spec.copy(
            maxTorqueNm = spec.maxTorqueNm * engMul,
            maxSpeedKmh = spec.maxSpeedKmh * (1f + (tuning.engineLevel - 1) * 0.08f),
            brakeForceN = spec.brakeForceN * brkMul,
            suspensionStiffness = spec.suspensionStiffness * suspMul,
            steeringRateDeg = spec.steeringRateDeg + (tuning.suspensionLevel - 1) * 1.5f,
            bodyR = swatch?.r ?: spec.bodyR,
            bodyG = swatch?.g ?: spec.bodyG,
            bodyB = swatch?.b ?: spec.bodyB
        )
    }

    val levels: List<LevelSpec> = listOf(
        LevelSpec(
            levelNumber = 1,
            mode = GameMode.DRIVING_SCHOOL,
            titleAr = "المستوى 1: أساسيات السيارة",
            titleEn = "Level 1: Car Basics",
            subtitleAr = "التعرّف على أجزاء السيارة، التشغيل، الإشارات، والدواسات",
            subtitleEn = "Car parts walkthrough, ignition, indicators & pedal control",
            worldType = WorldType.SCHOOL_YARD,
            defaultWeather = WeatherType.CLEAR,
            defaultTimeOfDay = TimeOfDay.DAY,
            speedLimitKmh = 35f,
            steps = listOf(
                LessonStepSpec(
                    id = "l1_ignition",
                    titleAr = "تشغيل المحرك",
                    titleEn = "Start the Engine",
                    instructionAr = "افتح دليل أجزاء السيارة إن رغبت، ثم اضغط زر تشغيل المحرك (Engine Start).",
                    instructionEn = "Review the Car Parts Guide if needed, then press Engine Start.",
                    requireEngineOn = true
                ),
                LessonStepSpec(
                    id = "l1_signals",
                    titleAr = "فحص الإشارة اليسرى والمصابيح",
                    titleEn = "Check Indicator & Headlights",
                    instructionAr = "شغّل المصابيح الأمامية ثم فعّل إشارة الانعطاف اليسرى قبل التحرك.",
                    instructionEn = "Turn on Headlights and activate the Left Indicator before moving.",
                    requireHeadlights = true,
                    requireIndicator = -1
                ),
                LessonStepSpec(
                    id = "l1_roll",
                    titleAr = "الانطلاق الهادئ إلى نقطة الفحص",
                    titleEn = "Gentle Launch to Checkpoint",
                    instructionAr = "حرر فرامل اليد، اختر الترس الأول (1 أو D)، وتقدّم بهدوء نحو المربع الأخضر.",
                    instructionEn = "Release handbrake, select Drive/1st gear, and roll smoothly to the green zone.",
                    targetX = 0f,
                    targetZ = -48f,
                    radiusM = 6.5f
                ),
                LessonStepSpec(
                    id = "l1_stop",
                    titleAr = "التوقف التام والآمن",
                    titleEn = "Safe Complete Stop",
                    instructionAr = "اضغط دواسة الفرامل تدريجياً حتى تتوقف السيارة تماماً في نقطة النهاية.",
                    instructionEn = "Apply the brake smoothly until the car comes to a full stop.",
                    targetX = 0f,
                    targetZ = -48f,
                    radiusM = 7f,
                    requireFullStop = true
                )
            )
        ),
        LevelSpec(
            levelNumber = 2,
            mode = GameMode.DRIVING_SCHOOL,
            titleAr = "المستوى 2: الانطلاق والتوقف",
            titleEn = "Level 2: Starting & Stopping",
            subtitleAr = "التحكم بالقير والتوقف عند علامة قف وتغيير المسار بأمان",
            subtitleEn = "Gear control, STOP sign discipline & safe lane changes",
            worldType = WorldType.SCHOOL_YARD,
            defaultWeather = WeatherType.CLEAR,
            defaultTimeOfDay = TimeOfDay.DAY,
            speedLimitKmh = 45f,
            steps = listOf(
                LessonStepSpec(
                    id = "l2_launch",
                    titleAr = "الانطلاق مع الإشارة",
                    titleEn = "Signal & Pull Away",
                    instructionAr = "شغّل المحرك وأعطِ إشارة يمين للانطلاق من جانب الرصيف الأيسر.",
                    instructionEn = "Start the engine and signal right to pull out safely from the left curb.",
                    targetX = -3.5f,
                    targetZ = -35f,
                    radiusM = 6.5f
                ),
                LessonStepSpec(
                    id = "l2_stopsign",
                    titleAr = "الالتزام بعلامة قف (STOP)",
                    titleEn = "Obey the STOP Line",
                    instructionAr = "توقف تماماً عند خط القف الأبيض قبل التقاطع وانتظر ثانية للتأكد من خلو الطريق.",
                    instructionEn = "Come to a complete stop at the white STOP line before entering the junction.",
                    targetX = -3.5f,
                    targetZ = -75f,
                    radiusM = 6f,
                    requireFullStop = true
                ),
                LessonStepSpec(
                    id = "l2_turn_left",
                    titleAr = "الانعطاف يساراً (النظام البريطاني)",
                    titleEn = "Controlled Left Turn",
                    instructionAr = "شغّل الإشارة اليسرى وانعطف لليسار مع البقاء في المسار الأيسر.",
                    instructionEn = "Signal left and turn left while keeping strictly in the left-hand lane.",
                    targetX = -52f,
                    targetZ = -84f,
                    radiusM = 7.5f
                )
            )
        ),
        LevelSpec(
            levelNumber = 3,
            mode = GameMode.TRAINING_YARD,
            titleAr = "المستوى 3: التحكم والانعطاف",
            titleEn = "Level 3: Steering & Slalom",
            subtitleAr = "ساحة التدريب: مسار الأقماع المتعرج والدوران في المساحات الضيقة",
            subtitleEn = "Training Yard: Slalom cones & tight turning precision",
            worldType = WorldType.SCHOOL_YARD,
            defaultWeather = WeatherType.CLEAR,
            defaultTimeOfDay = TimeOfDay.DAY,
            speedLimitKmh = 35f,
            steps = listOf(
                LessonStepSpec(
                    id = "l3_slalom1",
                    titleAr = "الدخول إلى ممر الأقماع",
                    titleEn = "Enter the Cone Slalom",
                    instructionAr = "وجّه السيارة ببطء وثبات بين الأقماع البرتقالية دون ملامستها.",
                    instructionEn = "Steer smoothly at low speed between the orange cones without hitting them.",
                    targetX = 28f,
                    targetZ = -38f,
                    radiusM = 6f
                ),
                LessonStepSpec(
                    id = "l3_slalom2",
                    titleAr = "إكمال المسار المتعرج",
                    titleEn = "Complete the Slalom",
                    instructionAr = "راقب المرايا الجانبية وحافظ على سرعة منخفضة حتى نهاية مسار الأقماع.",
                    instructionEn = "Watch your side mirrors and maintain steady low speed to the slalom exit.",
                    targetX = 28f,
                    targetZ = -95f,
                    radiusM = 6.5f
                ),
                LessonStepSpec(
                    id = "l3_circle",
                    titleAr = "الدوران الضيق والتوقف",
                    titleEn = "Tight U-Turn & Stop",
                    instructionAr = "نفّذ دوراناً محكماً حول الدوار التدريبي وتوقف في المربع المحدد.",
                    instructionEn = "Execute a tight turn around the yard island and stop in the marked bay.",
                    targetX = 48f,
                    targetZ = -74f,
                    radiusM = 6f,
                    requireFullStop = true
                )
            )
        ),
        LevelSpec(
            levelNumber = 4,
            mode = GameMode.TRAINING_YARD,
            titleAr = "المستوى 4: التجنيب والركن الموازي والعمودي",
            titleEn = "Level 4: Parallel & Bay Parking",
            subtitleAr = "صعود المرتفع، الرجوع للخلف، والتجنيب والركن الموازي بين سيارتين",
            subtitleEn = "Hill start, reverse control & parallel parking between cars",
            worldType = WorldType.SCHOOL_YARD,
            defaultWeather = WeatherType.CLEAR,
            defaultTimeOfDay = TimeOfDay.DAY,
            speedLimitKmh = 30f,
            steps = listOf(
                LessonStepSpec(
                    id = "l4_hill",
                    titleAr = "صعود المنحدر والتوقف",
                    titleEn = "Hill Climb & Stop",
                    instructionAr = "اصعد المنحدر وتوقف أعلى التل باستخدام الفرامل وفرامل اليد لمنع الرجوع.",
                    instructionEn = "Drive up the ramp, stop at the crest, and hold with brake/handbrake.",
                    targetX = -46f,
                    targetZ = -35f,
                    radiusM = 6f,
                    requireFullStop = true
                ),
                LessonStepSpec(
                    id = "l4_reverse",
                    titleAr = "الرجوع للخلف (R) باستخدام الكاميرا والمرايا",
                    titleEn = "Reverse Maneuver",
                    instructionAr = "عشّق ترس الرجوع (R) وتراجع بحذر مع مراقبة المرايا الجانبية.",
                    instructionEn = "Shift to Reverse (R) and back cleanly watching your side mirrors.",
                    targetX = -46f,
                    targetZ = -14f,
                    radiusM = 6.5f,
                    requireGear = -1
                ),
                LessonStepSpec(
                    id = "l4_bay",
                    titleAr = "الركن العمودي في الساحة",
                    titleEn = "Perpendicular Bay Parking",
                    instructionAr = "ادخل الموقف العمودي المظلل باستقامة وتوقف تماماً داخله.",
                    instructionEn = "Align straight inside the perpendicular bay and come to a full stop.",
                    targetX = -26f,
                    targetZ = -18f,
                    radiusM = 4.5f,
                    requireFullStop = true,
                    requireParkingAlignment = true,
                    targetHeadingRad = 0f
                ),
                LessonStepSpec(
                    id = "l4_parallel",
                    titleAr = "التجنيب (الركن الموازي بين سيارتين)",
                    titleEn = "Parallel Curb Parking",
                    instructionAr = "جنّب السيارة وركنها بموازاة الرصيف بين السيارتين المركونتين دون لمسهما.",
                    instructionEn = "Parallel park smoothly along the curb between the two parked cars.",
                    targetX = 53.2f,
                    targetZ = -58f,
                    radiusM = 4.2f,
                    requireFullStop = true,
                    requireParkingAlignment = true,
                    targetHeadingRad = 0f
                )
            )
        ),
        LevelSpec(
            levelNumber = 5,
            mode = GameMode.OPEN_CITY,
            titleAr = "المستوى 5: قواعد المرور",
            titleEn = "Level 5: UK Traffic Rules",
            subtitleAr = "الإشارات الضوئية، ممرات المشاة، والدوار البريطاني باتجاه عقارب الساعة",
            subtitleEn = "Traffic lights, zebra crossings & clockwise roundabouts",
            worldType = WorldType.OPEN_CITY,
            defaultWeather = WeatherType.CLEAR,
            defaultTimeOfDay = TimeOfDay.DAY,
            speedLimitKmh = 50f,
            steps = listOf(
                LessonStepSpec(
                    id = "l5_light1",
                    titleAr = "التقاطع الضوئي الأول",
                    titleEn = "First Signalized Junction",
                    instructionAr = "التزم بالمسار الأيسر وتوقف إن كانت الإشارة حمراء قبل ممر المشاة.",
                    instructionEn = "Keep left and obey the traffic lights and zebra crossing ahead.",
                    targetX = -3.5f,
                    targetZ = -70f,
                    radiusM = 8f
                ),
                LessonStepSpec(
                    id = "l5_roundabout",
                    titleAr = "عبور الدوار مع عقارب الساعة",
                    titleEn = "Clockwise Roundabout",
                    instructionAr = "أعطِ الأولوية للقادمين من اليمين داخل الدوار، ودر مع عقارب الساعة للخروج يساراً.",
                    instructionEn = "Give way to traffic from the right, enter clockwise, and signal left to exit.",
                    targetX = -75f,
                    targetZ = -90f,
                    radiusM = 9f
                ),
                LessonStepSpec(
                    id = "l5_park_city",
                    titleAr = "الركن الموازي في موقف المدينة",
                    titleEn = "City Parallel Parking",
                    instructionAr = "تجنب الخط الأصفر المزدوج وجنّب السيارة داخل الموقف المخصص بالمدينة.",
                    instructionEn = "Avoid double-yellow curbs and parallel park inside the city bay.",
                    targetX = -90.5f,
                    targetZ = -48f,
                    radiusM = 5.2f,
                    requireFullStop = true
                )
            )
        ),
        LevelSpec(
            levelNumber = 6,
            mode = GameMode.OPEN_CITY,
            titleAr = "المستوى 6: المناورة داخل شوارع المدينة",
            titleEn = "Level 6: Urban City Maneuvers",
            subtitleAr = "المناورة بين السيارات المركونة والمطبات وممرات المشاة وحركة المرور",
            subtitleEn = "Navigating parked cars, speed bumps, pedestrians & AI traffic",
            worldType = WorldType.OPEN_CITY,
            defaultWeather = WeatherType.CLEAR,
            defaultTimeOfDay = TimeOfDay.DAY,
            speedLimitKmh = 50f,
            steps = listOf(
                LessonStepSpec(
                    id = "l6_avenue",
                    titleAr = "الشارع الرئيسي والمطبات الصناعية",
                    titleEn = "Main Avenue & Speed Bumps",
                    instructionAr = "خفّف السرعة تحت 25 كم/س قبل المطب الصناعي وحافظ على مسافة الأمان.",
                    instructionEn = "Slow below 25 km/h over speed bumps and keep a safe following gap.",
                    targetX = -3.5f,
                    targetZ = -140f,
                    radiusM = 8.5f
                ),
                LessonStepSpec(
                    id = "l6_cross",
                    titleAr = "احترام ممر المشاة والمناورة بالشارع التجاري",
                    titleEn = "Zebra Crossing & Commercial Street",
                    instructionAr = "توقف لإعطاء الأولوية للمشاة عند العبور ثم انعطف للشارع التجاري مع الإشارة.",
                    instructionEn = "Yield to pedestrians at the zebra crossing and signal into the commercial street.",
                    targetX = 71.5f,
                    targetZ = -146f,
                    radiusM = 8.5f
                ),
                LessonStepSpec(
                    id = "l6_finish",
                    titleAr = "التجنيب في الشارع التجاري",
                    titleEn = "Commercial Bay Curb Park",
                    instructionAr = "ناور بحذر بين السيارات المركونة وجنّب سيارتك داخل موقف الشارع التجاري.",
                    instructionEn = "Maneuver past parked cars and stop neatly in the commercial street bay.",
                    targetX = 80.5f,
                    targetZ = -40f,
                    radiusM = 5.5f,
                    requireFullStop = true
                )
            )
        ),
        LevelSpec(
            levelNumber = 7,
            mode = GameMode.HIGHWAY,
            titleAr = "المستوى 7: الطرق السريعة",
            titleEn = "Level 7: Motorway Driving",
            subtitleAr = "الدخول السلس، مسافة الأمان، والتجاوز الآمن للشاحنات الثقيلة",
            subtitleEn = "Slip-road merging, 112 km/h cruise & safe HGV overtaking",
            worldType = WorldType.MOTORWAY,
            defaultWeather = WeatherType.CLEAR,
            defaultTimeOfDay = TimeOfDay.DAY,
            speedLimitKmh = 112f,
            steps = listOf(
                LessonStepSpec(
                    id = "l7_merge",
                    titleAr = "الدخول من مسار التسارع",
                    titleEn = "Motorway Slip-Road Merge",
                    instructionAr = "أعطِ إشارة يمين، تسارع لتطابق سرعة الطريق السريع، واندمج في المسار الأيسر.",
                    instructionEn = "Signal right, accelerate to motorway speed, and merge smoothly into the left lane.",
                    targetX = -6f,
                    targetZ = -110f,
                    radiusM = 9f,
                    requireMinSpeedKmh = 65f
                ),
                LessonStepSpec(
                    id = "l7_overtake",
                    titleAr = "التجاوز الآمن من اليمين",
                    titleEn = "Safe Right-Lane Overtake",
                    instructionAr = "تفحص المرايا الجانبية، تجاوز الشاحنة من اليمين مع الإشارة ثم عد للمسار الأيسر.",
                    instructionEn = "Check mirrors, signal right to overtake the HGV, then return to the left lane.",
                    targetX = 0f,
                    targetZ = -290f,
                    radiusM = 10f
                ),
                LessonStepSpec(
                    id = "l7_exit",
                    titleAr = "الخروج الآمن من الطريق السريع",
                    titleEn = "Exit via Slip Road",
                    instructionAr = "فعّل الإشارة اليسرى، خفّف السرعة في مسار الخروج، وتوقف عند المحطة.",
                    instructionEn = "Signal left, take the exit slip road, decelerate, and stop at the service bay.",
                    targetX = -18f,
                    targetZ = -420f,
                    radiusM = 8.5f,
                    requireFullStop = true
                )
            )
        ),
        LevelSpec(
            levelNumber = 8,
            mode = GameMode.HARSH_CONDITIONS,
            titleAr = "المستوى 8: الظروف الصعبة (المطر والليل)",
            titleEn = "Level 8: Rain & Night Driving",
            subtitleAr = "تشغيل المساحات والمصابيح والتعامل مع زيادة مسافة الفرملة في المطر",
            subtitleEn = "Wipers, headlights & wet-road braking distance control",
            worldType = WorldType.OPEN_CITY,
            defaultWeather = WeatherType.RAIN,
            defaultTimeOfDay = TimeOfDay.NIGHT,
            speedLimitKmh = 45f,
            steps = listOf(
                LessonStepSpec(
                    id = "l8_equip",
                    titleAr = "تفعيل المصابيح والمساحات",
                    titleEn = "Activate Lights & Wipers",
                    instructionAr = "الطقس ممطر وليلي! شغّل المصابيح الأمامية ومساحات الزجاج قبل الانطلاق.",
                    instructionEn = "Heavy night rain! Turn on Headlights and Windshield Wipers before driving.",
                    requireHeadlights = true,
                    requireWipers = true
                ),
                LessonStepSpec(
                    id = "l8_wet_drive",
                    titleAr = "القيادة الحذرة على الأسفلت المبلل",
                    titleEn = "Wet Tarmac Braking",
                    instructionAr = "اضغط الفرامل مبكراً قبل المنعطفات لتجنب انزلاق الإطارات على المطر.",
                    instructionEn = "Brake early before junctions to prevent aquaplaning and tire skid.",
                    targetX = -3.5f,
                    targetZ = -85f,
                    radiusM = 8.5f
                ),
                LessonStepSpec(
                    id = "l8_park_rain",
                    titleAr = "التوقف الآمن ليلاً",
                    titleEn = "Safe Night Arrival",
                    instructionAr = "أكمل المسار إلى موقف الأمان الليلي وتوقف بهدوء.",
                    instructionEn = "Reach the illuminated night shelter bay and brake smoothly to a stop.",
                    targetX = -86f,
                    targetZ = -90f,
                    radiusM = 7.5f,
                    requireFullStop = true
                )
            )
        ),
        LevelSpec(
            levelNumber = 9,
            mode = GameMode.HARSH_CONDITIONS,
            titleAr = "المستوى 9: القيادة المتقدمة (الضباب والجبال)",
            titleEn = "Level 9: Mountain Fog & Hazards",
            subtitleAr = "طرق جبلية ضيقة ومنزلقة وضباب كثيف وحالات طوارئ مفاجئة",
            subtitleEn = "Narrow mountain switchbacks, dense fog & emergency braking",
            worldType = WorldType.MOUNTAIN_HARSH,
            defaultWeather = WeatherType.FOG,
            defaultTimeOfDay = TimeOfDay.DAY,
            speedLimitKmh = 40f,
            steps = listOf(
                LessonStepSpec(
                    id = "l9_climb",
                    titleAr = "صعود المنعطف الجبلي الضيق",
                    titleEn = "Narrow Mountain Ascent",
                    instructionAr = "شغّل المصابيح في الضباب، التزم بالجانب الأيسر في المنحنيات الضيقة.",
                    instructionEn = "Use lights in fog and hug the left edge through narrow switchbacks.",
                    targetX = 28f,
                    targetZ = -110f,
                    radiusM = 9f,
                    requireHeadlights = true
                ),
                LessonStepSpec(
                    id = "l9_hazard",
                    titleAr = "التعامل مع الطوارئ والانزلاق",
                    titleEn = "Hazard Response & Slippery Bend",
                    instructionAr = "خفّف السرعة أمام العائق الطارئ على المنعطف الزلق وتفاده بأمان.",
                    instructionEn = "Spot the emergency road hazard in the fog, slow down, and pass safely.",
                    targetX = -16f,
                    targetZ = -215f,
                    radiusM = 9f
                ),
                LessonStepSpec(
                    id = "l9_summit",
                    titleAr = "الوصول إلى نقطة القمة",
                    titleEn = "Summit Checkpoint",
                    instructionAr = "توقف تماماً في ساحة القمة واستخدم فرامل اليد لتثبيت السيارة على الميل.",
                    instructionEn = "Stop completely at the summit bay and apply the handbrake on the incline.",
                    targetX = 12f,
                    targetZ = -310f,
                    radiusM = 8f,
                    requireFullStop = true
                )
            )
        ),
        LevelSpec(
            levelNumber = 10,
            mode = GameMode.FINAL_TEST,
            titleAr = "المستوى 10: الاختبار النهائي للرخصة",
            titleEn = "Level 10: Final Driving Test",
            subtitleAr = "اختبار عملي شامل بإشراف قائمة الفاحص: التشغيل، التقاطعات، الدوار، والركن",
            subtitleEn = "Comprehensive examiner-checked test: ignition, traffic, roundabout & parking",
            worldType = WorldType.OPEN_CITY,
            defaultWeather = WeatherType.CLEAR,
            defaultTimeOfDay = TimeOfDay.DAY,
            speedLimitKmh = 50f,
            passingScore = 75,
            steps = listOf(
                LessonStepSpec(
                    id = "l10_prep",
                    titleAr = "1. فحص التشغيل والأمان",
                    titleEn = "1. Cockpit & Safety Check",
                    instructionAr = "شغّل المحرك وأعطِ إشارة يمين للخروج الآمن من نقطة الفحص.",
                    instructionEn = "Start engine and signal right to pull out safely from the test centre.",
                    requireEngineOn = true,
                    requireIndicator = 1
                ),
                LessonStepSpec(
                    id = "l10_junction",
                    titleAr = "2. اجتياز التقاطع الضوئي",
                    titleEn = "2. Signalized Junction",
                    instructionAr = "حافظ على المسار الأيسر والتزم بالإشارة الضوئية وممر المشاة.",
                    instructionEn = "Maintain left lane discipline and obey traffic signals and crossings.",
                    targetX = -3.5f,
                    targetZ = -70f,
                    radiusM = 8f
                ),
                LessonStepSpec(
                    id = "l10_roundabout",
                    titleAr = "3. الدوار والالتفاف",
                    titleEn = "3. Clockwise Roundabout",
                    instructionAr = "اعبر الدوار مع عقارب الساعة بإعطاء الأولوية لليمين واستخدام الغماز.",
                    instructionEn = "Navigate the roundabout clockwise, yielding right and signalling your exit.",
                    targetX = -75f,
                    targetZ = -90f,
                    radiusM = 9f
                ),
                LessonStepSpec(
                    id = "l10_avenue",
                    titleAr = "4. المناورة بالسرعة القانونية والمطبات",
                    titleEn = "4. Speed & Bump Discipline",
                    instructionAr = "أكمل مسار المدينة مع تخفيف السرعة على المطبات دون مخالفات.",
                    instructionEn = "Complete the city avenue slowing for bumps within the 50 km/h speed limit.",
                    targetX = 71.5f,
                    targetZ = -146f,
                    radiusM = 9f
                ),
                LessonStepSpec(
                    id = "l10_park",
                    titleAr = "5. الركن النهائي وإنهاء الاختبار",
                    titleEn = "5. Final Curb Parking Bay",
                    instructionAr = "اركن السيارة بدقة داخل موقف مركز الاختبار وتوقف تماماً للحصول على نتيجتك.",
                    instructionEn = "Park neatly inside the test centre finishing bay and come to a full stop.",
                    targetX = 80.5f,
                    targetZ = -40f,
                    radiusM = 5.5f,
                    requireFullStop = true,
                    requireParkingAlignment = true,
                    targetHeadingRad = kotlin.math.PI.toFloat()
                )
            )
        )
    )
}
