import org.jetbrains.compose.desktop.application.dsl.TargetFormat

// Mozaik RT: the Windows RT 8.1 experience for Windows 10/11, built on the Metro design system
// shared with Mozaik (:metro-core).
plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation(project(":metro-core"))
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
}

// Every CI build gets a higher version, so a new installer upgrades the previous one.
val build = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

compose.desktop {
    application {
        mainClass = "com.mozaik.rt.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "Mozaik RT"
            packageVersion = "1.0.$build"
            description = "Mozaik RT"
            vendor = "Mozaik"
            // java.desktop: icons and folders of the Windows shell; jdk.unsupported: Skiko.
            modules("java.desktop", "jdk.unsupported", "java.prefs")
            windows {
                menu = true
                menuGroup = "Mozaik"
                shortcut = true
                perUserInstall = true
                dirChooser = true
                // A fixed upgrade code: every version installs over the previous one.
                upgradeUuid = "6f0d3a52-58d4-4c43-9a51-6a1e2f7c0b8e"
            }
        }
    }
}

// Renders the shell offscreen to PNG files (used to check the layout without a Windows machine).
tasks.register<JavaExec>("snapshot") {
    group = "verification"
    mainClass.set("com.mozaik.rt.dev.SnapshotKt")
    classpath = sourceSets["main"].runtimeClasspath
    args = listOf(layout.buildDirectory.dir("snapshots").get().asFile.absolutePath)
}
