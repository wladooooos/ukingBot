package com.github.kotlintelegrambot.keyboards

import com.github.kotlintelegrambot.entities.InlineKeyboardMarkup
import com.github.kotlintelegrambot.entities.keyboard.InlineKeyboardButton
import org.slf4j.LoggerFactory

object Keyboards {


    fun startMenu(): InlineKeyboardMarkup {
        DebugLogger.log(6, "Keyboards.kt", "startMenu", "Генерация стартового меню")
        val buttons = listOf(
            listOf(InlineKeyboardButton.CallbackData("Кнопка 1", "verbs1")),
            listOf(InlineKeyboardButton.CallbackData("Глаголы 2", "verbs2")),
            listOf(InlineKeyboardButton.CallbackData("Глаголы 3", "verbs3")),
            listOf(InlineKeyboardButton.CallbackData("Существительные 1", "nouns1")),
            listOf(InlineKeyboardButton.CallbackData("Существительные 2", "nouns2")),
            listOf(InlineKeyboardButton.CallbackData("Существительные 3", "nouns3")),
            listOf(InlineKeyboardButton.CallbackData("Прилагательные 1", "adjective1")),
            listOf(InlineKeyboardButton.CallbackData("Прилагательные 2", "adjective2"))
        )
        return InlineKeyboardMarkup.create(buttons)
    }

    fun generalKeyboards(): InlineKeyboardMarkup {
        DebugLogger.log(6, "Keyboards.kt", "generalKeyboards", "Генерация generalKeyboards")
        val buttons = listOf(
            listOf(InlineKeyboardButton.CallbackData("События", "generalEvents")),
            listOf(InlineKeyboardButton.CallbackData("Персонал", "generalStaff")),
            listOf(InlineKeyboardButton.CallbackData("Клиенты", "generalLeads")),
            listOf(InlineKeyboardButton.CallbackData("Услуги и цены", "generalServices")),
            listOf(InlineKeyboardButton.CallbackData("Мой тариф", "generalTariff")),
            listOf(InlineKeyboardButton.CallbackData("Связь с технической поддержкой", "generalContactSupport")),
        )
        return InlineKeyboardMarkup.create(buttons)
    }


    fun generalKeyboardHandleAddToHand_Two(
        worker: Worker,
        activeField: String? = null,
        backCallback: String = "generalStaff",
        workers: List<Worker>? = null,
        currentIndex: Int? = null
    ): InlineKeyboardMarkup {
        val buttons = mutableListOf<List<InlineKeyboardButton>>()

        // Имя
        buttons += listOf(
            InlineKeyboardButton.CallbackData("Имя: ${worker.name}", "edit_name:${worker.number}")
        )
        if (activeField == "name") {
            buttons.add(listOf(
                InlineKeyboardButton.CallbackData("Сменить имя", "edit_name_change:${worker.number}")
            ))
        }
        // Вид графика
        buttons += listOf(
            InlineKeyboardButton.CallbackData("Вид графика: ${worker.schedule.label}", "edit_schedule:${worker.number}")
        )
        if (activeField == "schedule") {
            buttons += listOf(
                InlineKeyboardButton.CallbackData("⬅", "edit_schedule_prev:${worker.number}"),
                InlineKeyboardButton.CallbackData("➡", "edit_schedule_next:${worker.number}")
            )
        }

        // Начало рабочего дня
        buttons += listOf(
            InlineKeyboardButton.CallbackData("Начало рабочего дня: ${worker.workdayStart}", "edit_workdayStart:${worker.number}")
        )
        if (activeField == "workdayStart") {
            buttons += listOf(
                InlineKeyboardButton.CallbackData("- мин", "workdayStart_minus_min:${worker.number}"),
                InlineKeyboardButton.CallbackData("+ мин", "workdayStart_plus_min:${worker.number}"),
                InlineKeyboardButton.CallbackData("- ч.", "workdayStart_minus_hour:${worker.number}"),
                InlineKeyboardButton.CallbackData("+ ч.", "workdayStart_plus_hour:${worker.number}")
            )
        }

        // Конец рабочего дня
        buttons += listOf(
            InlineKeyboardButton.CallbackData("Конец рабочего дня: ${worker.workdayEnd}", "edit_workdayEnd:${worker.number}")
        )
        if (activeField == "workdayEnd") {
            buttons += listOf(
                InlineKeyboardButton.CallbackData("- мин", "workdayEnd_minus_min:${worker.number}"),
                InlineKeyboardButton.CallbackData("+ мин", "workdayEnd_plus_min:${worker.number}"),
                InlineKeyboardButton.CallbackData("- ч.", "workdayEnd_minus_hour:${worker.number}"),
                InlineKeyboardButton.CallbackData("+ ч.", "workdayEnd_plus_hour:${worker.number}")

            )
        }

        // Начало обеда
        buttons += listOf(
            InlineKeyboardButton.CallbackData("Начало обеда: ${worker.lunchStart}", "edit_lunchStart:${worker.number}")
        )
        if (activeField == "lunchStart") {
            buttons += listOf(
                InlineKeyboardButton.CallbackData("- мин", "lunchStart_minus_min:${worker.number}"),
                InlineKeyboardButton.CallbackData("+ мин", "lunchStart_plus_min:${worker.number}"),
                InlineKeyboardButton.CallbackData("- ч.", "lunchStart_minus_hour:${worker.number}"),
                InlineKeyboardButton.CallbackData("+ ч.", "lunchStart_plus_hour:${worker.number}")
            )
        }

        // Конец обеда
        buttons += listOf(
            InlineKeyboardButton.CallbackData("Конец обеда: ${worker.lunchEnd}", "edit_lunchEnd:${worker.number}")
        )
        if (activeField == "lunchEnd") {
            buttons += listOf(
                InlineKeyboardButton.CallbackData("- мин", "lunchEnd_minus_min:${worker.number}"),
                InlineKeyboardButton.CallbackData("+ мин", "lunchEnd_plus_min:${worker.number}"),
                InlineKeyboardButton.CallbackData("- ч.", "lunchEnd_minus_hour:${worker.number}"),
                InlineKeyboardButton.CallbackData("+ ч.", "lunchEnd_plus_hour:${worker.number}")
            )
        }

        // Время выполнения заказа
        buttons += listOf(
            InlineKeyboardButton.CallbackData("Время выполнения заказа: ${worker.orderDuration}", "edit_orderDuration:${worker.number}")
        )
        if (activeField == "orderDuration") {
            buttons += listOf(
                InlineKeyboardButton.CallbackData("- мин", "orderDuration_minus_min:${worker.number}"),
                InlineKeyboardButton.CallbackData("+ мин", "orderDuration_plus_min:${worker.number}"),
                InlineKeyboardButton.CallbackData("- ч.", "orderDuration_minus_hour:${worker.number}"),
                InlineKeyboardButton.CallbackData("+ ч.", "orderDuration_plus_hour:${worker.number}"),
            )
        }

        // Остальные поля (номер телефона, стаж...)
        val phoneLabel = if (worker.phoneNumber.isNullOrBlank()) "отсутствует" else worker.phoneNumber
        buttons += listOf(
            InlineKeyboardButton.CallbackData("Номер телефона: $phoneLabel", "edit_phone:${worker.number}")
        )
        if (activeField == "phone") {
            buttons += listOf(
                InlineKeyboardButton.CallbackData("Сменить номер", "edit_phone_change:${worker.number}")
            )
            buttons += listOf(
                InlineKeyboardButton.CallbackData("Отправить сообщением для копирования", "send_phone_msg:${worker.number}")
            )
        }
//        buttons += listOf(
//            InlineKeyboardButton.CallbackData("Стаж: ${worker.experience ?: 0}", "edit_experience:${worker.number}")
//        )
        // Полномочия — по одному полю, с подменю для разрешить/запретить
        buttons += listOf(
            InlineKeyboardButton.CallbackData("Полномочие 1: ${if (worker.permission1) "разрешено" else "запрещено"}", "edit_permission1:${worker.number}")
        )
        if (activeField == "permission1") {
            buttons += listOf(
                InlineKeyboardButton.CallbackData("Разрешить", "permission1_allow:${worker.number}"),
                InlineKeyboardButton.CallbackData("Запретить", "permission1_deny:${worker.number}")
            )
        }
        // --- Навигация, если список работников и индекс переданы ---
        if (workers != null && currentIndex != null) {
            val navButtons = mutableListOf<InlineKeyboardButton>()
            val activeSuffix = if (activeField != null) ":$activeField" else ""
            if (currentIndex > 0) {
                navButtons += InlineKeyboardButton.CallbackData(
                    "⬅️◀️ Предыдущий",
                    "editWorker:${workers[currentIndex - 1].number}$activeSuffix"
                )
            }
            if (currentIndex < workers.size - 1) {
                navButtons += InlineKeyboardButton.CallbackData(
                    "Следующий ▶️➡️",
                    "editWorker:${workers[currentIndex + 1].number}$activeSuffix"
                )
            }
            if (navButtons.isNotEmpty()) buttons += listOf(navButtons)
        }


// --- Кнопка назад ---
        buttons += listOf(
            InlineKeyboardButton.CallbackData("⬅️ Назад", backCallback)
        )

        return InlineKeyboardMarkup.create(buttons)
    }
}
