// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

// No Android plugins here: -PcoreOnly must be able to skip them (see settings.gradle.kts).
plugins {
    alias(libs.plugins.spotless)
}

allprojects {
    repositories {
        google()
        // Robolectric's Android images (about 150 MB each, app/build.gradle.kts) come from Google's
        // mirror of Maven Central: Maven Central answered 429 Too Many Requests for them on
        // GitHub's runners, both to Robolectric and to Gradle. Only these come from the mirror
        // everywhere; everything else stays on Maven Central, except in the GitHub check, whose
        // init script takes all of Maven Central to the mirror (gradle/ci-mirror.init.gradle.kts).
        exclusiveContent {
            forRepository {
                maven("https://maven-central.storage-download.googleapis.com/maven2") {
                    name = "MavenCentralGoogleMirror"
                }
            }
            filter { includeModule("org.robolectric", "android-all-instrumented") }
        }
        mavenCentral()
    }
}

spotless {
    kotlin {
        target("*/src/**/*.kt")
        ktlint()
        // The GPL asks for a notice in each file; the SPDX line keeps it short and tools can read it.
        // spotlessApply adds it, spotlessCheck fails when a file lacks it.
        licenseHeaderFile(
            rootProject.file("gradle/license-header.txt"),
            "(package |@file:|import )",
        )
    }
    kotlinGradle {
        target("*.gradle.kts", "*/*.gradle.kts")
        ktlint()
    }
}
