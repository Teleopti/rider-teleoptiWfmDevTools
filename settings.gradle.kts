plugins {
    // The IntelliJ Platform Gradle Plugin requires the JDK version the target IDE runs on (Java 25 for 2026.3).
    // This lets Gradle download it automatically when no matching JDK is installed.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "teleoptiWfmDevTools"
