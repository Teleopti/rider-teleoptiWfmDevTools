import org.jetbrains.intellij.platform.gradle.tasks.VerifyPluginTask

plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.20.0"
}

group = "com.teleopti.wfm.developer.tools"
version = providers.gradleProperty("pluginVersion").get()

// Bytecode for Java 21 (the IDE's minimum runtime); any JDK >= 21 can run the build.
tasks.withType<JavaCompile>().configureEach {
    options.release = 21
    options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:removal"))
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

// Locally installed Rider (default JetBrains install location), or riderPath=... in ~/.gradle/gradle.properties.
// When present, the plugin is compiled against it and `runIde` launches it with the plugin loaded.
// On CI there is none, so IntelliJ IDEA is downloaded instead.
val riderPath: String? = (providers.gradleProperty("riderPath").orNull
    ?: providers.environmentVariable("LOCALAPPDATA").orNull?.let { "$it/Programs/Rider" })
    ?.takeIf { file(it).isDirectory }

dependencies {
    implementation("com.fasterxml.jackson.core:jackson-databind:2.22.4")
    implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml:2.22.4")

    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    intellijPlatform {
        if (riderPath != null) {
            local(riderPath)
        } else {
            // Only IntelliJ platform APIs are used, so compiling against IntelliJ IDEA gives the same
            // result as Rider, at a fraction of the download/disk size (Rider SDK ~17 GB unpacked).
            intellijIdea(providers.gradleProperty("platformVersion"))
        }
        // Optional dependency: JSON Schema for the config file (see with-json.xml).
        bundledPlugin("com.intellij.modules.json")
    }
}

tasks.test {
    useJUnitPlatform()
}

intellijPlatform {
    // Not needed (no settings UI) and it would launch a headless IDE during the build.
    buildSearchableOptions = false
    instrumentCode = false

    // ./gradlew verifyPlugin: JetBrains' Plugin Verifier against the local Rider (or the latest release on CI).
    // Internal API use is reported but accepted: MenuRegistrar (the only way the menu shows in Rider's New UI)
    // and the trust check (the public variant would also block projects whose trust was never decided).
    pluginVerification {
        failureLevel = listOf(
            VerifyPluginTask.FailureLevel.COMPATIBILITY_PROBLEMS,
            VerifyPluginTask.FailureLevel.INVALID_PLUGIN,
            VerifyPluginTask.FailureLevel.MISSING_DEPENDENCIES,
        )
        ides {
            if (riderPath != null) {
                local(riderPath)
            } else {
                recommended()
            }
        }
    }

    pluginConfiguration {
        version = project.version.toString()
        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
            untilBuild = provider { null }
        }
    }
}
