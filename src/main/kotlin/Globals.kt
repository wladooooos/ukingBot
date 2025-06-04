object Globals {
    val cellData = mutableMapOf<Long, Map<Int, Int>>()
    val cellData2 = mutableMapOf<Long, Map<Int, Int>>()

    val userMainMessageId = mutableMapOf<Long, Int>()

    val ban = mutableMapOf<Long, String>() //Мапа для хранения ID с запретом пользования
    val communicationLog = mutableMapOf<Long, MutableMap<Int, String>>() //Мапа для хранения диалога лида с администратором
    val spam = mutableMapOf<Int, Map<Int, String>>() //Рассылки

    // Хранилище для всех мастеров и годов:
    //Название файла = он же имя+номер+год, месяц, число, время, запись или нулл
    val allSchedules = mutableMapOf<String, MutableMap<Int, MutableMap<Int, MutableMap<String, VisitSlot?>>>>()

    val workers = mutableMapOf<Int, Worker>()
    val clients = mutableMapOf<Long, Client>()
    val services = mutableMapOf<String, Service>()

    // userId -> состояние редактирования
    val staffEditState = mutableMapOf<Long, StaffEditState>()
    val nameInputWaiting = mutableMapOf<Long, Int>()
    val waitingForFieldInput = mutableMapOf<Long, Pair<Int, String>>() // chatId -> (workerKey, field)


}
//Работник

data class Worker(
    val number: Int,              // Номер
    val name: String,                // Имя
    val admin: Boolean = false,              // Администратор?
    val isFired: Boolean = false,            // Уволен?
    val schedule: ScheduleType = ScheduleType.TWO_TWO,      // График (объект enum-класса)
    val workdayStart: String = "9:00",        // Начало рабочего дня
    val lunchStart: String = "13:00",          // Начало обеда
    val lunchEnd: String = "14:00",            // Конец обеда
    val orderDuration: String = "0:45",            // Интервал
    val workdayEnd: String = "17:00",          // Конец рабочего дня
    val phoneNumber: String? = null,         // Номер телефона
    val id: Long? = null,                    // id (тип long, чтобы точно вместить telegram id)
    val experience: Int? = null,             // Стаж
    val permission1: Boolean = false,        // Полномочие 1
    val permission2: Boolean = false,        // Полномочие 2
    val permission3: Boolean = false,        // Полномочие 3
    val permission4: Boolean = false,        // Полномочие 4
    val token: String? = null        // Токен (может быть null, если вручную)
)
//Вид графика для работника
enum class ScheduleType(val label: String) {
    TWO_TWO("2/2"),
    FIVE_TWO("5/2"),
    SIX_ONE("6/1"),
    ONE_ONE("1/1"),
    THREE_THREE("3/3"),
    TWO_ONE("2/1"),
    THREE_ONE("3/1"),
    TWO_THREE("2/3"),
    FOUR_TWO("4/2"),
    FOUR_THREE("4/3"),
    FOUR_FOUR("4/4"),
    FIVE_FIVE("5/5"),
    SIX_SIX("6/6"),
    SEVEN_SEVEN("7/7"),
    TWO_FOUR("2/4"),
    FOUR_ONE("4/1"),
    THREE_TWO("3/2"),
    ONE_TWO("1/6"),
    TWO_SIX("2/5"),
    THREE_FOUR("3/4"),
    SEVEN_ZERO("7/0");

    companion object {
        fun fromLabel(label: String): ScheduleType? =
            values().find { it.label == label }
    }
}
//Услуги
data class Service(
    val name: String,             //Название услуги
    val price: String,            //Цена услуги
    val executors: List<Worker>   //Исполнители
)
//Карточка клиента
data class Client(
    val id: Long,                    //ID Клиента
    val number: Int,                 //Номер по порядку
    val name: String,                //Имя
    val phoneNumber: String,         //Номер телефона
    val birthday: String,            //День рождения
    val visits: List<CompletedVisit> //История посещения
)
//Завершенные визиты (которые записываются в карточку клиента)
data class CompletedVisit(
    val date: String?,    //Дата услуги
    val time: String?,    //Время услуги
    val master: Worker,   //Исполнитель услуги
    val serviceName: String?, //Название услуги
    val price: String?,    //Цена оказанной услуги
    val review: String?    //Отзыв
)
//Класс для объекта "посещение"
data class VisitSlot(
    val time: String,             // Время записи
    val date: String,             // Дата записи
    val service: Service?,        // Экземпляр класса Service
    val client: Client?,          // Экземпляр класса Client
    val master: Worker?           // Экземпляр класса Worker
)
//Настройки
data class ReminderSettings(
    val remindBefore: String,   //Напоминание сообщением о записи за: ч.
    val useStandard: Boolean,   //Переключатель для выбора напоминаний о посещении
    val standardText: String,   //Текст сообщения о напоминании стандартный:
    val customText: String      //Текст сообщения о напоминании пользовательский:
)

//Класс для залов
data class Hall(
    val number: Int,                  // Номер зала
    val name: String,                 // Имя зала
    val hasScheme: Boolean,           // true — есть схема рассадки, false — только вместимость
    val seatRows: List<SeatRow>?,     // если hasScheme=true, то список рядов (с местами)
    val capacity: Int,                // общая вместимость (и для схемы, и для зала без схемы)
    val note: String? = null          // примечание, если нужно
)
//Отдельный ряд с местами
data class SeatRow(
    val rowNumber: Int,               // Номер ряда (1,2,3... или буква)
    val seats: Int                    // Количество мест в ряду
)
//Класс для мероприятий
data class Event(
    val date: String,             // Дата события (например, "01.01.25")
    val time: String,             // Время события (например, "18:30:00")
    val name: String,             // Название события ("Большой куш", "Стихи современных поэтов", и т.д.)
    val hallNumber: Int,              // Номер зала, где проходит событие (можно хранить просто номер зала)
    val seats: List<EventSeat>    // Список всех мест на событие (каждое место — отдельный объект)
)
//Текущая рассадка зала с занятыми местами. Схема составляется по объекту класса хелл.
data class EventSeat(
    val seatNumber: Int,          // Номер места по порядку (1, 2, 3, ...)
    val price: Int,               // Цена за место (отображается в ячейке, если место свободно)
    val client: Client? = null    // Если место занято, здесь лежит объект клиента; если свободно — null
)
data class StaffEditState(
    val workerKey: Int,        // Ключ работника в мапе
    val activeField: String?    // schedule, workdayStart, lunchStart, orderDuration, permission1 и т.п.
)



