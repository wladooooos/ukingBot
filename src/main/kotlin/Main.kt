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
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap


val tokenToUserId = ConcurrentHashMap<String, Long>()
private val logger = LoggerFactory.getLogger("Main")

fun main() {

    val adminsWaitingForManualWorker = mutableSetOf<Long>()
    FileInitializer.initAllFiles()
    FileInitializer.loadWorkersFromCore("core.xlsx")
    FileInitializer.loadClientsFromLeads("leads.xlsx")
    FileInitializer.loadBanListFromExcel("blacklist.xlsx")
    FileInitializer.loadBroadcastsFromExcel("broadcasts.xlsx")
    logger.info("Инициализация бота [main] {main}")
    val bot = bot {
        token = Config.BOT_TOKEN
        dispatch {

            callbackQuery {
                logger.info("Вход в обработчик callback-запросов [Main.kt] {callbackQuery}")
                val chatId = callbackQuery.message?.chat?.id
                if (chatId == null) {
                    logger.error("Ошибка! chatId не найден [Main.kt] {callbackQuery}")
                    return@callbackQuery
                }
                val data = callbackQuery.data
                if (data == null) {
                    logger.error("Ошибка! callbackQuery.data не найден [Main.kt] {callbackQuery}")
                    return@callbackQuery
                }
                logger.info("\n\n!!!!!!!!!!!!!!!  $data  !!!!!!!!!!!!!!!")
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
                        println("===> [DEBUG] В waitingForFieldInput теперь: chatId=$chatId, value=${Globals.waitingForFieldInput[chatId]}")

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
                        println("===> [DEBUG] В waitingForFieldInput теперь: chatId=$chatId, value=${Globals.waitingForFieldInput[chatId]}")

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
                        println("Пользователь $chatId перешёл по токену $token")
                        println("Информация о пользователе: chatId=$chatId, username=${message.from?.username}, name=${message.from?.firstName}")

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
                println("===> [DEBUG] waitingForFieldInput для chatId ${message.chat.id}: $editState")
                if (editState != null) {
                    val (workerNumber, field) = editState
                    println("===> [DEBUG] Извлечено из editState: workerNumber=$workerNumber, field=$field")

                    if (field == "name") {
                        val worker = Globals.workers[workerNumber]
                        println("===> [DEBUG] Текущий worker: $worker")

                        if (worker != null && !message.text.isNullOrBlank()) {
                            val newName = message.text!!.trim()
                            println("===> [DEBUG] Новый текст имени: $newName")
                            Globals.workers[workerNumber] = worker.copy(name = newName)
                            println("===> [DEBUG] worker после обновления: ${Globals.workers[workerNumber]}")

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
                            println("===> [DEBUG] Вызван updateOrSendMessage для workerNumber $workerNumber")
                        } else {
                            println("===> [DEBUG] worker == null или текст пустой: worker=$worker, text=${message.text}")
                        }

                        // Удаляем сообщение пользователя
                        try {
                            bot.deleteMessage(
                                chatId = ChatId.fromId(message.chat.id),
                                messageId = message.messageId
                            )
                            println("===> [DEBUG] Удалено пользовательское сообщение, messageId=${message.messageId}")
                        } catch (e: Exception) {
                            println("===> [DEBUG] Ошибка при удалении сообщения: ${e.message}")
                        }

                        Globals.waitingForFieldInput.remove(message.chat.id)
                        println("===> [DEBUG] waitingForFieldInput очищен для chatId ${message.chat.id}")
                    } else {
                        println("===> [DEBUG] Не совпало поле: field=$field")
                    }
                } else {
                    println("===> [DEBUG] editState == null для chatId ${message.chat.id}")
                }

            }
        }
    }
    bot.startPolling()
}

private fun commandGeneral(chatId: Long, bot: Bot) {
    logger.info("Вход в обработчик команды /start [Main.kt] {commandStart}")
    GlobalScope.launch {
        TelegramMessageService.updateOrSendMessage(
            chatId = chatId,
            text = "Выберите пункт меню",
            replyMarkup = Keyboards.generalKeyboards()
        )
    }
}

private fun callMenu(chatId: Long, bot: Bot) {
    logger.info("Отправка главного меню [Main.kt] {callMenu}")
    GlobalScope.launch {
        TelegramMessageService.updateOrSendMessage(
            chatId = chatId,
            text = "Выберите блок для работы:",
            replyMarkup = Keyboards.startMenu()
        )
    }
}

fun consol() {
    println("======= СПИСОК ВСЕХ РАБОТНИКОВ =======")
    if (Globals.workers.isEmpty()) {
        println("Работников нет!")
    } else {
        Globals.workers.values.forEach { worker ->
            println(worker)
        }
    }
    println("======= КОНЕЦ СПИСКА РАБОТНИКОВ =======\n")

    println("======= СПИСОК ВСЕХ КЛИЕНТОВ =======")
    if (Globals.clients.isEmpty()) {
        println("Клиентов нет!")
    } else {
        Globals.clients.values.forEach { client ->
            println(client)
        }
    }
    println("======= КОНЕЦ СПИСКА КЛИЕНТОВ =======\n")

    println("======= СПИСОК ВСЕХ УСЛУГ =======")
    if (Globals.services.isEmpty()) {
        println("Услуг нет!")
    } else {
        Globals.services.values.forEach { service ->
            println(service)
        }
    }
    println("======= КОНЕЦ СПИСКА УСЛУГ =======\n")

    println("======= СПИСОК ВСЕХ В БАНЕ =======")
    if (Globals.ban.isEmpty()) {
        println("Бан-лист пуст!")
    } else {
        Globals.ban.forEach { (id, name) ->
            println("ID: $id | Имя: $name")
        }
    }
    println("======= КОНЕЦ СПИСКА БАНА =======\n")

    println("======= СПИСОК ВСЕХ РАССЫЛОК =======")
    if (Globals.spam.isEmpty()) {
        println("Рассылок нет!")
    } else {
        Globals.spam.forEach { (id, map) ->
            println("ID: $id | $map")
        }
    }
    println("======= КОНЕЦ СПИСКА РАССЫЛОК =======\n")
    // Если нужно добавить что-то ещё из Globals — добавь сюда аналогично!
}

suspend fun updateKeyboard(chatId: Long, bot: Bot, activeField: String? = null) {
    logger.info("Вход в функцию обновления клавиатуры [Main.kt] {updateKeyboard} для chatId=$chatId, activeField=$activeField")

    val state = Globals.staffEditState[chatId]
    if (state == null) {
        logger.warn("Состояние staffEditState для chatId=$chatId не найдено [Main.kt] {updateKeyboard}")
        return
    }

    val worker = Globals.workers[state.workerKey]
    if (worker == null) {
        logger.warn("Работник с key=${state.workerKey} не найден в Globals.workers [Main.kt] {updateKeyboard}")
        return
    }

    val allWorkers = Globals.workers.values.sortedBy { it.number }
    val workerIndex = allWorkers.indexOfFirst { it.number == worker.number }

    logger.info("Формирование клавиатуры редактирования для работника #${worker.number} [Main.kt] {updateKeyboard}")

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

    logger.info("Клавиатура успешно отправлена [Main.kt] {updateKeyboard} для chatId=$chatId, workerKey=${state.workerKey}")
}

fun addTimeToString(timeStr: String, hours: Int = 0, minutes: Int = 0): String {
    logger.info("Вход в функцию изменения времени [Main.kt] {addTimeToString}: timeStr=$timeStr, hours=$hours, minutes=$minutes")

    val parts = timeStr.split(":")
    var hour = parts.getOrNull(0)?.toIntOrNull() ?: 0
    var min = parts.getOrNull(1)?.toIntOrNull() ?: 0

    logger.info("Исходное время: hour=$hour, min=$min [Main.kt] {addTimeToString}")

    if (hours != 0) {
        hour = (hour + hours + 24) % 24
        logger.info("Часы изменены: hour=$hour [Main.kt] {addTimeToString}")
    }
    if (minutes != 0) {
        min += minutes
        if (min >= 60) min = 0
        if (min < 0) min = 55
        logger.info("Минуты изменены: min=$min [Main.kt] {addTimeToString}")
    }

    val result = "%02d:%02d".format(hour, min)
    logger.info("Результирующее время: $result [Main.kt] {addTimeToString}")
    return result
}

fun editTimeField(field: String, chatId: Long, bot: Bot, hours: Int = 0, minutes: Int = 0, workerNumber: Int) {
    logger.info("Изменение времени [$field] для workerNumber=$workerNumber [Main.kt] {editTimeField}")
    val worker = Globals.workers[workerNumber] ?: run {
        logger.warn("Работник workerNumber=$workerNumber не найден [Main.kt] {editTimeField}")
        return
    }
    val newTime = when (field) {
        "workdayStart" -> addTimeToString(worker.workdayStart, hours, minutes)
        "workdayEnd" -> addTimeToString(worker.workdayEnd, hours, minutes)
        "lunchStart" -> addTimeToString(worker.lunchStart, hours, minutes)
        "lunchEnd" -> addTimeToString(worker.lunchEnd, hours, minutes)
        else -> {
            logger.warn("Некорректное поле для изменения времени: $field [Main.kt] {editTimeField}")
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
    logger.info("Время успешно изменено: $field = $newTime для workerNumber=$workerNumber [Main.kt] {editTimeField}")

    Globals.staffEditState[chatId] = StaffEditState(workerKey = workerNumber, activeField = field)
    logger.info("Состояние staffEditState обновлено: workerKey=$workerNumber, activeField=$field [Main.kt] {editTimeField}")

    GlobalScope.launch {
        logger.info("Вызов обновления клавиатуры для chatId=$chatId, activeField=$field [Main.kt] {editTimeField}")
        updateKeyboard(chatId, bot, activeField = field)
    }
}

fun editOrderDuration(chatId: Long, bot: Bot, hours: Int = 0, minutes: Int = 0, workerNumber: Int) {
    logger.info("Изменение времени выполнения заказа для workerNumber=$workerNumber [Main.kt] {editOrderDuration}")
    val workerKey = workerNumber
    val worker = Globals.workers[workerKey] ?: run {
        logger.warn("Работник workerNumber=$workerKey не найден [Main.kt] {editOrderDuration}")
        return
    }
    val newDuration = addTimeToString(worker.orderDuration, hours = hours, minutes = minutes)
    Globals.workers[workerKey] = worker.copy(orderDuration = newDuration)
    logger.info("Время выполнения заказа обновлено: $newDuration для workerNumber=$workerKey [Main.kt] {editOrderDuration}")

    // ВОТ ЭТО ГЛАВНОЕ!!!
    Globals.staffEditState[chatId] = StaffEditState(workerKey = workerKey, activeField = "orderDuration")
    GlobalScope.launch {
        logger.info("Вызов обновления клавиатуры после изменения времени выполнения заказа для chatId=$chatId [Main.kt] {editOrderDuration}")
        updateKeyboard(chatId, bot, activeField = "orderDuration")
    }
}

fun changeSchedule(chatId: Long, bot: Bot, direction: Int, workerNumber: Int) {
    logger.info("Изменение графика для workerNumber=$workerNumber, direction=$direction [Main.kt] {changeSchedule}")
    val workerKey = workerNumber
    val worker = Globals.workers[workerKey] ?: run {
        logger.warn("Работник workerNumber=$workerKey не найден [Main.kt] {changeSchedule}")
        return
    }
    val all = ScheduleType.values()
    val idx = all.indexOf(worker.schedule)
    val newIdx = (idx + direction + all.size) % all.size
    Globals.workers[workerKey] = worker.copy(schedule = all[newIdx])
    logger.info("График обновлен: ${all[newIdx].label} для workerNumber=$workerKey [Main.kt] {changeSchedule}")

    // -- ВОТ ЭТА СТРОКА ДОЛЖНА БЫТЬ! --
    Globals.staffEditState[chatId] = StaffEditState(workerKey = workerKey, activeField = "schedule")

    GlobalScope.launch {
        logger.info("Вызов обновления клавиатуры после смены графика для chatId=$chatId [Main.kt] {changeSchedule}")
        updateKeyboard(chatId, bot, activeField = "schedule")
    }
}

fun setPermission(chatId: Long, bot: Bot, permissionField: String, value: Boolean, workerNumber: Int) {
    logger.info("Вход в setPermission [Main.kt] {setPermission} для workerNumber=$workerNumber, permissionField=$permissionField, value=$value")
    val worker = Globals.workers[workerNumber] ?: run {
        logger.warn("Работник workerNumber=$workerNumber не найден [Main.kt] {setPermission}")
        return
    }
    val newWorker = when (permissionField) {
        "permission1" -> worker.copy(permission1 = value)
        else -> {
            logger.warn("Неизвестное поле полномочий: $permissionField [Main.kt] {setPermission}")
            worker
        }
    }
    Globals.workers[workerNumber] = newWorker
    logger.info("Полномочие $permissionField для workerNumber=$workerNumber установлено в $value [Main.kt] {setPermission}")

    // ГЛАВНОЕ!
    Globals.staffEditState[chatId] = StaffEditState(workerKey = workerNumber, activeField = permissionField)

    GlobalScope.launch {
        logger.info("Вызов обновления клавиатуры после изменения полномочий для chatId=$chatId [Main.kt] {setPermission}")
        updateKeyboard(chatId, bot, activeField = permissionField)
    }
}

fun showWorkerEditMenu(chatId: Long, number: Int, backCallback: String, activeField: String? = null) {
    logger.info("Вход в showWorkerEditMenu [Main.kt] {showWorkerEditMenu} для workerNumber=$number, backCallback=$backCallback, activeField=$activeField")
    GlobalScope.launch {
        val workers = Globals.workers.values.sortedBy { it.number }
        val index = workers.indexOfFirst { it.number == number }
        if (index == -1) {
            logger.warn("Работник с number=$number не найден в списке workers [Main.kt] {showWorkerEditMenu}")
            return@launch
        }
        val worker = workers[index]
        logger.info("Формирование меню редактирования для workerNumber=${worker.number} [Main.kt] {showWorkerEditMenu}")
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
        logger.info("Меню редактирования отправлено для chatId=$chatId, workerNumber=${worker.number} [Main.kt] {showWorkerEditMenu}")
    }
}

fun toggleActiveField(chatId: Long, workerNumber: Int, field: String): String? {
    val prevState = Globals.staffEditState[chatId]
    val isSame = prevState?.workerKey == workerNumber && prevState.activeField == field
    val nextActiveField = if (isSame) null else field
    Globals.staffEditState[chatId] = StaffEditState(workerKey = workerNumber, activeField = nextActiveField)
    return nextActiveField
}
