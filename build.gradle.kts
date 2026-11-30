plugins {
    java
    application
}

group = "com.agrelius.placementeval"
version = "1.0.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

val osName = System.getProperty("os.name").lowercase()
val osArch = System.getProperty("os.arch").lowercase()
val fxPlatform = when {
    osName.contains("win") -> "win"
    osName.contains("mac") && (osArch.contains("aarch64") || osArch.contains("arm64")) -> "mac-aarch64"
    osName.contains("mac") -> "mac"
    else -> "linux"
}

val javafxVersion = "21.0.5"

dependencies {
    implementation("org.openjfx:javafx-base:$javafxVersion:$fxPlatform")
    implementation("org.openjfx:javafx-graphics:$javafxVersion:$fxPlatform")
    implementation("org.openjfx:javafx-controls:$javafxVersion:$fxPlatform")
    implementation("org.openjfx:javafx-swing:$javafxVersion:$fxPlatform")

    implementation("org.postgresql:postgresql:42.7.4")
    implementation("com.h2database:h2:2.3.232")
    implementation("com.github.librepdf:openpdf:2.0.3")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass = "com.agrelius.placementeval.Launcher"
}

tasks.jar {
    manifest {
        attributes["Main-Class"] = "com.agrelius.placementeval.Launcher"
    }
}

fun javafxModuleJars(files: FileCollection): String {
    return files.filter { file ->
        file.name.startsWith("javafx-") && file.name.endsWith("-$fxPlatform.jar")
    }.asPath
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.named<JavaExec>("run") {
    doFirst {
        val fxPath = javafxModuleJars(classpath)
        if (fxPath.isNotEmpty()) {
            jvmArgs(
                "--module-path", fxPath,
                "--add-modules", "javafx.base,javafx.graphics,javafx.controls,javafx.swing"
            )
        }
    }
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    doFirst {
        val fxPath = javafxModuleJars(classpath)
        if (fxPath.isNotEmpty()) {
            jvmArgs(
                "--module-path", fxPath,
                "--add-modules", "javafx.base,javafx.graphics,javafx.controls,javafx.swing"
            )
        }
    }
}

tasks.register("packageDist") {
    group = "distribution"
    description = "Assembles standalone installDist and distribution archive for Meridian Placement Eval."
    dependsOn("installDist", "distZip")
}
