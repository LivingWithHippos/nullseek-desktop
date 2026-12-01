plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.shadow)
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
            // java.naming (logback, DNS lookups), jdk.security.auth (dbus-java reads the user id
            // to log in to the session bus, for the file pickers of the XDG portal)
            modules(
                "java.desktop",
                "java.instrument",
                "java.management",
                "java.naming",
                "java.net.http",
                "java.sql",
                "jdk.crypto.ec",
                "jdk.security.auth",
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

val nullseekVersion = providers.gradleProperty("nullseek.version").get()

// ./gradlew :app:desktopApp:shadowJar: one jar for every OS, run with java -jar (Java 21+).
// skiko ships the natives of every platform in skiko-awt-runtime-all, the sqlite driver
// covers Linux x64/arm64, macOS arm64 and Windows x64.
tasks.shadowJar {
    archiveBaseName = "nullseek"
    archiveClassifier = ""
    archiveVersion = nullseekVersion
    // several libraries register implementations in META-INF/services (Ktor, slf4j, the DoH resolver)
    mergeServiceFiles()
    // signatures of signed dependencies don't match the merged jar and make the JVM refuse it
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "META-INF/*.EC")
    manifest {
        attributes(
            "Main-Class" to "com.github.livingwithhippos.nullseek.desktop.MainKt",
            // same as the --add-opens of the packaged app, for the Linux WM_CLASS
            "Add-Opens" to "java.desktop/sun.awt.X11",
            // Java 22+ warns when skiko and sqlite load their natives without it, Java 21 ignores it
            "Enable-Native-Access" to "ALL-UNNAMED",
            "Multi-Release" to "true",
            "Implementation-Title" to "NullSeek",
            "Implementation-Version" to nullseekVersion,
        )
    }
}

// ./gradlew :app:desktopApp:packageJar copies the jar next to the Linux packages
val packageJar by tasks.registering(Copy::class) {
    group = "distribution"
    description = "Builds the cross-platform jar into build/packages/<version>/"
    from(tasks.shadowJar)
    into(rootDir.resolve("build/packages/$nullseekVersion"))
}

// ./gradlew :app:desktopApp:packageWindows: the Windows zip and setup.exe, cross-built on Linux
// by packaging/build-windows.sh (needs Docker), see the Packaging section of README.md
val packageWindows by tasks.registering(Exec::class) {
    group = "distribution"
    description = "Builds the Windows x64 zip and setup.exe with packaging/build-windows.sh"
    dependsOn(tasks.shadowJar)
    workingDir = rootDir
    executable = rootDir.resolve("packaging/build-windows.sh").path
}
