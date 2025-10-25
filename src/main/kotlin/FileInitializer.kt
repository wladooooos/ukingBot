import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.File
import java.io.FileOutputStream
import com.github.kotlintelegrambot.config.Config
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.WorkbookFactory
import java.time.LocalDate
import org.slf4j.LoggerFactory
import java.time.LocalTime



object FileInitializer {
    fun initAllFiles() {
        createBlacklistIfNotExists()
        createLeadsIfNotExists()
        createCoreIfNotExists()
        createBroadcastsIfNotExists()
        createAdminLogForThisYearIfNotExists()
        createEventsForThisYearIfNotExists()
        createRecordsForAllWorkersIfNotExists(coreFilePath = Config.CORE_FILE, year = LocalDate.now().year, outputDir = ".")
    }

    fun createRecordsForAllWorkersIfNotExists(coreFilePath: String, year: Int, outputDir: String = ".") {
        val workerRows = getWorkerRows(coreFilePath) ?: return
        for ((workerNumber, workerRow) in workerRows) {
            if (!shouldCreateRecord(workerRow, workerNumber)) continue
            val startTime = parseTime(workerRow.getCell(5)?.toString()?.trim())
            val lunchStart = parseTime(workerRow.getCell(6)?.toString()?.trim())
            val lunchEnd = parseTime(workerRow.getCell(7)?.toString()?.trim())
            val endTime = parseTime(workerRow.getCell(8)?.toString()?.trim())
            val intervalMin = parseInterval(workerRow.getCell(9)?.toString()?.trim())
            val fileName = "${year}_${workerNumber}.xlsx"
            val filePath = "$outputDir/$fileName"
            val file = File(filePath)
            if (!file.exists()) {
                DebugLogger.log(4, "FileInitializer.kt", "createRecordsForAllWorkersIfNotExists", "Создаём файл записей для работника $workerNumber на $year: $filePath")
                createWorkerFile(file, year, startTime, lunchStart, lunchEnd, endTime, intervalMin)
                DebugLogger.log(4, "FileInitializer.kt", "createRecordsForAllWorkersIfNotExists", "Файл $filePath успешно создан")
            } else {
                DebugLogger.log(4, "FileInitializer.kt", "createRecordsForAllWorkersIfNotExists", "Файл $filePath уже существует, создание не требуется")
            }
        }
    }

    private fun getWorkerRows(coreFilePath: String): MutableList<Pair<String, org.apache.poi.ss.usermodel.Row>>? {
        val coreFile = File(coreFilePath)
        val workerRows = mutableListOf<Pair<String, org.apache.poi.ss.usermodel.Row>>() // (number, row)
        if (coreFile.exists()) {
            val wb = WorkbookFactory.create(coreFile)
            val mastersSheet = wb.getSheet("Мастера")
            for (i in 1..mastersSheet.lastRowNum) { // строка 0 — заголовки
                val row = mastersSheet.getRow(i)
                val number = row?.getCell(0)?.toString()?.trim()
                val fired = row?.getCell(3)?.toString()?.trim()?.lowercase() ?: "" // D
                if (!number.isNullOrEmpty() && fired != "да") {
                    workerRows.add(number to row)
                } else if (!number.isNullOrEmpty()) {
                    DebugLogger.log(4, "FileInitializer.kt", "getWorkerRows", "Пропускаем работника №$number — уволен (в core.xlsx, лист 'Мастера', строка ${i + 1})")
                }
            }
            wb.close()
            if (workerRows.isEmpty()) {
                DebugLogger.log(4, "FileInitializer.kt", "getWorkerRows", "В файле $coreFilePath, лист 'Мастера', не найдено ни одного активного работника! [FileInitializer] {createRecordsForAllWorkersIfNotExists}")
                return null
            }
        } else {
            DebugLogger.log(4, "FileInitializer.kt", "getWorkerRows", "Файл $coreFilePath не найден, создание файлов для работников невозможно")
            return null
        }
        return workerRows
    }

    private fun shouldCreateRecord(workerRow: org.apache.poi.ss.usermodel.Row, workerNumber: String): Boolean {
        val startStr = workerRow.getCell(5)?.toString()?.trim() // F
        val lunchStartStr = workerRow.getCell(6)?.toString()?.trim() // G
        val lunchEndStr = workerRow.getCell(7)?.toString()?.trim() // H
        val endStr = workerRow.getCell(8)?.toString()?.trim() // I
        val intervalStr = workerRow.getCell(9)?.toString()?.trim() // J

        val startTime = parseTime(startStr)
        val lunchStart = parseTime(lunchStartStr)
        val lunchEnd = parseTime(lunchEndStr)
        val endTime = parseTime(endStr)
        val intervalMin = parseInterval(intervalStr)

        if (startTime == null || endTime == null || intervalMin <= 0) {
            DebugLogger.log(4, "FileInitializer.kt", "shouldCreateRecord", "Пропускаем создание файла для работника $workerNumber — некорректное время или интервал")
            return false
        }
        return true
    }

    private fun createWorkerFile(
        file: File,
        year: Int,
        startTime: LocalTime?,
        lunchStart: LocalTime?,
        lunchEnd: LocalTime?,
        endTime: LocalTime?,
        intervalMin: Int
    ) {
        val workbook = XSSFWorkbook()
        for (month in 1..12) {
            val sheetName = month.toString().padStart(2, '0')
            val sheet = workbook.createSheet(sheetName)

            val daysInMonth = LocalDate.of(year, month, 1).lengthOfMonth()
            val headerRow = sheet.createRow(0)
            for (day in 1..daysInMonth) {
                headerRow.createCell(day).setCellValue(day.toString())
            }
            val weekRow = sheet.createRow(1)
            val daysOfWeek = arrayOf("пн", "вт", "ср", "чт", "пт", "сб", "вс")
            for (day in 1..daysInMonth) {
                val date = LocalDate.of(year, month, day)
                val dowIdx = (date.dayOfWeek.value % 7)
                val dowShort = daysOfWeek[if (dowIdx == 0) 6 else dowIdx - 1]
                weekRow.createCell(day).setCellValue(dowShort)
            }

            // Временные слоты по столбцу A, начиная со строки 2
            if (startTime != null && endTime != null && intervalMin > 0) {
                createTimeSlots(sheet, startTime, lunchStart, lunchEnd, endTime, intervalMin)
            }
        }
        FileOutputStream(file).use { out -> workbook.write(out) }
        workbook.close()
    }

    private fun createTimeSlots(
        sheet: org.apache.poi.ss.usermodel.Sheet,
        startTime: LocalTime,
        lunchStart: LocalTime?,
        lunchEnd: LocalTime?,
        endTime: LocalTime,
        intervalMin: Int
    ) {
        var slotIdx = 2
        val workStart: LocalTime = startTime
        val workEnd: LocalTime = endTime
        val lunchStartTime: LocalTime? = lunchStart
        val lunchEndTime: LocalTime? = lunchEnd

        // --- ДО ОБЕДА ---
        if (lunchStartTime != null && lunchEndTime != null) {
            var localTime = workStart
            while (localTime.plusMinutes(intervalMin.toLong()) <= lunchStartTime) {
                val row = sheet.createRow(slotIdx++)
                row.createCell(0).setCellValue("%02d:%02d".format(localTime.hour, localTime.minute))
                localTime = localTime.plusMinutes(intervalMin.toLong())
            }
            // --- ПОСЛЕ ОБЕДА ---
            localTime = lunchEndTime
            while (localTime.plusMinutes(intervalMin.toLong()) <= workEnd) {
                val row = sheet.createRow(slotIdx++)
                row.createCell(0).setCellValue("%02d:%02d".format(localTime.hour, localTime.minute))
                localTime = localTime.plusMinutes(intervalMin.toLong())
            }
        } else {
            // Если обеда нет — просто весь рабочий день
            var localTime = workStart
            while (localTime.plusMinutes(intervalMin.toLong()) <= workEnd) {
                val row = sheet.createRow(slotIdx++)
                row.createCell(0).setCellValue("%02d:%02d".format(localTime.hour, localTime.minute))
                localTime = localTime.plusMinutes(intervalMin.toLong())
            }
        }
    }
    fun parseTime(str: String?): LocalTime? {
        if (str.isNullOrBlank()) return null
        val parts = str.split(":").map { it.trim() }
        return try {
            when (parts.size) {
                2 -> LocalTime.of(parts[0].toInt(), parts[1].toInt())
                1 -> LocalTime.of(parts[0].toInt(), 0)
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }
    fun parseInterval(str: String?): Int {
        // "1:25" = 1 час 25 минут = 85 минут
        if (str.isNullOrBlank()) return 0
        val parts = str.split(":").map { it.trim() }
        return try {
            when (parts.size) {
                2 -> parts[0].toInt() * 60 + parts[1].toInt()
                1 -> parts[0].toInt()
                else -> 0
            }
        } catch (e: Exception) {
            0
        }
    }

    fun createBlacklistIfNotExists() {
        createExcelIfNotExists(Config.BLACKLIST_FILE, listOf("ID", "Имя"), sheetName = "Бан")
    }

    fun createLeadsIfNotExists() {
        createExcelIfNotExists(
            Config.LEADS_FILE,
            listOf(
                "Номер", "Имя", "Номер телефона", "id", "День рождения",
                "Дата записи", "Время записи", "Мастер", "Услуга", "Цена", "Отзыв",
                "Дата записи", "Время записи", "Мастер", "Услуга", "Цена", "Отзыв",
                "Дата записи", "Время записи", "Мастер", "Услуга", "Цена", "Отзыв",
                "Дата записи", "Время записи", "Мастер", "Услуга", "Цена", "Отзыв"
            ),
            sheetName = "Клиенты"
        )
    }

    fun createCoreIfNotExists() {
        val filePath = Config.CORE_FILE
        val file = File(filePath)
        if (!file.exists()) {
            DebugLogger.log(4, "FileInitializer.kt", "createCoreIfNotExists", "Файл $filePath не найден, создаём с нужными листами и заголовками [FileInitializer] {createCoreIfNotExists}")
            val workbook = XSSFWorkbook()

            // Лист "Услуги"
            val servicesSheet = workbook.createSheet("Услуги")
            val servicesHeaders = listOf("Услуга:", "Цена:", "Мастера-исполнители:")
            val servicesHeaderRow = servicesSheet.createRow(0)
            servicesHeaders.forEachIndexed { idx, title ->
                servicesHeaderRow.createCell(idx).setCellValue(title)
                DebugLogger.log(4, "FileInitializer.kt", "createCoreIfNotExists", "Лист 'Услуги': записан заголовок '$title' в столбец $idx")
            }

            // Лист "Мастера"
            val mastersSheet = workbook.createSheet("Мастера")
            val mastersHeaders = listOf(
                "Номер", "Имя", "Администратор?", "Уволен?", "График", "Начало рабочего дня", "Начало обеда", "Конец обеда", "Интервал",
                "Конец рабочего дня", "Номер телефона", "id", "Стаж",
                "Полномочие 1", "Полномочие 2", "Полномочие 3", "Полномочие 4"
            )
            val mastersHeaderRow = mastersSheet.createRow(0)
            mastersHeaders.forEachIndexed { idx, title ->
                mastersHeaderRow.createCell(idx).setCellValue(title)
                DebugLogger.log(4, "FileInitializer.kt", "useWorkbook", "Лист 'Мастера': записан заголовок '$title' в столбец $idx")
            }

            // Лист "Настройка"
            val settingsSheet = workbook.createSheet("Настройка")
            val settingsHeaders = listOf(
                "Напоминание сообщением о записи за мин.:",
                "Текст сообщения о напоминании стандартный:",
                "Текст сообщения о напоминании пользовательский:"
            )
            val settingsDefaultsB = listOf("60", "Стандартный текст", "")
            val settingsDefaultsC = listOf("", "1", "0")

            settingsHeaders.forEachIndexed { idx, title ->
                val row = settingsSheet.createRow(idx)
                row.createCell(0).setCellValue(title)
                row.createCell(1).setCellValue(settingsDefaultsB[idx])
                row.createCell(2).setCellValue(settingsDefaultsC[idx])
                DebugLogger.log(4, "FileInitializer.kt", "createCoreIfNotExists", "Лист 'Настройка': строка $idx — A: '$title', B: '${settingsDefaultsB[idx]}', C: '${settingsDefaultsC[idx]}'")
            }

            // Лист "Залы"
            val hallsSheet = workbook.createSheet("Залы")
            val hallsHeaders = mutableListOf("Номер зала", "Название", "Схема", "Описание", "Вместимость")
            repeat(8) {
                hallsHeaders.add("Ряд")
                hallsHeaders.add("Мест в")
            }
            val hallsHeaderRow = hallsSheet.createRow(0)
            hallsHeaders.forEachIndexed { idx, title ->
                hallsHeaderRow.createCell(idx).setCellValue(title)
                DebugLogger.log(4, "FileInitializer.kt", "createCoreIfNotExists", "Лист 'Залы': записан заголовок '$title' в столбец $idx")
            }

            FileOutputStream(file).use { out -> workbook.write(out) }
            workbook.close()
            DebugLogger.log(4, "FileInitializer.kt", "createCoreIfNotExists", "Файл $filePath успешно создан [FileInitializer] {createCoreIfNotExists}")
        } else {
            DebugLogger.log(4, "FileInitializer.kt", "createCoreIfNotExists", "Файл $filePath уже существует, создание не требуется [FileInitializer] {createCoreIfNotExists}")
        }
    }


    fun createBroadcastsIfNotExists() {
        createExcelIfNotExists(Config.BROADCASTS_FILE, listOf("Дата", "Время", "Текст"), sheetName = "Рассылки")
    }

    fun createAdminLogForThisYearIfNotExists() {
        val year = LocalDate.now().year
        createExcelIfNotExists(Config.adminLogFile(year), listOf())
    }

    fun createEventsForThisYearIfNotExists() {
        val year = LocalDate.now().year
        val filePath = Config.eventsFile(year)
        val file = File(filePath)
        if (!file.exists()) {
            DebugLogger.log(4, "FileInitializer.kt", "createEventsForThisYearIfNotExists", "Файл $filePath не найден, создаём 12 листов (01-12) с заголовками по вертикали [FileInitializer] {createEventsForThisYearIfNotExists}")
            val workbook = XSSFWorkbook()
            val verticalHeaders = listOf("Дата:", "Время:", "Зал:", "Название:", "Цена/место")
            for (month in 1..12) {
                val sheetName = month.toString().padStart(2, '0')
                val sheet = workbook.createSheet(sheetName)
                // Первый столбец: заголовки по вертикали (строки 0-3, столбец 0)
                verticalHeaders.forEachIndexed { idx, title ->
                    sheet.createRow(idx).createCell(0).setCellValue(title)
                }
            }
            FileOutputStream(file).use { out -> workbook.write(out) }
            workbook.close()
            DebugLogger.log(4, "FileInitializer.kt", "createEventsForThisYearIfNotExists", "Файл $filePath успешно создан [FileInitializer] {createEventsForThisYearIfNotExists}")
        } else {
            DebugLogger.log(4, "FileInitializer.kt", "createEventsForThisYearIfNotExists", "Файл $filePath уже существует, создание не требуется [FileInitializer] {createEventsForThisYearIfNotExists}")
        }
    }

    // Универсальная функция
    private fun createExcelIfNotExists(filePath: String, headers: List<String>, sheetName: String = "Sheet1") {
        val file = File(filePath)
        if (!file.exists()) {
            DebugLogger.log(4, "FileInitializer.kt", "createExcelIfNotExists", "Файл $filePath не найден, создаём новый с заголовками: $headers [FileInitializer] {createExcelIfNotExists}")
            val workbook = XSSFWorkbook()
            val sheet = workbook.createSheet(sheetName)
            val headerRow = sheet.createRow(0)
            headers.forEachIndexed { idx, title ->
                headerRow.createCell(idx).setCellValue(title)
            }
            FileOutputStream(file).use { out -> workbook.write(out) }
            workbook.close()
            DebugLogger.log(4, "FileInitializer.kt", "createExcelIfNotExists", "Файл $filePath успешно создан [FileInitializer] {createExcelIfNotExists}")
        } else {
            DebugLogger.log(4, "FileInitializer.kt", "createExcelIfNotExists", "Файл $filePath уже существует, создание не требуется [FileInitializer] {createExcelIfNotExists}")
        }
    }

    fun loadWorkersFromCore(coreFilePath: String) {
        Globals.workers.clear()
        val file = File(coreFilePath)
        if (!file.exists()) return

        val workbook = WorkbookFactory.create(file)
        val sheet = workbook.getSheet("Мастера") ?: return
        for (i in 1..sheet.lastRowNum) {
            val row = sheet.getRow(i) ?: continue
            val numberCell = row.getCell(0)

            // Проверка: если номер невалидный — пропускаем строку!
            val number: Int? = when (numberCell?.cellType) {
                CellType.NUMERIC -> {
                    val num = numberCell.numericCellValue
                    if (num == num.toInt().toDouble()) num.toInt() else null
                }
                CellType.STRING -> numberCell.stringCellValue.trim().toIntOrNull()
                else -> null
            }
            if (number == null) continue // <--- вот это важно!

            // дальше как раньше
            val name = row.getCell(1)?.toString()?.trim().orEmpty()
            val admin = row.getCell(2)?.toString()?.trim()?.lowercase() == "да"
            val isFired = row.getCell(3)?.toString()?.trim()?.lowercase() == "да"

            val schedule = ScheduleType.fromLabel(row.getCell(4)?.toString()?.trim().orEmpty()) ?: ScheduleType.TWO_TWO
            val workdayStart = row.getCell(5)?.toString()?.trim().takeIf { !it.isNullOrBlank() } ?: "9:00"
            val lunchStart = row.getCell(6)?.toString()?.trim().takeIf { !it.isNullOrBlank() } ?: "13:00"
            val lunchEnd = row.getCell(7)?.toString()?.trim().takeIf { !it.isNullOrBlank() } ?: "14:00"
            val interval = row.getCell(8)?.toString()?.trim().takeIf { !it.isNullOrBlank() } ?: "0:45"
            val workdayEnd = row.getCell(9)?.toString()?.trim().takeIf { !it.isNullOrBlank() } ?: "17:00"
            val phoneNumber = row.getCell(10)?.toString()?.trim().orEmpty()
            val id = row.getCell(11)?.toString()?.trim()?.toLongOrNull() ?: -1L
            val experience = row.getCell(12)?.toString()?.trim()?.toIntOrNull() ?: 0
            val permission1 = row.getCell(13)?.toString()?.trim()?.lowercase() == "да"
            val permission2 = row.getCell(14)?.toString()?.trim()?.lowercase() == "да"
            val permission3 = row.getCell(15)?.toString()?.trim()?.lowercase() == "да"
            val permission4 = row.getCell(16)?.toString()?.trim()?.lowercase() == "да"
            val token = row.getCell(17)?.toString()?.trim().takeIf { !it.isNullOrBlank() }

            val worker = Worker(
                number = number,
                name = name,
                admin = admin,
                isFired = isFired,
                schedule = schedule,
                workdayStart = workdayStart,
                lunchStart = lunchStart,
                lunchEnd = lunchEnd,
                orderDuration = interval,
                workdayEnd = workdayEnd,
                phoneNumber = phoneNumber,
                id = id,
                experience = experience,
                permission1 = permission1,
                permission2 = permission2,
                permission3 = permission3,
                permission4 = permission4,
                token = token
            )
            Globals.workers[number] = worker
        }

        workbook.close()
    }

    fun loadClientsFromLeads(leadsFilePath: String) {
        Globals.clients.clear()
        val file = File(leadsFilePath)
        if (!file.exists()) return

        val workbook = WorkbookFactory.create(file)
        val sheet = workbook.getSheet("Клиенты") ?: return
        for (i in 1..sheet.lastRowNum) {
            val row = sheet.getRow(i) ?: continue
            val numberCell = row.getCell(0)
            val number = when (numberCell?.cellType) {
                CellType.NUMERIC -> numberCell.numericCellValue.toInt()
                CellType.STRING -> numberCell.stringCellValue.trim().toIntOrNull() ?: 0
                else -> 0
            }
            val name = row.getCell(1)?.toString()?.trim().orEmpty()
            val phoneNumber = row.getCell(2)?.toString()?.trim().orEmpty()
            val id = row.getCell(3)?.toString()?.trim()?.toLongOrNull() ?: -1L
            val birthday = row.getCell(4)?.toString()?.trim().orEmpty()
            // visits заполнять не будем (или потом — это сложная логика)
            val client = Client(
                id = id,
                number = number,
                name = name,
                phoneNumber = phoneNumber,
                birthday = birthday,
                visits = emptyList()
            )
            Globals.clients[id] = client
        }
        workbook.close()
    }
    fun loadBanListFromExcel(blacklistFilePath: String) {
        Globals.ban.clear()
        val file = File(blacklistFilePath)
        if (!file.exists()) return

        val workbook = WorkbookFactory.create(file)
        val sheet = workbook.getSheet("Бан") ?: return
        for (i in 1..sheet.lastRowNum) {
            val row = sheet.getRow(i) ?: continue
            val id = row.getCell(0)?.toString()?.trim()?.toLongOrNull() ?: continue
            val name = row.getCell(1)?.toString()?.trim().orEmpty()
            Globals.ban[id] = name
        }
        workbook.close()
    }
    fun loadBroadcastsFromExcel(broadcastsFilePath: String) {
        Globals.spam.clear()
        val file = File(broadcastsFilePath)
        if (!file.exists()) return

        val workbook = WorkbookFactory.create(file)
        val sheet = workbook.getSheet("Рассылки") ?: return
        for (i in 1..sheet.lastRowNum) {
            val row = sheet.getRow(i) ?: continue
            val date = row.getCell(0)?.toString()?.trim().orEmpty()
            val time = row.getCell(1)?.toString()?.trim().orEmpty()
            val text = row.getCell(2)?.toString()?.trim().orEmpty()
            Globals.spam[i] = mapOf(
                0 to date,
                1 to time,
                2 to text
            )
        }
        workbook.close()
    }

    fun addWorkerManual(name: String) {
        // 1. Находим максимальный номер среди всех существующих работников
        val maxNumber = Globals.workers.keys.maxOrNull() ?: 0
        val newKey = maxNumber + 1                 // ключ для map — Long
        val newNumber = newKey.toInt()             // номер для Worker — Int

        val newWorker = Worker(
            number = newNumber,                    // поле number — Int
            name = name
        )
        Globals.workers[newKey] = newWorker        // ключ — Long
    }
}