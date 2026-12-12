plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

android {
    namespace = "cl.radiorecuerdos.retro"
    compileSdk = 36

    defaultConfig {
        applicationId = "cl.radiorecuerdos.retro"
        minSdk = 24
        targetSdk = 36
        val build = (project.findProperty("build") as String?)?.toInt() ?: 1
        versionCode = build
        versionName = "1.$build"
    }

    signingConfigs {
        create("fija") {
            storeFile = file("firma.jks")
            storePassword = System.getenv("FIRMA_CLAVE") ?: ""
            keyAlias = "radioretro"
            keyPassword = System.getenv("FIRMA_CLAVE") ?: ""
        }
    }

    // Dos versiones del mismo código:
    //  web  → la de recuerdosretro.com y Downloader, con su propio aviso de actualización
    //  play → la de Google Play, que se actualiza solo desde la tienda
    flavorDimensions += "tienda"
    productFlavors {
        create("web") {
            dimension = "tienda"
            buildConfigField("boolean", "UPDATER", "true")
        }
        create("play") {
            dimension = "tienda"
            buildConfigField("boolean", "UPDATER", "false")
        }
        // Prueba de diseño: se instala al lado de la app normal ("RRR Prueba")
        create("prueba") {
            dimension = "tienda"
            applicationIdSuffix = ".prueba"
            versionNameSuffix = "-prueba"
            buildConfigField("boolean", "UPDATER", "false")
        }
    }
    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            // R8 (optimizar y ordenar el código) solo cuando se pide con -Pr8=true:
            // por ahora lo usa únicamente la versión de Google Play.
            isMinifyEnabled = project.findProperty("r8") == "true"
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("fija")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-session:1.5.1")
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.firebase:firebase-analytics")
}
