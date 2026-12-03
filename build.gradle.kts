import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import javax.inject.Inject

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

// Pele's browser build and its license, bundled as pele/pele.global.js and pele/LICENSE-pele.txt. Its version is in gradle/libs.versions.toml.
val pele by configurations.creating {
    isCanBeConsumed = false
    isTransitive = false
}

dependencies {
    pele(libs.pele)
}

interface ArchiveServices {
    @get:Inject val archives: ArchiveOperations
}

val peleScript by tasks.registering(Sync::class) {
    description = "Takes Pele's browser build and license out of its jar, as resources."
    val archives = objects.newInstance<ArchiveServices>().archives
    from(pele.elements.map { jars -> jars.map { archives.zipTree(it.asFile) } }) {
        include("META-INF/resources/_static/pele/*/dist/pele.global.js", "META-INF/resources/_static/pele/*/LICENSE")
        eachFile { path = if (name == "LICENSE") "pele/LICENSE-pele.txt" else "pele/pele.global.js" }
        includeEmptyDirs = false
    }
    into(layout.buildDirectory.dir("generated/pele"))
}

sourceSets.main {
    resources.srcDir(peleScript)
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
    // The tests load the scripts as the plugin bundles them, Pele included.
    dependsOn(browserTestsInstall, tasks.processResources)
    workingDir = browserTestsDir.asFile
    commandLine("npm", "test")
}

tasks.check {
    dependsOn(browserTest)
}
