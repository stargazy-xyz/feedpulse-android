import com.android.build.api.variant.HostTestBuilder

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.vanniktech.maven.publish")
}

android {
    namespace = "com.feedpulse.android.compose"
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
    coordinates("xyz.stargazy", "feedpulse-compose", version.toString())
    pom {
        name.set("feedpulse-compose")
        description.set("Feedpulse Android SDK: Jetpack Compose 向け Modifier.feedpulseId")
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
    api(project(":feedpulse-picker"))
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core:1.7.0")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.compose.foundation:foundation")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// ui-test-manifest は debug のみ。release の単体テストは回さない。
androidComponents {
    beforeVariants {
        it.hostTests[HostTestBuilder.UNIT_TEST_TYPE]?.enable = it.buildType == "debug"
    }
}
