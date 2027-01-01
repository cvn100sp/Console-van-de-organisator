package com.android.consolevandeorganisator

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Forest = Color(0xFF1B4332)
private val ForestLight = Color(0xFF315D48)
private val Mint = Color(0xFFDCEEDC)
private val Workspace = Color(0xFFF1F6F0)
private val CardColor = Color(0xFFFFFFFF)
private val Ink = Color(0xFF183328)
private val Muted = Color(0xFF718078)
private val Border = Color(0xFFE3EBE3)
private val Teal = Color(0xFF72D5D5)
private val Green = Color(0xFF34845A)
private val Amber = Color(0xFFC18435)
private val Red = Color(0xFFB64F4F)
private val Blue = Color(0xFF527DA7)

var currentSection by mutableIntStateOf(0)

private data class DisplayRecord(
    val title: String,
    val detail: String,
    val place: String,
    val status: String,
    val color: Color
)

@Composable
fun App() {
    MaterialTheme {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Workspace)
        ) {
            Column(
                modifier = Modifier
                    .width(280.dp)
                    .fillMaxHeight()
                    .background(Forest)
                    .padding(vertical = 20.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WavesLogo()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Открытый берег",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Пульт организатора",
                            color = Mint,
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.sp
                        )
                    }
                }

                val sections = listOf(
                    "Главная", "Ресурсы", "Бронирования", "Волонтёры",
                    "Заявки", "Отчёты", "Настройки"
                )

                sections.forEachIndexed { index, label ->
                    Button(
                        onClick = { currentSection = index },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (index == currentSection) Mint else Color(0xFFEDE3F7),
                            contentColor = Forest
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(20.dp)
                                    .background(
                                        color = if (index == currentSection) Forest else Color.Transparent,
                                        shape = RoundedCornerShape(2.dp)
                                    )
                            )
                            NavigationIcon(index)
                            Text(
                                text = label,
                                modifier = Modifier.weight(1f),
                                fontSize = 14.sp,
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))
                Text(
                    text = "ДЕМО-РЕЖИМ",
                    color = Teal,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = "Версия 0.1 · Пульт организатора",
                    color = Color(0xFFB8CDBF),
                    fontSize = 10.sp
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                when (currentSection) {
                    0 -> DashboardScreen()
                    1 -> ResourcesScreen()
                    2 -> BookingsScreen()
                    3 -> VolunteersScreen()
                    4 -> RequestsScreen()
                    5 -> ReportsScreen()
                    else -> SettingsScreen()
                }
            }
        }
    }
}

@Composable
private fun DashboardScreen() {
    val requests = listOf(
        DisplayRecord("Не работает проектор", "Техническая помощь · сегодня, 10:30", "Главный зал", "Срочно", Red),
        DisplayRecord("Нужны дополнительные стулья", "Подготовка помещения · сегодня, 13:00", "Малая аудитория", "Назначена", Blue),
        DisplayRecord("Помочь с навигацией гостей", "Работа с посетителями · завтра, 09:00", "Главный вход", "Новая", Amber)
    )
    val schedule = listOf(
        DisplayRecord("Утренняя подготовка", "09:00–12:00 · 4 из 5 волонтёров", "Культурный центр", "1 место", Amber),
        DisplayRecord("Мастер-класс", "12:00–16:00 · все позиции закрыты", "Мастерская", "Заполнена", Green),
        DisplayRecord("Вечерняя программа", "17:00–21:00 · 3 из 6 волонтёров", "Главный зал", "3 места", Amber)
    )

    ScreenColumn {
        PageHeader("Главная", "Сводка по площадкам, бронированиям и работе волонтёров")
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StatCard("Новые заявки", "3", "Требуют внимания", Blue, Modifier.weight(1f))
            StatCard("Срочные", "1", "Нужна реакция", Red, Modifier.weight(1f))
            StatCard("Просроченные", "2", "Проверьте сроки", Amber, Modifier.weight(1f))
            StatCard("Свободные позиции", "4", "В сменах на сегодня", Green, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Panel(
                title = "Заявки на помощь",
                subtitle = "Последние обращения",
                modifier = Modifier.weight(1.15f)
            ) {
                requests.forEach { RecordRow(it) }
                Text(
                    "Всего активных заявок: 6",
                    color = Forest,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            Panel(
                title = "Ближайшие смены",
                subtitle = "Заполнение позиций волонтёров",
                modifier = Modifier.weight(1f)
            ) {
                schedule.forEach { RecordRow(it) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Panel("Контроль ресурсов", "Состояние на текущий момент", Modifier.weight(1f)) {
                MetricLine("Оборудование не возвращено", "2 позиции", Amber)
                MetricLine("Оборудование неисправно", "1 позиция", Red)
                MetricLine("Помещения заняты", "3 из 8", Blue)
                MetricLine("Площадки доступны", "2 из 3", Green)
            }
            Panel("Бюро находок", "Вещи, ожидающие владельцев", Modifier.weight(1f)) {
                RecordRow(DisplayRecord("Смартфон Samsung", "Найден сегодня, 11:42", "Фойе, стойка регистрации", "На хранении", Amber))
                RecordRow(DisplayRecord("Чёрный зонт", "Найден вчера, 18:20", "Гардероб", "На хранении", Amber))
            }
        }
    }
}

@Composable
private fun ResourcesScreen() {
    var selected by remember { mutableStateOf("Площадки") }
    val tabs = listOf("Площадки", "Помещения", "Оборудование")

    val venues = listOf(
        DisplayRecord("Культурный центр «Открытый берег»", "Основная площадка · 4 помещения · 12 единиц оборудования", "ул. Центральная, 12", "Активна", Green),
        DisplayRecord("Загородная площадка «Сосновая»", "Выездные мероприятия · 2 помещения · 5 единиц оборудования", "Сосновый проезд, 4", "Активна", Green),
        DisplayRecord("Летняя сцена", "Открытая площадка · без закреплённых помещений", "Парк у озера", "Сезонная", Blue)
    )
    val rooms = listOf(
        DisplayRecord("Большой зал", "Вместимость: 120 человек · 1 этаж", "Культурный центр «Открытый берег»", "Доступно", Green),
        DisplayRecord("Малая аудитория", "Вместимость: 30 человек · 2 этаж", "Культурный центр «Открытый берег»", "Забронировано", Amber),
        DisplayRecord("Мастерская", "Вместимость: 18 человек · рабочие столы", "Загородная площадка «Сосновая»", "Доступно", Green),
        DisplayRecord("Переговорная", "Вместимость: 10 человек · 2 этаж", "Культурный центр «Открытый берег»", "Доступно", Green)
    )
    val equipment = listOf(
        DisplayRecord("Проектор Epson EB-X49", "Инв. № EQ-001 · HDMI, пульт", "Большой зал", "Исправно", Green),
        DisplayRecord("Радиомикрофон Shure", "Инв. № EQ-002 · комплект из 2 шт.", "Кладовая оборудования", "Занято", Amber),
        DisplayRecord("Акустическая система", "Инв. № EQ-003 · две колонки", "Большой зал", "Исправно", Green),
        DisplayRecord("Удлинитель 15 м", "Инв. № EQ-004 · повреждён кабель", "Кладовая оборудования", "Неисправно", Red)
    )

    ScreenColumn {
        PageHeader("Ресурсы", "Управление площадками, помещениями и оборудованием")
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StatCard("Площадки", "3", "Все зарегистрированы", Green, Modifier.weight(1f))
            StatCard("Помещения", "8", "Привязаны к площадкам", Blue, Modifier.weight(1f))
            StatCard("Оборудование", "24", "Единиц в каталоге", ForestLight, Modifier.weight(1f))
            StatCard("Неисправно", "1", "Исключено из брони", Red, Modifier.weight(1f))
        }
        Panel("Каталог ресурсов", "Выберите категорию для просмотра списка") {
            SectionTabs(tabs, selected) { selected = it }
            Spacer(Modifier.height(8.dp))
            when (selected) {
                "Площадки" -> venues.forEach { RecordRow(it) }
                "Помещения" -> rooms.forEach { RecordRow(it) }
                else -> equipment.forEach { RecordRow(it) }
            }
        }
        InfoBanner(
            "Связи и доступность",
            "Помещение относится к одной площадке. Занятые ресурсы нельзя забронировать повторно на пересекающийся интервал, а неисправное оборудование недоступно для бронирования.",
            Blue
        )
    }
}

@Composable
private fun BookingsScreen() {
    var filter by remember { mutableStateOf("Все") }
    val bookings = listOf(
        DisplayRecord("Большой зал", "Сегодня · 09:00–13:00 · Организатор: Анна Смирнова", "Культурный центр", "Активно", Green),
        DisplayRecord("Проектор Epson EB-X49", "Сегодня · 10:00–12:00 · Получатель: Илья Петров", "Большой зал", "Активно", Green),
        DisplayRecord("Малая аудитория", "Сегодня · 14:00–17:00 · Организатор: Мария Волкова", "Культурный центр", "Ожидает", Blue),
        DisplayRecord("Радиомикрофон Shure", "Вчера · 15:00–18:00 · Получатель: Павел Орлов", "Большой зал", "Не возвращено", Amber),
        DisplayRecord("Мастерская", "Вчера · 09:00–12:00 · Организатор: Елена Ким", "Площадка «Сосновая»", "Завершено", Muted)
    )
    val visible = when (filter) {
        "Активные" -> bookings.filter { it.status == "Активно" || it.status == "Ожидает" }
        "Не возвращено" -> bookings.filter { it.status == "Не возвращено" }
        "Завершённые" -> bookings.filter { it.status == "Завершено" }
        else -> bookings
    }

    ScreenColumn {
        PageHeader("Бронирования", "Интервалы использования площадок, помещений и оборудования")
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StatCard("Всего записей", "18", "За текущий месяц", Blue, Modifier.weight(1f))
            StatCard("Активные", "5", "Ресурсы используются", Green, Modifier.weight(1f))
            StatCard("Ожидают выдачи", "2", "Начнутся сегодня", Amber, Modifier.weight(1f))
            StatCard("Не возвращено", "2", "Нужен контроль", Red, Modifier.weight(1f))
        }
        Panel("Журнал бронирований", "Демонстрационные записи и текущие статусы") {
            SectionTabs(listOf("Все", "Активные", "Не возвращено", "Завершённые"), filter) { filter = it }
            Spacer(Modifier.height(8.dp))
            visible.forEach { RecordRow(it) }
            if (visible.isEmpty()) EmptyState("По выбранному фильтру записей нет")
        }
        InfoBanner(
            "Проверка пересечений",
            "Система не должна разрешать повторное бронирование одного ресурса на тот же или пересекающийся интервал. После возврата оборудования или окончания бронирования ресурс снова становится доступен.",
            Green
        )
    }
}

@Composable
private fun VolunteersScreen() {
    var selected by remember { mutableStateOf("Волонтёры") }
    val volunteers = listOf(
        DisplayRecord("Анна Смирнова", "Координатор · +48 600 111 222", "Культурный центр", "Активна", Green),
        DisplayRecord("Илья Петров", "Техническая поддержка · +48 600 111 223", "Культурный центр", "Активен", Green),
        DisplayRecord("Мария Волкова", "Работа с посетителями · +48 600 111 224", "Площадка «Сосновая»", "Активна", Green),
        DisplayRecord("Павел Орлов", "Звуковое оборудование · +48 600 111 225", "Культурный центр", "Активен", Green)
    )
    val positions = listOf(
        DisplayRecord("Регистрация гостей", "Встреча и регистрация посетителей", "Работа с посетителями", "Нужны 2", Amber),
        DisplayRecord("Технический помощник", "Подключение оборудования и помощь спикерам", "Техническая поддержка", "Нужен 1", Amber),
        DisplayRecord("Навигация", "Помощь гостям на территории", "Информационная стойка", "Нужны 2", Amber),
        DisplayRecord("Координатор смены", "Контроль выполнения задач", "Организация", "Закрыта", Green)
    )
    val shifts = listOf(
        DisplayRecord("Утренняя подготовка", "Сегодня · 09:00–12:00 · 4 из 5 человек", "Большой зал", "Есть место", Amber),
        DisplayRecord("Мастер-класс", "Сегодня · 12:00–16:00 · 6 из 6 человек", "Мастерская", "Заполнена", Green),
        DisplayRecord("Вечерняя программа", "Сегодня · 17:00–21:00 · 3 из 6 человек", "Большой зал", "Есть места", Amber)
    )
    val assignments = listOf(
        DisplayRecord("Анна Смирнова", "Координатор смены · 09:00–12:00", "Большой зал", "Назначена", Green),
        DisplayRecord("Илья Петров", "Технический помощник · 09:00–12:00", "Большой зал", "Назначен", Green),
        DisplayRecord("Мария Волкова", "Регистрация гостей · 12:00–16:00", "Мастерская", "Назначена", Green),
        DisplayRecord("Свободная позиция", "Навигация · 17:00–21:00", "Главный вход", "Не назначена", Amber)
    )

    ScreenColumn {
        PageHeader("Волонтёры", "Люди, задачи, смены и распределение по позициям")
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StatCard("Волонтёры", "24", "В общем списке", Green, Modifier.weight(1f))
            StatCard("Позиции", "8", "Виды работ", Blue, Modifier.weight(1f))
            StatCard("Смены сегодня", "3", "На двух площадках", ForestLight, Modifier.weight(1f))
            StatCard("Не заполнено", "4", "Нужны назначения", Amber, Modifier.weight(1f))
        }
        Panel("Управление волонтёрами", "Переключайтесь между справочниками и расписанием") {
            SectionTabs(listOf("Волонтёры", "Позиции", "Смены", "Назначения"), selected) { selected = it }
            Spacer(Modifier.height(8.dp))
            when (selected) {
                "Волонтёры" -> volunteers.forEach { RecordRow(it) }
                "Позиции" -> positions.forEach { RecordRow(it) }
                "Смены" -> shifts.forEach { RecordRow(it) }
                else -> assignments.forEach { RecordRow(it) }
            }
        }
        InfoBanner(
            "Контроль назначений",
            "При выборе смены в назначение переносятся её время, площадка и помещение. Один волонтёр не может быть назначен на две смены, которые пересекаются по времени.",
            Blue
        )
    }
}

@Composable
private fun RequestsScreen() {
    var selected by remember { mutableStateOf("Заявки на помощь") }
    var filter by remember { mutableStateOf("Все") }
    val help = listOf(
        DisplayRecord("Не работает проектор", "Техническая помощь · до 12:00 · Илья Петров", "Главный зал", "Срочная", Red),
        DisplayRecord("Нужны дополнительные стулья", "Подготовка помещения · до 13:00 · Анна Смирнова", "Малая аудитория", "Назначена", Blue),
        DisplayRecord("Помочь с навигацией гостей", "Работа с посетителями · до завтра · не назначена", "Главный вход", "Новая", Amber),
        DisplayRecord("Проверить звуковое оборудование", "Техническая помощь · срок прошёл", "Большой зал", "Просрочена", Red)
    )
    val lost = listOf(
        DisplayRecord("Смартфон Samsung", "01.01.2027 · 11:42 · описание: чёрный чехол", "Фойе, стойка регистрации", "На хранении", Amber),
        DisplayRecord("Чёрный зонт", "31.12.2026 · 18:20 · складная модель", "Гардероб", "На хранении", Amber),
        DisplayRecord("Синий шарф", "30.12.2026 · 16:05 · возвращён владельцу", "Малая аудитория", "Возвращён", Green)
    )
    val visibleHelp = when (filter) {
        "Новые" -> help.filter { it.status == "Новая" }
        "Срочные" -> help.filter { it.status == "Срочная" }
        "Просроченные" -> help.filter { it.status == "Просрочена" }
        else -> help
    }

    ScreenColumn {
        PageHeader("Заявки и находки", "Обработка обращений и учёт потерянных вещей")
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StatCard("Активные заявки", "6", "Всего в работе", Blue, Modifier.weight(1f))
            StatCard("Срочные", "1", "Высокий приоритет", Red, Modifier.weight(1f))
            StatCard("Просроченные", "2", "Срок уже наступил", Amber, Modifier.weight(1f))
            StatCard("На хранении", "2", "Ожидают владельцев", ForestLight, Modifier.weight(1f))
        }
        Panel("Рабочий список", "Выберите нужный журнал") {
            SectionTabs(listOf("Заявки на помощь", "Бюро находок"), selected) { selected = it }
            Spacer(Modifier.height(8.dp))
            if (selected == "Заявки на помощь") {
                SectionTabs(listOf("Все", "Новые", "Срочные", "Просроченные"), filter) { filter = it }
                Spacer(Modifier.height(8.dp))
                visibleHelp.forEach { RecordRow(it) }
            } else {
                lost.forEach { RecordRow(it) }
            }
        }
        InfoBanner(
            "Статусы и сроки",
            "Заявка проходит состояния: новая, назначена, в работе, ожидает, выполнена или отменена. Для найденной вещи фиксируются место и время, а при возврате владельцу — дата, время и имя получателя.",
            Green
        )
    }
}

@Composable
private fun ReportsScreen() {
    var period by remember { mutableStateOf("Месяц") }
    var venue by remember { mutableStateOf("Все площадки") }
    var room by remember { mutableStateOf("Все помещения") }

    ScreenColumn {
        PageHeader("Отчёты", "Сводные списки для контроля ресурсов и работы волонтёров")
        Panel("Параметры отчёта", "Фильтры применяются к данным в отчётах") {
            Text("Период", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            SectionTabs(listOf("Неделя", "Месяц", "Квартал", "Всё время"), period) { period = it }
            Spacer(Modifier.height(12.dp))
            Text("Площадка", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            SectionTabs(listOf("Все площадки", "Открытый берег", "Сосновая"), venue) { venue = it }
            Spacer(Modifier.height(12.dp))
            Text("Помещение", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            SectionTabs(listOf("Все помещения", "Большой зал", "Мастерская"), room) { room = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            StatCard("Незаполненные позиции", "4", "В выбранном периоде", Amber, Modifier.weight(1f))
            StatCard("Невозвращённые вещи", "2", "Бюро находок", Blue, Modifier.weight(1f))
            StatCard("Занято / неисправно", "3", "Единицы оборудования", Red, Modifier.weight(1f))
            StatCard("Бронирования", "18", "Площадки и помещения", Green, Modifier.weight(1f))
        }
        Panel("Доступные отчёты", "Состав отчётов соответствует задачам проекта") {
            ReportRow("Незаполненные позиции волонтёров", "Смены, позиции и количество свободных мест", "4 позиции", Amber)
            ReportRow("Вещи, которые ещё не возвращены", "Дата обнаружения, название, место хранения и статус", "2 вещи", Blue)
            ReportRow("Занятое или неисправное оборудование", "Текущая занятость, состояние и место хранения", "3 единицы", Red)
            ReportRow("Забронированные площадки и помещения", "Ресурс, интервал бронирования и получатель", "18 записей", Green)
        }
        InfoBanner(
            "Выбранные параметры",
            "Период: $period · Площадка: $venue · Помещение: $room. Здесь показаны демонстрационные значения; подключение отчётов к постоянному хранилищу выполняется отдельно.",
            Blue
        )
    }
}

@Composable
private fun SettingsScreen() {
    ScreenColumn {
        PageHeader("Настройки", "Параметры рабочего пространства и демонстрационных данных")
        Panel("Рабочее пространство", "Основные сведения о проекте") {
            SettingRow("Название организации", "Открытый берег", "Изменить")
            SettingRow("Роль пользователя", "Организатор", "Назначена")
            SettingRow("Формат времени", "24 часа", "Активен")
            SettingRow("Язык интерфейса", "Русский", "Активен")
        }
        Panel("Правила работы", "Контроль бронирований и назначений") {
            SettingRow("Проверка пересечений бронирований", "Не разрешать пересекающиеся интервалы одного ресурса", "Включено")
            SettingRow("Блокировка неисправного оборудования", "Неисправные единицы недоступны для бронирования", "Включено")
            SettingRow("Проверка занятости волонтёров", "Запрет назначений на пересекающиеся смены", "Включено")
            SettingRow("Напоминания о возврате", "Контроль невозвращённого оборудования и вещей", "Включено")
        }
        Panel("Данные приложения", "Сведения о текущем режиме") {
            SettingRow("Режим", "Демонстрационные данные для просмотра экранов", "Демо")
            SettingRow("Хранение", "Локальное состояние интерфейса", "Временно")
            SettingRow("Версия", "0.1 · Compose Multiplatform Desktop", "Информация")
        }
        InfoBanner(
            "Важно",
            "Текущие записи предназначены для наполнения интерфейса и показа сценариев. Они пока не являются постоянной базой данных и не сохраняются после перезапуска приложения.",
            Amber
        )
    }
}

@Composable
private fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content
    )
}

@Composable
private fun PageHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    caption: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(CardColor, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(label, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Text(value, color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(7.dp).background(accent, CircleShape))
            Text(caption, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun Panel(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .background(CardColor, RoundedCornerShape(18.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (subtitle != null) Text(subtitle, color = Muted, fontSize = 11.sp)
            }
            content()
        }
    )
}

@Composable
private fun SectionTabs(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        items.forEach { item ->
            Box(
                modifier = Modifier
                    .background(if (item == selected) Forest else Workspace, RoundedCornerShape(9.dp))
                    .clickable { onSelect(item) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    item,
                    color = if (item == selected) Color.White else Forest,
                    fontSize = 11.sp,
                    fontWeight = if (item == selected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun RecordRow(record: DisplayRecord) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Workspace, RoundedCornerShape(12.dp))
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(8.dp).background(record.color, CircleShape))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(record.title, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(record.detail, color = Muted, fontSize = 10.sp)
            Text(record.place, color = ForestLight, fontSize = 10.sp)
        }
        Tag(record.status, record.color)
    }
}

@Composable
private fun Tag(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.13f), RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 6.dp)
    ) {
        Text(text, color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MetricLine(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Text(label, modifier = Modifier.weight(1f).padding(start = 9.dp), color = Ink, fontSize = 11.sp)
        Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ReportRow(title: String, description: String, count: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Workspace, RoundedCornerShape(12.dp))
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(34.dp).background(color.copy(alpha = 0.14f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Text("▤", color = color, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = Muted, fontSize = 10.sp)
        }
        Tag(count, color)
    }
}

@Composable
private fun SettingRow(title: String, description: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = Muted, fontSize = 10.sp)
        }
        Tag(value, Green)
    }
}

@Composable
private fun InfoBanner(title: String, message: String, accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(accent.copy(alpha = 0.09f), RoundedCornerShape(14.dp))
            .padding(15.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(Modifier.size(8.dp).padding(top = 3.dp).background(accent, CircleShape))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(message, color = Muted, fontSize = 11.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun NavigationIcon(index: Int, color: Color = Forest) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = 1.8.dp.toPx()
        val left = size.width * 0.12f
        val top = size.height * 0.12f
        val right = size.width * 0.88f
        val bottom = size.height * 0.88f

        when (index) {
            0 -> {
                val roof = Path().apply {
                    moveTo(left, size.height * 0.48f)
                    lineTo(size.width * 0.5f, top)
                    lineTo(right, size.height * 0.48f)
                }
                drawPath(roof, color, style = Stroke(stroke, cap = StrokeCap.Round))
                drawLine(color, Offset(size.width * 0.25f, size.height * 0.43f), Offset(size.width * 0.25f, bottom), stroke)
                drawLine(color, Offset(size.width * 0.75f, size.height * 0.43f), Offset(size.width * 0.75f, bottom), stroke)
                drawLine(color, Offset(size.width * 0.25f, bottom), Offset(size.width * 0.75f, bottom), stroke)
            }
            1 -> {
                drawRect(color, Offset(size.width * 0.12f, size.height * 0.18f), androidx.compose.ui.geometry.Size(size.width * 0.32f, size.height * 0.28f), style = Stroke(stroke))
                drawRect(color, Offset(size.width * 0.56f, size.height * 0.18f), androidx.compose.ui.geometry.Size(size.width * 0.32f, size.height * 0.28f), style = Stroke(stroke))
                drawRect(color, Offset(size.width * 0.12f, size.height * 0.56f), androidx.compose.ui.geometry.Size(size.width * 0.32f, size.height * 0.28f), style = Stroke(stroke))
                drawRect(color, Offset(size.width * 0.56f, size.height * 0.56f), androidx.compose.ui.geometry.Size(size.width * 0.32f, size.height * 0.28f), style = Stroke(stroke))
            }
            2 -> {
                drawRoundRect(color, Offset(size.width * 0.12f, size.height * 0.2f), androidx.compose.ui.geometry.Size(size.width * 0.76f, size.height * 0.68f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(stroke), style = Stroke(stroke))
                drawLine(color, Offset(size.width * 0.12f, size.height * 0.42f), Offset(size.width * 0.88f, size.height * 0.42f), stroke)
                drawLine(color, Offset(size.width * 0.32f, size.height * 0.1f), Offset(size.width * 0.32f, size.height * 0.3f), stroke)
                drawLine(color, Offset(size.width * 0.68f, size.height * 0.1f), Offset(size.width * 0.68f, size.height * 0.3f), stroke)
            }
            3 -> {
                drawCircle(color, radius = size.width * 0.16f, center = Offset(size.width * 0.5f, size.height * 0.3f), style = Stroke(stroke))
                val body = Path().apply {
                    moveTo(size.width * 0.16f, bottom)
                    cubicTo(size.width * 0.16f, size.height * 0.56f, size.width * 0.32f, size.height * 0.5f, size.width * 0.5f, size.height * 0.5f)
                    cubicTo(size.width * 0.68f, size.height * 0.5f, size.width * 0.84f, size.height * 0.56f, size.width * 0.84f, bottom)
                }
                drawPath(body, color, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            4 -> {
                drawRoundRect(color, Offset(size.width * 0.13f, size.height * 0.15f), androidx.compose.ui.geometry.Size(size.width * 0.74f, size.height * 0.7f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(stroke * 2), style = Stroke(stroke))
                drawLine(color, Offset(size.width * 0.28f, size.height * 0.4f), Offset(size.width * 0.72f, size.height * 0.4f), stroke)
                drawLine(color, Offset(size.width * 0.28f, size.height * 0.58f), Offset(size.width * 0.62f, size.height * 0.58f), stroke)
            }
            5 -> {
                drawLine(color, Offset(size.width * 0.15f, bottom), Offset(size.width * 0.15f, top), stroke)
                drawLine(color, Offset(size.width * 0.15f, bottom), Offset(right, bottom), stroke)
                drawLine(color, Offset(size.width * 0.28f, size.height * 0.68f), Offset(size.width * 0.48f, size.height * 0.48f), stroke * 1.5f)
                drawLine(color, Offset(size.width * 0.48f, size.height * 0.48f), Offset(size.width * 0.68f, size.height * 0.58f), stroke * 1.5f)
                drawLine(color, Offset(size.width * 0.68f, size.height * 0.58f), Offset(size.width * 0.87f, size.height * 0.25f), stroke * 1.5f)
            }
            else -> {
                drawCircle(color, radius = size.width * 0.22f, style = Stroke(stroke))
                drawCircle(color, radius = size.width * 0.08f)
                repeat(8) { i ->
                    val angle = i * (Math.PI / 4.0)
                    val inner = size.width * 0.29f
                    val outer = size.width * 0.42f
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    drawLine(
                        color,
                        Offset(cx + kotlin.math.cos(angle).toFloat() * inner, cy + kotlin.math.sin(angle).toFloat() * inner),
                        Offset(cx + kotlin.math.cos(angle).toFloat() * outer, cy + kotlin.math.sin(angle).toFloat() * outer),
                        stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
private fun WavesLogo(
    modifier: Modifier = Modifier,
    color: Color = Teal
) {
    Canvas(modifier = modifier.size(width = 52.dp, height = 36.dp)) {
        val strokeWidth = 3.5.dp.toPx()
        val waveHeight = size.height / 3f
        repeat(3) { index ->
            val y = waveHeight * (index + 0.5f)
            val path = Path().apply {
                moveTo(0f, y)
                cubicTo(
                    size.width * 0.16f, y - waveHeight * 0.55f,
                    size.width * 0.25f, y - waveHeight * 0.55f,
                    size.width * 0.42f, y
                )
                cubicTo(
                    size.width * 0.58f, y + waveHeight * 0.55f,
                    size.width * 0.68f, y + waveHeight * 0.55f,
                    size.width, y
                )
            }
            drawPath(path, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
        }
    }
}
