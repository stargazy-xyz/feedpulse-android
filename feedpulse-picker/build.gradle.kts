plugins {
    id("com.android.library")
    id("com.vanniktech.maven.publish")
}

android {
    namespace = "com.feedpulse.android.picker"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        minSdk = 23
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

kotlin { jvmToolchain(17) }

group = "xyz.stargazy"
version = "0.5.0"

mavenPublishing {
    publishToMavenCentral()
    // 署名鍵（signingInMemoryKey）がある環境（リリース CI）だけ署名する。ローカルの publishToMavenLocal は鍵なしで通る。
    if (providers.gradleProperty("signingInMemoryKey").isPresent) signAllPublications()
    coordinates("xyz.stargazy", "feedpulse-picker", version.toString())
    pom {
        name.set("feedpulse-picker")
        description.set("Feedpulse Android SDK: 該当箇所ピッカー・設定取得・送信")
        inceptionYear.set("2026")
        url.set("https://github.com/stargazy-xyz/feedpulse-android")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/licenses/MIT")
            }
        }
        developers {
            developer {
                id.set("stargazy-xyz")
                name.set("Stargazy")
                url.set("https://github.com/stargazy-xyz")
            }
        }
        scm {
            url.set("https://github.com/stargazy-xyz/feedpulse-android")
            connection.set("scm:git:https://github.com/stargazy-xyz/feedpulse-android.git")
            developerConnection.set("scm:git:ssh://git@github.com/stargazy-xyz/feedpulse-android.git")
        }
    }
}

dependencies {
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    implementation("com.google.android.play:integrity:1.7.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core:1.7.0")
    testImplementation("com.squareup.okhttp3:mockwebserver3:5.5.1")
}
