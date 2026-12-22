// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

// Init script of the GitHub check (.github/workflows/check.yml), not of the build: every download
// from Maven Central goes to Google's mirror of it instead. Maven Central answers 429 Too Many
// Requests to GitHub's runners now and then, for any dependency that Gradle's cache lacks. The
// repositories keep their order, so google() and the plugin portal are asked as before.

val centralMirror = "https://maven-central.storage-download.googleapis.com/maven2/"

fun RepositoryHandler.centralFromMirror() =
    withType(MavenArtifactRepository::class.java).configureEach {
        if (url.toString().trimEnd('/') ==
            ArtifactRepositoryContainer.MAVEN_CENTRAL_URL.trimEnd('/')
        ) {
            setUrl(centralMirror)
        }
    }

beforeSettings {
    pluginManagement.repositories.centralFromMirror()
}

allprojects {
    buildscript.repositories.centralFromMirror()
    repositories.centralFromMirror()
}
