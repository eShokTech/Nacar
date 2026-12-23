plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(17)
}

val engineSpec by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Runs the deterministic NÁCAR engine specification tests."
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.nacar.engine.EngineSpecKt")
}

tasks.named("check") {
    dependsOn(engineSpec)
}
