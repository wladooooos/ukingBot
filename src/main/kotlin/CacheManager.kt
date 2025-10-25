package com.github.kotlintelegrambot.dispatcher

import Globals
import ExcelManager
import com.github.kotlintelegrambot.config.Config
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.SupervisorJob
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.Sheet
import org.apache.poi.ss.usermodel.Workbook
import java.io.File
import org.slf4j.LoggerFactory

object CacheManager {
    // Создает корутин-скоп
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun collectAndStoreAllUserProgress() {
        DebugLogger.log(2, "CacheManager.kt", "collectAndStoreAllUserProgress", "Сбор и загрузка прогресса пользователей")
        val file = File(Config.TABLE_FILE)
        if (!file.exists()) {
            DebugLogger.log(2, "CacheManager.kt", "collectAndStoreAllUserProgress", "Файл ${Config.TABLE_FILE} не найден")
            return
        }
        val excelManager = ExcelManager(Config.TABLE_FILE)
        try {
            excelManager.useWorkbook { wb ->
                // Лист "Название листа"
                wb.getSheet("Название листа")?.forEach { row ->
                    val idCell = row.getCell(0)
                    val chatId = when (idCell?.cellType) {
                        CellType.NUMERIC -> idCell.numericCellValue.toLong()
                        CellType.STRING -> idCell.stringCellValue.toLongOrNull()
                        else -> null
                    } ?: return@forEach

                    // Заполняем прогресс блоков в Globals
                    Globals.cellData[chatId] = (1..6).associateWith { idx ->
                        row.getCell(idx)?.numericCellValue?.toInt() ?: 0
                    }
                    Globals.cellData2[chatId] = (7..7).associateWith { idx ->
                        row.getCell(idx)?.numericCellValue?.toInt() ?: 0
                    }
                }
            }
            DebugLogger.log(2, "CacheManager.kt", "collectAndStoreAllUserProgress", "Загрузка прогресса пользователей завершена успешно")
        } catch (e: Exception) {
            DebugLogger.log(2, "CacheManager.kt", "collectAndStoreAllUserProgress", "Ошибка при загрузке прогресса пользователей: ${e.message}")
        }
    }

    fun flushProgressToFileAsync() {
        DebugLogger.log(2, "CacheManager.kt", "flushProgressToFileAsync", "Асинхронная запись прогресса в файл")
        ioScope.launch {
            try {
                flushProgressToFile()
                DebugLogger.log(2, "CacheManager.kt", "flushProgressToFileAsync", "Асинхронная запись прогресса завершена")
            } catch (e: Exception) {
                DebugLogger.log(2, "CacheManager.kt", "flushProgressToFileAsync", "Ошибка при записи прогресса: ${e.message}")
            }
        }
    }

    fun flushProgressToFile() {
        DebugLogger.log(2, "CacheManager.kt", "flushProgressToFile", "Синхронная запись прогресса в файл")
        val excelManager = ExcelManager(Config.TABLE_FILE)
        try {
            excelManager.useWorkbook { workbook ->
                val sheet1 = getOrCreateSheet(workbook, "Название листа")
                val users = collectUsersWithProgress()
                writeBlockProgress(sheet1, users)
                excelManager.safelySaveWorkbook(workbook)
            }
            DebugLogger.log(2, "CacheManager.kt", "flushProgressToFile", "Запись прогресса в файл завершена успешно")
        } catch (e: Exception) {
            DebugLogger.log(2, "CacheManager.kt", "flushProgressToFile", "Ошибка при записи прогресса в файл: ${e.message}")
            throw e
        }
    }

    private fun getOrCreateSheet(workbook: Workbook, name: String): Sheet {
        DebugLogger.log(2, "CacheManager.kt", "getOrCreateSheet", "Получение или создание листа Excel")
        return workbook.getSheet(name) ?: workbook.createSheet(name)
    }

    private fun collectUsersWithProgress(): Set<Long> = mutableSetOf<Long>().apply {
        DebugLogger.log(2, "CacheManager.kt", "collectUsersWithProgress", "Сбор списка пользователей с прогрессом")
        addAll(Globals.cellData.keys)
        addAll(Globals.cellData2.keys)
    }

    private fun writeBlockProgress(sheet: Sheet, users: Set<Long>) {
        DebugLogger.log(2, "CacheManager.kt", "writeBlockProgress", "Запись прогресса пользователей в лист")
        users.forEach { chatId ->
            val row = findOrCreateRow(sheet, chatId)
            Globals.cellData[chatId]?.forEach { (col, v) -> row.getOrCreateCell(col).setCellValue(v.toDouble()) }
            Globals.cellData2[chatId]?.forEach { (col, v) -> row.getOrCreateCell(col).setCellValue(v.toDouble()) }
        }
    }

    private fun findOrCreateRow(sheet: Sheet, chatId: Long): Row {
        DebugLogger.log(2, "CacheManager.kt", "findOrCreateRow", "Поиск или создание строки пользователя")
        sheet.forEach { row ->
            if (!isRowEmpty(row)) {
                val c = row.getCell(0)
                if (c != null && c.cellType == CellType.NUMERIC && c.numericCellValue.toLong() == chatId) return row
            }
        }
        val emptyIdx = (1..sheet.lastRowNum).firstOrNull { i -> isRowEmpty(sheet.getRow(i)) } ?: sheet.lastRowNum + 1
        return sheet.createRow(emptyIdx).apply {
            createCell(0).setCellValue(chatId.toDouble())
        }
    }

    private fun isRowEmpty(row: Row?): Boolean {
        DebugLogger.log(2, "CacheManager.kt", "isRowEmpty", "Проверка, пуста ли строка")
        val cell = row?.getCell(0)
        return cell == null || cell.cellType != CellType.NUMERIC
    }

    private fun Row.getOrCreateCell(index: Int) = getCell(index) ?: createCell(index)
}
