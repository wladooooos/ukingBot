import org.apache.poi.ss.usermodel.Workbook
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.slf4j.LoggerFactory
import java.io.File
import java.io.FileOutputStream

class ExcelManager(private val filePath: String) {

    private val file = File(filePath)
    private val logger = LoggerFactory.getLogger(ExcelManager::class.java)

    // Функция-обёртка для работы с Workbook. Автоматически создаёт, передаёт в block и закрывает Workbook.
    fun <T> useWorkbook(block: (Workbook) -> T): T {
        logger.info("Обёртка работы с Workbook [ExcelManager.kt] {useWorkbook}")
        val start = System.currentTimeMillis()
        try {
            if (!file.exists()) {
                logger.error("Файл $filePath не найден [ExcelManager.kt] {useWorkbook}")
                throw IllegalArgumentException("Файл $filePath не найден")
            }
            val result = WorkbookFactory.create(file).use { workbook ->
                block(workbook)
            }
            val elapsed = System.currentTimeMillis() - start
            logger.info("useWorkbook выполнена за $elapsed мс")
            return result
        } catch (e: Exception) {
            logger.error("Ошибка при работе с Workbook [ExcelManager.kt] {useWorkbook}: ${e.message}", e)
            throw e
        }
    }

    // Функция для безопасного сохранения Workbook в файл
    fun safelySaveWorkbook(workbook: Workbook) {
        logger.info("Безопасное сохранение Workbook [ExcelManager.kt] {safelySaveWorkbook}")
        val tempFile = File("$filePath.tmp")
        try {
            FileOutputStream(tempFile).use { outputStream ->
                workbook.write(outputStream)
            }
            val originalFile = File(filePath)
            if (originalFile.exists() && !originalFile.delete()) {
                throw IllegalStateException("Не удалось удалить оригинальный файл: $filePath")
            }
            if (!tempFile.renameTo(originalFile)) {
                throw IllegalStateException("Не удалось переименовать временный файл: ${tempFile.path}")
            }
        } catch (e: Exception) {
            logger.error("Ошибка безопасного сохранения Excel [ExcelManager.kt] {safelySaveWorkbook}: ${e.message}", e)
            tempFile.delete()
            throw e
        }
    }
}
