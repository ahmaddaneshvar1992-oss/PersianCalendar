plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "ir.persiancalendar.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "ir.persiancalendar.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 66
        versionName = "1.11.54"

        vectorDrawables {
            useSupportLibrary = true
        }
        resourceConfigurations += listOf("fa", "en")
    }

    // نسخهٔ ۱.۱۱.۵۴ — دو فلاور جدا (به‌جای جابه‌جایی دستی srcDir در CI):
    //  - public: نسخهٔ عمومی برای انتشار در کافه‌بازار (applicationId: ir.persiancalendar.app)
    //  - admin:  نسخهٔ شخصی مدیر با پنل مدیریت (applicationId: ir.persiancalendar.app.admin)
    //    پسوند .admin باعث می‌شود هر دو اپ در کنار هم نصب شوند و امضای هر دو یکسان است.
    // کد هر فلاور به‌طور خودکار از src/<flavor>/java و src/<flavor>/res خوانده می‌شود؛
    // تست‌های یونیت فلاور admin هم به‌طور خودکار از src/testAdmin/java می‌آیند.
    flavorDimensions += "variant"
    productFlavors {
        create("public") {
            dimension = "variant"
        }
        create("admin") {
            dimension = "variant"
            applicationIdSuffix = ".admin"
            versionNameSuffix = "-admin"
        }
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("signing/badkhan-release.jks")
            storePassword = System.getenv("KEYSTORE_STORE_PASSWORD")?.takeIf { it.isNotBlank() } ?: "BadkhanRelease2026"
            keyAlias = "badkhan"
            keyPassword = System.getenv("KEYSTORE_KEY_PASSWORD")?.takeIf { it.isNotBlank() } ?: "BadkhanRelease2026"
        }
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            // برای انتشار: minify روشن باشد تا حجم کم شود
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // برای استفاده از java.time (LocalDate و...) در اندروید ۷ و ۸
        isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    lint {
        // تحلیل lintVital برای بیلد روی ماشین‌های کم‌رم (مثل سندباکس) سنگین است؛
        // با -PskipLintVital=true غیرفعال می‌شود. بیلدهای معمولی (CI/Android Studio)
        // همچنان lintVital کامل دارند.
        if (providers.gradleProperty("skipLintVital").isPresent) {
            checkReleaseBuilds = false
        }
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    // نسخه ۱.۱۱.۱۸ — ارتقای fragment به ۱.۳+ برای ActivityResult
    // (ترنزیتیوس قدیمی fragment:1.1.0 خطای lint «InvalidFragmentVersionForActivityResult»
    //  در build release می‌ساخت و apk منتشر نمی‌شد)
    implementation("androidx.fragment:fragment-ktx:1.8.5")

    // Jetpack Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    // Room (دیتابیس رویدادها)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // DataStore (تنظیمات)
    implementation(libs.androidx.datastore.preferences)

    // نسخه ۱.۱۱.۵: وابستگی AdMob (play-services-ads) حذف شد — تبلیغات کامل از برنامه برداشته شدند

    // خرید درون‌برنامه‌ای (عضویت ویژه — Google Play و کافه‌بازار)
    implementation(libs.billing.ktx)
    implementation(libs.poolakey)

    // نسخهٔ ۱.۱۱.۳۰ — تأیید امضای Ed25519 خوراک (فقط کلید عمومی در اپ است)
    implementation("com.google.crypto.tink:tink-android:1.16.0")

    // نسخهٔ ۱.۱۱.۳۱ — تست خودکار تبدیل تاریخ (در CI پیش از ساخت اجرا می‌شود؛
    // فقط برای JVM تست — داخل APK نمی‌رود)
    testImplementation("junit:junit:4.13.2")
    // نسخهٔ ۱.۱۱.۳۴ — org.json واقعی برای تست تجزیهٔ خوراک تبلیغ در JVM
    // (android.jar تست فقط stub دارد که پرتاب خطا می‌کند؛ داخل APK نمی‌رود)
    testImplementation("org.json:json:20240303")
}
