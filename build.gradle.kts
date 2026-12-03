import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.intellij.platform")
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // The platform test framework expects these on the classpath with JUnit 4.
    testRuntimeOnly("org.opentest4j:opentest4j:1.3.0")

    intellijPlatform {
        // Keep the installer (the default): JCEF does not load from the multi-OS archive.
        intellijIdea("2026.2.5")
        bundledPlugin("com.intellij.modules.jcef")
        bundledPlugin("org.intellij.plugins.markdown")
        testFramework(TestFrameworkType.Platform)
    }
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            // The build target; JCEF is its own bundled plugin from 2026.2 on.
            sinceBuild = "262"
        }
    }
    pluginVerification {
        ides {
            create(IntelliJPlatformType.IntellijIdea, "2026.3.0.1")
        }
    }
}

tasks.test {
    // The IDE tests cover wiring, not rendering: without this, JCEF starts a browser process
    // that outlives the test JVM and keeps the Gradle task from finishing.
    systemProperty("ide.browser.jcef.enabled", "false")
}

// The bundled preview scripts, in headless Chrome (see browser-tests/). Needs Node and Chrome.
val browserTestsDir = layout.projectDirectory.dir("browser-tests")

val browserTestsInstall by tasks.registering(Exec::class) {
    workingDir = browserTestsDir.asFile
    commandLine("npm", "ci", "--no-audit", "--no-fund")
    inputs.file(browserTestsDir.file("package-lock.json"))
    outputs.dir(browserTestsDir.dir("node_modules"))
}

val browserTest by tasks.registering(Exec::class) {
    description = "Runs the preview scripts' tests in headless Chrome."
    group = "verification"
    dependsOn(browserTestsInstall)
    workingDir = browserTestsDir.asFile
    commandLine("npm", "test")
}

tasks.check {
    dependsOn(browserTest)
}
