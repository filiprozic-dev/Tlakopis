import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":core"))
    implementation(compose.desktop.currentOs)
    implementation(libs.compose.material3.desktop)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.hid4java)
    implementation(libs.sqlite.jdbc)
    implementation(libs.fastexcel)

    testImplementation(libs.junit)
    testImplementation(kotlin("test"))
}

compose.desktop {
    application {
        mainClass = "hr.tlakopis.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "Tlakopis"
            packageVersion = "1.5.0"
            description = "Dnevnik krvnog tlaka"
            vendor = "Tlakopis"
            copyright = "MIT licenca"
            modules("java.sql")

            windows {
                iconFile.set(project.file("icons/tlakopis.ico"))
                menuGroup = "Tlakopis"
                shortcut = true
                menu = true
                perUserInstall = true
                dirChooser = true
                // Ne mijenjati – po njemu Windows prepoznaje nadogradnju iste aplikacije.
                upgradeUuid = "6f0d2a8e-3c51-4b8e-9a52-7f4f3b1c2d10"
            }
            linux {
                iconFile.set(project.file("icons/tlakopis.png"))
            }
        }
    }
}
