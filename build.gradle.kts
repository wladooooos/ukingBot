import org.gradle.kotlin.dsl.invoke

plugins {
    kotlin("jvm") version "2.0.20"
    kotlin("plugin.serialization") version "2.0.20"
    id("com.github.johnrengelman.shadow") version "7.1.2"
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven { url = uri("https://jitpack.io") }
}

dependencies {
    testImplementation(kotlin("test"))

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.6.4")

    implementation("org.apache.poi:poi-ooxml:5.2.3") {
        exclude(group = "org.apache.logging.log4j")
    }
    implementation("org.apache.poi:poi:5.2.3") {
        exclude(group = "org.apache.logging.log4j")
    }

    implementation("com.github.kotlin-telegram-bot.kotlin-telegram-bot:telegram:6.2.0")
    implementation("io.github.kotlin-telegram-bot.kotlin-telegram-bot:telegram:6.2.0")
    implementation("com.squareup.okhttp3:okhttp:4.10.0")
    implementation("org.json:json:20210307")
    implementation("org.slf4j:slf4j-api:2.0.9")
    implementation("ch.qos.logback:logback-classic:1.4.11")

    implementation("org.apache.logging.log4j:log4j-api:2.17.1")
    implementation("org.apache.logging.log4j:log4j-core:2.17.1")

    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

}

tasks {
    test {
        useJUnitPlatform()
    }
    shadowJar {
        archiveBaseName.set("telegram-bot")
        archiveVersion.set("1.0")
        archiveClassifier.set("") // Убирает "-all" из имени файла
    }
}
kotlin {
    jvmToolchain(17)
}

tasks.jar {
    manifest {
        attributes(
            "Main-Class" to "com.github.kotlintelegrambot.dispatcher.MainKt" // Укажи главный класс с функцией main
        )
    }
}