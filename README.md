# Driving Academy 3D – أكاديمية تعليم القيادة

محاكي قيادة سيارات تعليمي ثلاثي الأبعاد لأجهزة Android مبني بلغة **Kotlin** و **Jetpack Compose** مع محرك رسوميات **OpenGL ES 3.0** وقاعدة بيانات **Room** وفق نظام القيادة على اليسار (UK Left-Hand Traffic).

---

## 1. بناء ملف APK للتثبيت والتحديث (Build & Update APK)

### تلقائياً عبر GitHub Actions (موصى به)
يحتوي المشروع على مسار عمل جاهز في `.github/workflows/build-apk.yml` يعمل مباشرة بدون أي إعدادات مسبقة:
1. ادفع المشروع إلى فرع `main` أو `master`، أو افتح تبويب **Actions** ← **Build Driving Academy 3D APK** واضغط **Run workflow**.
2. يقوم المسار تلقائياً بتجهيز Java 21 و Android SDK، وفك تشفير مفتاح التوقيع، وتشغيل اختبارات الفيزياء والقواعد المرورية، ثم بناء نسختَي:
   - `DrivingAcademy3D-debug.apk` (جاهزة للتجربة المباشرة)
   - `DrivingAcademy3D-release.apk` (نسخة Release موقّعة)
3. نزّل الملفات من قسم **Artifacts** في صفحة التشغيل، أو ادفع وسماً مثل `v1.0.0` لإرفاقها تلقائياً في **GitHub Releases**.
4. *(اختياري للنشر الرسمي على المتجر)*: أضف في **Settings → Secrets and variables → Actions** الأسرار `KEYSTORE_BASE64` (باسم مستعار `upload`) و `STORE_PASSWORD` و `KEY_PASSWORD`؛ وفي حال عدم إضافتها يولّد المسار مفتاح توقيع تلقائياً دون أي فشل.

### من بيئة AI Studio
- انقر على قائمة الإعدادات في المشروع واختر **Generate APK / AAB** لتصدير حزمة التثبيت مباشرة.

### من سطر الأوامر (Gradle CLI)
- **تجميع نسخة Debug للاختبار السريع:**
  ```bash
  ./gradlew :app:assembleDebug
  ```
  يُنشأ الملف في: `app/build/outputs/apk/debug/app-debug.apk`
- **تجميع نسخة Release الموقّعة للنشر:**
  ```bash
  ./gradlew :app:assembleRelease
  ```
- **تشغيل اختبارات المحاكاة والقواعد المرورية:**
  ```bash
  ./gradlew :app:testDebugUnitTest --tests "com.example.DrivingSimulatorUnitTest"
  ```
- عند تحديث التطبيق على الجهاز، ارفع قيم `versionCode` و `versionName` داخل `app/build.gradle.kts` مع الحفاظ على `applicationId` كما هو.

---

## 2. البنية المعمارية للمشروع (Architecture)

- **`domain/AppModels.kt`**: النماذج الأساسية، المواصفات الفنية للسيارات الـ 7، المناهج الـ 10، قائمة ألوان الطلاء، وترقيات المحرك والفرامل والتعليق.
- **`data/` (`Entities.kt`, `AcademyDao.kt`, `AcademyDatabase.kt`, `AcademyRepository.kt`)**: حفظ التقدم، العملات المكتسبة (`coins`)، السيارات المملوكة، وتعديلات الطلاء والترقيات في Room (`version = 2`).
- **`simulation/`**:
  - `VehiclePhysics.kt`: فيزياء التسارع، علبة التروس اليدوية والأوتوماتيكية، الكلتش والانطفاء، الانزلاق المائي والضبابي، وارتداد التعليق عند المطبات الصناعية.
  - `WorldBuilder.kt`: بناء 4 عوالم ثلاثية الأبعاد (ساحة المدرسة، المدينة المفتوحة، الطريق السريع، الجبال والظروف القاسية) مع السيارات المركونة للمناورة والتجنيب.
  - `TrafficAndRulesEngine.kt`: ذكاء المركبات الأخرى والمشاة، مراقبة الإشارات الضوئية البريطانية، تقييم التجنيب والمواقف، وقائمة الفاحص العملي للاختبار النهائي.
  - `SoundEffectsEngine.kt`: توليد صوت المحرك والإشارات والفرامل لحظياً بدون ملفات صوتية ثقيلة.
- **`gl/`**:
  - `DrivingGLRenderer.kt`: التصيير ثلاثي الأبعاد مع 3 مرايا خلفية وجانبية مستقلة الزوايا (Triple FBO)، وإضاءة ليلية ومطرية وضبابية، و6 زوايا كاميرا.
  - `CarAndCockpitDrawer.kt` & `WorldSceneDrawer.kt`: مجسمات السيارات والمقصورة (مقود، عدادات، مساحات، أبواب ومرايا) ومعالم المدن والطرق.
  - `GaragePreviewRenderer.kt`: صالة عرض ثلاثية الأبعاد تفاعلية تدور باللمس في المرآب.
- **`ui/`**: شاشات Jetpack Compose بنظام Material 3 باللغتين العربية والإنجليزية.

---

## 3. دليل التوسع (إضافة سيارات، مستويات، وعوالم جديدة)

### إضافة سيارة جديدة
1. افتح `app/src/main/java/com/example/domain/AppModels.kt`.
2. أضف عنصر `VehicleSpec` جديداً داخل `CurriculumCatalog.vehicles` محدداً:
   - `id`, `nameAr`, `nameEn`, `transmission` (`MANUAL` أو `AUTOMATIC`)
   - الخصائص الفيزيائية (`massKg`, `maxTorqueNm`, `maxSpeedKmh`, `brakeForceN`, `steeringRateDeg`, `suspensionStiffness`)
   - الأبعاد واللون الافتراضي (`lengthM`, `widthM`, `heightM`, `bodyR/G/B`) والسعر `priceCoins`.
3. تُضاف السيارة تلقائياً إلى متجر المرآب وصالة العرض ثلاثية الأبعاد، مع دعم الطلاء والترقيات عبر `AcademyRepository.defaultTunings()`.

### إضافة مستوى أو وضع تدريبي جديد
1. افتح `app/src/main/java/com/example/domain/AppModels.kt`.
2. أضف `LevelSpec` جديداً إلى `CurriculumCatalog.levels` برقم `levelNumber` تسلسلي، وحدد `worldType`, `defaultWeather`, `defaultTimeOfDay`, `speedLimitKmh` وخطوات `LessonStepSpec`.
3. لخطوات الركن والتجنيب، فعّل `requireParkingAlignment = true` وحدد `targetHeadingRad` المطلوب لمحاذاة المركبة مع الرصيف.

### إضافة عالم ثلاثي أبعاد جديد
1. أضف اسم العالم في `enum class WorldType` داخل `AppModels.kt` والترجمة في `AppStrings.worldName(...)`.
2. أنشئ دالة بناء الطرق، المباني، الإشارات، المطبات، والسيارات المركونة في `simulation/WorldBuilder.kt` وأربطها داخل `WorldBuilder.build(...)`.
3. أضف خصائص التضاريس والالتصاق إن وُجدت في `WorldData.terrainHeightAt(...)` و `WorldData.isOnSpeedBump(...)`.
