import java.util.Properties

plugins {
    id("com.android.application")
    // ⛔ لا تُعِد `org.jetbrains.kotlin.android`: دعم Kotlin مدمج في AGP 9
    // فأصبح الملحق يرفض التطبيق ويوقف البناء.
    id("org.jetbrains.kotlin.plugin.compose")
}

val signingPropertiesFile = rootProject.file("signing.properties")
val signingProperties = Properties()
if (signingPropertiesFile.exists()) {
    signingPropertiesFile.inputStream().use(signingProperties::load)
}

fun signingValue(property: String, environment: String): String? =
    signingProperties.getProperty(property)?.takeIf(String::isNotBlank)
        ?: providers.environmentVariable(environment).orNull?.takeIf(String::isNotBlank)

val releaseKeyAlias = signingValue("keyAlias", "MINBAR_ADMIN_SIGNING_KEY_ALIAS")
val releaseKeyPassword = signingValue("keyPassword", "MINBAR_ADMIN_SIGNING_KEY_PASSWORD")
val releaseStorePath = signingValue("storeFile", "MINBAR_ADMIN_SIGNING_STORE_FILE")
val releaseStorePassword = signingValue("storePassword", "MINBAR_ADMIN_SIGNING_STORE_PASSWORD")
val hasReleaseSigning = listOf(
    releaseKeyAlias,
    releaseKeyPassword,
    releaseStorePath,
    releaseStorePassword,
).all { !it.isNullOrBlank() } && releaseStorePath?.let(::file)?.exists() == true

// الاسم الظاهر للمستخدم. ثابت واحد لكل أنواع البناء بلا أي لاحقة
// («تجريبي»/dev/beta/…). الحارس أسفل كتلة `android` يوقف البناء إن عاد
// أحد فأضاف لاحقة.
val canonicalAppLabel = "إدارة منبر ادكصهك"

android {
    // الحزمة ثابتة: عميل Google OAuth وبصمة SHA-1 مربوطان بها في mxqp-8d1e8.
    namespace = "com.ali.ishaqiyin_admin"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ali.ishaqiyin_admin"
        // 24 (2026-10-10): «الحماية التلقائية» في Play تشترط أندرويد 7 فما فوق، ورفضت نشر
        // 2027/1.8.4 لأنّ حدّه كان 23.
        minSdk = 24
        targetSdk = 36
        // نسخة Flutter المثبَّتة على جهاز المشرف تحمل versionCode=2001 (بادئة
        // ABI التي يضيفها Flutter)، والتثبيت فوقها يتطلّب رقماً أعلى — وإلا
        // فُقدت جلسة الدخول بإلغاء التثبيت. الاسم يبقى كما هو.
        // ٢٠١٢ / ١.١.٩: **استئنافٌ حقيقيّ للرفع** — كان `cancel()` يحذف
        // جلسة الرفع من خادم Firebase عند كلّ إيقاف، فيبدأ الرفع من الصفر
        // ويبقى عالقاً بلا نهاية بينما الواجهة تقول «جارٍ». والواجهة صارت
        // تقرأ حالة WorkManager الحقيقيّة فلا تدّعي ما لا يجري.
        // ومعها: النصّ المشروح المرفق بمساهمة صار يُعرض على المشرف قبل
        // اعتماده (كان يُنشر بلا مراجعة)، وحُذفت جدولة النشر نهائياً،
        // وأيقونة الإشعارات لم تعد مربّعاً أبيض، ودفعةُ تدقيقٍ من ٩٩ عيباً.
        // ٢٠١٣ / ١.٢.٠: **رفع مجلّد كامل دفعةً واحدة** — حتى ٥٠ ملفّاً تصير
        // دروساً منفصلة بترتيب الإضافة نفسه (فرزٌ طبيعيّ بالأرقام: «١٠» بعد
        // «٩»)، لا بترتيب انتهاء الرفع — فلا يسبق الملفُّ الأخفُّ الأوّلَ في
        // السلسلة. ورقةُ مراجعة تعرض الترتيب وتتيح تعديل أيّ عنوان بنقرة،
        // والإدراج يكمل ولو غادر المشرف الشاشة أو دوّرها.
        // ومعها: زرّ «فهرسة النصوص للبحث» أُزيل من شاشة المالك — الفهرسة
        // تجري في الخادم مع كل نصّ يُعتمد، فلا خطوة يدويّة على أحد.
        // ٢٠١٤ / ١.٣.٠: نسخة «التعديل والحذف بلا خوف». التعديل صار يُوصَل
        // إليه بالتصفّح بالأقسام لا بكتابة بحث — وكان مَن لا يكتب لا يعدّل.
        // و«انقل دروسه» صار الخيار الأوّل قبل حذف القسم، وللأقسام سلّة
        // ثلاثين يوماً كما للدروس. وصار يمكن نقل صوتيةٍ إلى قسم آخر بلا حذفٍ
        // ولا إعادة رفع. و«تفريغ السلّة» يلزمه ضغطٌ متّصل ثلاث ثوانٍ. ومعها:
        // «آخر ما جرى»، ومرشِّح باسم المساهم، وزرّ «هذه منظومة» يصلح ترتيب
        // الأبيات، وفحصٌ أسبوعيّ يُنبّه إلى الدروس التي مات صوتها.
        // ٢٠١٥ / ١.٣.١: إصلاح توافق الأجهزة. Play كان يستنتج من `RECORD_AUDIO`
        // و`USE_FINGERPRINT` عتاداً **مطلوباً**، فيُسقط كل جهاز ينقصه ميكروفون
        // أو حسّاس بصمة — ورفض الإصدار ٢٠١٤ لهذا السبب. صار المانيفست يعلن
        // كل عتادٍ مُستنتَج `required="false"` صراحةً.
        // ٢٠١٦ / ١.٤.٠: صندوق «رسائل المستخدمين» — يراه المالك وحده، فيه
        // محادثة كاملة كتابةً وصوتاً مع من راسله من التطبيق العام، وقائمةٌ
        // مستقلّة لطلبات الإشراف (والقبول لا يُنشئ مشرفاً: الاعتماد يبقى
        // يدويّاً في شاشة المشرفين). ومعها بطاقة «ماذا أفعل اليوم؟» تجمع ما
        // ينتظر قرارك في سطر واحد، ومراجعةُ المساهمة بقفزٍ إلى ثلاث نقاط بدل
        // تنزيلها كاملة. وأُصلح ٥٨ خللاً — منها أنّ تعديلات اللوحة كانت لا
        // تصل مستخدمي التطبيق، وأنّ إنشاء قسمٍ باسمٍ سابق كان يدهس وثيقته.
        // ٢٠١٧ / ١.٤.١: رفضت Play النسخة ٢٠١٦ لأن إذن الصور يُلزم بإقرار
        // «الوظيفة الأساسيّة للصور والفيديوهات». حُذف الإذن كلّه — واقتراحُ
        // اللقطة صار يفتح منتقي النظام الذي لا يحتاج إذناً، فبقيت صور «النص
        // المشروح» تعمل كما هي. وحُذف إرسال الفيديو من الدردشة (العرضُ باقٍ
        // للرسائل القديمة).
        // ٢٠١٨ \ ١.٥.٠: فحص شامل مزدوج + حزمة ميزات وخفض تكاليف. مسودة
        // تلقائية لإضافة الدرس تنجو من أي إغلاق، وبطاقة «صحة اليوم» تلخّص
        // ما ينتظر المشرف بنقرة، وإشعارات ومكالمات على **كل** أجهزة المشرف
        // لا آخرها فقط (مع سدّ ثغرتَي إيتام الأجهزة عند الخروج والرمز
        // البائت)، وتمييز الدروس الملفوفة ينطفئ في الموضعين. وخفض تكاليف:
        // رؤوس كاش للتخزين، حضورٌ يتوقف بالخلفية، تنبيهات وأقسام ومساهمات
        // بقراءات مقصوصة، وضغط صور النصوص قبل الرفع، ودوال بكاش رموز
        // وتجميعات. وApp Check صار مُنفَذاً.
        // ٢٠١٩ \ ١.٥.١: أُزيلت أذونات الصور كلّها (Play أوقف حفظ إصدار ٢٠١٨
        // مطالباً بإقرارها) — شريحة الحافظة تبقى مسار الإرفاق المباشر بلا إذن.
        // ٢٠٢٠ / ١.٦.٠ — «صوتٌ واحد لكل درس»: خط تطبيع خادمي (اللوحة ترفع
        // الأصل كما هو وأي صيغة، والخادم يضغط ويبصم SHA-256 وينشر مختوماً)؛
        // 🛡️ حارس تكرار المحتوى: بصمة الملف قبل الرفع تُقارن بالمكتبة —
        // مطابقٌ يعرض بلاغاً فورياً (العنوان/القسم/المدة) ويلزم تأكيداً ثانياً؛
        // وأزرار المالك (السلة/التحقق) لم تعد ترتهن بشهادة App Check حين
        // تتعطل خدمات Play — الهوية الموثقة هي الحارس.
        // ٢٠٢١ / ١.٧.٠ — مسار المحتوى على minbar-api (Cloudflare D1 + R2): الأقسام
        // والدروس والرفع (إلى R2 عبر الـWorker + خطّ ترميز GitHub Actions) والنصوص
        // المشروحة والسلة وإعداد التحديث وإشعار البثّ والدور — بلا Firestore/
        // Functions/Storage. الدردشة والمساهمات والاتصال في المرحلة الثانية.
        // ٢٠٢٢ / ١.٨.٠ — «جلسة منبر»: انتقال صامت بلا خروج أحد؛ لا FCM ولا
        // App Check (تنبيهات باستطلاع ساعيّ بمعرّف تثبيت ثابت)؛ شاشة المشرفين
        // بالحضور والانضمام والمغادرة؛ سجل تدقيق حيّ من `/admin/audit`؛ الإتلاف
        // والطرد للمالك وحده؛ وإصلاحات الرفع (404 صور النص، إعادة الرفع، الدرس
        // المكرّر). ودخول برمز ربط بلا Google (رمز دعوة من المالك ٢٤ ساعة، ورمز
        // ربط جهاز ١٠ دقائق). وأُزيلت واجهات بلا خادم (OCR، طلبات الإشراف، لوحة
        // الشرف، «أُعلن في المجموعة»).
        // ٢٠٢٣ / ١.٨.١ — توافقُ الأجهزة يعود: أُزيل حصرُ arm64 (كان يُسقط ٩٬٤٣٢ جهازاً
        // عند الرفع) وأُزيلت مكتبة WebRTC الميّتة بعد إلغاء المكالمات — فلا مكتبة
        // أصليّة ثقيلة في الحزمة أصلاً، والحزمة أخفّ ممّا كانت وهي تدعم كلّ المعالجات.
        // وأُزيلت أذونات المكالمات الميتة (شاشة كاملة، توجيه الصوت، ميكروفون الخدمة).
        // ٢٠٢٤ / ١.٨.٢ — بطاقات الإحصاء تتقاسم عرض الصفّ (كان الرقم يتقطّع على
        // شاشة ٣٢٠dp)؛ ورقمٌ جديد لأن ٢٠٢٣ نُشر قبل هذا الإصلاح.
        // ٢٠٢٥ / ١.٨.٣ — لا انهيار عند انقطاع الشبكة: تدفّق «الدروس المميّزة» وحده
        // كان بلا `runCatching`، فأيّ UnknownHostException أثناء الاستطلاع تُرمى
        // داخل `collectAsState` فتُغلق اللوحة — أكثر أعطالها في Play Vitals
        // (8 تقارير من مشرفَين، حتى ٢٠٢٤). تبقى الآن آخر قائمة ويُعاد في الدورة التالية.
        // ٢٠٢٦ / ١.٨.٣ — المحتوى نفسه؛ ٢٠٢٥ لم يُبنَ قطّ لأنّ بوّابة النشر كانت تقرأ
        // «versionCode=2001» من تعليقٍ أعلاه بدل سطر الإسناد، فتقف عند كلّ رفع.
        // ٢٠٢٧ / ١.٨.٤ — بلاغ مشرف (2026-10-10): السلّة تُخفي ما استُعيد فوراً وتُرجع القسم
        // بفرعيّاته ودروسه، والإتلاف للمالك وحده بلا زرّ يُخطئ عند المشرف، ولا عدٌّ تنازليّ
        // وهميّ لحذفٍ تلقائيّ لا وجود له. والنصّ المشروح بلقطة: الصور تُدرج فوراً (القصّ
        // اختياريّ)، وأحدث الدروس تظهر بلا بحث مع معاينة الصور، وفشلُ نشر النصّ مع درسٍ
        // جديد يُذكر في الإشعار. (عطلا التعديل ورفع الصور كانا في الخادم — أُصلحا هناك.)
        // 2028 / 1.8.5 (2026-10-10) — الفحص الشامل الثاني: ملفّ أكبر من حدّ الرفع يُرفض عند
        // الإدراج لا بعد خمس محاولات، وإلغاء الدرس أثناء إنشائه ينقله إلى السلة، وتدوير
        // الشاشة لا يُضيّع التسجيل، والقوائم لا تفرغ عند تعثّر الشبكة وتتحدّث فور كلّ فعل،
        // وشارة التنبيهات تنطفئ بعد القراءة، ورسائل رمز الاعتماد صادقة، وإنشاء قسمٍ باسم
        // قسمٍ في السلة لا يضيع، وصور النص المحذوفة تُحذف من التخزين، ونصوصٌ وعدت بما لا يقع صُحّحت.
        // 2029 / 1.8.6 (2026-10-23) — الفحص الشامل الثالث: ردّ الخادم المؤقّت (5xx/429/408) يُعدّ
        // انقطاعاً فلا يُركن الدرس بعد خمس محاولات، وفشلُ استطلاع التنبيهات يُعاد بعد ربع ساعة لا
        // نصف يوم، وتدوير الشاشة لا يمسح نصّ الإشعار ولا ردّ الدعم ولا رمز الدخول ولا بحث الإدارة
        // وقسمها المفتوح، وأيقونة إشعارات الرفع لم تعد مربّعاً أبيض، وصندوق مصحفك لا يعلن الفشل
        // أثناء التحميل، وأسباب فشل التجهيز والتسجيل بالعربية، ولا «مسودة مستعادة» وهميّة بعد كلّ
        // إدراج، ولا قراءة حاجبة على الخيط الرئيسي (كاش الإحصاء، ملفّات المشاركة، نوعها)، وصيغ
        // العدد الصحيحة، ولا طلب إذن وسائط غير معلَن في البيان.
        // 2030 / 1.8.7 (2026-10-25) — الفحص الرابع: بطاقة «تابع في» تظهر فعلاً (أوّل تركيب كان
        // يمحو القسم المحفوظ)، وإلغاء درسٍ أصله مرفوع من محاولة سابقة لا يحذف صوته أثناء إنشائه،
        // وإلغاء الرفع الجاري لا يُعيد رفعه كاملاً قبل حذفه، وجزء تنزيل مكتمل في الدردشة يُثبَّت
        // بدل ردّ 416، واستطلاع التنبيهات لا ينقطع حين يُجدوَل قبل الدخول.
        versionCode = 2030
        // ⛔⛔ **لا `abiFilters` هنا أبداً** (درسٌ بثمنه 2026-09-12): حصرُ الحزمة في
        //    arm64 وحدَه جعل Play يرفض الرفع — «لم يعد هذا الإصدار متوافقاً مع 9,432
        //    جهازاً كانت متوافقة مع الإصدار السابق»، ومن ثبّتها منهم لا تصله تحديثات.
        //    والحصرُ لم يكن يوفّر على المستخدم شيئاً أصلاً: **Play يقسّم الـAAB بحسب
        //    المعالج** فلا يُنزّل الجهازُ إلا مكتبةَ معالجه هو؛ الأربعون ميغابايت كانت
        //    حجم ملفّ الرفع على المالك لا حجم التنزيل على المستخدم.
        //    والعلاجُ الصحيح للحجم هو حذفُ المكتبة الأصليّة نفسها: مكتبة WebRTC
        //    (١١٫٥ م.ب لكل معالج) بقيت مشحونة بعد إلغاء المكالمات — أُزيلت هنا.
        versionName = "1.8.7"
        manifestPlaceholders["appLabel"] = canonicalAppLabel

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                storeFile = file(checkNotNull(releaseStorePath))
                storePassword = releaseStorePassword
            }
        }
    }

    buildTypes {
        debug {
            // بلا applicationIdSuffix: عميل Google OAuth مسجَّل على الحزمة نفسها،
            // وتغييرها يكسر تسجيل الدخول (وهو الطريق الوحيد للوحة).
            // الاسم الظاهر يرث `canonicalAppLabel` بلا أي لاحقة.
            manifestPlaceholders["appLabel"] = canonicalAppLabel
        }
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            // رموز تصحيح المكتبات الأصليّة (WebRTC خصوصاً) كي تصل أعطال
            // Play مفهومة بدل عناوين خام.
            ndk { debugSymbolLevel = "SYMBOL_TABLE" }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // اللوحة عربيّة حرفيّاً، ومكتبات AndroidX/Compose/media3/Firebase تشحن
    // ترجماتها بـ85+ لغة تصير أقساماً لغويّة في الحزمة. الإبقاء على العربيّة
    // والافتراضيّة يقلّص الحزمة دون أيّ أثر على الواجهة.
    androidResources {
        localeFilters += listOf("ar")
    }
    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            // واصفات protobuf النصّية (~152KB تُسلَّم لكل جهاز). المكتبة تقرأ
            // الواصفات المُصرَّفة داخل dex ولا تفتح هذه الملفات وقت التشغيل.
            "**/*.proto",
            // بيانات وصفيّة لا يقرأها شيء وقت التشغيل: مِجسّات تصحيح
            // الكوروتينات، وبصمات إصدارات SDK، وبيانات أدوات البناء.
            "META-INF/*.version",
            "META-INF/*.kotlin_module",
            "kotlin-tooling-metadata.json",
            "DebugProbesKt.bin",
        )
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.06.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    // صريحة رغم أنّها تأتي غير مباشرة (تُحلّ إلى 1.5.7): فحص AGP 9 الحاسم
    // `InvalidFragmentVersionForActivityResult` لا يرى النسخة المُحلَّلة حين
    // تكون غير مباشرة فيوقف بناء النشر بخطأ كاذب.
    implementation("androidx.fragment:fragment:1.8.9")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.navigation:navigation-compose:2.9.8")
    // طابور رفع الدروس دون اتصال (يستأنف تلقائياً بعد انقطاع أو إغلاق).
    implementation("androidx.work:work-runtime-ktx:2.11.2")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // معاينة الصوت (مساهمات/دروس مشبوهة) وفقاعات صوت الدردشة + فيديو الدردشة.
    val media3Version = "1.10.1"
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-ui:$media3Version")
    implementation("androidx.media3:media3-datasource-okhttp:$media3Version")

    // صور الأعضاء وصورة المجموعة (بديل cached_network_image).
    implementation("io.coil-kt.coil3:coil-compose:3.2.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.2.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // قصّ صور صفحات الكتاب في محرر «النص المشروح».
    implementation("com.vanniktech:android-image-cropper:4.6.0")

    val firebaseBom = platform("com.google.firebase:firebase-bom:34.16.0")
    implementation(firebaseBom)
    // ⛔ Firebase Auth وحده يبقى في هذه النسخة الانتقالية (لتبديل الجلسات
    // القائمة صامتاً إلى «جلسة منبر»). لا FCM ولا App Check منذ ٢٠٢٢/١.٨.٠:
    // تنبيهات المشرفين تُستطلع من `/admin/alerts` بعامل دوريّ.
    implementation("com.google.firebase:firebase-auth")
    // ⚓ تثبيت نسخ Play Services التي كانت تصل عبر firebase-messaging: بعد حذفه
    // تطلب credentials-play-services-auth نسخاً أقدم غير موجودة في كاش الجهاز
    // (نتُ المالك ضعيف — قاعدة ٧)، والأحدث المثبَّت هنا هو ما كان يُشحن فعلاً.
    constraints {
        implementation("com.google.android.gms:play-services-base:18.9.0")
        implementation("com.google.android.gms:play-services-basement:18.9.0")
        implementation("com.google.android.gms:play-services-tasks:18.4.0")
        implementation("com.google.firebase:firebase-appcheck-interop:17.1.0")
        implementation("com.google.firebase:firebase-common:22.1.0")
        implementation("com.google.firebase:firebase-components:19.0.0")
        implementation("com.google.firebase:firebase-annotations:17.0.0")
    }

    // تسجيل الدخول بـ Google (بديل google_sign_in) عبر Credential Manager.
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    // ⛔ لا WebRTC: المكالمات أُلغيت (2026-09-11) وبقيت مكتبتها تشحن
    //    `libjingle_peerconnection_so` ‏١١٫٥ م.ب لكل معالج بلا مستدعٍ واحد — حُذفت
    //    2026-09-12، ولم يبقَ في الحزمة إلا مكتبتان صغيرتان من AndroidX (١٧ ك.ب).

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("androidx.test:core-ktx:1.7.0")
    testImplementation("org.robolectric:robolectric:4.16.1")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}

tasks.matching {
    it.name == "bundleRelease" || it.name == "assembleRelease"
}.configureEach {
    doFirst {
        check(hasReleaseSigning) {
            "Missing release signing values. Use signing.properties or the MINBAR_ADMIN_SIGNING_* environment variables."
        }
    }
}

// حارس دائم لاسم اللوحة الظاهر: لا لاحقة («تجريبي»/dev/beta) في أي نوع بناء
// أبداً. يعمل بعد اكتمال كل كتل الـDSL فيلتقط أي لاحقة تُضاف لاحقاً.
androidComponents {
    finalizeDsl { extension ->
        extension.buildTypes.forEach { buildType ->
            val label = buildType.manifestPlaceholders["appLabel"]
            check(label == null || label == canonicalAppLabel) {
                "اسم اللوحة الظاهر في نوع البناء «${buildType.name}» صار «$label». " +
                    "يجب أن يبقى «$canonicalAppLabel» بلا أي لاحقة في كل الأنواع."
            }
        }
    }
}

// تحذير Play «لم يتم تحميل أي رموز لتصحيح الأخطاء»: مكتبات AndroidX الأصليّة
// تأتي مجرّدةً من جدول الرموز الكامل (.symtab)، فمهمة AGP
// extractReleaseNativeSymbolTables تخرج صفر ملفات ولا يُضمَّن شيء في الحزمة
// فيبقى التحذير. المكتبات تحتفظ بجدولها الديناميكي (.dynsym) — وهو كل ما
// يملكه أحد أصلاً لها — فنضمّنه بأنفسنا بصيغة <lib>.so.sym التي تلتقطها حزمة
// AAB في BUNDLE-METADATA/com.android.tools.build.debugsymbols.
tasks.matching { it.name == "extractReleaseNativeSymbolTables" }.configureEach {
    doLast {
        val mergedLibs = layout.buildDirectory
            .dir("intermediates/merged_native_libs/release/mergeReleaseNativeLibs/out/lib")
            .get().asFile
        val symbolsOut = layout.buildDirectory
            .dir("intermediates/native_symbol_tables/release/extractReleaseNativeSymbolTables/out")
            .get().asFile
        mergedLibs.walkTopDown().filter { it.isFile && it.extension == "so" }.forEach { so ->
            val target = File(symbolsOut, "${so.parentFile.name}/${so.name}.sym")
            target.parentFile.mkdirs()
            so.copyTo(target, overwrite = true)
        }
    }
}
