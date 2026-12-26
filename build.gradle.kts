import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "net.bitpot"
version = providers.gradleProperty("pluginVersion").get()

java {
    toolchain {
        // IntelliJ Platform 2026.2+ is compiled for Java 25.
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        rubymine(providers.gradleProperty("platformVersion"))
        bundledPlugin("org.jetbrains.plugins.ruby")
        testFramework(TestFrameworkType.Platform)
    }
    testImplementation("junit:junit:4.13.2")
}

intellijPlatform {
    pluginConfiguration {
        version = providers.gradleProperty("pluginVersion")

        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
            // Open-ended on purpose: JetBrains Marketplace then verifies the plugin against
            // upcoming IDE versions. The range can be limited later on the Marketplace.
            untilBuild = provider { null }
        }
    }

    pluginVerification {
        ides {
            // Pass -PverifierIdePaths=<path>;<path> to verify against already installed IDEs
            // instead of downloading them.
            val installedIdes = providers.gradleProperty("verifierIdePaths").orNull
            if (installedIdes != null) {
                installedIdes.split(';').forEach { local(it) }
            } else {
                val ideVersion = providers.gradleProperty("platformVersion")
                create(IntelliJPlatformType.RubyMine, ideVersion)
                create(IntelliJPlatformType.IntellijIdea, ideVersion)
            }
        }
    }
}

tasks {
    wrapper {
        gradleVersion = "9.9.4"
    }
}
