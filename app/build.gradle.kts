import com.android.build.gradle.internal.api.BaseVariantOutputImpl
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import org.gradle.api.tasks.testing.Test

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.kapt)
}

fun releaseTime(): String = SimpleDateFormat("yyyyMMdd", Locale.ROOT).apply {
    timeZone = TimeZone.getTimeZone("UTC")
}.format(Date())

android {
    namespace = "com.jiechengsheng.city"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.jiechengsheng.city"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        multiDexEnabled = true

        ndk {
            abiFilters += setOf("armeabi-v7a", "arm64-v8a")
        }
    }

    flavorDimensions += "versionCode"

    buildTypes {
        debug {
            isDebuggable = true
            isMinifyEnabled = false
        }
        release {
            isDebuggable = false
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    applicationVariants.all {
        outputs.all {
            (this as BaseVariantOutputImpl).outputFileName =
                "Where_v${defaultConfig.versionCode}_(${defaultConfig.versionName})_${releaseTime()}.apk"
        }
    }

    productFlavors {
        create("dev") {
            buildConfigField("String", "SERVER_HOST", providers.gradleProperty("SERVER_HOST_TEST").get())
            buildConfigField("String", "GOOGLE_CLOUD_API_KEY", providers.gradleProperty("GOOGLE_CLOUD_API_KEY").get())
            buildConfigField(
                "String",
                "GOOGLE_CLOUD_OAUTH_CLIENT_ID",
                providers.gradleProperty("GOOGLE_CLOUD_OAUTH_CLIENT_ID").get()
            )
        }

        create("formal") {
            buildConfigField("String", "SERVER_HOST", providers.gradleProperty("SERVER_HOST_RELEASE").get())
            buildConfigField("String", "GOOGLE_CLOUD_API_KEY", providers.gradleProperty("GOOGLE_CLOUD_API_KEY").get())
            buildConfigField(
                "String",
                "GOOGLE_CLOUD_OAUTH_CLIENT_ID",
                providers.gradleProperty("GOOGLE_CLOUD_OAUTH_CLIENT_ID").get()
            )
        }
    }

    sourceSets {
        getByName("main") {
            jniLibs.srcDirs("libs")
        }
    }
}

// 普通测试只读资产；只有显式传入生成开关时才允许重写手工维护的 JSON。
tasks.withType<Test>().configureEach {
    systemProperty("generateApiMocks", providers.gradleProperty("generateApiMocks").getOrElse("false"))
    inputs.dir("src/main/assets/mock")
    inputs.dir("src/main/res")
}

dependencies {
    implementation(fileTree("libs") { include("*.jar") })
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.base.recycler.view.adapter.helper)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.retrofit.core)
    implementation(libs.utilcodex)
    implementation(libs.retrofit.adapter.rxjava2)
    implementation(libs.rxjava2)
    implementation(libs.rxandroid2)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.androidx.coordinatorlayout)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.material)
    testImplementation(libs.junit4)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)

    implementation(libs.android.gif.drawable)
    implementation(libs.glide)
    implementation(libs.ptr.load.more)
    implementation(libs.rounded.image.view)
    implementation(libs.pinyin4j)
    implementation(libs.circle.image.view)
    implementation(libs.play.services.maps)
    implementation(libs.eventbus)
    implementation(libs.androidx.multidex)
    implementation(libs.agentweb)
    implementation(libs.xbanner)
    implementation(libs.range.seek.bar)
    implementation(libs.status.bar.util)
    implementation(libs.room.runtime)
    kapt(libs.room.compiler)
    implementation(libs.matisse)
    implementation(libs.flyco.tab.layout)
    implementation(libs.gsy.video.player.java)
    implementation(libs.gsy.video.player.arm64)
    implementation(libs.gsy.video.player.armv7a)
    implementation(libs.expandable.text.view)
    implementation(libs.androidx.core.ktx)
    implementation(libs.smart.refresh.layout.kernel)
    implementation(libs.vpbs)
    implementation(libs.luban)
    implementation(libs.photo.view)
    implementation(libs.bottom.dialog)
    implementation(libs.zxing.core)
}
