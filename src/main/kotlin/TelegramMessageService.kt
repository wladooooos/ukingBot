package com.github.kotlintelegrambot.dispatcher

import com.github.kotlintelegrambot.Bot
import com.github.kotlintelegrambot.config.Config
import com.github.kotlintelegrambot.entities.ChatId
import com.github.kotlintelegrambot.entities.InlineKeyboardMarkup
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.*
import org.json.JSONObject
import org.slf4j.LoggerFactory
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object TelegramMessageService {

    // Глобальный клиент OkHttp, переиспользуемый во всех вызовах
    val okHttpClient = OkHttpClient()

    // Функция удаления сообщения
    fun deleteMessage(chatId: Long, messageId: Long, bot: Bot) {
        DebugLogger.log(7, "TelegramMessageService.kt", "deleteMessage", "Удаление сообщения [TelegramMessageService.kt] {deleteMessage}")
        bot.deleteMessage(
            chatId = ChatId.fromId(chatId),
            messageId = messageId
        )
    }

    // suspend-функция для редактирования сообщения через Telegram API с использованием OkHttp
    suspend fun editMessageTextViaHttpSuspend(
        chatId: Long,
        messageId: Long,
        text: String,
        replyMarkupJson: String? = null,
        parseMode: String? = null
    ): String = suspendCancellableCoroutine { cont ->
        DebugLogger.log(7, "TelegramMessageService.kt", "editMessageTextViaHttpSuspend", "Редактирование текста сообщения через HTTP [TelegramMessageService.kt] {editMessageTextViaHttpSuspend}")
        val botToken = Config.BOT_TOKEN
        val url = "https://api.telegram.org/bot$botToken/editMessageText"
        DebugLogger.log(7, "TelegramMessageService.kt", "editMessageTextViaHttpSuspend", "editMessageTextViaHttpSuspend: наличие parse_mode: $parseMode")

        val formBodyBuilder = FormBody.Builder()
            .add("chat_id", chatId.toString())
            .add("message_id", messageId.toString())
            .add("text", text)
//            .add("parse_mode", "MarkdownV2")

        if (replyMarkupJson != null) {
            formBodyBuilder.add("reply_markup", replyMarkupJson)
        }
//        if (parseMode != null) {
//            formBodyBuilder.add("parse_mode", "MarkdownV2")
//        }
        val requestBody = formBodyBuilder.build()

        if (requestBody is FormBody) {
            for (i in 0 until requestBody.size) {
                DebugLogger.log(7, "TelegramMessageService.kt", "editMessageTextViaHttpSuspend", "TelegramMessageService editMessageTextViaHttpSuspend: ${requestBody.name(i)} = ${requestBody.value(i)}")
            }
        }

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()
        DebugLogger.log(7, "TelegramMessageService.kt", "editMessageTextViaHttpSuspend", "editMessageTextViaHttpSuspend: Отправляем запрос к $url для chatId=$chatId, messageId=$messageId")

        okHttpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                DebugLogger.log(7, "TelegramMessageService.kt", "editMessageTextViaHttpSuspend", "Ошибка запроса: ${e.message}")
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    val responseText = response.body?.string() ?: ""
                    DebugLogger.log(7, "TelegramMessageService.kt", "onResponse", "editMessageTextViaHttpSuspend: Получен ответ: $responseText")
                    if (cont.isActive) cont.resume(responseText)
                } catch (ex: Exception) {
                    DebugLogger.log(7, "TelegramMessageService.kt", "onResponse", "editMessageTextViaHttpSuspend: Ошибка обработки ответа: ${ex.message}")
                    if (cont.isActive) cont.resumeWithException(ex)
                }
            }
        })
    }

    // suspend-функция для отправки нового сообщения через Telegram API с использованием OkHttp
    suspend fun sendMessageViaHttpSuspend(
        chatId: Long,
        text: String,
        replyMarkupJson: String? = null,
        parseMode: String? = null
    ): String = suspendCancellableCoroutine { cont ->
        DebugLogger.log(7, "TelegramMessageService.kt", "sendMessageViaHttpSuspend", "Отправка нового сообщения через HTTP [TelegramMessageService.kt] {sendMessageViaHttpSuspend}")
        val botToken = Config.BOT_TOKEN
        val url = "https://api.telegram.org/bot$botToken/sendMessage"
        val formBodyBuilder = FormBody.Builder()
            .add("chat_id", chatId.toString())
            .add("text", text)
        if (replyMarkupJson != null) {
            formBodyBuilder.add("reply_markup", replyMarkupJson)
        }
//        if (parseMode != null) {
//            formBodyBuilder.add("parse_mode", "MarkdownV2")
//        }
        val requestBody = formBodyBuilder.build()

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        DebugLogger.log(7, "TelegramMessageService.kt", "sendMessageViaHttpSuspend", "sendMessageViaHttpSuspend: Отправляем запрос к $url для chatId=$chatId с текстом: $text")

        okHttpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                DebugLogger.log(7, "TelegramMessageService.kt", "sendMessageViaHttpSuspend", "sendMessageViaHttpSuspend: Ошибка запроса: ${e.message}")
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    val responseText = response.body?.string() ?: ""
                    DebugLogger.log(7, "TelegramMessageService.kt", "onResponse", "sendMessageViaHttpSuspend: Получен ответ: $responseText")
                    if (cont.isActive) cont.resume(responseText)
                } catch (ex: Exception) {
                    DebugLogger.log(7, "TelegramMessageService.kt", "onResponse", "sendMessageViaHttpSuspend: Ошибка обработки ответа: ${ex.message}")
                    if (cont.isActive) cont.resumeWithException(ex)
                }
            }
        })
    }

    suspend fun updateOrSendMessage(
        chatId: Long,
        text: String,
        replyMarkup: InlineKeyboardMarkup? = null,
        parseMode: String? = null
    ) {
        DebugLogger.log(7, "TelegramMessageService.kt", "updateOrSendMessage", "Обновление или отправка сообщения [TelegramMessageService.kt] {updateOrSendMessage}")
        val updatedText = text + "\u200B"
        val replyMarkupJson = replyMarkup?.toString()
        val currentMessageId = Globals.userMainMessageId[chatId]
        if (currentMessageId != null) {
            DebugLogger.log(7, "TelegramMessageService.kt", "updateOrSendMessage", "updateOrSendMessage: Найден сохранённый message_id = $currentMessageId")
            try {
                val response = editMessageTextViaHttpSuspend(chatId, currentMessageId.toLong(), updatedText, replyMarkupJson, parseMode)
                DebugLogger.log(7, "TelegramMessageService.kt", "updateOrSendMessage", "updateOrSendMessage: Редактирование прошло, ответ: $response")
                val json = JSONObject(response)
                if (!json.getBoolean("ok")) {
                    DebugLogger.log(7, "TelegramMessageService.kt", "updateOrSendMessage", "updateOrSendMessage: Ответ от Telegram не успешен, отправляем новое сообщение.")
                    Globals.userMainMessageId.remove(chatId)
                } else {
                    return
                }
            } catch (e: Exception) {
                DebugLogger.log(7, "TelegramMessageService.kt", "updateOrSendMessage", "updateOrSendMessage: Ошибка редактирования сообщения: ${e.message}")
                DebugLogger.log(7, "TelegramMessageService.kt", "updateOrSendMessage", "updateOrSendMessage: Переходим к отправке нового сообщения.")
            }
        } else {
            DebugLogger.log(7, "TelegramMessageService.kt", "updateOrSendMessage", "updateOrSendMessage: Сохранённого message_id не найдено, отправляем новое сообщение.")
        }
        val newResponse = sendMessageViaHttpSuspend(chatId, text, replyMarkupJson, parseMode)
        DebugLogger.log(7, "TelegramMessageService.kt", "updateOrSendMessage", "updateOrSendMessage: Ответ нового сообщения: $newResponse")
        val newJson = JSONObject(newResponse)
        if (!newJson.getBoolean("ok")) {
            throw Exception("Не удалось отправить новое сообщение, ответ: $newResponse")
        }
        val newMessageId = newJson.getJSONObject("result").getInt("message_id")
        Globals.userMainMessageId[chatId] = newMessageId
        DebugLogger.log(7, "TelegramMessageService.kt", "updateOrSendMessage", "updateOrSendMessage: Новое сообщение отправлено, сохранён message_id = $newMessageId")
    }

    fun updateOrSendMessageAsync(
        chatId: Long,
        text: String,
        replyMarkup: InlineKeyboardMarkup? = null,
        parseMode: String? = null
    ) {
        DebugLogger.log(7, "TelegramMessageService.kt", "updateOrSendMessageAsync", "Асинхронное обновление или отправка сообщения [TelegramMessageService.kt] {updateOrSendMessageAsync}")
        BotScope.scope.launch {
            try {
                updateOrSendMessage(chatId, text, replyMarkup, parseMode)
            } catch (e: Exception) {
                DebugLogger.log(7, "TelegramMessageService.kt", "updateOrSendMessageAsync", "updateOrSendMessageAsync: Ошибка — ${e.message}")
            }
        }
    }
}
