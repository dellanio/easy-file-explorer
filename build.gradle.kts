// AGP 9 compiles Kotlin by itself (built-in Kotlin); the Kotlin plugin stays on the classpath only to
// pin the compiler version, as in the author's other Android projects.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

// Lock exact dependency versions (gradle.lockfile per project) so security scanners see what ships.
// Refresh with: ./gradlew :app:dependencies --write-locks
subprojects {
    dependencyLocking { lockAllConfigurations() }
}
