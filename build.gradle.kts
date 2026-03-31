import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.*
import org.gradle.api.plugins.quality.PmdExtension
import java.text.SimpleDateFormat
import java.util.Date
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

plugins {
    java
    jacoco
    checkstyle
    pmd
    id("org.springframework.boot") version "3.2.4"
    id("io.spring.dependency-management") version "1.1.7"
    id("com.github.spotbugs") version "6.0.26"
}

group = "com.rs.payments"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

repositories {
    mavenCentral()
}

// Define specific versions to ensure they are found
val springBootVer = "3.2.4"
val testcontainersVer = "1.19.7"
val springDocVer = "2.3.0"

sourceSets {
    create("integration") {
        java.srcDir("src/integration/java")
        resources.srcDir("src/integration/resources")
        compileClasspath += sourceSets["main"].output +
                sourceSets["test"].output +
                configurations["integrationCompileClasspath"]
        runtimeClasspath += sourceSets["main"].output +
                sourceSets["test"].output +
                configurations["integrationRuntimeClasspath"]
    }
}

configurations {
    // Ensure integration tests inherit EVERYTHING from main and test
    getByName("integrationImplementation") {
        extendsFrom(configurations.implementation.get(), configurations.testImplementation.get())
    }
    getByName("integrationRuntimeOnly") {
        extendsFrom(configurations.runtimeOnly.get(), configurations.testRuntimeOnly.get())
    }
    getByName("integrationAnnotationProcessor") {
        extendsFrom(configurations.annotationProcessor.get())
    }
}

dependencies {
    // --- MAIN APPLICATION DEPENDENCIES ---
    implementation("org.springframework.boot:spring-boot-starter-data-jpa:$springBootVer")
    // FIX: was spring-boot-starter-webmvc (does not exist), correct artifact is spring-boot-starter-web
    implementation("org.springframework.boot:spring-boot-starter-web:$springBootVer")
    implementation("org.springframework.boot:spring-boot-starter-validation:$springBootVer")
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:$springDocVer")
    runtimeOnly("org.postgresql:postgresql:42.6.1")

    // Lombok (Required for @Data, @AllArgsConstructor, etc)
    compileOnly("org.projectlombok:lombok:1.18.30")
    annotationProcessor("org.projectlombok:lombok:1.18.30")
    testCompileOnly("org.projectlombok:lombok:1.18.30")
    testAnnotationProcessor("org.projectlombok:lombok:1.18.30")

    // Lombok for integration source set
    "integrationCompileOnly"("org.projectlombok:lombok:1.18.30")
    "integrationAnnotationProcessor"("org.projectlombok:lombok:1.18.30")

    // --- TEST DEPENDENCIES ---
    testImplementation("org.springframework.boot:spring-boot-starter-test:$springBootVer")
    testImplementation("org.testcontainers:testcontainers:$testcontainersVer")
    testImplementation("org.testcontainers:junit-jupiter:$testcontainersVer")
    testImplementation("org.testcontainers:postgresql:$testcontainersVer")
    testImplementation("org.assertj:assertj-core:3.25.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// --- Tasks & Quality Gates ---

val integrationTest = tasks.register<Test>("integrationTest") {
    description = "Runs integration tests."
    group = "verification"
    testClassesDirs = sourceSets["integration"].output.classesDirs
    classpath = sourceSets["integration"].runtimeClasspath
    useJUnitPlatform {
        includeTags("integration")
    }
    shouldRunAfter(tasks.test)
}

tasks.withType<Test> {
    useJUnitPlatform()
}

tasks.jacocoTestReport {
    dependsOn(tasks.test, integrationTest)
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}

tasks.check {
    dependsOn(integrationTest)
}

checkstyle { toolVersion = "10.12.5"; isIgnoreFailures = true }
spotbugs { ignoreFailures = true }
configure<PmdExtension> {
    toolVersion = "7.0.0"
    isIgnoreFailures = true
    ruleSets = listOf()
    ruleSetFiles = files("config/pmd/ruleset.xml")
}

tasks.register("prepareSubmission") {
    group = "distribution"
    doLast {
        val gitAuthor = try {
            ProcessBuilder("git", "log", "-1", "--format=%an").start().inputStream.bufferedReader().readText().trim()
        } catch (e: Exception) { "anonymous" }
        val safeName = gitAuthor.replace(Regex("[^a-zA-Z0-9]"), "")
        val fileName = "submission-$safeName-${SimpleDateFormat("dd-MM-yyyy").format(Date())}.zip"
        val zipFile = File(layout.projectDirectory.asFile, fileName)
        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            layout.projectDirectory.asFile.walk().onEnter { dir ->
                !listOf("build", ".gradle", ".idea", "out").contains(dir.name)
            }.forEach { file ->
                if (file.isFile && file.name != fileName) {
                    zos.putNextEntry(ZipEntry(file.relativeTo(layout.projectDirectory.asFile).path))
                    file.inputStream().use { it.copyTo(zos) }
                    zos.closeEntry()
                }
            }
        }
        println("Zip created: ${zipFile.absolutePath}")
    }
}