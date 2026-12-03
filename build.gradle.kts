import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.intellij.platform")
}

dependencies {
    intellijPlatform {
        // Keep the installer (the default): JCEF does not load from the multi-OS archive.
        intellijIdea("2026.2.5")
        bundledPlugin("com.intellij.modules.jcef")
        bundledPlugin("org.intellij.plugins.markdown")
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
