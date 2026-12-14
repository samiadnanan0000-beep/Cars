package com.example.domain

object AppStrings {
    fun isAr(lang: AppLanguage) = lang == AppLanguage.AR

    fun appTitle(lang: AppLanguage) =
        if (isAr(lang)) "أكاديمية القيادة 3D" else "Driving Academy 3D"

    fun appSubtitle(lang: AppLanguage) =
        if (isAr(lang)) "محاكي تعليم القيادة الواقعي • النظام البريطاني (يسار)"
        else "Realistic 3D Driving Simulator • UK Left-Hand Traffic"

    // Main menu items (exact requested list)
    fun startTraining(lang: AppLanguage) = if (isAr(lang)) "بدء التدريب" else "Start Training"
    fun drivingSchool(lang: AppLanguage) = if (isAr(lang)) "مدرسة القيادة" else "Driving School"
    fun freeDrive(lang: AppLanguage) = if (isAr(lang)) "القيادة الحرة" else "Free Drive"
    fun tests(lang: AppLanguage) = if (isAr(lang)) "الاختبارات" else "Tests & Exams"
    fun selectCar(lang: AppLanguage) = if (isAr(lang)) "اختيار السيارة" else "Select Car"
    fun garage(lang: AppLanguage) = if (isAr(lang)) "المرآب" else "Garage"
    fun achievements(lang: AppLanguage) = if (isAr(lang)) "سجل الإنجازات" else "Achievements"
    fun settings(lang: AppLanguage) = if (isAr(lang)) "الإعدادات" else "Settings"

    fun modeName(mode: GameMode, lang: AppLanguage): String = when (mode) {
        GameMode.DRIVING_SCHOOL -> if (isAr(lang)) "مدرسة تعليم القيادة" else "Driving School"
        GameMode.TRAINING_YARD -> if (isAr(lang)) "التدريب داخل ساحة مغلقة" else "Closed Training Yard"
        GameMode.OPEN_CITY -> if (isAr(lang)) "القيادة داخل المدينة" else "Open City Driving"
        GameMode.HIGHWAY -> if (isAr(lang)) "القيادة على الطرق السريعة" else "Motorway / Highway"
        GameMode.HARSH_CONDITIONS -> if (isAr(lang)) "القيادة في الظروف الصعبة" else "Harsh Conditions"
        GameMode.FINAL_TEST -> if (isAr(lang)) "الاختبار النهائي" else "Final Driving Test"
    }

    fun modeDescription(mode: GameMode, lang: AppLanguage): String = when (mode) {
        GameMode.DRIVING_SCHOOL ->
            if (isAr(lang)) "تعلم من الصفر: أجزاء السيارة، التشغيل، الدواسات، القير، والانعطاف مع مدرب نصي."
            else "Learn from zero: controls, ignition, pedals, gears & turns with step-by-step coaching."
        GameMode.TRAINING_YARD ->
            if (isAr(lang)) "أقماع متعرجة، ركن جانبي وعمودي، رجوع للخلف، ومنحدرات صعبة."
            else "Slalom cones, bay parking, reverse control, tight turns & hill-start slopes."
        GameMode.OPEN_CITY ->
            if (isAr(lang)) "مدينة 3D كاملة بإشارات ضوئية ودوارات ومطبات ومعابر مشاة وحركة مرور ذكية."
            else "3D UK city with traffic lights, clockwise roundabouts, bumps & smart AI traffic."
        GameMode.HIGHWAY ->
            if (isAr(lang)) "مسار التسارع، مسافة الأمان، السرعة القانونية، والتجاوز الآمن للشاحنات."
            else "Slip-road merge, safe headway, lane discipline & overtaking heavy vehicles."
        GameMode.HARSH_CONDITIONS ->
            if (isAr(lang)) "مطر، ضباب، ليل، طرق جبلية ضيقة ومنزلقة، والتعامل مع حالات الطوارئ."
            else "Rain braking, night beams, dense fog, narrow mountain switchbacks & hazards."
        GameMode.FINAL_TEST ->
            if (isAr(lang)) "محاكاة متكاملة لاختبار رخصة القيادة مع تقييم تفصيلي وشهادة إتمام افتراضية."
            else "Comprehensive license assessment with detailed report & virtual certificate."
    }

    fun cameraName(cam: CameraAngle, lang: AppLanguage): String = when (cam) {
        CameraAngle.COCKPIT -> if (isAr(lang)) "منظور السائق" else "Driver Cockpit"
        CameraAngle.CHASE -> if (isAr(lang)) "خلف السيارة" else "Chase Cam"
        CameraAngle.HOOD -> if (isAr(lang)) "أمام السيارة" else "Hood Cam"
        CameraAngle.TOP_DOWN -> if (isAr(lang)) "منظور علوي" else "Top View"
        CameraAngle.SIDE_WHEEL -> if (isAr(lang)) "منظور جانبي" else "Side Wheel"
        CameraAngle.REVERSE -> if (isAr(lang)) "كاميرا الرجوع" else "Reverse Cam"
    }

    fun violationTitle(type: ViolationType, lang: AppLanguage): String = when (type) {
        ViolationType.RED_LIGHT -> if (isAr(lang)) "تجاوز الإشارة الحمراء" else "Red Light Violation"
        ViolationType.SPEEDING -> if (isAr(lang)) "تجاوز السرعة القانونية" else "Speeding"
        ViolationType.NO_INDICATOR -> if (isAr(lang)) "عدم استخدام الإشارة عند الانعطاف" else "Missing Turn Indicator"
        ViolationType.STOP_SIGN -> if (isAr(lang)) "عدم التوقف عند علامة قف" else "Failure to Stop at STOP"
        ViolationType.WRONG_WAY -> if (isAr(lang)) "القيادة عكس الاتجاه (المسار الأيمن)" else "Wrong-Way / Right-Side Driving"
        ViolationType.VEHICLE_COLLISION -> if (isAr(lang)) "الاصطدام بمركبة" else "Vehicle Collision"
        ViolationType.PEDESTRIAN_COLLISION -> if (isAr(lang)) "الاصطدام بأحد المشاة" else "Pedestrian Collision"
        ViolationType.FAILURE_TO_GIVE_WAY -> if (isAr(lang)) "عدم إعطاء الأولوية" else "Failure to Give Way"
        ViolationType.CROSSWALK_VIOLATION -> if (isAr(lang)) "عدم احترام ممر المشاة" else "Zebra Crossing Violation"
        ViolationType.DANGEROUS_LANE_CHANGE -> if (isAr(lang)) "تغيير المسار بطريقة خطيرة" else "Dangerous Lane Change"
        ViolationType.ILLEGAL_PARKING -> if (isAr(lang)) "الوقوف في مكان ممنوع" else "Illegal / No-Parking Stop"
        ViolationType.UNSAFE_FOLLOWING_DISTANCE -> if (isAr(lang)) "عدم ترك مسافة أمان" else "Unsafe Following Distance"
    }

    fun violationLesson(type: ViolationType, lang: AppLanguage): String = when (type) {
        ViolationType.RED_LIGHT ->
            if (isAr(lang)) "توقّف تماماً قبل الخط الأبيض عند ظهور الضوء الأحمر أو الأصفر الثابت، ولا تتحرك إلا بعد الأخضر."
            else "Always stop completely behind the stop line on red/amber lights and proceed only on green."
        ViolationType.SPEEDING ->
            if (isAr(lang)) "خفّف دواسة الوقود وراقب عداد السرعة واللوحات الإرشادية؛ السرعة الزائدة تقلل زمن الاستجابة."
            else "Ease off the throttle and monitor posted limits; excess speed sharply increases braking distance."
        ViolationType.NO_INDICATOR ->
            if (isAr(lang)) "فعّل إشارة الانعطاف (اليسرى أو اليمنى) قبل تغيير المسار أو الانعطاف بـ 3 ثوانٍ لتنبيه الآخرين."
            else "Activate the left or right indicator well before turning or changing lanes to warn surrounding traffic."
        ViolationType.STOP_SIGN ->
            if (isAr(lang)) "علامة قف تعني التوقف التام (0 كم/س) لمدة ثانية عند الخط الأبيض وفحص اليمين واليسار قبل العبور."
            else "A STOP sign requires a full 0 km/h stop at the white line while checking traffic both ways."
        ViolationType.WRONG_WAY ->
            if (isAr(lang)) "في النظام البريطاني القيادة تكون على المسار الأيسر دائماً؛ لا تعبر إلى مسار السير المقابل."
            else "Under UK left-hand traffic rules, keep to the left lane at all times unless overtaking safely."
        ViolationType.VEHICLE_COLLISION ->
            if (isAr(lang)) "راقب المرايا والمسافة الأمامية وخفف السرعة مبكراً عند الاقتراب من المركبات والأقماع."
            else "Check mirrors and braking distance early when approaching vehicles, barriers, or cones."
        ViolationType.PEDESTRIAN_COLLISION ->
            if (isAr(lang)) "أولوية المشاة مطلقة؛ توقف فور رؤية عابر عند الرصيف أو ممر المشاة."
            else "Pedestrians always have absolute priority; brake immediately near crossings and sidewalks."
        ViolationType.FAILURE_TO_GIVE_WAY ->
            if (isAr(lang)) "عند دخول الدوار في النظام البريطاني، أعطِ الأولوية دائماً للمركبات القادمة من جهة اليمين."
            else "When entering a clockwise roundabout, always give way to traffic already circulating from your right."
        ViolationType.CROSSWALK_VIOLATION ->
            if (isAr(lang)) "خفّف السرعة قبل خطوط المشاة المخططة وتوقف تماماً عند وجود مشاة يستعدون للعبور."
            else "Slow down approaching zebra crossings and stop completely if pedestrians are crossing or waiting."
        ViolationType.DANGEROUS_LANE_CHANGE ->
            if (isAr(lang)) "تأكد من خلو المسار عبر المرايا واستخدم الإشارة قبل الانتقال التدريجي دون انحراف حاد."
            else "Check mirrors, signal clearly, and steer smoothly into an open lane without sudden swerving."
        ViolationType.ILLEGAL_PARKING ->
            if (isAr(lang)) "تجنب التوقف بجانب الخط الأصفر المزدوج أو داخل التقاطعات؛ ابحث عن مواقف السيارات المخصصة."
            else "Never stop on double-yellow lines or inside junctions; use designated parking bays only."
        ViolationType.UNSAFE_FOLLOWING_DISTANCE ->
            if (isAr(lang)) "اترك قاعدة الثانيتين (أو أربع ثوانٍ في المطر) بينك وبين السيارة التي أمامك لتفادي التصادم المفاجئ."
            else "Maintain at least a 2-second gap (4 seconds in rain) behind the vehicle ahead."
    }
}
