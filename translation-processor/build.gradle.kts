plugins {
    id("java-library")
    alias(libs.plugins.jetbrains.kotlin.jvm)
//    kotlin("jvm")
//    id("com.google.auto.service") version "1.1.1"
    kotlin("kapt")
}
java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}
kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
    }
}

kapt {
    arguments {
        arg("timestamp", System.currentTimeMillis().toString())
    }
}

dependencies {
    implementation("com.squareup:kotlinpoet:1.16.0")
    implementation("org.json:json:20230227")
    implementation("com.google.auto.service:auto-service:1.1.1")
    kapt("com.google.auto.service:auto-service:1.1.1")
}