package com.android.consolevandeorganisator

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Forest = Color(0xFF1B4332)
private val ForestLight = Color(0xFF315D48)
private val Mint = Color(0xFFDCEEDC)
private val Workspace = Color(0xFFF1F6F0)
private val Ink = Color(0xFF183328)
private val Muted = Color(0xFF718078)
private val Green = Color(0xFF34845A)
private val Amber = Color(0xFFC18435)
private val Blue = Color(0xFF527DA7)
private val NewYellow = Color(0xFFFFF2C2)
private val UrgentRed = Color(0xFFF8DADA)
private val OverdueOrange = Color(0xFFFFE6CC)
private val HelpStatuses = listOf("Новая", "Назначена", "В работе", "Ожидает", "Выполнена", "Отменена")
private val FoundStatuses = listOf("На хранении", "Возвращена владельцу")

var currentSection by mutableIntStateOf(0)
private var volunteersTab by mutableStateOf("Волонтёры")
private var addAssignmentDialog by mutableStateOf(false)
private var pendingAssignmentShift by mutableStateOf<Long?>(null)
private var pendingAssignmentPosition by mutableStateOf<Long?>(null)
private var returnFoundDialog by mutableStateOf(false)
private var selectedFoundItemId by mutableStateOf<Long?>(null)
private var selectedHelpRequestId by mutableStateOf<Long?>(null)
private var editingHelpRequestId by mutableStateOf<Long?>(null)

@Composable
fun App() {
    var refresh by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var errorTitle by remember { mutableStateOf("Не удалось выполнить операцию") }
    fun runAction(action: () -> Unit) {
        try {
            action()
            refresh++
        } catch (error: Exception) {
            errorMessage = error.message ?: "Не удалось выполнить операцию"
            errorTitle = if (errorMessage!!.startsWith("Конфликт:")) "Конфликт бронирования" else "Не удалось выполнить операцию"
        }
    }

    MaterialTheme {
        Row(Modifier.fillMaxSize().background(Workspace)) {
            Column(
                Modifier.width(280.dp).fillMaxHeight().background(Forest).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WavesLogo()
                    Column {
                        Text("Открытый берег", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Пульт организатора", color = Mint, fontSize = 12.sp)
                    }
                }
                val sections = listOf("Главная", "Ресурсы", "Бронирования", "Волонтёры", "Заявки", "Отчёты", "Настройки")
                sections.forEachIndexed { index, label ->
                    Button(
                        onClick = { currentSection = index },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (index == currentSection) Mint else Color(0xFFEDE3F7),
                            contentColor = Forest
                        )
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.width(4.dp).height(20.dp).background(
                                if (index == currentSection) Forest else Color.Transparent, RoundedCornerShape(2.dp)))
                            NavigationIcon(index)
                            Text(label, Modifier.weight(1f), fontSize = 14.sp, textAlign = TextAlign.Start)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("ЛОКАЛЬНАЯ БАЗА SQLITE", color = Color(0xFFB8E5C5), fontWeight = FontWeight.Bold, fontSize = 10.sp)
                Text("Версия 0.2 · Пульт организатора", color = Color(0xFFB8CDBF), fontSize = 10.sp)
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                when (currentSection) {
                    0 -> DashboardScreen(refresh, ::runAction)
                    1 -> ResourcesScreen(refresh, ::runAction)
                    2 -> BookingsScreen(refresh, ::runAction)
                    3 -> VolunteersScreen(refresh, ::runAction)
                    4 -> RequestsScreen(refresh, ::runAction)
                    5 -> ReportsScreen(refresh)
                    else -> SettingsScreen(refresh, ::runAction)
                }
            }
        }
        if (errorMessage != null) {
            AlertDialog(onDismissRequest = { errorMessage = null },
                title = { Text(errorTitle, color = if (errorTitle == "Конфликт бронирования") Amber else Ink) },
                text = { Text(errorMessage ?: "") },
                confirmButton = { TextButton(onClick = { errorMessage = null }) { Text("Понятно") } })
        }
    }
}

@Composable
private fun DashboardScreen(refresh: Int, runAction: (() -> Unit) -> Unit) {
    var addRequestDialog by remember { mutableStateOf(false) }
    val requests = remember(refresh) { InventoryStorage.dashboardHelpRequests() }
    val venues = remember(refresh) { InventoryStorage.venues() }
    val rooms = remember(refresh) { InventoryStorage.rooms() }
    val people = remember(refresh) { InventoryStorage.responsibleOptions() }
    val workTypes = remember(refresh) { InventoryStorage.helpWorkTypes() }
    val unfilled = remember(refresh) { InventoryStorage.unfilledPositions() }
    val found = remember(refresh) { InventoryStorage.foundItems().filter { it.status == "На хранении" } }
    val equipment = remember(refresh) { InventoryStorage.equipmentProblems("Все") }
    val bookings = remember(refresh) { InventoryStorage.bookings().filter { it.closedAt == null } }
    var venueFilter by remember { mutableStateOf<Long?>(null) }
    var roomFilter by remember { mutableStateOf<Long?>(null) }
    var responsibleFilter by remember { mutableStateOf("Все") }
    val visible = requests.filter { request ->
        (venueFilter == null || request.venueId == venueFilter) &&
            (roomFilter == null || request.roomId == roomFilter) &&
            (responsibleFilter == "Все" ||
                (responsibleFilter == "Не назначен" && request.responsibleId == null) ||
                request.responsibleName == responsibleFilter)
    }

    Screen {
        PageHeader("Главная", "Сводка по мероприятию и задачи, требующие внимания")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Открытые заявки", requests.size.toString(), Blue, Modifier.weight(1f))
            StatTile("Срочные", requests.count { it.isUrgent }.toString(), Color(0xFFB86A6A), Modifier.weight(1f))
            StatTile("Просроченные", requests.count { it.isOverdue }.toString(), Amber, Modifier.weight(1f))
            StatTile("Свободные позиции", unfilled.size.toString(), Green, Modifier.weight(1f))
        }
        Panel("Заявки на помощь", "Выполненные и отменённые заявки скрыты. Без ответственного отображаются первыми.") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                PrimaryButton("+ Новая заявка") { addRequestDialog = true }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IdDropdown("Площадка", venueFilter, venues.map { it.id to it.name }, { venueFilter = it; roomFilter = null }, true, Modifier.weight(1f))
                IdDropdown("Помещение", roomFilter, rooms.filter { venueFilter == null || it.venueId == venueFilter }.map { it.id to it.name },
                    { roomFilter = it }, true, Modifier.weight(1f))
                TextDropdown("Ответственный", responsibleFilter,
                    listOf("Все", "Не назначен") + people.map { it.name }, modifier = Modifier.weight(1f)) { responsibleFilter = it }
            }
            if (visible.isEmpty()) EmptyState("Нет заявок по выбранным фильтрам")
            visible.forEach { request ->
                val color = when {
                    request.isOverdue -> OverdueOrange
                    request.isUrgent -> UrgentRed
                    request.status == "Новая" -> NewYellow
                    else -> Workspace
                }
                RecordCard(request.workName, request.dueAt + " · " + request.venueName + " / " + request.roomName,
                    "Ответственный: " + request.responsibleName.ifBlank { "не назначен" } + " · " + request.status,
                    color, trailing = { TextButton(onClick = { selectedHelpRequestId = request.id; currentSection = 4 }) { Text("Открыть") } })
            }
        }
        Panel("Незаполненные позиции волонтёров", "Смена, площадка, помещение и задача") {
            if (unfilled.isEmpty()) EmptyState("Все позиции укомплектованы")
            unfilled.forEach { item ->
                RecordCard(item.taskName + " · " + item.shiftName,
                    item.venueName + " / " + item.roomName,
                    "Назначено " + item.assignedCount + " из " + item.requiredCount,
                    NewYellow, trailing = {
                        TextButton(onClick = { volunteersTab = "Назначения"; pendingAssignmentShift = item.shiftId; pendingAssignmentPosition = item.positionId; addAssignmentDialog = true; currentSection = 3 }) { Text("Назначить") }
                    })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Panel("Бюро находок", "Вещи, ожидающие владельцев", Modifier.weight(1f)) {
                if (found.isEmpty()) EmptyState("Невозвращённых вещей нет")
                found.forEach { RecordCard(it.name, "Найдено: " + it.foundAt, it.roomName, NewYellow) }
            }
            Panel("Оборудование", "Неисправное или ещё не возвращённое", Modifier.weight(1f)) {
                if (equipment.isEmpty()) EmptyState("Проблем с оборудованием нет")
                equipment.forEach {
                    RecordCard(it.name, if (it.isBroken) "Неисправно" else "Выдано и не возвращено", it.description,
                        if (it.isBroken) UrgentRed else OverdueOrange)
                }
            }
        }
        Panel("Активные бронирования", "Площадки, помещения и оборудование") {
            if (bookings.isEmpty()) EmptyState("Активных бронирований нет")
            bookings.take(8).forEach {
                RecordCard(it.resourceName, it.startAt + " — " + it.endAt,
                    it.resourceTypeLabel + " · " + it.organizerName, Workspace)
            }
        }
    }
    if (addRequestDialog) {
        HelpRequestDialog(null, workTypes, venues, rooms, people, { addRequestDialog = false }) { input ->
            runAction {
                InventoryStorage.addHelpRequest(input)
                addRequestDialog = false
            }
        }
    }
}

@Composable
private fun ResourcesScreen(refresh: Int, runAction: (() -> Unit) -> Unit) {
    var tab by remember { mutableStateOf("Площадки") }
    var add by remember { mutableStateOf(false) }
    var selectedVenueFilter by remember { mutableStateOf<Long?>(null) }
    var editingVenueId by remember { mutableStateOf<Long?>(null) }
    var editingRoomId by remember { mutableStateOf<Long?>(null) }
    var editingEquipmentId by remember { mutableStateOf<Long?>(null) }
    val venues = remember(refresh) { InventoryStorage.venues() }
    val rooms = remember(refresh) { InventoryStorage.rooms() }
    val equipment = remember(refresh) { InventoryStorage.equipment() }
    val visibleRooms = rooms.filter { selectedVenueFilter == null || it.venueId == selectedVenueFilter }
    Screen {
        PageHeader("Ресурсы", "Иерархия площадок и помещений, а также оборудование")
        Panel("Справочники", "Каждое помещение связано с одной площадкой. Связь можно изменить в карточке помещения.") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Tabs(listOf("Площадки", "Помещения", "Оборудование"), tab, { tab = it })
                Spacer(Modifier.weight(1f))
                PrimaryButton("+ Добавить") { add = true }
            }
            when (tab) {
                "Площадки" -> {
                    if (venues.isEmpty()) EmptyState("Площадок пока нет")
                    venues.forEach { venue ->
                        val roomCount = rooms.count { it.venueId == venue.id }
                        RecordCard(
                            venue.name,
                            venue.description,
                            "$roomCount помещений",
                            Workspace,
                            trailing = {
                                TextButton(onClick = { editingVenueId = venue.id }) { Text("Изменить") }
                                TextButton(onClick = {
                                    selectedVenueFilter = venue.id
                                    tab = "Помещения"
                                }) { Text("Помещения") }
                            }
                        )
                    }
                }
                "Помещения" -> {
                    PairDropdown(
                        "Площадка",
                        selectedVenueFilter?.toString() ?: "all",
                        listOf("all" to "Все площадки") + venues.map { it.id.toString() to it.name },
                        onSelected = { selectedVenueFilter = it.toLongOrNull() }
                    )
                    if (visibleRooms.isEmpty()) {
                        EmptyState(if (selectedVenueFilter == null) "Помещений пока нет" else "У этой площадки пока нет помещений")
                    }
                    visibleRooms.forEach { room ->
                        RecordCard(
                            room.name,
                            room.description,
                            "Площадка: " + room.venueName,
                            Workspace,
                            trailing = {
                                TextButton(onClick = { editingRoomId = room.id }) { Text("Изменить") }
                            }
                        )
                    }
                }
                else -> {
                    if (equipment.isEmpty()) EmptyState("Оборудования пока нет")
                    equipment.forEach { item ->
                        RecordCard(item.name, item.description,
                            when { item.isBroken -> "Неисправно"; item.isBooked -> "Выдано"; else -> "Исправно" },
                            if (item.isBroken) UrgentRed else if (item.isBooked) OverdueOrange else Workspace,
                            trailing = {
                                TextButton(onClick = { editingEquipmentId = item.id }) { Text("Изменить") }
                                TextButton(onClick = { runAction { InventoryStorage.setEquipmentBroken(item.id, !item.isBroken) } }) {
                                    Text(if (item.isBroken) "Исправно" else "Неисправно")
                                }
                            })
                    }
                }
            }
        }
    }
    if (add) when (tab) {
        "Площадки" -> VenueDialog(null, { add = false }) { n, d ->
            runAction { InventoryStorage.addVenue(n, d); add = false }
        }
        "Помещения" -> RoomDialog(null, venues, selectedVenueFilter, { add = false }) { venueId, n, d ->
            runAction { InventoryStorage.addRoom(venueId, n, d); add = false }
        }
        else -> EquipmentDialog(null, { add = false }) { n, b, d ->
            runAction { InventoryStorage.addEquipment(n, b, d); add = false }
        }
    }
    val editingVenue = venues.firstOrNull { it.id == editingVenueId }
    if (editingVenue != null) {
        VenueDialog(editingVenue, { editingVenueId = null }) { n, d ->
            runAction { InventoryStorage.updateVenue(editingVenue.id, n, d); editingVenueId = null }
        }
    }
    val editingEquipment = equipment.firstOrNull { it.id == editingEquipmentId }
    if (editingEquipment != null) {
        EquipmentDialog(editingEquipment, { editingEquipmentId = null }) { n, broken, d ->
            runAction {
                InventoryStorage.updateEquipment(editingEquipment.id, n, broken, d)
                editingEquipmentId = null
            }
        }
    }
    val editingRoom = rooms.firstOrNull { it.id == editingRoomId }
    if (editingRoom != null) {
        RoomDialog(editingRoom, venues, editingRoom.venueId, { editingRoomId = null }) { venueId, n, d ->
            runAction {
                InventoryStorage.updateRoom(editingRoom.id, venueId, n, d)
                selectedVenueFilter = venueId
                editingRoomId = null
            }
        }
    }
}

@Composable
private fun BookingsScreen(refresh: Int, runAction: (() -> Unit) -> Unit) {
    var add by remember { mutableStateOf(false) }
    val bookings = remember(refresh) { InventoryStorage.bookings() }
    val venues = remember(refresh) { InventoryStorage.venues() }
    val rooms = remember(refresh) { InventoryStorage.rooms() }
    Screen {
        PageHeader("Бронирования", "Выдача ресурсов на временной интервал и отметка возврата")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Все операции", bookings.size.toString(), Blue, Modifier.weight(1f))
            StatTile("Активные", bookings.count { it.closedAt == null }.toString(), Green, Modifier.weight(1f))
            StatTile("Закрытые", bookings.count { it.closedAt != null }.toString(), Muted, Modifier.weight(1f))
        }
        Panel("Журнал бронирований", "Пересечения ресурса и связанной площадки/помещения запрещены. Неисправное оборудование нельзя выдать.") {
            PrimaryButton("+ Новое бронирование") { add = true }
            if (bookings.isEmpty()) EmptyState("Бронирований пока нет")
            bookings.forEach { item ->
                RecordCard(item.resourceName, item.resourceTypeLabel + " · " + item.startAt + " — " + item.endAt,
                    (if (item.resourceType == "room") "Площадка: " + item.venueName + " · " else "") + "Получатель: " + item.organizerName + " · " + item.comment,
                    if (item.closedAt == null) NewYellow else Workspace,
                    trailing = {
                        if (item.closedAt == null) TextButton(onClick = { runAction { InventoryStorage.closeBooking(item.id) } }) {
                            Text(if (item.resourceType == "equipment") "Возврат" else "Завершить")
                        } else Text("Закрыто: " + item.closedAt, color = Muted, fontSize = 10.sp)
                    })
            }
        }
    }
    if (add) BookingDialog(venues, rooms, { add = false }) { type, id, start, end, org, comment ->
        runAction { InventoryStorage.addBooking(type, id, start, end, org, comment); add = false }
    }
}

@Composable
private fun VolunteersScreen(refresh: Int, runAction: (() -> Unit) -> Unit) {
    var add by remember { mutableStateOf(false) }
    val tabs = listOf("Волонтёры", "Организаторы", "Сотрудники", "Задачи", "Смены", "Назначения")
    val volunteers = remember(refresh) { InventoryStorage.volunteers() }
    val organizers = remember(refresh) { InventoryStorage.organizers() }
    val employees = remember(refresh) { InventoryStorage.employees() }
    val tasks = remember(refresh) { InventoryStorage.tasks() }
    val shifts = remember(refresh) { InventoryStorage.shifts() }
    Screen {
        PageHeader("Волонтёры и смены", "Справочники, график работы и распределение людей по задачам")
        Panel("Управление", "Одна позиция может быть закреплена за несколькими волонтёрами") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Tabs(tabs, volunteersTab, { volunteersTab = it })
                Spacer(Modifier.weight(1f))
                PrimaryButton("+ Добавить") { add = true }
            }
            when (volunteersTab) {
                "Волонтёры" -> {
                    if (volunteers.isEmpty()) EmptyState("Волонтёров пока нет")
                    volunteers.forEach { RecordCard(it.name, it.phone, it.comment, Workspace) }
                }
                "Организаторы" -> {
                    if (organizers.isEmpty()) EmptyState("Организаторов пока нет")
                    organizers.forEach { RecordCard(it.name, it.phone, it.comment, Workspace) }
                }
                "Сотрудники" -> {
                    if (employees.isEmpty()) EmptyState("Сотрудников пока нет")
                    employees.forEach { RecordCard(it.name, it.phone, it.comment, Workspace) }
                }
                "Задачи" -> {
                    if (tasks.isEmpty()) EmptyState("Задач пока нет")
                    tasks.forEach { RecordCard(it.name, it.description, "Позиция волонтёра", Workspace) }
                }
                "Смены" -> {
                    if (shifts.isEmpty()) EmptyState("Смен пока нет")
                    shifts.forEach { shift ->
                        RecordCard(shift.name, shift.startAt + " — " + shift.endAt,
                            shift.venueName + " · " + shift.roomName, Workspace)
                        shift.positions.forEach { pos ->
                            RecordCard("↳ " + pos.taskName, "Волонтёров: " + pos.assignedCount + " из " + pos.requiredCount,
                                pos.assignedNames.ifBlank { "Нет назначенных волонтёров" },
                                if (pos.assignedCount < pos.requiredCount) NewYellow else Mint)
                        }
                    }
                }
                else -> {
                    if (shifts.isEmpty()) EmptyState("Сначала создайте смену")
                    shifts.forEach { shift ->
                        Text(shift.name + " · " + shift.startAt + " — " + shift.endAt, color = Forest, fontWeight = FontWeight.Bold)
                        shift.positions.forEach { pos ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(pos.taskName, color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text(pos.assignedCount.toString() + " / " + pos.requiredCount + " назначено", color = Muted, fontSize = 10.sp)
                                }
                                TextButton(onClick = {
                                    pendingAssignmentShift = shift.id
                                    pendingAssignmentPosition = pos.id
                                    addAssignmentDialog = true
                                }) { Text("Назначить") }
                            }
                        }
                    }
                }
            }
        }
    }
    if (add) when (volunteersTab) {
        "Волонтёры" -> PersonDialog("Новый волонтёр", { add = false }) { n, p, c -> runAction { InventoryStorage.addVolunteer(n,p,c); add=false } }
        "Организаторы" -> PersonDialog("Новый организатор", { add = false }) { n, p, c -> runAction { InventoryStorage.addOrganizer(n,p,c); add=false } }
        "Сотрудники" -> PersonDialog("Новый сотрудник", { add = false }) { n, p, c -> runAction { InventoryStorage.addEmployee(n,p,c); add=false } }
        "Задачи" -> NameDescriptionDialog("Новая задача", { add = false }) { n, d -> runAction { InventoryStorage.addTask(n,d); add=false } }
        "Смены" -> ShiftDialog(InventoryStorage.venues(), InventoryStorage.rooms(), tasks, { add = false }) { n,s,e,v,r,t,d ->
            runAction { InventoryStorage.addShift(n,s,e,v,r,t,d); add=false }
        }
        "Назначения" -> AddAssignmentsDialog(shifts, volunteers, pendingAssignmentShift, pendingAssignmentPosition,
            { add=false }) { s,p,v -> runAction { InventoryStorage.addAssignments(s,p,v); add=false } }
    }
    if (addAssignmentDialog) AddAssignmentsDialog(shifts, volunteers, pendingAssignmentShift, pendingAssignmentPosition,
        { addAssignmentDialog=false }) { s,p,v ->
            runAction { InventoryStorage.addAssignments(s,p,v); addAssignmentDialog=false }
        }
}

@Composable
private fun RequestsScreen(refresh: Int, runAction: (() -> Unit) -> Unit) {
    var tab by remember { mutableStateOf("Заявки") }
    var add by remember { mutableStateOf(false) }
    val requests = remember(refresh) { InventoryStorage.helpRequests() }
    val types = remember(refresh) { InventoryStorage.helpWorkTypes() }
    val venues = remember(refresh) { InventoryStorage.venues() }
    val rooms = remember(refresh) { InventoryStorage.rooms() }
    val people = remember(refresh) { InventoryStorage.responsibleOptions() }
    val found = remember(refresh) { InventoryStorage.foundItems() }
    Screen {
        PageHeader("Заявки и бюро находок", "Обработка обращений, назначение ответственных и возврат вещей")
        Panel("Рабочие списки", "Статусы заявок и бюро находок выбираются из фиксированных списков") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Tabs(listOf("Заявки", "Виды работ", "Бюро находок"), tab, { tab = it })
                Spacer(Modifier.weight(1f))
                PrimaryButton("+ Добавить") { add=true }
            }
            when(tab) {
                "Заявки" -> {
                    if(requests.isEmpty()) EmptyState("Заявок пока нет")
                    requests.forEach { item ->
                        RecordCard(item.workName, item.createdAt + " · срок: " + item.dueAt,
                            item.venueName + " / " + item.roomName + " · " + item.responsibleName.ifBlank { "не назначен" } +
                                " · " + item.responsiblePhone,
                            when { item.status=="Выполнена" -> Mint; item.isUrgent -> UrgentRed; item.isOverdue -> OverdueOrange; else -> Workspace },
                            trailing = {
                                TextButton(onClick = { editingHelpRequestId = item.id }) { Text("Изменить") }
                                TextDropdown("Статус", item.status, HelpStatuses, modifier = Modifier.width(170.dp)) { status ->
                                    runAction { InventoryStorage.updateHelpRequestStatus(item.id,status) }
                                }
                            })
                        if(item.description.isNotBlank()) Text(item.description,color=Muted,fontSize=11.sp,modifier=Modifier.padding(start=16.dp,bottom=8.dp))
                    }
                }
                "Виды работ" -> {
                    if(types.isEmpty()) EmptyState("Видов работ пока нет")
                    types.forEach { RecordCard(it.name,it.description,"Вид работ для заявки",Workspace) }
                }
                else -> {
                    if(found.isEmpty()) EmptyState("Найденных вещей пока нет")
                    found.forEach { item ->
                        RecordCard(item.name,item.foundAt + " · " + item.roomName,
                            item.status + if(item.returnedTo.isBlank()) "" else " · Кому: " + item.returnedTo + " · " + item.returnedAt,
                            if(item.status=="На хранении") NewYellow else Mint,
                            trailing = {
                                if(item.status=="На хранении") TextButton(onClick={
                                    selectedFoundItemId=item.id;returnFoundDialog=true
                                }) { Text("Вернуть") }
                            })
                        if(item.description.isNotBlank()) Text(item.description,color=Muted,fontSize=11.sp,modifier=Modifier.padding(start=16.dp,bottom=8.dp))
                    }
                }
            }
        }
    }
    if(add) when(tab) {
        "Заявки" -> HelpRequestDialog(null,types,venues,rooms,people,{add=false}) { input ->
            runAction { InventoryStorage.addHelpRequest(input);add=false }
        }
        "Виды работ" -> NameDescriptionDialog("Новый вид работ",{add=false}) { n,_ ->
            runAction { InventoryStorage.addHelpWorkType(n);add=false }
        }
        else -> FoundItemDialog(rooms,{add=false}) { item ->
            runAction { InventoryStorage.addFoundItem(item);add=false }
        }
    }
    val editingRequest = requests.firstOrNull { it.id == editingHelpRequestId }
    if (editingRequest != null) {
        HelpRequestDialog(editingRequest,types,venues,rooms,people,{ editingHelpRequestId = null }) { input ->
            runAction { InventoryStorage.updateHelpRequest(editingRequest.id,input); editingHelpRequestId = null }
        }
    }

    val focusedRequest = requests.firstOrNull { it.id == selectedHelpRequestId }
    if (focusedRequest != null) {
        HelpRequestDetailsDialog(
            request = focusedRequest,
            onDismiss = { selectedHelpRequestId = null },
            onSaveStatus = { status ->
                runAction {
                    InventoryStorage.updateHelpRequestStatus(focusedRequest.id, status)
                    selectedHelpRequestId = null
                }
            }
        )
    }

    if(returnFoundDialog) {
        val item=found.firstOrNull{it.id==selectedFoundItemId}
        if(item!=null) ReturnFoundDialog(item.name,{returnFoundDialog=false}) { date,to ->
            runAction { InventoryStorage.returnFoundItem(item.id,date,to);returnFoundDialog=false }
        }
    }
}

@Composable
private fun ReportsScreen(refresh:Int) {
    val bookings=remember(refresh){InventoryStorage.bookings()}
    val venues=remember(refresh){InventoryStorage.venues()}
    val rooms=remember(refresh){InventoryStorage.rooms()}
    val unfilled=remember(refresh){InventoryStorage.unfilledPositions()}
    val things=remember(refresh){InventoryStorage.foundItems().filter{it.status=="На хранении"}}
    val equipment=remember(refresh){InventoryStorage.equipmentProblems("Все")}
    var venue by remember{mutableStateOf<Long?>(null)}
    var room by remember{mutableStateOf<Long?>(null)}
    var from by remember{mutableStateOf("")}
    var to by remember{mutableStateOf("")}
    var equipmentFilter by remember{mutableStateOf("Все")}
    val venueName=venues.firstOrNull{it.id==venue}?.name
    val roomName=rooms.firstOrNull{it.id==room}?.name
    val filteredBookings=bookings.filter{
        (venue==null || (it.resourceType == "venue" && it.resourceId == venue) || (it.resourceType == "room" && it.venueName == venueName)) && (room==null || (it.resourceType == "room" && it.resourceId == room)) &&
            (from.isBlank()||it.startAt>=from)&&(to.isBlank()||it.startAt<=to+" 23:59")
    }
    val filteredEquipment=when(equipmentFilter){"Только неисправное"->equipment.filter{it.isBroken};"Только невозвращённое"->equipment.filter{it.isBooked};else->equipment}
    Screen {
        PageHeader("Отчёты","Операционные списки и фильтры для контроля мероприятия")
        Panel("Незаполненные позиции","Можно перейти к назначению волонтёров") {
            IdDropdown("Площадка",venue,venues.map{it.id to it.name},{venue=it;room=null},true)
            val list=unfilled.filter{venue==null||it.venueName==venueName}
            if(list.isEmpty()) EmptyState("Незаполненных позиций нет")
            list.forEach{item->RecordCard(item.taskName+" · "+item.shiftName,item.venueName+" / "+item.roomName,
                "Назначено "+item.assignedCount+" из "+item.requiredCount,NewYellow,
                trailing={TextButton(onClick={volunteersTab="Назначения";pendingAssignmentShift=item.shiftId;pendingAssignmentPosition=item.positionId;addAssignmentDialog=true;currentSection=3}){Text("Назначить")}})}
        }
        Row(horizontalArrangement=Arrangement.spacedBy(14.dp)){
            Panel("Невозвращённые вещи","Бюро находок",Modifier.weight(1f)){
                if(things.isEmpty()) EmptyState("Все вещи возвращены")
                things.forEach{RecordCard(it.name,it.foundAt,it.roomName,NewYellow)}
            }
            Panel("Оборудование","Неисправное и невозвращённое",Modifier.weight(1f)){
                TextDropdown("Фильтр",equipmentFilter,listOf("Все","Только неисправное","Только невозвращённое")){equipmentFilter=it}
                if(filteredEquipment.isEmpty()) EmptyState("Нет записей")
                filteredEquipment.forEach{RecordCard(it.name,it.description,if(it.isBroken)"Неисправно" else "Не возвращено",if(it.isBroken)UrgentRed else OverdueOrange)}
            }
        }
        Panel("Бронирования площадок и помещений","Фильтр по периоду, площадке и помещению"){
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Field("С даты (ГГГГ-ММ-ДД)",from,{from=it},Modifier.weight(1f))
                Field("По дату (ГГГГ-ММ-ДД)",to,{to=it},Modifier.weight(1f))
            }
            IdDropdown("Площадка",venue,venues.map{it.id to it.name},{venue=it},true)
            IdDropdown("Помещение",room,rooms.filter{venue==null||it.venueId==venue}.map{it.id to it.name},{room=it},true)
            val list=filteredBookings.filter{it.resourceType!="equipment"}
            if(list.isEmpty()) EmptyState("Нет бронирований по фильтрам")
            list.forEach{RecordCard(it.resourceName,it.startAt+" — "+it.endAt,it.venueName+" · "+it.organizerName,if(it.closedAt==null)NewYellow else Workspace)}
        }
    }
}

@Composable
private fun SettingsScreen(refresh: Int, runAction: (() -> Unit) -> Unit) {
    val responsible = remember(refresh) { InventoryStorage.responsibleDirectory() }
    Screen {
        PageHeader("Настройки","Локальное хранилище и правила работы")
        Panel("Рабочее пространство"){
            InfoLine("Организация","Открытый берег")
            InfoLine("Язык","Русский")
            InfoLine("Формат даты","ГГГГ-ММ-ДД ЧЧ:ММ")
        }
        Panel("Ответственные для заявок", "Список формируется из сотрудников и волонтёров. Включите тех, кто должен быть доступен при назначении заявки.") {
            if (responsible.isEmpty()) EmptyState("Сначала добавьте сотрудников или волонтёров в соответствующем разделе")
            responsible.forEach { person ->
                RecordCard(
                    person.name,
                    person.phone,
                    if (person.type == "employee") "Сотрудник" else "Волонтёр",
                    if (person.isEnabled) Workspace else Color(0xFFEDEFEA),
                    trailing = {
                        Checkbox(
                            checked = person.isEnabled,
                            onCheckedChange = { enabled ->
                                runAction { InventoryStorage.setResponsibleEnabled(person.type, person.id, enabled) }
                            }
                        )
                    }
                )
            }
        }
        Panel("База данных"){
            InfoLine("Тип","SQLite")
            InfoLine("Файл",InventoryStorage.databasePath())
            InfoLine("Сохранение","Автоматически при добавлении или изменении записи")
        }
        Panel("Контроль целостности"){
            InfoLine("Бронирования","Пересечения ресурса и связанной площадки/помещения блокируются")
            InfoLine("Оборудование","Неисправные единицы нельзя забронировать")
            InfoLine("Назначения","Волонтёр не может работать в пересекающихся сменах")
            InfoLine("Статусы","Фиксированные списки для заявок и бюро находок")
        }
    }
}

@Composable
private fun VenueDialog(initial: Venue?, onDismiss:()->Unit, onSave:(String,String)->Unit) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var desc by remember(initial?.id) { mutableStateOf(initial?.description ?: "") }
    FormDialog(
        if (initial == null) "Новая площадка" else "Редактирование площадки",
        onDismiss,
        {
            Field("Наименование", name, { name = it })
            Field("Описание", desc, { desc = it }, multiline = true)
        },
        { onSave(name, desc) },
        name.isNotBlank()
    )
}
@Composable
private fun RoomDialog(
    initial: Room?,
    venues: List<Venue>,
    presetVenueId: Long?,
    onDismiss: () -> Unit,
    onSave: (Long, String, String) -> Unit
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var desc by remember(initial?.id) { mutableStateOf(initial?.description ?: "") }
    var venue by remember(initial?.id) { mutableStateOf(initial?.venueId ?: presetVenueId ?: venues.firstOrNull()?.id) }
    FormDialog(
        if (initial == null) "Новое помещение" else "Редактирование помещения",
        onDismiss,
        {
            IdDropdown("Площадка", venue, venues.map { it.id to it.name }, { venue = it })
            Field("Наименование", name, { name = it })
            Field("Описание", desc, { desc = it }, multiline = true)
        },
        { if (venue != null) onSave(venue!!, name, desc) },
        name.isNotBlank() && venue != null
    )
}
@Composable
private fun EquipmentDialog(initial: Equipment?, onDismiss:()->Unit, onSave:(String,Boolean,String)->Unit) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var broken by remember(initial?.id) { mutableStateOf(initial?.isBroken ?: false) }
    var desc by remember(initial?.id) { mutableStateOf(initial?.description ?: "") }
    FormDialog(
        if (initial == null) "Новое оборудование" else "Редактирование оборудования",
        onDismiss,
        {
            Field("Наименование", name, { name = it })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(broken, { broken = it })
                Text("Неисправно", color = Ink, fontSize = 12.sp)
            }
            Field("Описание", desc, { desc = it }, multiline = true)
            if (initial?.isBooked == true) {
                Text("Оборудование сейчас выдано. Изменение его названия и описания не закроет бронирование.", color = Muted, fontSize = 10.sp)
            }
        },
        { onSave(name, broken, desc) },
        name.isNotBlank()
    )
}
@Composable
private fun BookingDialog(
    venues: List<Venue>,
    rooms: List<Room>,
    onDismiss: () -> Unit,
    onSave: (String, Long, String, String, Long, String) -> Unit
) {
    var type by remember { mutableStateOf("Помещение") }
    var resource by remember { mutableStateOf<Long?>(null) }
    var venue by remember { mutableStateOf(venues.firstOrNull()?.id) }
    var organiser by remember { mutableStateOf(InventoryStorage.organizers().firstOrNull()?.id) }
    var start by remember { mutableStateOf("") }
    var end by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    val resources = when (type) {
        "Площадка" -> venues.map { it.id to it.name }
        "Оборудование" -> InventoryStorage.equipment().filter { !it.isBroken }.map { it.id to it.name }
        else -> rooms.filter { it.venueId == venue }.map { it.id to it.name }
    }
    val organisers = InventoryStorage.organizers()
    FormDialog("Новое бронирование", onDismiss, {
        TextDropdown("Что бронируется", type, listOf("Площадка", "Помещение", "Оборудование")) {
            type = it
            resource = null
        }
        if (type == "Помещение") {
            IdDropdown("Площадка", venue, venues.map { it.id to it.name }, { venue = it; resource = null })
        }
        IdDropdown(if (type == "Помещение") "Помещение" else "Ресурс", resource, resources, { resource = it })
        IdDropdown("Получатель", organiser, organisers.map { it.id to it.name }, { organiser = it })
        Field("Дата и время выдачи", start, { start = it }, placeholder = "2027-01-03 09:00")
        Field("Дата и время окончания", end, { end = it }, placeholder = "2027-01-03 12:00")
        Field("Комментарий", comment, { comment = it }, multiline = true)
        Text("Формат: ГГГГ-ММ-ДД ЧЧ:ММ", color = Muted, fontSize = 10.sp)
    }, {
        if (resource != null && organiser != null) onSave(
            when (type) { "Площадка" -> "venue"; "Помещение" -> "room"; else -> "equipment" },
            resource!!, start, end, organiser!!, comment
        )
    }, resource != null && organiser != null && start.isNotBlank() && end.isNotBlank())
}
@Composable
private fun PersonDialog(title:String,onDismiss:()->Unit,onSave:(String,String,String)->Unit){
    var name by remember{mutableStateOf("")};var phone by remember{mutableStateOf("")};var comment by remember{mutableStateOf("")}
    FormDialog(title,onDismiss,{Field("ФИО",name,{name=it});Field("Телефон",phone,{phone=it});Field("Комментарий",comment,{comment=it},multiline=true)},
        {onSave(name,phone,comment)},name.isNotBlank())
}
@Composable
private fun NameDescriptionDialog(title:String,onDismiss:()->Unit,onSave:(String,String)->Unit){
    var name by remember{mutableStateOf("")};var desc by remember{mutableStateOf("")}
    FormDialog(title,onDismiss,{Field("Наименование",name,{name=it});Field("Описание",desc,{desc=it},multiline=true)},
        {onSave(name,desc)},name.isNotBlank())
}
@Composable
private fun ShiftDialog(venues:List<Venue>,rooms:List<Room>,tasks:List<Task>,onDismiss:()->Unit,
    onSave:(String,String,String,Long,Long?,List<Long>,String)->Unit){
    var name by remember{mutableStateOf("")};var start by remember{mutableStateOf("")};var end by remember{mutableStateOf("")}
    var venue by remember{mutableStateOf(venues.firstOrNull()?.id)};var room by remember{mutableStateOf<Long?>(null)}
    var desc by remember{mutableStateOf("")};var selected by remember{mutableStateOf(setOf<Long>())}
    FormDialog("Новая смена",onDismiss,{
        Field("Наименование",name,{name=it});Field("Начало",start,{start=it},placeholder="2027-01-03 09:00");Field("Окончание",end,{end=it},placeholder="2027-01-03 13:00")
        IdDropdown("Площадка",venue,venues.map{it.id to it.name},{venue=it;room=null})
        IdDropdown("Помещение",room,rooms.filter{it.venueId==venue}.map{it.id to it.name},{room=it},true)
        Text("Позиции волонтёров",color=Forest,fontWeight=FontWeight.SemiBold,fontSize=12.sp)
        tasks.forEach{task->Row(verticalAlignment=Alignment.CenterVertically){Checkbox(task.id in selected,{selected=if(it)selected+task.id else selected-task.id});Column{Text(task.name,color=Ink,fontSize=12.sp);Text(task.description,color=Muted,fontSize=10.sp)}}}
        Field("Описание",desc,{desc=it},multiline=true)
    },{if(venue!=null)onSave(name,start,end,venue!!,room,selected.toList(),desc)},
        name.isNotBlank()&&start.isNotBlank()&&end.isNotBlank()&&venue!=null&&selected.isNotEmpty())
}
@Composable
private fun AddAssignmentsDialog(shifts:List<Shift>,volunteers:List<Person>,presetShift:Long?,presetPosition:Long?,
    onDismiss:()->Unit,onSave:(Long,Long,List<Long>)->Unit){
    var shift by remember{mutableStateOf(presetShift?:shifts.firstOrNull()?.id)}
    var position by remember{mutableStateOf(presetPosition)}
    var chosen by remember{mutableStateOf(setOf<Long>())}
    val current=shifts.firstOrNull{it.id==shift};val positions=current?.positions?:emptyList()
    FormDialog("Назначение волонтёров",onDismiss,{
        IdDropdown("Смена",shift,shifts.map{it.id to it.name+" · "+it.startAt},{shift=it;position=shifts.firstOrNull{s->s.id==it}?.positions?.firstOrNull()?.id;chosen=emptySet()})
        IdDropdown("Позиция",position,positions.map{it.id to it.taskName},{position=it})
        Text("Для одной позиции можно выбрать нескольких волонтёров.",color=Muted,fontSize=10.sp)
        volunteers.forEach{person->Row(verticalAlignment=Alignment.CenterVertically){Checkbox(person.id in chosen,{chosen=if(it)chosen+person.id else chosen-person.id});Column{Text(person.name,color=Ink,fontSize=12.sp);Text(person.phone,color=Muted,fontSize=10.sp)}}}
    },{if(shift!=null&&position!=null)onSave(shift!!,position!!,chosen.toList())},
        shift!=null&&position!=null&&chosen.isNotEmpty())
}
@Composable
private fun HelpRequestDialog(initial:HelpRequest?,types:List<Task>,venues:List<Venue>,rooms:List<Room>,responsible:List<ResponsibleOption>,
    onDismiss:()->Unit,onSave:(HelpRequestInput)->Unit){
    var created by remember(initial?.id) { mutableStateOf(initial?.createdAt ?: "") }
    var status by remember(initial?.id) { mutableStateOf(initial?.status ?: "Новая") }
    var work by remember(initial?.id) { mutableStateOf(initial?.workTypeId ?: types.firstOrNull()?.id) }
    var venue by remember(initial?.id) { mutableStateOf(initial?.venueId ?: venues.firstOrNull()?.id) }
    var room by remember(initial?.id) { mutableStateOf(initial?.roomId) }
    var due by remember(initial?.id) { mutableStateOf(initial?.dueAt ?: "") }
    var urgent by remember(initial?.id) { mutableStateOf(initial?.isUrgent ?: false) }
    var personKey by remember(initial?.id) { mutableStateOf(if(initial?.responsibleType != null && initial.responsibleId != null) initial.responsibleType+":"+initial.responsibleId else "none") }
    var description by remember(initial?.id) { mutableStateOf(initial?.description ?: "") }
    val selectableResponsible = if (
        initial?.responsibleType != null && initial.responsibleId != null &&
        responsible.none { it.type == initial.responsibleType && it.id == initial.responsibleId }
    ) {
        responsible + ResponsibleOption(initial.responsibleId, initial.responsibleType, initial.responsibleName, initial.responsiblePhone, false)
    } else responsible
    val person=selectableResponsible.firstOrNull{it.type+":"+it.id==personKey}
    FormDialog(if(initial==null)"Новая заявка на помощь" else "Редактирование заявки №"+initial.id,onDismiss,{
        Field("Дата и время регистрации",created,{created=it},placeholder="2027-01-03 09:00")
        TextDropdown("Статус",status,HelpStatuses,onSelected = { status = it })
        IdDropdown("Вид работ",work,types.map{it.id to it.name},{work=it})
        IdDropdown("Площадка",venue,venues.map{it.id to it.name},{venue=it;room=null})
        IdDropdown("Помещение",room,rooms.filter{it.venueId==venue}.map{it.id to it.name},{room=it},true)
        Field("Ожидаемая дата выполнения",due,{due=it},placeholder="2027-01-03 16:00")
        Row(verticalAlignment=Alignment.CenterVertically){Checkbox(urgent,{urgent=it});Text("Срочная заявка",color=Ink,fontSize=12.sp)}
        PairDropdown("Ответственный",personKey,listOf("none" to "Не назначен")+selectableResponsible.map{(it.type+":"+it.id) to (it.name+" · "+(if(it.type=="employee")"сотрудник" else "волонтёр")+(if(!it.isEnabled)" · отключён" else ""))},onSelected = { personKey = it })
        Text("Телефон ответственного: "+(person?.phone?: "не указан"),color=Muted,fontSize=11.sp)
        Field("Описание",description,{description=it},multiline=true)
    },{if(work!=null&&venue!=null)onSave(HelpRequestInput(created,status,work!!,venue!!,room,due,urgent,person?.type,person?.id,description))},
        created.isNotBlank()&&due.isNotBlank()&&work!=null&&venue!=null)
}
@Composable
private fun HelpRequestDetailsDialog(
    request: HelpRequest,
    onDismiss: () -> Unit,
    onSaveStatus: (String) -> Unit
) {
    var status by remember(request.id) { mutableStateOf(request.status) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(request.workName, color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoLine("Дата и время регистрации", request.createdAt)
                InfoLine("Ожидаемый срок", request.dueAt)
                InfoLine("Площадка", request.venueName)
                InfoLine("Помещение", request.roomName.ifBlank { "Не указано" })
                InfoLine("Срочность", if (request.isUrgent) "Срочная" else "Обычная")
                InfoLine("Ответственный", request.responsibleName.ifBlank { "Не назначен" })
                InfoLine("Телефон", request.responsiblePhone.ifBlank { "Не указан" })
                TextDropdown("Статус", status, HelpStatuses) { status = it }
                Text(request.description, color = Ink, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { onSaveStatus(status) }) { Text("Сохранить", color = Forest) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Закрыть", color = Muted) } }
    )
}

@Composable
private fun FoundItemDialog(rooms:List<Room>,onDismiss:()->Unit,onSave:(FoundItemInput)->Unit){
    var foundAt by remember{mutableStateOf("")};var name by remember{mutableStateOf("")};var room by remember{mutableStateOf<Long?>(null)}
    var desc by remember{mutableStateOf("")};var status by remember{mutableStateOf("На хранении")}
    var returnedAt by remember{mutableStateOf("")};var returnedTo by remember{mutableStateOf("")}
    FormDialog("Регистрация найденной вещи",onDismiss,{
        Field("Дата и время обнаружения",foundAt,{foundAt=it},placeholder="2027-01-03 09:00")
        Field("Название",name,{name=it})
        IdDropdown("Помещение",room,rooms.map{it.id to it.name+" · "+it.venueName},{room=it},true)
        Field("Описание",desc,{desc=it},multiline=true)
        TextDropdown("Статус",status,FoundStatuses,onSelected = { status = it })
        if(status=="Возвращена владельцу"){Field("Дата и время возврата",returnedAt,{returnedAt=it});Field("Кому возвращена",returnedTo,{returnedTo=it})}
    },{onSave(FoundItemInput(foundAt,name,room,desc,status,if(status=="Возвращена владельцу")returnedAt else null,if(status=="Возвращена владельцу")returnedTo else ""))},
        foundAt.isNotBlank()&&name.isNotBlank()&&(status=="На хранении"||(returnedAt.isNotBlank()&&returnedTo.isNotBlank())))
}
@Composable
private fun ReturnFoundDialog(name:String,onDismiss:()->Unit,onSave:(String,String)->Unit){
    var date by remember{mutableStateOf("")};var person by remember{mutableStateOf("")}
    FormDialog("Возврат вещи: "+name,onDismiss,{Field("Дата и время возврата",date,{date=it});Field("Кому возвращена",person,{person=it})},
        {onSave(date,person)},date.isNotBlank()&&person.isNotBlank())
}

@Composable
private fun FormDialog(title:String,onDismiss:()->Unit,content:@Composable ColumnScope.()->Unit,onSave:()->Unit,enabled:Boolean){
    AlertDialog(onDismissRequest=onDismiss,title={Text(title,color=Ink,fontWeight=FontWeight.Bold)},
        text={Column(Modifier.fillMaxWidth().heightIn(max=570.dp).verticalScroll(rememberScrollState()),
            verticalArrangement=Arrangement.spacedBy(9.dp),content=content)},
        confirmButton={TextButton(enabled=enabled,onClick=onSave){Text("Сохранить",color=Forest)}},
        dismissButton={TextButton(onClick=onDismiss){Text("Отмена",color=Muted)}})
}
@Composable
private fun Field(label:String,value:String,onValueChange:(String)->Unit,modifier:Modifier=Modifier,multiline:Boolean=false,placeholder:String=""){
    OutlinedTextField(value,onValueChange,label={Text(label)},placeholder={if(placeholder.isNotBlank())Text(placeholder)},
        modifier=modifier.fillMaxWidth(),singleLine=!multiline,minLines=if(multiline)3 else 1,maxLines=if(multiline)5 else 1)
}
@Composable
private fun IdDropdown(label:String,selected:Long?,options:List<Pair<Long,String>>,onSelected:(Long?)->Unit,
    allowNone:Boolean=false,modifier:Modifier=Modifier){
    var expanded by remember{mutableStateOf(false)}
    val value=options.firstOrNull{it.first==selected}?.second?:if(allowNone)"Не выбрано" else ""
    Box(modifier.fillMaxWidth()){
        OutlinedTextField(
            value = value,
            onValueChange = {},
            label = { Text(label) },
            readOnly = true,
            trailingIcon = { Text("▾", color = Forest) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        // Overlay the read-only text field: its internal pointer handling may consume taps
        // before a clickable modifier attached directly to the TextField is invoked.
        Box(Modifier.matchParentSize().clickable { expanded = true })
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if(allowNone)DropdownMenuItem(text={Text("Не выбрано")},onClick={onSelected(null);expanded=false})
            options.forEach{op->DropdownMenuItem(text={Text(op.second)},onClick={onSelected(op.first);expanded=false})}
        }
    }
}
@Composable
private fun TextDropdown(label:String,selected:String,options:List<String>,modifier:Modifier=Modifier,onSelected:(String)->Unit){
    PairDropdown(label,selected,options.map{it to it},modifier,onSelected)
}
@Composable
private fun PairDropdown(label:String,selected:String,options:List<Pair<String,String>>,modifier:Modifier=Modifier,onSelected:(String)->Unit){
    var expanded by remember{mutableStateOf(false)}
    val shown=options.firstOrNull{it.first==selected}?.second?:selected
    Box(modifier.fillMaxWidth()){
        OutlinedTextField(
            value = shown,
            onValueChange = {},
            label = { Text(label) },
            readOnly = true,
            trailingIcon = { Text("▾", color = Forest) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        // The overlay makes the entire field (including its text area) open the menu.
        Box(Modifier.matchParentSize().clickable { expanded = true })
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach{op->DropdownMenuItem(text={Text(op.second)},onClick={onSelected(op.first);expanded=false})}
        }
    }
}
@Composable
private fun Tabs(options:List<String>,selected:String,onSelect:(String)->Unit){
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
        options.forEach{option->Box(Modifier.background(if(option==selected)Forest else Workspace,RoundedCornerShape(9.dp))
            .clickable{onSelect(option)}.padding(horizontal=10.dp,vertical=8.dp),contentAlignment=Alignment.Center){
            Text(option,color=if(option==selected)Color.White else Forest,fontSize=10.sp,
                fontWeight=if(option==selected)FontWeight.SemiBold else FontWeight.Normal)
        }}
    }
}
@Composable
private fun PrimaryButton(label:String,onClick:()->Unit){
    Button(onClick,shape=RoundedCornerShape(10.dp),colors=ButtonDefaults.buttonColors(containerColor=Forest,contentColor=Color.White),
        contentPadding=PaddingValues(horizontal=14.dp,vertical=8.dp)){Text(label,fontSize=11.sp)}
}
@Composable
private fun Screen(content:@Composable ColumnScope.()->Unit){
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(26.dp),
        verticalArrangement=Arrangement.spacedBy(16.dp),content=content)
}
@Composable
private fun PageHeader(title:String,subtitle:String){
    Column(verticalArrangement=Arrangement.spacedBy(5.dp)){
        Text(title,color=Ink,fontSize=26.sp,fontWeight=FontWeight.Bold)
        Text(subtitle,color=Muted,fontSize=12.sp)
    }
}
@Composable
private fun Panel(title:String,subtitle:String?=null,modifier:Modifier=Modifier,content:@Composable ColumnScope.()->Unit){
    Column(modifier.fillMaxWidth().background(Color.White,RoundedCornerShape(17.dp)).padding(17.dp),
        verticalArrangement=Arrangement.spacedBy(11.dp)){
        Text(title,color=Ink,fontSize=15.sp,fontWeight=FontWeight.Bold)
        if(subtitle!=null)Text(subtitle,color=Muted,fontSize=10.sp)
        content()
    }
}
@Composable
private fun StatTile(label:String,value:String,accent:Color,modifier:Modifier=Modifier){
    Column(modifier.background(Color.White,RoundedCornerShape(15.dp)).padding(15.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Text(label,color=Muted,fontSize=10.sp);Text(value,color=Ink,fontSize=24.sp,fontWeight=FontWeight.Bold)
        Box(Modifier.width(26.dp).height(3.dp).background(accent,RoundedCornerShape(2.dp)))
    }
}
@Composable
private fun RecordCard(title:String,detail:String,extra:String,color:Color,trailing:@Composable RowScope.()->Unit={}){
    Row(Modifier.fillMaxWidth().background(color,RoundedCornerShape(12.dp)).padding(horizontal=12.dp,vertical=10.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
            Text(title,color=Ink,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
            if(detail.isNotBlank())Text(detail,color=Muted,fontSize=10.sp)
            if(extra.isNotBlank())Text(extra,color=ForestLight,fontSize=10.sp)
        }
        trailing()
    }
}
@Composable
private fun InfoLine(label:String,value:String){
    Column(Modifier.fillMaxWidth().padding(vertical=4.dp)){
        Text(label,color=Muted,fontSize=10.sp);Text(value,color=Ink,fontSize=12.sp,fontWeight=FontWeight.Medium)
    }
}
@Composable
private fun EmptyState(message:String){
    Box(Modifier.fillMaxWidth().padding(18.dp),contentAlignment=Alignment.Center){Text(message,color=Muted,fontSize=11.sp)}
}
@Composable
private fun WavesLogo(){
    androidx.compose.foundation.Canvas(Modifier.size(width=48.dp,height=34.dp)){
        repeat(3){row->
            val y=size.height*(row+0.5f)/3f
            val path=androidx.compose.ui.graphics.Path().apply{
                moveTo(0f,y);cubicTo(size.width*0.18f,y-5.dp.toPx(),size.width*0.3f,y-5.dp.toPx(),size.width*0.48f,y)
                cubicTo(size.width*0.68f,y+5.dp.toPx(),size.width*0.82f,y+5.dp.toPx(),size.width,y)
            }
            drawPath(path,Color(0xFF72D5D5),style=androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx(),
                cap=androidx.compose.ui.graphics.StrokeCap.Round))
        }
    }
}
@Composable
private fun NavigationIcon(index:Int){
    Text(listOf("⌂","▦","▣","♙","☷","▤","⚙")[index],color=Forest,fontSize=19.sp,fontWeight=FontWeight.Bold)
}
