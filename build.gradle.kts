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

    // для kotlinx.coroutines.GlobalScope и .launch
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.6.4")

    // для org.apache.poi.ss.usermodel.CellType и org.apache.poi.xssf.usermodel.XSSFColor
    implementation("org.apache.poi:poi-ooxml:5.2.3")
    implementation("org.apache.poi:poi:5.2.3")

    // для всех com.github.kotlintelegrambot.*: Bot, bot { … }, dispatch { … },
    // entities.KeyboardReplyMarkup, KeyboardButton, ChatId, InlineKeyboardButton, InlineKeyboardMarkup
    implementation("com.github.kotlin-telegram-bot.kotlin-telegram-bot:telegram:6.2.0")
    // DSL бота, entities (Bot, bot {…}, dispatch {…}), клавиатуры и т.д.
    implementation("io.github.kotlin-telegram-bot.kotlin-telegram-bot:telegram:6.2.0")
    // или последняя на момент сейчас 6.3.0
    // implementation("io.github.kotlin-telegram-bot.kotlin-telegram-bot:telegram:6.3.0")

    // корутины
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.6.4")

    // Apache POI для CellType и XSSFColor
    implementation("org.apache.poi:poi-ooxml:5.2.3")

    // OkHttp 3
    implementation("com.squareup.okhttp3:okhttp:4.10.0")

    // org.json
    implementation("org.json:json:20210307")

    //Логгер
    implementation("org.slf4j:slf4j-api:2.0.9")
    implementation("ch.qos.logback:logback-classic:1.4.11")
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