package com.github.kotlintelegrambot.config

import com.github.kotlintelegrambot.Bot

object Config {
    // Токен для подключения к Telegram API
    //const val BOT_TOKEN: String = "7166917752:AAF0q8pmZBAmgUy_qYUMuR1gJBLaD36VSCE" //Project bI
    const val BOT_TOKEN: String = "7840512229:AAGpBencYnabLW0_BJKH4cOPkrwYYyfFeXQ" //https://t.me/myBookingDemo_bot


    // Путь к файлу таблицы Excel
    //const val TABLE_FILE: String = "/home/ec2-user/Table.xlsx"
    const val TABLE_FILE: String = "Table.xlsx"

    const val BLACKLIST_FILE = "blacklist.xlsx"
    const val LEADS_FILE = "leads.xlsx"
    const val CORE_FILE = "core.xlsx"
    const val BROADCASTS_FILE = "broadcasts.xlsx"
    // динамические:
    fun adminLogFile(year: Int) = "adminlog_${year}.xlsx"
    fun eventsFile(year: Int) = "events_${year}.xlsx"
}