plugins {
    id("com.android.application")
}

android {
    namespace = "fr.a850.tnt"
    compileSdk = 37

    defaultConfig {
        applicationId = "fr.a850.tnt"
        minSdk = 26          // UsbRequest.queue(ByteBuffer)
        targetSdk = 37
        versionCode = 1
        versionName = "0.1"
        // téléphones et box Android : ARM seulement (libVLC pèse ~45 Mo par architecture)
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    // Firmware du bridge AF9015 : même fichier que le pilote Python (a850/firmware/).
    // 4.95.0.0 = version utilisée par le pilote Linux de référence.
    sourceSets {
        getByName("main") {
            assets.directories.add("../../a850/firmware/4.95.0.0")
            // Interface : la même page que l'interface web PC (a850/ui/index.html)
            assets.directories.add("../../a850/ui")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Captures TS réelles pour MpegTsTest : ./gradlew testDebugUnitTest -Ptnt.captures=<dossier>
tasks.withType<Test>().configureEach {
    providers.gradleProperty("tnt.captures").orNull?.let {
        systemProperty("tnt.captures", it)
        inputs.dir(it).withPropertyName("tntCaptures")   // relance le test si une capture change
    }
    maxHeapSize = "1g"
    testLogging { showStandardStreams = true }
}

dependencies {
    // Lecteur : libVLC (LGPL 2.1+) — décode H.264 + E-AC-3 et désentrelace comme VLC sur PC
    implementation("org.videolan.android:libvlc-all:3.7.8")
    testImplementation("junit:junit:4.13.2")
}
