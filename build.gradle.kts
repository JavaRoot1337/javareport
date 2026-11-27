plugins {
    java
}

group = "ru.javaroot"
version = property("pluginVersion").toString()
description = "Система репортов для Paper и Folia 1.21-26.4"

val targetJava = 21
val paperApiVersion = property("paperApiVersion").toString()
val modernPaperApiVersion = property("modernPaperApiVersion").toString()
val sqliteVersion = property("sqliteVersion").toString()
val junitVersion = property("junitVersion").toString()

val modernPaperApi = configurations.create("modernPaperApi") {
    extendsFrom(configurations.implementation.get())
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:$paperApiVersion")

    modernPaperApi("io.papermc.paper:paper-api:$modernPaperApiVersion")

    testImplementation("io.papermc.paper:paper-api:$paperApiVersion")
    testImplementation("org.xerial:sqlite-jdbc:$sqliteVersion")
    testImplementation("org.junit.jupiter:junit-jupiter:$junitVersion")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(targetJava))
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(targetJava)
    }

    processResources {
        filteringCharset = "UTF-8"
        val props = mapOf("version" to project.version.toString())
        inputs.properties(props)
        filesMatching("paper-plugin.yml") {
            expand(props)
        }
    }

    register<JavaCompile>("compileModernJava") {
        description = "Compiles sources against Paper 26.x API."
        group = "verification"
        source(sourceSets.main.get().allJava)
        classpath = modernPaperApi
        destinationDirectory.set(layout.buildDirectory.dir("classes/java/modern"))
        javaCompiler.set(project.extensions.getByType(JavaToolchainService::class.java).compilerFor {
            languageVersion.set(JavaLanguageVersion.of(25))
        })
        options.encoding = "UTF-8"
        options.release.set(targetJava)
    }

    check {
        dependsOn("compileModernJava")
    }

    jar {
        archiveBaseName.set("JavaReports")
        archiveClassifier.set("")
    }

    test {
        useJUnitPlatform()
    }
}
