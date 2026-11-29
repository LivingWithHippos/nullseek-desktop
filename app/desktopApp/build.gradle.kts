plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":app:shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)
    implementation(libs.compose.uiToolingPreview)
    runtimeOnly(libs.logback)
}

compose.desktop {
    application {
        mainClass = "com.github.livingwithhippos.nullseek.desktop.MainKt"
        // debug logging of http calls with -Pdebug
        if (project.hasProperty("debug")) jvmArgs += "-Dnullseek.debug=true"
        // lets main() set the X11 WM_CLASS, matched by StartupWMClass in nullseek.desktop
        jvmArgs += "--add-opens=java.desktop/sun.awt.X11=ALL-UNNAMED"

        nativeDistributions {
            // Linux packages (deb, rpm, pkg.tar.zst, AppImage) are built from createDistributable
            // by packaging/build-all.sh, see the packageLinux task below
            packageName = "NullSeek"
            packageVersion = providers.gradleProperty("nullseek.version").get()
            description = "Search and manage debrid downloads"
            vendor = "LivingWithHippos"
            // from suggestRuntimeModules, plus: java.desktop (AWT, clipboard, file dialogs),
            // java.sql (sqlite driver), jdk.crypto.ec (TLS with EC certificates),
            // java.naming (logback, DNS lookups)
            modules(
                "java.desktop",
                "java.instrument",
                "java.management",
                "java.naming",
                "java.net.http",
                "java.sql",
                "jdk.crypto.ec",
                "jdk.unsupported",
            )
            linux {
                packageName = "nullseek"
                iconFile.set(rootProject.file("packaging/assets/icons/nullseek-512.png"))
                shortcut = false
            }
        }
    }
}

// ./gradlew :app:desktopApp:packageLinux [-Psign] [-Pformats=deb,rpm,arch,appimage]
// -Psign needs SIGNING_KEY in the environment, see the Packaging section of README.md
val packageLinux by tasks.registering(Exec::class) {
    group = "distribution"
    description = "Builds deb, rpm, pkg.tar.zst and AppImage packages with packaging/build-all.sh"
    dependsOn("createDistributable")
    val sign = providers.gradleProperty("sign").isPresent
    val formats = providers.gradleProperty("formats").map { it.split(',') }.orElse(emptyList())
    workingDir = rootDir
    executable = rootDir.resolve("packaging/build-all.sh").path
    argumentProviders.add(CommandLineArgumentProvider {
        buildList {
            add("--skip-gradle")
            if (sign) add("--sign")
            addAll(formats.get())
        }
    })
}
