object DebugLogger {
    // Маркеры, которые сейчас включены
    private val activeMarkers = mutableSetOf<Int>(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)

    // Маркеры, которые всегда активны
    private val alwaysOnMarkers = mutableSetOf<Int>(17, 29, 30)//29,//30) //17 - асинхронное удаление

    // Лог с фильтром
    fun log(marker: Int, file: String, function: String, message: String) {
        if (marker in alwaysOnMarkers || marker in activeMarkers) {
            println("[M$marker][$file] {$function} $message")
        }
    }
}