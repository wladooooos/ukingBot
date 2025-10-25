import org.apache.poi.ss.usermodel.Workbook
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.slf4j.LoggerFactory
import java.io.File
import java.io.FileOutputStream

class ExcelManager(private val filePath: String) {

    private val file = File(filePath)

    // Функция-обёртка для работы с Workbook. Автоматически создаёт, передаёт в block и закрывает Workbook.
    fun <T> useWorkbook(block: (Workbook) -> T): T {
        DebugLogger.log(3, "ExcelManager.kt", "useWorkbook", "Обёртка работы с Workbook")
        val start = System.currentTimeMillis()
        try {
            if (!file.exists()) {
                DebugLogger.log(3, "ExcelManager.kt", "useWorkbook", "Файл $filePath не найден")
                throw IllegalArgumentException("Файл $filePath не найден")
            }
            val result = WorkbookFactory.create(file).use { workbook ->
                block(workbook)
            }
            val elapsed = System.currentTimeMillis() - start
            DebugLogger.log(3, "ExcelManager.kt", "useWorkbook", "useWorkbook выполнена за $elapsed мс")
            return result
        } catch (e: Exception) {
            DebugLogger.log(3, "ExcelManager.kt", "useWorkbook", "Ошибка при работе с Workbook: ${e.message}")
            throw e
        }
    }

    // Функция для безопасного сохранения Workbook в файл
    fun safelySaveWorkbook(workbook: Workbook) {
        DebugLogger.log(3, "ExcelManager.kt", "safelySaveWorkbook", "Безопасное сохранение Workbook")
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
            DebugLogger.log(3, "ExcelManager.kt", "safelySaveWorkbook", "Ошибка безопасного сохранения Excel: ${e.message}")
            tempFile.delete()
            throw e
        }
    }
}