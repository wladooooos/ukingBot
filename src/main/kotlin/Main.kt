package com.github.kotlintelegrambot.dispatcher

import StaffEditState
import com.github.kotlintelegrambot.bot
import com.github.kotlintelegrambot.dispatch
import com.github.kotlintelegrambot.entities.ChatId
import com.github.kotlintelegrambot.Bot
import com.github.kotlintelegrambot.config.Config
import com.github.kotlintelegrambot.entities.ForceReplyMarkup
import com.github.kotlintelegrambot.entities.InlineKeyboardMarkup
import com.github.kotlintelegrambot.entities.keyboard.InlineKeyboardButton
import com.github.kotlintelegrambot.keyboards.Keyboards
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.slf4j.LoggerFactory
import java.io.File
import java.util.concurrent.ConcurrentHashMap


val tokenToUserId = ConcurrentHashMap<String, Long>()

fun main() {
    DebugLogger.log(1, "Main.kt", "main", "Старт приложения и загрузка конфигурации из Excel")
    val adminsWaitingForManualWorker = mutableSetOf<Long>()
    FileInitializer.initAllFiles()
    FileInitializer.loadWorkersFromCore("core.xlsx")
    FileInitializer.loadClientsFromLeads("leads.xlsx")
    FileInitializer.loadBanListFromExcel("blacklist.xlsx")
    FileInitializer.loadBroadcastsFromExcel("broadcasts.xlsx")
    DebugLogger.log(1, "Main.kt", "main", "Инициализация бота")
    val bot = bot {
        token = Config.BOT_TOKEN
        dispatch {
            DebugLogger.log(1, "Main.kt", "main", "Запускаем опрос")

            callbackQuery {
                DebugLogger.log(1, "Main.kt", "main", "Вход в обработчик callback-запросов")
                val chatId = callbackQuery.message?.chat?.id
                if (chatId == null) {
                    DebugLogger.log(1, "Main.kt", "main", "Ошибка! chatId не найден")
                    return@callbackQuery
                }
                val data = callbackQuery.data
                if (data == null) {
                    DebugLogger.log(1, "Main.kt", "main", "Ошибка! callbackQuery.data не найден")
                    return@callbackQuery
                }
                DebugLogger.log(1, "Main.kt", "main", "\n\n!!!!!!!!!!!!!!!  $data  !!!!!!!!!!!!!!!")
                when {
                    data == "generalMenu" -> commandGeneral(chatId, bot)
                    data == "generalEvents" -> {}
                    data == "generalLeads" -> {}
                    data == "generalStaff" -> GeneralStaff.callGeneralKeyboardsStaff(chatId, bot)
                    data == "generalServices" -> {}
                    data == "generalTariff" -> {}
                    data == "generalContactSupport" -> {}
                    data == "generalEditSchedule" -> {}
                    data == "generalKillStaff" -> {}
                    data == "generalAddStaff" -> {
                        adminsWaitingForManualWorker.remove(chatId)
                        GeneralStaff.callGeneralKeyboardAddStaff(chatId, bot)
                    }
                    data == "generalEditDataStaff" -> {}
                    data == "generalAddToURL" -> GeneralStaff.generalHandleAddToURL(chatId, bot)
                    data == "generalAddToHand" -> {
                        GeneralStaff.generalCallHandleAddToHand(chatId, bot)
                        adminsWaitingForManualWorker.add(chatId)
                    }

                    data.startsWith("edit_name:") -> {
                        val number = data.removePrefix("edit_name:").toIntOrNull() ?: return@callbackQuery
                        val activeField = toggleActiveField(chatId, number, "name") // как делали для времени
                        showWorkerEditMenu(chatId, number, "generalStaff", activeField = activeField)
                    }
                    data.startsWith("edit_name_change:") -> {
                        val number = data.removePrefix("edit_name_change:").toIntOrNull() ?: return@callbackQuery
                        val msgId = callbackQuery.message?.messageId ?: return@callbackQuery

                        // Вот эта строка ОБЯЗАТЕЛЬНО ДОЛЖНА БЫТЬ:
                        Globals.waitingForFieldInput[chatId] = number to "name"
                        DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] В waitingForFieldInput теперь: chatId=$chatId, value=${Globals.waitingForFieldInput[chatId]}")

                        bot.editMessageText(
                            chatId = ChatId.fromId(chatId),
                            messageId = msgId,
                            text = "Введите новое имя или фамилию, либо нажмите «Назад» для отмены.",
                            replyMarkup = InlineKeyboardMarkup.create(
                                listOf(listOf(InlineKeyboardButton.CallbackData("⬅️ Назад", "generalStaffInfo:$number")))
                            )
                        )
                    }




                    // Начало рабочего дня
                    data.startsWith("workdayStart_plus_hour") -> {
                        val number = data.removePrefix("workdayStart_plus_hour:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("workdayStart", chatId, bot, hours = 1, workerNumber = number)
                    }
                    data.startsWith("workdayStart_minus_hour") -> {
                        val number = data.removePrefix("workdayStart_minus_hour:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("workdayStart", chatId, bot, hours = -1, workerNumber = number)
                    }
                    data.startsWith("workdayStart_plus_min") -> {
                        val number = data.removePrefix("workdayStart_plus_min:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("workdayStart", chatId, bot, minutes = 5, workerNumber = number)
                    }
                    data.startsWith("workdayStart_minus_min") -> {
                        val number = data.removePrefix("workdayStart_minus_min:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("workdayStart", chatId, bot, minutes = -5, workerNumber = number)
                    }

                    // Конец рабочего дня
                    data.startsWith("workdayEnd_plus_hour:") -> {
                        val number = data.removePrefix("workdayEnd_plus_hour:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("workdayEnd", chatId, bot, hours = 1, workerNumber = number)
                    }
                    data.startsWith("workdayEnd_minus_hour:") -> {
                        val number = data.removePrefix("workdayEnd_minus_hour:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("workdayEnd", chatId, bot, hours = -1, workerNumber = number)
                    }
                    data.startsWith("workdayEnd_plus_min:") -> {
                        val number = data.removePrefix("workdayEnd_plus_min:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("workdayEnd", chatId, bot, minutes = 5, workerNumber = number)
                    }
                    data.startsWith("workdayEnd_minus_min:") -> {
                        val number = data.removePrefix("workdayEnd_minus_min:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("workdayEnd", chatId, bot, minutes = -5, workerNumber = number)
                    }

                    // Начало обеда
                    data.startsWith("lunchStart_plus_hour:") -> {
                        val number = data.removePrefix("lunchStart_plus_hour:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("lunchStart", chatId, bot, hours = 1, workerNumber = number)
                    }
                    data.startsWith("lunchStart_minus_hour:") -> {
                        val number = data.removePrefix("lunchStart_minus_hour:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("lunchStart", chatId, bot, hours = -1, workerNumber = number)
                    }
                    data.startsWith("lunchStart_plus_min:") -> {
                        val number = data.removePrefix("lunchStart_plus_min:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("lunchStart", chatId, bot, minutes = 5, workerNumber = number)
                    }
                    data.startsWith("lunchStart_minus_min:") -> {
                        val number = data.removePrefix("lunchStart_minus_min:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("lunchStart", chatId, bot, minutes = -5, workerNumber = number)
                    }


                    // Конец обеда
                    data.startsWith("lunchEnd_plus_hour:") -> {
                        val number = data.removePrefix("lunchEnd_plus_hour:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("lunchEnd", chatId, bot, hours = 1, workerNumber = number)
                    }
                    data.startsWith("lunchEnd_minus_hour:") -> {
                        val number = data.removePrefix("lunchEnd_minus_hour:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("lunchEnd", chatId, bot, hours = -1, workerNumber = number)
                    }
                    data.startsWith("lunchEnd_plus_min:") -> {
                        val number = data.removePrefix("lunchEnd_plus_min:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("lunchEnd", chatId, bot, minutes = 5, workerNumber = number)
                    }
                    data.startsWith("lunchEnd_minus_min:") -> {
                        val number = data.removePrefix("lunchEnd_minus_min:").toIntOrNull() ?: return@callbackQuery
                        editTimeField("lunchEnd", chatId, bot, minutes = -5, workerNumber = number)
                    }


                    // График
                    data.startsWith("edit_schedule:") -> {
                        val number = data.removePrefix("edit_schedule:").toIntOrNull() ?: return@callbackQuery
                        val activeField = toggleActiveField(chatId, number, "schedule")
                        showWorkerEditMenu(chatId, number, "generalStaff", activeField = activeField)
                    }
                    data.startsWith("edit_schedule_prev:") -> {
                        val number = data.removePrefix("edit_schedule_prev:").toIntOrNull() ?: return@callbackQuery
                        changeSchedule(chatId, bot, direction = -1, workerNumber = number)
                    }
                    data.startsWith("edit_schedule_next:") -> {
                        val number = data.removePrefix("edit_schedule_next:").toIntOrNull() ?: return@callbackQuery
                        changeSchedule(chatId, bot, direction = 1, workerNumber = number)
                    }


                    // Время выполнения заказа
                    data.startsWith("edit_orderDuration:") -> {
                        val number = data.removePrefix("edit_orderDuration:").toIntOrNull() ?: return@callbackQuery
                        val activeField = toggleActiveField(chatId, number, "orderDuration")
                        showWorkerEditMenu(chatId, number, "generalStaff", activeField = activeField)
                    }
                    data.startsWith("orderDuration_plus_hour:") -> {
                        val number = data.removePrefix("orderDuration_plus_hour:").toIntOrNull() ?: return@callbackQuery
                        editOrderDuration(chatId, bot, hours = 1, workerNumber = number)
                    }
                    data.startsWith("orderDuration_minus_hour:") -> {
                        val number = data.removePrefix("orderDuration_minus_hour:").toIntOrNull() ?: return@callbackQuery
                        editOrderDuration(chatId, bot, hours = -1, workerNumber = number)
                    }
                    data.startsWith("orderDuration_plus_min:") -> {
                        val number = data.removePrefix("orderDuration_plus_min:").toIntOrNull() ?: return@callbackQuery
                        editOrderDuration(chatId, bot, minutes = 5, workerNumber = number)
                    }
                    data.startsWith("orderDuration_minus_min:") -> {
                        val number = data.removePrefix("orderDuration_minus_min:").toIntOrNull() ?: return@callbackQuery
                        editOrderDuration(chatId, bot, minutes = -5, workerNumber = number)
                    }


                    // Имя и все остальные time- & simple fields
                    data.startsWith("edit_name:") -> {
                        val number = data.removePrefix("edit_name:").toIntOrNull() ?: return@callbackQuery
                        val activeField = toggleActiveField(chatId, number, "name")
                        showWorkerEditMenu(chatId, number, "generalStaff", activeField = activeField)
                    }
                    data.startsWith("edit_workdayStart:") -> {
                        val number = data.removePrefix("edit_workdayStart:").toIntOrNull() ?: return@callbackQuery
                        val activeField = toggleActiveField(chatId, number, "workdayStart")
                        showWorkerEditMenu(chatId, number, "generalStaff", activeField = activeField)
                    }
                    data.startsWith("edit_workdayEnd:") -> {
                        val number = data.removePrefix("edit_workdayEnd:").toIntOrNull() ?: return@callbackQuery
                        val activeField = toggleActiveField(chatId, number, "workdayEnd")
                        showWorkerEditMenu(chatId, number, "generalStaff", activeField = activeField)
                    }
                    data.startsWith("edit_lunchStart:") -> {
                        val number = data.removePrefix("edit_lunchStart:").toIntOrNull() ?: return@callbackQuery
                        val activeField = toggleActiveField(chatId, number, "lunchStart")
                        showWorkerEditMenu(chatId, number, "generalStaff", activeField = activeField)
                    }
                    data.startsWith("edit_lunchEnd:") -> {
                        val number = data.removePrefix("edit_lunchEnd:").toIntOrNull() ?: return@callbackQuery
                        val activeField = toggleActiveField(chatId, number, "lunchEnd")
                        showWorkerEditMenu(chatId, number, "generalStaff", activeField = activeField)
                    }


                    // Полномочия
                    data.startsWith("edit_permission1:") -> {
                        val number = data.removePrefix("edit_permission1:").toIntOrNull() ?: return@callbackQuery
                        val activeField = toggleActiveField(chatId, number, "permission1")
                        showWorkerEditMenu(chatId, number, "generalStaff", activeField = activeField)
                    }
                    data.startsWith("permission1_allow:") -> {
                        val number = data.removePrefix("permission1_allow:").toIntOrNull() ?: return@callbackQuery
                        setPermission(chatId, bot, "permission1", true, workerNumber = number)
                    }
                    data.startsWith("permission1_deny:") -> {
                        val number = data.removePrefix("permission1_deny:").toIntOrNull() ?: return@callbackQuery
                        setPermission(chatId, bot, "permission1", false, workerNumber = number)
                    }


                    data.startsWith("editWorker:") -> {
                        val parts = data.removePrefix("editWorker:").split(":")
                        val number = parts.getOrNull(0)?.toIntOrNull() ?: return@callbackQuery
                        val activeField = parts.getOrNull(1)?.takeIf { it.isNotBlank() }

                        val workers = Globals.workers.values.sortedBy { it.number }
                        val index = workers.indexOfFirst { it.number == number }
                        if (index == -1) return@callbackQuery

                        showWorkerEditMenu(
                            chatId = chatId,
                            number = number,
                            backCallback = "generalStaff",
                            activeField = activeField
                        )
                    }
                    data.startsWith("edit_phone:") -> {
                        val number = data.removePrefix("edit_phone:").toIntOrNull() ?: return@callbackQuery
                        val activeField = toggleActiveField(chatId, number, "phone")
                        showWorkerEditMenu(chatId, number, "generalStaff", activeField = activeField)
                    }
                    // Сменить номер телефона
                    data.startsWith("edit_phone_change:") -> {
                        val number = data.removePrefix("edit_phone_change:").toIntOrNull() ?: return@callbackQuery
                        val msgId = callbackQuery.message?.messageId ?: return@callbackQuery

                        // Устанавливаем, что теперь ждём ввода нового номера
                        Globals.waitingForFieldInput[chatId] = number to "phone"
                        DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] В waitingForFieldInput теперь: chatId=$chatId, value=${Globals.waitingForFieldInput[chatId]}")

                        // Редактируем то же сообщение: просим ввести номер или нажать «Назад»
                        bot.editMessageText(
                            chatId = ChatId.fromId(chatId),
                            messageId = msgId,
                            text = "Введите новый номер телефона или нажмите «Назад» для отмены.",
                            replyMarkup = InlineKeyboardMarkup.create(
                                listOf(
                                    listOf(InlineKeyboardButton.CallbackData("⬅️ Назад", "generalStaffInfo:$number"))
                                )
                            )
                        )
                    }

                    data.startsWith("send_phone_msg:") -> {
                        val number = data.removePrefix("send_phone_msg:").toIntOrNull() ?: return@callbackQuery
                        val worker = Globals.workers[number] ?: return@callbackQuery

                        // 1) отправляем отдельным сообщением от бота: текущий номер телефона
                        GlobalScope.launch {
                            TelegramMessageService.updateOrSendMessage(
                                chatId = chatId,
                                text = "Текущий номер телефона: ${worker.phoneNumber ?: "(не задан)"}"
                                // replyMarkup не нужен, оставляем null
                            )
                        }
                        // 2) не меняем / не удаляем основное меню — ничего не делаем с messageId
                    }

                    data.startsWith("generalStaffInfo:") -> {
                        // Очистить editState, если он был (чтобы не ждать левый ввод)
                        Globals.waitingForFieldInput.remove(chatId)
                        val number = data.removePrefix("generalStaffInfo:").toIntOrNull() ?: return@callbackQuery
                        // Тут подбираешь, откуда тебя вызвали (из списка — значит назад в generalStaff)
                        showWorkerEditMenu(
                            chatId = chatId,
                            number = number,
                            backCallback = "generalStaff"
                        )
                    }


                    data == "menu" -> callMenu(chatId, bot)
                    data.startsWith("text_1:") -> {
                        val parts = data.split(":")
                        // parts[0] == "text_1"
                        // parts[1] == "text_X"
                    }
                }
            }


            command("url") {
                val chatId = message.chat.id
                val text = message.text ?: ""
                val parts = text.trim().split(" ")

                if (parts.size > 1) {
                    // Запуск с параметром - токен
                    val token = parts[1]
                    if (TokenManager.useToken(token)) {
                        DebugLogger.log(1, "Main.kt", "main", "Пользователь $chatId перешёл по токену $token")
                        DebugLogger.log(1, "Main.kt", "main", "Информация о пользователе: chatId=$chatId, username=${message.from?.username}, name=${message.from?.firstName}")

                        // <--- вот тут добавь вызов функции:
                        TokenManager.addWorkerByTokenToMemoryOnly(
                            token = token,
                            userId = chatId,
                            username = message.from?.username
                        )

                        GlobalScope.launch {
                            TelegramMessageService.updateOrSendMessage(
                                chatId = chatId,
                                text = "Привет! Твоя уникальная ссылка подтверждена, добро пожаловать в систему сотрудников."
                            )
                        }
                    } else {
                        GlobalScope.launch {
                            TelegramMessageService.updateOrSendMessage(
                                chatId = chatId,
                                text = "Ссылка недействительна или уже использована."
                            )
                        }
                    }
                } else {
                    // Обычный старт — генерируем токен, отправляем ссылку
                    val token = TokenManager.generateToken()
                    val botUsername = "Project0007_bot" // замени на имя своего бота
                    val link = "https://t.me/$botUsername?start=$token"

                    GlobalScope.launch {
                        TelegramMessageService.updateOrSendMessage(
                            chatId = chatId,
                            text = "Ваша уникальная ссылка для регистрации сотрудника:\n$link"
                        )
                    }
                }
            }



            command("start") {
                DebugLogger.log(1, "Main.kt", "main", "start")
                val text = message.text ?: ""
                val parts = text.trim().split(" ")
                val userToken = if (parts.size > 1) parts[1] else null

                if (userToken != null) {
                    TokenManager.addWorkerByTokenToMemoryOnly(
                        token = userToken,
                        userId = message.chat.id,
                        username = message.from?.username
                    )
                } else {
                    callMenu(message.chat.id, bot)
                }
            }

            command("general") {
                commandGeneral(message.chat.id, bot)
            }
            command("consol") {
                consol()
            }


            text {
                if (adminsWaitingForManualWorker.contains(message.chat.id)) {
                    val name = message.text?.trim().orEmpty()
                    val userMessageId = message.messageId
                    if (name.isNotEmpty()) {
                        // 1. Добавить работника
                        FileInitializer.addWorkerManual(name)

                        // 2. Найти ключ только что добавленного работника
                        val newKey = Globals.workers.keys.maxOrNull()!!
                        val worker = Globals.workers[newKey]!!
                        val allWorkers = Globals.workers.values.sortedBy { it.number }
                        val workerIndex = allWorkers.indexOfFirst { it.number == worker.number }

                        // 3. СОХРАНЯЕМ состояние редактирования для пользователя
                        Globals.staffEditState[message.chat.id] = StaffEditState(workerKey = newKey, activeField = null)

                        // Удаляем сообщение пользователя
                        bot.deleteMessage(
                            chatId = ChatId.fromId(message.chat.id),
                            messageId = userMessageId
                        )

                        // 4. Показываем клавиатуру редактирования с этим рабочим
                        TelegramMessageService.updateOrSendMessage(
                            chatId = message.chat.id,
                            text = """Сотрудник "$name" с уникальным номеро ${worker.number}.
Выберите пункт меню, чтобы добавить или изменить информацию:
""".trimMargin(),
                            replyMarkup = Keyboards.generalKeyboardHandleAddToHand_Two(
                                worker = worker,
                                workers = allWorkers,
                                currentIndex = workerIndex
                            )
                        )
                    } else {
                        TelegramMessageService.updateOrSendMessage(
                            chatId = message.chat.id,
                            text = "Имя не может быть пустым. Повторите ввод."
                        )
                    }
                    adminsWaitingForManualWorker.remove(message.chat.id)
                }
                val editState = Globals.waitingForFieldInput[message.chat.id]
                DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] waitingForFieldInput для chatId ${message.chat.id}: $editState")
                if (editState != null) {
                    val (workerNumber, field) = editState
                    DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] Извлечено из editState: workerNumber=$workerNumber, field=$field")

                    if (field == "name") {
                        val worker = Globals.workers[workerNumber]
                        DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] Текущий worker: $worker")

                        if (worker != null && !message.text.isNullOrBlank()) {
                            val newName = message.text!!.trim()
                            DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] Новый текст имени: $newName")
                            Globals.workers[workerNumber] = worker.copy(name = newName)
                            DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] worker после обновления: ${Globals.workers[workerNumber]}")

                            // Показываем меню редактирования
                            TelegramMessageService.updateOrSendMessage(
                                chatId = message.chat.id,
                                text = """Сотрудник "$newName" с номером ${worker.number}.
Выберите пункт меню, чтобы добавить или изменить информацию:
""".trimMargin(),
                                replyMarkup = Keyboards.generalKeyboardHandleAddToHand_Two(
                                    worker = Globals.workers[workerNumber]!!,
                                    workers = Globals.workers.values.sortedBy { it.number },
                                    currentIndex = Globals.workers.values.sortedBy { it.number }.indexOfFirst { it.number == worker.number }
                                )
                            )
                            DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] Вызван updateOrSendMessage для workerNumber $workerNumber")
                        } else {
                            DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] worker == null или текст пустой: worker=$worker, text=${message.text}")
                        }

                        // Удаляем сообщение пользователя
                        try {
                            bot.deleteMessage(
                                chatId = ChatId.fromId(message.chat.id),
                                messageId = message.messageId
                            )
                            DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] Удалено пользовательское сообщение, messageId=${message.messageId}")
                        } catch (e: Exception) {
                            DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] Ошибка при удалении сообщения: ${e.message}")
                        }

                        Globals.waitingForFieldInput.remove(message.chat.id)
                        DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] waitingForFieldInput очищен для chatId ${message.chat.id}")
                    } else {
                        DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] Не совпало поле: field=$field")
                    }
                } else {
                    DebugLogger.log(1, "Main.kt", "main", "===> [DEBUG] editState == null для chatId ${message.chat.id}")
                }

            }
        }
    }
    bot.startPolling()
}

private fun commandGeneral(chatId: Long, bot: Bot) {
    DebugLogger.log(1, "Main.kt", "commandGeneral", "Вход в обработчик команды /start")
    GlobalScope.launch {
        TelegramMessageService.updateOrSendMessage(
            chatId = chatId,
            text = "Выберите пункт меню",
            replyMarkup = Keyboards.generalKeyboards()
        )
    }
}

private fun callMenu (chatId: Long, bot: Bot) {
    DebugLogger.log(1, "Main.kt", "callMenu", "Отправка главного меню")
    GlobalScope.launch {
        TelegramMessageService.updateOrSendMessage(
            chatId = chatId,
            text = "Выберите блок для работы:",
            replyMarkup = Keyboards.startMenu()
        )
    }
}

fun consol() {
    DebugLogger.log(1, "Main.kt", "consol", "======= СПИСОК ВСЕХ РАБОТНИКОВ =======")
    if (Globals.workers.isEmpty()) {
        DebugLogger.log(1, "Main.kt", "main", "Работников нет!")
    } else {
        Globals.workers.values.forEach { worker ->
            DebugLogger.log(1, "Main.kt", "main", "$worker")
        }
    }
    DebugLogger.log(1, "Main.kt", "consol", "======= КОНЕЦ СПИСКА РАБОТНИКОВ =======\n")

    DebugLogger.log(1, "Main.kt", "consol", "======= СПИСОК ВСЕХ КЛИЕНТОВ =======")
    if (Globals.clients.isEmpty()) {
        DebugLogger.log(1, "Main.kt", "main", "Клиентов нет!")
    } else {
        Globals.clients.values.forEach { client ->
            DebugLogger.log(1, "Main.kt", "main", "$client")
        }
    }
    DebugLogger.log(1, "Main.kt", "consol", "======= КОНЕЦ СПИСКА КЛИЕНТОВ =======\n")

    DebugLogger.log(1, "Main.kt", "consol", "======= СПИСОК ВСЕХ УСЛУГ =======")
    if (Globals.services.isEmpty()) {
        DebugLogger.log(1, "Main.kt", "main", "Услуг нет!")
    } else {
        Globals.services.values.forEach { service ->
            DebugLogger.log(1, "Main.kt", "main", "$service")
        }
    }
    DebugLogger.log(1, "Main.kt", "consol", "======= КОНЕЦ СПИСКА УСЛУГ =======\n")

    DebugLogger.log(1, "Main.kt", "consol", "======= СПИСОК ВСЕХ В БАНЕ =======")
    if (Globals.ban.isEmpty()) {
        DebugLogger.log(1, "Main.kt", "main", "Бан-лист пуст!")
    } else {
        Globals.ban.forEach { (id, name) ->
            DebugLogger.log(1, "Main.kt", "main", "ID: $id | Имя: $name")
        }
    }
    DebugLogger.log(1, "Main.kt", "consol", "======= КОНЕЦ СПИСКА БАНА =======\n")

    DebugLogger.log(1, "Main.kt", "consol", "======= СПИСОК ВСЕХ РАССЫЛОК =======")
    if (Globals.spam.isEmpty()) {
        DebugLogger.log(1, "Main.kt", "main", "Рассылок нет!")
    } else {
        Globals.spam.forEach { (id, map) ->
            DebugLogger.log(1, "Main.kt", "main", "ID: $id | $map")
        }
    }
    DebugLogger.log(1, "Main.kt", "consol", "======= КОНЕЦ СПИСКА РАССЫЛОК =======\n")
    // Если нужно добавить что-то ещё из Globals — добавь сюда аналогично!
}

suspend fun updateKeyboard(chatId: Long, bot: Bot, activeField: String? = null) {
    DebugLogger.log(1, "Main.kt", "updateKeyboard", "Вход в функцию обновления клавиатуры для chatId=$chatId, activeField=$activeField")

    val state = Globals.staffEditState[chatId]
    if (state == null) {
        DebugLogger.log(1, "Main.kt", "updateKeyboard", "Состояние staffEditState для chatId=$chatId не найдено")
        return
    }

    val worker = Globals.workers[state.workerKey]
    if (worker == null) {
        DebugLogger.log(1, "Main.kt", "updateKeyboard", "Работник с key=${state.workerKey} не найден в Globals.workers")
        return
    }

    val allWorkers = Globals.workers.values.sortedBy { it.number }
    val workerIndex = allWorkers.indexOfFirst { it.number == worker.number }

    DebugLogger.log(1, "Main.kt", "updateKeyboard", "Формирование клавиатуры редактирования для работника #${worker.number}")

    TelegramMessageService.updateOrSendMessage(
        chatId = chatId,
        text = """Сотрудник "${worker.name}" с уникальным номером ${worker.number}.
Выберите пункт меню, чтобы добавить или изменить информацию:""",
        replyMarkup = Keyboards.generalKeyboardHandleAddToHand_Two(
            worker = worker,
            activeField = activeField ?: state.activeField,
            workers = allWorkers,
            currentIndex = workerIndex
        )
    )

    DebugLogger.log(1, "Main.kt", "updateKeyboard", "Клавиатура успешно отправлена для chatId=$chatId, workerKey=${state.workerKey}")
}

fun addTimeToString(timeStr: String, hours: Int = 0, minutes: Int = 0): String {
    DebugLogger.log(1, "Main.kt", "addTimeToString", "Вход в функцию изменения времени: timeStr=$timeStr, hours=$hours, minutes=$minutes")

    val parts = timeStr.split(":")
    var hour = parts.getOrNull(0)?.toIntOrNull() ?: 0
    var min = parts.getOrNull(1)?.toIntOrNull() ?: 0

    DebugLogger.log(1, "Main.kt", "addTimeToString", "Исходное время: hour=$hour, min=$min")

    if (hours != 0) {
        hour = (hour + hours + 24) % 24
        DebugLogger.log(1, "Main.kt", "addTimeToString", "Часы изменены: hour=$hour")
    }
    if (minutes != 0) {
        min += minutes
        if (min >= 60) min = 0
        if (min < 0) min = 55
        DebugLogger.log(1, "Main.kt", "addTimeToString", "Минуты изменены: min=$min")
    }

    val result = "%02d:%02d".format(hour, min)
    DebugLogger.log(1, "Main.kt", "addTimeToString", "Результирующее время: $result")
    return result
}

fun editTimeField(field: String, chatId: Long, bot: Bot, hours: Int = 0, minutes: Int = 0, workerNumber: Int) {
    DebugLogger.log(1, "Main.kt", "editTimeField", "Изменение времени [$field] для workerNumber=$workerNumber ")
    val worker = Globals.workers[workerNumber] ?: run {
        DebugLogger.log(1, "Main.kt", "editTimeField", "Работник workerNumber=$workerNumber не найден")
        return
    }
    val newTime = when (field) {
        "workdayStart" -> addTimeToString(worker.workdayStart, hours, minutes)
        "workdayEnd" -> addTimeToString(worker.workdayEnd, hours, minutes)
        "lunchStart" -> addTimeToString(worker.lunchStart, hours, minutes)
        "lunchEnd" -> addTimeToString(worker.lunchEnd, hours, minutes)
        else -> {
            DebugLogger.log(1, "Main.kt", "editTimeField", "Некорректное поле для изменения времени: $field")
            return
        }
    }
    val newWorker = when (field) {
        "workdayStart" -> worker.copy(workdayStart = newTime)
        "workdayEnd" -> worker.copy(workdayEnd = newTime)
        "lunchStart" -> worker.copy(lunchStart = newTime)
        "lunchEnd" -> worker.copy(lunchEnd = newTime)
        else -> worker
    }
    Globals.workers[workerNumber] = newWorker
    DebugLogger.log(1, "Main.kt", "editTimeField", "Время успешно изменено: $field = $newTime для workerNumber=$workerNumber")

    Globals.staffEditState[chatId] = StaffEditState(workerKey = workerNumber, activeField = field)
    DebugLogger.log(1, "Main.kt", "editTimeField", "Состояние staffEditState обновлено: workerKey=$workerNumber, activeField=$field")

    GlobalScope.launch {
        DebugLogger.log(1, "Main.kt", "editTimeField", "Вызов обновления клавиатуры для chatId=$chatId, activeField=$field")
        updateKeyboard(chatId, bot, activeField = field)
    }
}

fun editOrderDuration(chatId: Long, bot: Bot, hours: Int = 0, minutes: Int = 0, workerNumber: Int) {
    DebugLogger.log(1, "Main.kt", "editOrderDuration", "Изменение времени выполнения заказа для workerNumber=$workerNumber")
    val workerKey = workerNumber
    val worker = Globals.workers[workerKey] ?: run {
        DebugLogger.log(1, "Main.kt", "editOrderDuration", "Работник workerNumber=$workerKey не найден")
        return
    }
    val newDuration = addTimeToString(worker.orderDuration, hours = hours, minutes = minutes)
    Globals.workers[workerKey] = worker.copy(orderDuration = newDuration)
    DebugLogger.log(1, "Main.kt", "editOrderDuration", "Время выполнения заказа обновлено: $newDuration для workerNumber=$workerKey")

    // ВОТ ЭТО ГЛАВНОЕ!!!
    Globals.staffEditState[chatId] = StaffEditState(workerKey = workerKey, activeField = "orderDuration")
    GlobalScope.launch {
        DebugLogger.log(1, "Main.kt", "editOrderDuration", "Вызов обновления клавиатуры после изменения времени выполнения заказа для chatId=$chatId")
        updateKeyboard(chatId, bot, activeField = "orderDuration")
    }
}

fun changeSchedule(chatId: Long, bot: Bot, direction: Int, workerNumber: Int) {
    DebugLogger.log(1, "Main.kt", "changeSchedule", "Изменение графика для workerNumber=$workerNumber, direction=$direction")
    val workerKey = workerNumber
    val worker = Globals.workers[workerKey] ?: run {
        DebugLogger.log(1, "Main.kt", "changeSchedule", "Работник workerNumber=$workerKey не найден")
        return
    }
    val all = ScheduleType.values()
    val idx = all.indexOf(worker.schedule)
    val newIdx = (idx + direction + all.size) % all.size
    Globals.workers[workerKey] = worker.copy(schedule = all[newIdx])
    DebugLogger.log(1, "Main.kt", "changeSchedule", "График обновлен: ${all[newIdx].label} для workerNumber=$workerKey")

    // -- ВОТ ЭТА СТРОКА ДОЛЖНА БЫТЬ! --
    Globals.staffEditState[chatId] = StaffEditState(workerKey = workerKey, activeField = "schedule")

    GlobalScope.launch {
        DebugLogger.log(1, "Main.kt", "changeSchedule", "Вызов обновления клавиатуры после смены графика для chatId=$chatId")
        updateKeyboard(chatId, bot, activeField = "schedule")
    }
}

fun setPermission(chatId: Long, bot: Bot, permissionField: String, value: Boolean, workerNumber: Int) {
    DebugLogger.log(1, "Main.kt", "setPermission", "Вход в setPermission для workerNumber=$workerNumber, permissionField=$permissionField, value=$value")
    val worker = Globals.workers[workerNumber] ?: run {
        DebugLogger.log(1, "Main.kt", "setPermission", "Работник workerNumber=$workerNumber не найден")
        return
    }
    val newWorker = when (permissionField) {
        "permission1" -> worker.copy(permission1 = value)
        else -> {
            DebugLogger.log(1, "Main.kt", "setPermission", "Неизвестное поле полномочий: $permissionField")
            worker
        }
    }
    Globals.workers[workerNumber] = newWorker
    DebugLogger.log(1, "Main.kt", "setPermission", "Полномочие $permissionField для workerNumber=$workerNumber установлено в $value")

    // ГЛАВНОЕ!
    Globals.staffEditState[chatId] = StaffEditState(workerKey = workerNumber, activeField = permissionField)

    GlobalScope.launch {
        DebugLogger.log(1, "Main.kt", "setPermission", "Вызов обновления клавиатуры после изменения полномочий для chatId=$chatId")
        updateKeyboard(chatId, bot, activeField = permissionField)
    }
}

fun showWorkerEditMenu(chatId: Long, number: Int, backCallback: String, activeField: String? = null) {
    DebugLogger.log(1, "Main.kt", "showWorkerEditMenu", "Вход в showWorkerEditMenu для workerNumber=$number, backCallback=$backCallback, activeField=$activeField")
    GlobalScope.launch {
        val workers = Globals.workers.values.sortedBy { it.number }
        val index = workers.indexOfFirst { it.number == number }
        if (index == -1) {
            DebugLogger.log(1, "Main.kt", "showWorkerEditMenu", "Работник с number=$number не найден в списке workers")
            return@launch
        }
        val worker = workers[index]
        DebugLogger.log(1, "Main.kt", "showWorkerEditMenu", "Формирование меню редактирования для workerNumber=${worker.number}")
        TelegramMessageService.updateOrSendMessage(
            chatId = chatId,
            text = """Сотрудник "${worker.name}" с номером ${worker.number}.
Выберите пункт меню, чтобы добавить или изменить информацию:""",
            replyMarkup = Keyboards.generalKeyboardHandleAddToHand_Two(
                worker = worker,
                activeField = activeField,
                backCallback = backCallback,
                workers = workers,
                currentIndex = index
            )
        )
        DebugLogger.log(1, "Main.kt", "showWorkerEditMenu", "Меню редактирования отправлено для chatId=$chatId, workerNumber=${worker.number}")
    }
}

fun toggleActiveField(chatId: Long, workerNumber: Int, field: String): String? {
    val prevState = Globals.staffEditState[chatId]
    val isSame = prevState?.workerKey == workerNumber && prevState.activeField == field
    val nextActiveField = if (isSame) null else field
    Globals.staffEditState[chatId] = StaffEditState(workerKey = workerNumber, activeField = nextActiveField)
    return nextActiveField
}

fun printCellA1() {
    val file = File("1.xlsx")
    val workbook = WorkbookFactory.create(file.inputStream())
    val sheet = workbook.getSheetAt(0) // Первый лист
    val row = sheet.getRow(0)          // Первая строка (нумерация с 0)
    val cell = row.getCell(0)          // Первая ячейка (A1)
    DebugLogger.log(1, "Main.kt", "printCellA1", "$cell")
    DebugLogger.log(1, "Main.kt", "printCellA1", "Маша \\n Таня \\n Вася")
    val value = cell?.toString() ?: "Пусто"

    DebugLogger.log(1, "Main.kt", "printCellA1", "$value")

    workbook.close()
}
