// Lock the plugin classpath too (buildscript-gradle.lockfile), so scanners see the build tooling's versions.
// The Android Gradle Plugin's own dependencies (build time only) include releases with known CVEs; force
// fixed ones. The same list is applied to lint's tool classpath in app/build.gradle.kts.
buildscript {
    configurations.classpath {
        resolutionStrategy.activateDependencyLocking()
        resolutionStrategy.force(
            "com.google.guava:guava:33.8.0-android",
            "org.apache.commons:commons-lang3:3.22.0",
            "org.bouncycastle:bcprov-jdk18on:1.87",
            "org.bouncycastle:bcpkix-jdk18on:1.87",
            "org.bouncycastle:bcutil-jdk18on:1.87",
            "org.bitbucket.b_c:jose4j:0.9.7",
            "org.jdom:jdom2:2.0.6.1",
        )
    }
}

// AGP 9 compiles Kotlin by itself (built-in Kotlin); the Kotlin plugin stays on the classpath only to
// pin the compiler version, as in the author's other Android projects.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

// Lock exact dependency versions (gradle.lockfile per project) so security scanners see what ships.
// Refresh with: ./gradlew dependencies :app:dependencies --write-locks
allprojects {
    dependencyLocking { lockAllConfigurations() }
}
