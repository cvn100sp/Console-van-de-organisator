package com.android.consolevandeorganisator

data class Venue(val id: Long, val name: String, val description: String)
data class Room(val id: Long, val venueId: Long, val venueName: String, val name: String, val description: String)
data class Equipment(val id: Long, val name: String, val isBroken: Boolean, val description: String, val isBooked: Boolean)
data class Person(val id: Long, val name: String, val phone: String, val comment: String)
data class Task(val id: Long, val name: String, val description: String)
data class ShiftPosition(
    val id: Long,
    val taskId: Long,
    val taskName: String,
    val requiredCount: Int,
    val assignedCount: Int,
    val assignedNames: String = ""
)
data class Shift(
    val id: Long,
    val name: String,
    val startAt: String,
    val endAt: String,
    val venueId: Long,
    val venueName: String,
    val roomId: Long?,
    val roomName: String,
    val description: String,
    val positions: List<ShiftPosition>
)
data class Booking(
    val id: Long,
    val resourceType: String,
    val resourceTypeLabel: String,
    val resourceId: Long,
    val resourceName: String,
    val venueName: String,
    val roomName: String,
    val startAt: String,
    val endAt: String,
    val organizerName: String,
    val comment: String,
    val closedAt: String?
)
data class ResponsibleOption(
    val id: Long,
    val type: String,
    val name: String,
    val phone: String,
    val isEnabled: Boolean = true
)
data class HelpRequest(
    val id: Long,
    val createdAt: String,
    val status: String,
    val workTypeId: Long,
    val workName: String,
    val venueId: Long,
    val venueName: String,
    val roomId: Long?,
    val roomName: String,
    val dueAt: String,
    val isOverdue: Boolean,
    val isUrgent: Boolean,
    val responsibleType: String?,
    val responsibleId: Long?,
    val responsibleName: String,
    val responsiblePhone: String,
    val description: String,
    val completedAt: String?
)
data class FoundItem(
    val id: Long,
    val foundAt: String,
    val name: String,
    val roomId: Long?,
    val roomName: String,
    val description: String,
    val status: String,
    val returnedAt: String?,
    val returnedTo: String
)
data class UnfilledPosition(
    val shiftId: Long,
    val shiftName: String,
    val venueName: String,
    val roomName: String,
    val positionId: Long,
    val taskName: String,
    val requiredCount: Int,
    val assignedCount: Int
)

data class HelpRequestInput(
    val createdAt: String,
    val status: String,
    val workTypeId: Long,
    val venueId: Long,
    val roomId: Long?,
    val dueAt: String,
    val isUrgent: Boolean,
    val responsibleType: String?,
    val responsibleId: Long?,
    val description: String
)

data class FoundItemInput(
    val foundAt: String,
    val name: String,
    val roomId: Long?,
    val description: String,
    val status: String,
    val returnedAt: String?,
    val returnedTo: String
)

expect object InventoryStorage {
    fun initialize()
    fun databasePath(): String

    fun venues(): List<Venue>
    fun addVenue(name: String, description: String): Long
    fun updateVenue(id: Long, name: String, description: String)
    fun rooms(): List<Room>
    fun addRoom(venueId: Long, name: String, description: String): Long
    fun updateRoom(id: Long, venueId: Long, name: String, description: String)
    fun equipment(): List<Equipment>
    fun addEquipment(name: String, isBroken: Boolean, description: String)
    fun updateEquipment(id: Long, name: String, isBroken: Boolean, description: String)
    fun setEquipmentBroken(id: Long, isBroken: Boolean)

    fun organizers(): List<Person>
    fun addOrganizer(name: String, phone: String, comment: String)
    fun employees(): List<Person>
    fun addEmployee(name: String, phone: String, comment: String)
    fun volunteers(): List<Person>
    fun addVolunteer(name: String, phone: String, comment: String)
    fun responsibleOptions(): List<ResponsibleOption>
    fun responsibleDirectory(): List<ResponsibleOption>
    fun setResponsibleEnabled(type: String, id: Long, enabled: Boolean)

    fun tasks(): List<Task>
    fun addTask(name: String, description: String)
    fun shifts(): List<Shift>
    fun addShift(name: String, startAt: String, endAt: String, venueId: Long, roomId: Long?, taskIds: List<Long>, description: String): Long
    fun addAssignments(shiftId: Long, positionId: Long, volunteerIds: List<Long>)
    fun unfilledPositions(): List<UnfilledPosition>

    fun bookings(): List<Booking>
    fun addBooking(resourceType: String, resourceId: Long, startAt: String, endAt: String, organizerId: Long, comment: String): Long
    fun closeBooking(id: Long)

    fun helpWorkTypes(): List<Task>
    fun addHelpWorkType(name: String)
    fun helpRequests(): List<HelpRequest>
    fun dashboardHelpRequests(): List<HelpRequest>
    fun addHelpRequest(input: HelpRequestInput): Long
    fun updateHelpRequest(id: Long, input: HelpRequestInput)
    fun updateHelpRequestStatus(id: Long, status: String)

    fun foundItems(): List<FoundItem>
    fun addFoundItem(input: FoundItemInput): Long
    fun returnFoundItem(id: Long, returnedAt: String, returnedTo: String)

    fun equipmentProblems(filter: String): List<Equipment>
}
