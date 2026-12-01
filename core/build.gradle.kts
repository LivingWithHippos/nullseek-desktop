plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvmToolchain(21)
    jvm()
    sourceSets {
        commonMain.dependencies {
            api(libs.compose.runtime)
            api(libs.compose.components.resources)
        }
        jvmMain.dependencies {
            api(libs.kotlinx.coroutinesCore)
            api(libs.room.runtime)
            api(libs.sqlite.bundled)
            api(libs.datastore.preferences)
            api(libs.paging.common)
            api(libs.kotlinx.datetime)
            api(libs.kotlin.serialization.json)

            api(project.dependencies.platform(libs.okhttp.bom))
            api(libs.okhttp)
            api(libs.okhttp.logging)
            implementation(libs.okhttp.dnsoverhttps)
            api(libs.jsoup)

            api(libs.torbox.client)
            api(libs.realdebrid.client)

            api(libs.slf4j.api)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlin.testJunit)
            implementation(libs.junit)
            implementation(libs.kotlinx.coroutinesTest)
            implementation(project.dependencies.platform(libs.okhttp.bom))
            implementation(libs.okhttp.mockwebserver)
        }
    }
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.github.livingwithhippos.nullseek.resources"
}

dependencies {
    add("kspJvm", libs.room.compiler)
}
