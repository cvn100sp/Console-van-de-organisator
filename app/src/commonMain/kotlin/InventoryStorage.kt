package com.android.consolevandeorganisator

data class InventoryRecord(
    val category: String,
    val title: String,
    val detail: String,
    val location: String,
    val status: String,
    val colorKey: String,
    val id: Long = 0L
)

expect object InventoryStorage {
    fun initialize()
    fun loadRecords(category: String): List<InventoryRecord>
    fun insertRecord(record: InventoryRecord): Long
    fun updateRecord(record: InventoryRecord)
    fun deleteRecord(id: Long)
    fun databasePath(): String
}
