package com.github.kotlintelegrambot.dispatcher

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

object BotScope {
    // Создаем скоуп, который работает на пуле потоков для ввода-вывода (Dispatchers.IO)
    // и использует SupervisorJob, чтобы отдельные задачи не отменяли друг друга при ошибке.
    val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
}