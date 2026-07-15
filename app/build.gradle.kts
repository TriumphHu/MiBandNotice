plugins {
    id("com.android.application")
}

android {
    namespace = "dev.xiaomiband.wechatrelay"
    compileSdk = 34

    defaultConfig {
        applicationId = "dev.xiaomiband.wechatrelay"
        minSdk = 28
        targetSdk = 34
        versionCode = 3
        versionName = "0.2.1"

        testInstrumentationRunner = "android.app.Instrumentation"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

android.applicationVariants.all {
    outputs.all {
        val output = this as com.android.build.gradle.internal.api.BaseVariantOutputImpl
        output.outputFileName = "chatNotice-v${versionName}.apk"
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
