package com.android.consolevandeorganisator

import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet

actual object InventoryStorage {
    private val databaseFile: File
        get() {
            val home = System.getProperty("user.home")
                ?: System.getProperty("user.dir")
            return File(File(home, "windows.open.shore"), "inventory.db").absoluteFile
        }

    actual fun initialize() {
        val file = databaseFile
        val directory = file.parentFile
            ?: throw IllegalStateException("Не удалось определить папку базы данных")
        if (!directory.exists() && !directory.mkdirs()) {
            throw IllegalStateException("Не удалось создать папку базы данных: $directory")
        }

        Class.forName("org.sqlite.JDBC")
        openConnection().use { connection ->
            connection.createStatement().use { statement ->
                statement.execute("PRAGMA journal_mode = WAL")
                statement.execute(
                    """
                    CREATE TABLE IF NOT EXISTS inventory_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        category TEXT NOT NULL,
                        title TEXT NOT NULL,
                        detail TEXT NOT NULL DEFAULT '',
                        location TEXT NOT NULL DEFAULT '',
                        status TEXT NOT NULL DEFAULT '',
                        color_key TEXT NOT NULL DEFAULT 'green',
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """.trimIndent()
                )
                statement.execute(
                    "CREATE INDEX IF NOT EXISTS idx_inventory_records_category " +
                        "ON inventory_records(category, id)"
                )
                statement.execute(
                    """
                    CREATE TABLE IF NOT EXISTS inventory_meta (
                        key TEXT PRIMARY KEY,
                        value TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }

            val alreadySeeded = connection.prepareStatement(
                "SELECT value FROM inventory_meta WHERE key = ?"
            ).use { statement ->
                statement.setString(1, "demo_data_seeded")
                statement.executeQuery().use { result ->
                    result.next() && result.getString(1) == "1"
                }
            }

            if (!alreadySeeded) {
                connection.autoCommit = false
                try {
                    demoRecords().forEach { insert(connection, it) }
                    connection.prepareStatement(
                        "INSERT OR REPLACE INTO inventory_meta(key, value) VALUES(?, ?)"
                    ).use { statement ->
                        statement.setString(1, "demo_data_seeded")
                        statement.setString(2, "1")
                        statement.executeUpdate()
                    }
                    connection.commit()
                } catch (error: Throwable) {
                    connection.rollback()
                    throw error
                } finally {
                    connection.autoCommit = true
                }
            }
        }
    }

    actual fun loadRecords(category: String): List<InventoryRecord> =
        openConnection().use { connection ->
            connection.prepareStatement(
                """
                SELECT id, category, title, detail, location, status, color_key
                FROM inventory_records
                WHERE category = ?
                ORDER BY id
                """.trimIndent()
            ).use { statement ->
                statement.setString(1, category)
                statement.executeQuery().use { result ->
                    buildList {
                        while (result.next()) add(result.toInventoryRecord())
                    }
                }
            }
        }

    actual fun insertRecord(record: InventoryRecord): Long =
        openConnection().use { connection -> insert(connection, record) }

    actual fun updateRecord(record: InventoryRecord) {
        require(record.id > 0) { "Для обновления записи нужен корректный ID" }
        openConnection().use { connection ->
            connection.prepareStatement(
                """
                UPDATE inventory_records
                SET category = ?, title = ?, detail = ?, location = ?,
                    status = ?, color_key = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """.trimIndent()
            ).use { statement ->
                statement.setString(1, record.category)
                statement.setString(2, record.title)
                statement.setString(3, record.detail)
                statement.setString(4, record.location)
                statement.setString(5, record.status)
                statement.setString(6, record.colorKey)
                statement.setLong(7, record.id)
                check(statement.executeUpdate() == 1) {
                    "Запись " + record.id + " не найдена"
                }
            }
        }
    }

    actual fun deleteRecord(id: Long) {
        require(id > 0) { "Некорректный ID записи" }
        openConnection().use { connection ->
            connection.prepareStatement(
                "DELETE FROM inventory_records WHERE id = ?"
            ).use { statement ->
                statement.setLong(1, id)
                statement.executeUpdate()
            }
        }
    }

    actual fun databasePath(): String = databaseFile.absolutePath

    private fun openConnection(): Connection =
        DriverManager.getConnection("jdbc:sqlite:" + databaseFile.absolutePath).apply {
            createStatement().use { statement ->
                statement.execute("PRAGMA foreign_keys = ON")
                statement.execute("PRAGMA busy_timeout = 5000")
            }
        }

    private fun insert(connection: Connection, record: InventoryRecord): Long {
        connection.prepareStatement(
            """
            INSERT INTO inventory_records(
                category, title, detail, location, status, color_key
            ) VALUES(?, ?, ?, ?, ?, ?)
            """.trimIndent()
        ).use { statement ->
            statement.setString(1, record.category)
            statement.setString(2, record.title)
            statement.setString(3, record.detail)
            statement.setString(4, record.location)
            statement.setString(5, record.status)
            statement.setString(6, record.colorKey)
            statement.executeUpdate()
        }

        return connection.createStatement().use { statement ->
            statement.executeQuery("SELECT last_insert_rowid()").use { result ->
                check(result.next()) { "SQLite не вернула ID новой записи" }
                result.getLong(1)
            }
        }
    }

    private fun ResultSet.toInventoryRecord() = InventoryRecord(
        id = getLong("id"),
        category = getString("category"),
        title = getString("title"),
        detail = getString("detail"),
        location = getString("location"),
        status = getString("status"),
        colorKey = getString("color_key")
    )

    private fun demoRecords() = listOf(
        InventoryRecord("venues", "Культурный центр «Открытый берег»", "Основная площадка · 4 помещения · 12 единиц оборудования", "ул. Центральная, 12", "Активна", "green"),
        InventoryRecord("venues", "Загородная площадка «Сосновая»", "Выездные мероприятия · 2 помещения · 5 единиц оборудования", "Сосновый проезд, 4", "Активна", "green"),
        InventoryRecord("venues", "Летняя сцена", "Открытая площадка · без закреплённых помещений", "Парк у озера", "Сезонная", "blue"),

        InventoryRecord("rooms", "Большой зал", "Вместимость: 120 человек · 1 этаж", "Культурный центр «Открытый берег»", "Доступно", "green"),
        InventoryRecord("rooms", "Малая аудитория", "Вместимость: 30 человек · 2 этаж", "Культурный центр «Открытый берег»", "Забронировано", "amber"),
        InventoryRecord("rooms", "Мастерская", "Вместимость: 18 человек · рабочие столы", "Загородная площадка «Сосновая»", "Доступно", "green"),
        InventoryRecord("rooms", "Переговорная", "Вместимость: 10 человек · 2 этаж", "Культурный центр «Открытый берег»", "Доступно", "green"),

        InventoryRecord("equipment", "Проектор Epson EB-X49", "Инв. № EQ-001 · HDMI, пульт", "Большой зал", "Исправно", "green"),
        InventoryRecord("equipment", "Радиомикрофон Shure", "Инв. № EQ-002 · комплект из 2 шт.", "Кладовая оборудования", "Занято", "amber"),
        InventoryRecord("equipment", "Акустическая система", "Инв. № EQ-003 · две колонки", "Большой зал", "Исправно", "green"),
        InventoryRecord("equipment", "Удлинитель 15 м", "Инв. № EQ-004 · повреждён кабель", "Кладовая оборудования", "Неисправно", "red"),

        InventoryRecord("bookings", "Большой зал", "Сегодня · 09:00–13:00 · Организатор: Анна Смирнова", "Культурный центр", "Активно", "green"),
        InventoryRecord("bookings", "Проектор Epson EB-X49", "Сегодня · 10:00–12:00 · Получатель: Илья Петров", "Большой зал", "Активно", "green"),
        InventoryRecord("bookings", "Малая аудитория", "Сегодня · 14:00–17:00 · Организатор: Мария Волкова", "Культурный центр", "Ожидает", "blue"),
        InventoryRecord("bookings", "Радиомикрофон Shure", "Вчера · 15:00–18:00 · Получатель: Павел Орлов", "Большой зал", "Не возвращено", "amber"),
        InventoryRecord("bookings", "Мастерская", "Вчера · 09:00–12:00 · Организатор: Елена Ким", "Площадка «Сосновая»", "Завершено", "muted"),

        InventoryRecord("volunteers", "Анна Смирнова", "Координатор · +48 600 111 222", "Культурный центр", "Активна", "green"),
        InventoryRecord("volunteers", "Илья Петров", "Техническая поддержка · +48 600 111 223", "Культурный центр", "Активен", "green"),
        InventoryRecord("volunteers", "Мария Волкова", "Работа с посетителями · +48 600 111 224", "Площадка «Сосновая»", "Активна", "green"),
        InventoryRecord("volunteers", "Павел Орлов", "Звуковое оборудование · +48 600 111 225", "Культурный центр", "Активен", "green"),

        InventoryRecord("positions", "Регистрация гостей", "Встреча и регистрация посетителей", "Работа с посетителями", "Нужны 2", "amber"),
        InventoryRecord("positions", "Технический помощник", "Подключение оборудования и помощь спикерам", "Техническая поддержка", "Нужен 1", "amber"),
        InventoryRecord("positions", "Навигация", "Помощь гостям на территории", "Информационная стойка", "Нужны 2", "amber"),
        InventoryRecord("positions", "Координатор смены", "Контроль выполнения задач", "Организация", "Закрыта", "green"),

        InventoryRecord("shifts", "Утренняя подготовка", "Сегодня · 09:00–12:00 · 4 из 5 человек", "Большой зал", "Есть место", "amber"),
        InventoryRecord("shifts", "Мастер-класс", "Сегодня · 12:00–16:00 · 6 из 6 человек", "Мастерская", "Заполнена", "green"),
        InventoryRecord("shifts", "Вечерняя программа", "Сегодня · 17:00–21:00 · 3 из 6 человек", "Большой зал", "Есть места", "amber"),

        InventoryRecord("assignments", "Анна Смирнова", "Координатор смены · 09:00–12:00", "Большой зал", "Назначена", "green"),
        InventoryRecord("assignments", "Илья Петров", "Технический помощник · 09:00–12:00", "Большой зал", "Назначен", "green"),
        InventoryRecord("assignments", "Мария Волкова", "Регистрация гостей · 12:00–16:00", "Мастерская", "Назначена", "green"),
        InventoryRecord("assignments", "Свободная позиция", "Навигация · 17:00–21:00", "Главный вход", "Не назначена", "amber"),

        InventoryRecord("help_requests", "Не работает проектор", "Техническая помощь · до 12:00 · Илья Петров", "Главный зал", "Срочная", "red"),
        InventoryRecord("help_requests", "Нужны дополнительные стулья", "Подготовка помещения · до 13:00 · Анна Смирнова", "Малая аудитория", "Назначена", "blue"),
        InventoryRecord("help_requests", "Помочь с навигацией гостей", "Работа с посетителями · до завтра · не назначена", "Главный вход", "Новая", "amber"),
        InventoryRecord("help_requests", "Проверить звуковое оборудование", "Техническая помощь · срок прошёл", "Большой зал", "Просрочена", "red"),

        InventoryRecord("found_items", "Смартфон Samsung", "01.01.2027 · 11:42 · описание: чёрный чехол", "Фойе, стойка регистрации", "На хранении", "amber"),
        InventoryRecord("found_items", "Чёрный зонт", "31.12.2026 · 18:20 · складная модель", "Гардероб", "На хранении", "amber"),
        InventoryRecord("found_items", "Синий шарф", "30.12.2026 · 16:05 · возвращён владельцу", "Малая аудитория", "Возвращён", "green")
    )
}
