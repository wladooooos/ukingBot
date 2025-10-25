import com.github.kotlintelegrambot.Bot
import com.github.kotlintelegrambot.dispatcher.TelegramMessageService
import com.github.kotlintelegrambot.entities.InlineKeyboardMarkup
import com.github.kotlintelegrambot.entities.keyboard.InlineKeyboardButton
import com.github.kotlintelegrambot.keyboards.Keyboards
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory


object GeneralStaff {

    fun callGeneralKeyboardsStaff(chatId: Long, bot: Bot) {
        DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "callGeneralKeyboardsStaff", "Вызов меню персонала для chatId=$chatId")
        GlobalScope.launch {
            DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "callGeneralKeyboardsStaff", "Отправка сообщения 'Персонал' для chatId=$chatId")
            TelegramMessageService.updateOrSendMessage(
                chatId = chatId,
                text = "Персонал",
                replyMarkup = generalKeyboardsStaff()
            )
        }
    }

    fun callGeneralKeyboardAddStaff(chatId: Long, bot: Bot) {
        DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "callGeneralKeyboardAddStaff", "Вызов меню добавления сотрудника для chatId=$chatId")
        GlobalScope.launch {
            DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "callGeneralKeyboardAddStaff", "Отправка сообщения 'Добавить сотрудника' для chatId=$chatId")
            TelegramMessageService.updateOrSendMessage(
                chatId = chatId,
                text = """Добавить сотрудника
                |Если у вас есть возможность переслать ссылку новому рабочему - выберите "Добавить через ссылку".
                |Если такой возможности нет - нажмите кнопку "Добавить вручную"
            """.trimMargin(),
                replyMarkup = generalKeyboardAddStaff()
            )
        }
    }

    fun generalKeyboardsStaff(): InlineKeyboardMarkup {
        DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "generalKeyboardsStaff", "Генерация меню сотрудников")

        val staffButtons = Globals.workers.values
            .filter { !it.isFired }
            .sortedBy { it.number }
            .map { worker ->
                DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "generalKeyboardsStaff", "Добавление кнопки сотрудника: ${worker.number}. ${worker.name}")
                listOf(
                    InlineKeyboardButton.CallbackData(
                        "${worker.number}. ${worker.name}",
                        "generalStaffInfo:${worker.number}"
                    )
                )
            }

        val manageButtons = listOf(
            listOf(InlineKeyboardButton.CallbackData("Добавить сотрудника", "generalAddStaff")),
            listOf(InlineKeyboardButton.CallbackData("Уволить сотрудника", "generalKillStaff")),
            listOf(InlineKeyboardButton.CallbackData("Назад", "generalMenu"))
        )

        DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "generalKeyboardsStaff", "Кнопки управления персоналом добавлены")

        val buttons = staffButtons + manageButtons

        DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "generalKeyboardsStaff", "Меню сотрудников собрано и возвращается")
        return InlineKeyboardMarkup.create(buttons)
    }

    fun generalKeyboardAddStaff(): InlineKeyboardMarkup {
        DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "generalKeyboardAddStaff", "Генерация клавиатуры добавления сотрудника")
        val buttons = listOf(
            listOf(InlineKeyboardButton.CallbackData("Добавить через ссылку", "generalAddToURL")),
            listOf(InlineKeyboardButton.CallbackData("Добавить вручную", "generalAddToHand")),
            listOf(InlineKeyboardButton.CallbackData("Назад", "generalStaff"))
        )
        DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "generalKeyboardAddStaff", "Клавиатура добавления сотрудника сгенерирована")
        return InlineKeyboardMarkup.create(buttons)
    }

    fun generalHandleAddToURL(chatId: Long, bot: Bot) {
        DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "generalHandleAddToURL", "Генерация токена для нового сотрудника")
        val token = TokenManager.generateToken()
        val botUsername = "Project0007_bot" // не забудь заменить на актуальное имя своего бота!
        val link = "https://t.me/$botUsername?start=$token"
        DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "generalHandleAddToURL", "Сгенерирована ссылка для регистрации: $link")

        GlobalScope.launch {
            DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "generalHandleAddToURL", "Отправка ссылки для регистрации сотрудника в чат chatId=$chatId")
            TelegramMessageService.updateOrSendMessage(
                chatId = chatId,
                text = "Ссылка для регистрации сотрудника:\n$link\n\nПередайте её новому работнику — он появится в системе после перехода по ссылке.",
                replyMarkup = InlineKeyboardMarkup.create(
                    listOf(
                        listOf(
                            InlineKeyboardButton.CallbackData("Назад", "generalAddStaff")
                        )
                    )
                )
            )
        }
    }

    fun generalCallHandleAddToHand(chatId: Long, bot: Bot) {
        DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "generalCallHandleAddToHand", "Запрос ручного ввода имени сотрудника в чат chatId=$chatId")
        GlobalScope.launch {
            DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "generalCallHandleAddToHand", "Отправка сообщения для ручного добавления сотрудника в чат chatId=$chatId")
            TelegramMessageService.updateOrSendMessage(
                chatId = chatId,
                text = "Введите имя, фамилию, имя и фамилию или ник рабочего.",
                replyMarkup = generalKeyboardHandleAddToHand()
            )
        }
        // Здесь нет обработки ответа! Её надо добавить в callback/text handler в Main.kt
    }

    fun generalKeyboardHandleAddToHand(): InlineKeyboardMarkup {
        DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "generalKeyboardHandleAddToHand", "Генерация клавиатуры для ручного добавления сотрудника")
        val buttons = listOf(
            listOf(InlineKeyboardButton.CallbackData("Назад", "generalAddStaff"))
        )
        DebugLogger.log(5, "callGeneralKeyboardsStaff.kt", "generalKeyboardHandleAddToHand", "Клавиатура для ручного добавления сотрудника сгенерирована")
        return InlineKeyboardMarkup.create(buttons)
    }
}