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

    private val logger = LoggerFactory.getLogger("CacheManager")

    fun collectAndStoreAllUserProgress() {
        logger.info("Сбор и загрузка прогресса пользователей [CacheManager.kt] {collectAndStoreAllUserProgress}")
        val file = File(Config.TABLE_FILE)
        if (!file.exists()) {
            logger.error("Файл ${Config.TABLE_FILE} не найден")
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
            logger.info("Загрузка прогресса пользователей завершена успешно")
        } catch (e: Exception) {
            logger.error("Ошибка при загрузке прогресса пользователей: ${e.message}", e)
        }
    }

    fun flushProgressToFileAsync() {
        logger.info("Асинхронная запись прогресса в файл [CacheManager.kt] {flushProgressToFileAsync}")
        ioScope.launch {
            try {
                flushProgressToFile()
                logger.info("Асинхронная запись прогресса завершена")
            } catch (e: Exception) {
                logger.error("Ошибка при записи прогресса: ${e.message}", e)
            }
        }
    }

    fun flushProgressToFile() {
        logger.info("Синхронная запись прогресса в файл [CacheManager.kt] {flushProgressToFile}")
        val excelManager = ExcelManager(Config.TABLE_FILE)
        try {
            excelManager.useWorkbook { workbook ->
                val sheet1 = getOrCreateSheet(workbook, "Название листа")
                val users = collectUsersWithProgress()
                writeBlockProgress(sheet1, users)
                excelManager.safelySaveWorkbook(workbook)
            }
            logger.info("Запись прогресса в файл завершена успешно")
        } catch (e: Exception) {
            logger.error("Ошибка при записи прогресса в файл: ${e.message}", e)
            throw e
        }
    }

    private fun getOrCreateSheet(workbook: Workbook, name: String): Sheet {
        logger.info("Получение или создание листа Excel [CacheManager.kt] {getOrCreateSheet}")
        return workbook.getSheet(name) ?: workbook.createSheet(name)
    }

    private fun collectUsersWithProgress(): Set<Long> = mutableSetOf<Long>().apply {
        logger.info("Сбор списка пользователей с прогрессом [CacheManager.kt] {collectUsersWithProgress}")
        addAll(Globals.cellData.keys)
        addAll(Globals.cellData2.keys)
    }

    private fun writeBlockProgress(sheet: Sheet, users: Set<Long>) {
        logger.info("Запись прогресса пользователей в лист [CacheManager.kt] {writeBlockProgress}")
        users.forEach { chatId ->
            val row = findOrCreateRow(sheet, chatId)
            Globals.cellData[chatId]?.forEach { (col, v) -> row.getOrCreateCell(col).setCellValue(v.toDouble()) }
            Globals.cellData2[chatId]?.forEach { (col, v) -> row.getOrCreateCell(col).setCellValue(v.toDouble()) }
        }
    }

    private fun findOrCreateRow(sheet: Sheet, chatId: Long): Row {
        logger.info("Поиск или создание строки пользователя [CacheManager.kt] {findOrCreateRow}")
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
        logger.debug("Проверка, пуста ли строка [CacheManager.kt] {isRowEmpty}")
        val cell = row?.getCell(0)
        return cell == null || cell.cellType != CellType.NUMERIC
    }

    private fun Row.getOrCreateCell(index: Int) = getCell(index) ?: createCell(index)
}
