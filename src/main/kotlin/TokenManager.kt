import com.github.kotlintelegrambot.config.Config
import com.github.kotlintelegrambot.dispatcher.TelegramMessageService
import com.github.kotlintelegrambot.keyboards.Keyboards
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import org.apache.poi.ss.usermodel.CellType
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.slf4j.LoggerFactory
import java.io.FileOutputStream

object TokenManager {
    private val tokensFile = File("tokens.txt")
    private val tokens = ConcurrentHashMap<String, Boolean>() // token -> used

    init {
        // Загружаем все токены из файла при старте
        if (tokensFile.exists()) {
            tokensFile.readLines().forEach { line ->
                val (token, used) = line.split(":")
                tokens[token] = used == "1"
            }
        }
    }

    fun generateToken(): String {
        val token = java.util.UUID.randomUUID().toString().replace("-", "")
        tokens[token] = false
        saveTokens()
        return token
    }

    fun useToken(token: String): Boolean {
        val used = tokens[token] ?: return false
        if (used) return false
        tokens[token] = true
        saveTokens()
        return true
    }

    private fun saveTokens() {
        tokensFile.writeText(tokens.entries.joinToString("\n") { (k, v) -> "$k:${if (v) "1" else "0"}" })
    }

    fun addWorkerToCoreIfTokenNotExists(
        filePath: String,
        token: String,
        userId: Long,
        firstName: String?,
        lastName: String?,
        username: String?
    ) {
        val file = File(filePath)
        val workbook = WorkbookFactory.create(file)
        val sheet = workbook.getSheet("Мастера")

        // 1. Проверка дубликатов по токену в столбце W (индекс 21)
        for (rowIdx in 1..sheet.lastRowNum) {
            val row = sheet.getRow(rowIdx)
            val cell = row?.getCell(21) // W
            if (cell != null && cell.toString().trim() == token) {
                DebugLogger.log(6, "TokenManager.kt", "addWorkerToCoreIfTokenNotExists", "повторный переход по ссылке")
                workbook.close()
                return
            }
        }

        // 2. Находим первую пустую строку после заголовков и вычисляем последний номер
        var targetRowIdx = -1
        var lastNumber = 0
        for (rowIdx in 1..sheet.lastRowNum) {
            val row = sheet.getRow(rowIdx)
            if (row == null || row.getCell(0) == null || row.getCell(0).toString().trim().isEmpty()) {
                targetRowIdx = rowIdx
                break
            } else {
                val num = row.getCell(0).toString().trim().toIntOrNull()
                if (num != null && num > lastNumber) lastNumber = num
            }
        }
        if (targetRowIdx == -1) {
            // если пустых строк нет, записываем после последней
            targetRowIdx = sheet.lastRowNum + 1
        }

        val row = sheet.createRow(targetRowIdx)

        // 3. Записываем номер по порядку
        row.createCell(0).setCellValue((lastNumber + 1).toDouble())

        // 4. Формируем имя (с учетом username)
        val fullName = buildString {
            if (!firstName.isNullOrBlank()) append(firstName)
            if (!lastName.isNullOrBlank()) append(" $lastName")
            if (!username.isNullOrBlank()) {
                append(" @$username https://t.me/$username")
            }
        }.trim()

        row.createCell(1).setCellValue(fullName)

        // 5. ID в ячейку L (индекс 11)
        row.createCell(11).setCellValue(userId.toString())

        // 6. Токен в ячейку W (индекс 21)
        row.createCell(21).setCellValue(token)

        // 7. Сохраняем файл
        FileOutputStream(file).use { out -> workbook.write(out) }
        workbook.close()
    }

    fun addUserToCoreIfTokenNotExists(
        filePath: String,
        token: String,
        userId: Long,
        firstName: String?,
        lastName: String?,
        username: String?
    ) {
        DebugLogger.log(6, "TokenManager.kt", "addUserToCoreIfTokenNotExists", "addUserToCoreIfTokenNotExists вызвана с token: $token")
        val excelManager = ExcelManager(filePath)
        excelManager.useWorkbook { workbook ->
            val sheet = workbook.getSheet("Мастера")

            if (isTokenExists(sheet, token)) return@useWorkbook
            if (isUserIdExists(sheet, userId)) return@useWorkbook // <-- вот тут!

            val (maxNumber, writeRowIdx) = findFirstFreeRowAndMaxNumber(sheet)
            val row = sheet.createRow(writeRowIdx)
            writeUserRow(row, maxNumber, firstName, lastName, username, userId, token)

            excelManager.safelySaveWorkbook(workbook)
        }
    }


    private fun isTokenExists(sheet: org.apache.poi.ss.usermodel.Sheet, token: String): Boolean {
        for (rowIdx in 1..sheet.lastRowNum) {
            val row = sheet.getRow(rowIdx)
            val cell = row?.getCell(21) // W
            if (cell != null && cell.toString().trim() == token) {
                DebugLogger.log(6, "TokenManager.kt", "isTokenExists", "повторный переход по ссылке, токен: $token")
                return true
            }
        }
        return false
    }

    private fun findFirstFreeRowAndMaxNumber(sheet: org.apache.poi.ss.usermodel.Sheet): Pair<Int, Int> {
        var maxNumber = 0
        var writeRowIdx = -1
        for (rowIdx in 1..sheet.lastRowNum) {
            val row = sheet.getRow(rowIdx)
            val cell = row?.getCell(0)
            val num = when (cell?.cellType) {
                CellType.NUMERIC -> cell.numericCellValue.toInt()
                CellType.STRING -> cell.stringCellValue.trim().toIntOrNull()
                else -> null
            }
            if (num != null) {
                if (num > maxNumber) maxNumber = num
            } else {
                writeRowIdx = rowIdx
                break // нашли пустую строку
            }
        }
        if (writeRowIdx == -1) writeRowIdx = sheet.lastRowNum + 1
        return Pair(maxNumber, writeRowIdx)
    }

    private fun writeUserRow(
        row: org.apache.poi.ss.usermodel.Row,
        maxNumber: Int,
        firstName: String?,
        lastName: String?,
        username: String?,
        userId: Long,
        token: String
    ) {
        row.createCell(0).setCellValue((maxNumber + 1).toDouble())
        val fullName = buildString {
            if (!firstName.isNullOrBlank()) append(firstName)
            if (!lastName.isNullOrBlank()) append(" $lastName")
            if (!username.isNullOrBlank()) {
                append(" @$username https://t.me/$username")
            }
        }.trim()
        row.createCell(1).setCellValue(fullName)
        row.createCell(11).setCellValue(userId.toString())
        row.createCell(21).setCellValue(token)
    }
    private fun isUserIdExists(sheet: org.apache.poi.ss.usermodel.Sheet, userId: Long): Boolean {
        for (rowIdx in 1..sheet.lastRowNum) {
            val row = sheet.getRow(rowIdx)
            val cell = row?.getCell(11) // L (ID)
            if (cell != null && cell.toString().trim() == userId.toString()) {
                DebugLogger.log(6, "TokenManager.kt", "isUserIdExists", "повторный пользователь по ID: $userId")
                return true
            }
        }
        return false
    }

    fun addWorkerByTokenToMemoryOnly(
        token: String,
        userId: Long,
        username: String?
    ) {
        // Проверка на токен
        val tokenExists = Globals.workers.values.any { it.token == token }
        if (tokenExists) {
            DebugLogger.log(6, "TokenManager.kt", "addWorkerByTokenToMemoryOnly", "ОШИБКА: Попытка добавить сотрудника с уже использованным токеном ($token)")
            return
        }
        // Проверка на ID
        val idExists = Globals.workers.values.any { it.id == userId }
        if (idExists) {
            DebugLogger.log(6, "TokenManager.kt", "addWorkerByTokenToMemoryOnly", "ОШИБКА: Попытка добавить сотрудника с уже существующим id ($userId)")
            return
        }
        // Новый номер
        val maxNumber = Globals.workers.keys.maxOrNull() ?: 0
        val newNumber = (maxNumber + 1)
        val newKey = maxNumber + 1

        // Имя: username (без @ и без ссылки), если нет username — пустая строка
        val shortName = username ?: ""

        val worker = Worker(
            number = newNumber,
            name = shortName,
            token = token
        )
        Globals.workers[newKey] = worker
        DebugLogger.log(6, "TokenManager.kt", "addWorkerByTokenToMemoryOnly", "Сотрудник добавлен через ссылку: $worker")
    }

}
