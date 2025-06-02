import com.github.kotlintelegrambot.Bot
import com.github.kotlintelegrambot.dispatcher.TelegramMessageService
import com.github.kotlintelegrambot.entities.InlineKeyboardMarkup
import com.github.kotlintelegrambot.entities.keyboard.InlineKeyboardButton
import com.github.kotlintelegrambot.keyboards.Keyboards
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory

private val logger = LoggerFactory.getLogger(Keyboards::class.java)

object GeneralStaff {

    fun callGeneralKeyboardsStaff(chatId: Long, bot: Bot) {
        logger.info("Вызов меню персонала для chatId=$chatId [GeneralStaff.kt] {callGeneralKeyboardsStaff}")
        GlobalScope.launch {
            logger.info("Отправка сообщения 'Персонал' для chatId=$chatId [GeneralStaff.kt] {callGeneralKeyboardsStaff}")
            TelegramMessageService.updateOrSendMessage(
                chatId = chatId,
                text = "Персонал",
                replyMarkup = generalKeyboardsStaff()
            )
        }
    }

    fun callGeneralKeyboardAddStaff(chatId: Long, bot: Bot) {
        logger.info("Вызов меню добавления сотрудника для chatId=$chatId [GeneralStaff.kt] {callGeneralKeyboardAddStaff}")
        GlobalScope.launch {
            logger.info("Отправка сообщения 'Добавить сотрудника' для chatId=$chatId [GeneralStaff.kt] {callGeneralKeyboardAddStaff}")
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
        logger.info("Генерация меню сотрудников [GeneralStaff.kt] {generalKeyboardsStaff}")

        val staffButtons = Globals.workers.values
            .filter { !it.isFired }
            .sortedBy { it.number }
            .map { worker ->
                logger.info("Добавление кнопки сотрудника: ${worker.number}. ${worker.name} [GeneralStaff.kt] {generalKeyboardsStaff}")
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

        logger.info("Кнопки управления персоналом добавлены [GeneralStaff.kt] {generalKeyboardsStaff}")

        val buttons = staffButtons + manageButtons

        logger.info("Меню сотрудников собрано и возвращается [GeneralStaff.kt] {generalKeyboardsStaff}")
        return InlineKeyboardMarkup.create(buttons)
    }

    fun generalKeyboardAddStaff(): InlineKeyboardMarkup {
        logger.info("Генерация клавиатуры добавления сотрудника [GeneralStaff.kt] {generalKeyboardAddStaff}")
        val buttons = listOf(
            listOf(InlineKeyboardButton.CallbackData("Добавить через ссылку", "generalAddToURL")),
            listOf(InlineKeyboardButton.CallbackData("Добавить вручную", "generalAddToHand")),
            listOf(InlineKeyboardButton.CallbackData("Назад", "generalStaff"))
        )
        logger.info("Клавиатура добавления сотрудника сгенерирована [GeneralStaff.kt] {generalKeyboardAddStaff}")
        return InlineKeyboardMarkup.create(buttons)
    }

    fun generalHandleAddToURL(chatId: Long, bot: Bot) {
        logger.info("Генерация токена для нового сотрудника [GeneralStaff.kt] {generalHandleAddToURL}")
        val token = TokenManager.generateToken()
        val botUsername = "Project0007_bot" // не забудь заменить на актуальное имя своего бота!
        val link = "https://t.me/$botUsername?start=$token"
        logger.info("Сгенерирована ссылка для регистрации: $link [GeneralStaff.kt] {generalHandleAddToURL}")

        GlobalScope.launch {
            logger.info("Отправка ссылки для регистрации сотрудника в чат chatId=$chatId [GeneralStaff.kt] {generalHandleAddToURL}")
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
        logger.info("Запрос ручного ввода имени сотрудника в чат chatId=$chatId [GeneralStaff.kt] {generalCallHandleAddToHand}")
        GlobalScope.launch {
            logger.info("Отправка сообщения для ручного добавления сотрудника в чат chatId=$chatId [GeneralStaff.kt] {generalCallHandleAddToHand}")
            TelegramMessageService.updateOrSendMessage(
                chatId = chatId,
                text = "Введите имя, фамилию, имя и фамилию или ник рабочего.",
                replyMarkup = generalKeyboardHandleAddToHand()
            )
        }
        // Здесь нет обработки ответа! Её надо добавить в callback/text handler в Main.kt
    }

    fun generalKeyboardHandleAddToHand(): InlineKeyboardMarkup {
        logger.info("Генерация клавиатуры для ручного добавления сотрудника [GeneralStaff.kt] {generalKeyboardHandleAddToHand}")
        val buttons = listOf(
            listOf(InlineKeyboardButton.CallbackData("Назад", "generalAddStaff"))
        )
        logger.info("Клавиатура для ручного добавления сотрудника сгенерирована [GeneralStaff.kt] {generalKeyboardHandleAddToHand}")
        return InlineKeyboardMarkup.create(buttons)
    }

}