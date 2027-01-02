package com.android.consolevandeorganisator

import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

actual object InventoryStorage {
    private val dateFormat = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT)
    private val file get() = File(File(System.getProperty("user.home") ?: System.getProperty("user.dir"),
        "windows.open.shore"), "inventory.db").absoluteFile
    private val helpStatuses = setOf("Новая", "Назначена", "В работе", "Ожидает", "Выполнена", "Отменена")
    private val foundStatuses = setOf("На хранении", "Возвращена владельцу")

    actual fun initialize() {
        val folder = file.parentFile ?: error("Не найдена домашняя папка")
        if (!folder.exists() && !folder.mkdirs()) error("Не удалось создать $folder")
        Class.forName("org.sqlite.JDBC")
        open().use { db ->
            db.createStatement().use { s ->
                s.execute("PRAGMA journal_mode=WAL")
                s.execute("PRAGMA foreign_keys=ON")
                s.execute("""CREATE TABLE IF NOT EXISTS venues(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,description TEXT NOT NULL DEFAULT '')""")
                s.execute("""CREATE TABLE IF NOT EXISTS rooms(id INTEGER PRIMARY KEY AUTOINCREMENT,venue_id INTEGER NOT NULL REFERENCES venues(id),name TEXT NOT NULL,description TEXT NOT NULL DEFAULT '')""")
                s.execute("""CREATE TABLE IF NOT EXISTS equipment(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,is_broken INTEGER NOT NULL DEFAULT 0 CHECK(is_broken IN(0,1)),description TEXT NOT NULL DEFAULT '')""")
                s.execute("""CREATE TABLE IF NOT EXISTS organizers(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,phone TEXT NOT NULL DEFAULT '',comment TEXT NOT NULL DEFAULT '')""")
                s.execute("""CREATE TABLE IF NOT EXISTS employees(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,phone TEXT NOT NULL DEFAULT '',comment TEXT NOT NULL DEFAULT '')""")
                s.execute("""CREATE TABLE IF NOT EXISTS volunteers(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,phone TEXT NOT NULL DEFAULT '',comment TEXT NOT NULL DEFAULT '')""")
                s.execute("""CREATE TABLE IF NOT EXISTS tasks(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,description TEXT NOT NULL DEFAULT '')""")
                s.execute("""CREATE TABLE IF NOT EXISTS shifts(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,start_at TEXT NOT NULL,end_at TEXT NOT NULL,venue_id INTEGER NOT NULL REFERENCES venues(id),room_id INTEGER REFERENCES rooms(id),description TEXT NOT NULL DEFAULT '',CHECK(start_at<end_at))""")
                s.execute("""CREATE TABLE IF NOT EXISTS shift_positions(id INTEGER PRIMARY KEY AUTOINCREMENT,shift_id INTEGER NOT NULL REFERENCES shifts(id) ON DELETE CASCADE,task_id INTEGER NOT NULL REFERENCES tasks(id),required_count INTEGER NOT NULL DEFAULT 1 CHECK(required_count>0),UNIQUE(shift_id,task_id))""")
                s.execute("""CREATE TABLE IF NOT EXISTS shift_assignments(id INTEGER PRIMARY KEY AUTOINCREMENT,shift_id INTEGER NOT NULL REFERENCES shifts(id) ON DELETE CASCADE,position_id INTEGER NOT NULL REFERENCES shift_positions(id) ON DELETE CASCADE,volunteer_id INTEGER NOT NULL REFERENCES volunteers(id),start_at TEXT NOT NULL,end_at TEXT NOT NULL,UNIQUE(position_id,volunteer_id))""")
                s.execute("""CREATE TABLE IF NOT EXISTS bookings(id INTEGER PRIMARY KEY AUTOINCREMENT,resource_type TEXT NOT NULL CHECK(resource_type IN('venue','room','equipment')),resource_id INTEGER NOT NULL,start_at TEXT NOT NULL,end_at TEXT NOT NULL,organizer_id INTEGER NOT NULL REFERENCES organizers(id),comment TEXT NOT NULL DEFAULT '',closed_at TEXT,CHECK(start_at<end_at))""")
                s.execute("""CREATE TABLE IF NOT EXISTS responsible_settings(person_type TEXT NOT NULL CHECK(person_type IN('employee','volunteer')),person_id INTEGER NOT NULL,enabled INTEGER NOT NULL DEFAULT 1 CHECK(enabled IN(0,1)),PRIMARY KEY(person_type,person_id))""")
                s.execute("""CREATE TABLE IF NOT EXISTS help_work_types(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL UNIQUE)""")
                s.execute("""CREATE TABLE IF NOT EXISTS help_requests(id INTEGER PRIMARY KEY AUTOINCREMENT,created_at TEXT NOT NULL,status TEXT NOT NULL CHECK(status IN('Новая','Назначена','В работе','Ожидает','Выполнена','Отменена')),work_type_id INTEGER NOT NULL REFERENCES help_work_types(id),venue_id INTEGER NOT NULL REFERENCES venues(id),room_id INTEGER REFERENCES rooms(id),due_at TEXT NOT NULL,is_urgent INTEGER NOT NULL DEFAULT 0,responsible_type TEXT CHECK(responsible_type IN('employee','volunteer')),responsible_id INTEGER,description TEXT NOT NULL DEFAULT '',completed_at TEXT,CHECK((responsible_type IS NULL AND responsible_id IS NULL) OR (responsible_type IS NOT NULL AND responsible_id IS NOT NULL)))""")
                s.execute("""CREATE TABLE IF NOT EXISTS found_items(id INTEGER PRIMARY KEY AUTOINCREMENT,found_at TEXT NOT NULL,name TEXT NOT NULL,room_id INTEGER REFERENCES rooms(id),description TEXT NOT NULL DEFAULT '',status TEXT NOT NULL CHECK(status IN('На хранении','Возвращена владельцу')),returned_at TEXT,returned_to TEXT NOT NULL DEFAULT '',CHECK((status='На хранении' AND returned_at IS NULL AND returned_to='') OR (status='Возвращена владельцу' AND returned_at IS NOT NULL AND returned_to<>'')))""")
                s.execute("CREATE TABLE IF NOT EXISTS inventory_meta(key TEXT PRIMARY KEY,value TEXT NOT NULL)")
                s.execute("CREATE INDEX IF NOT EXISTS idx_room_venue ON rooms(venue_id)")
                s.execute("CREATE INDEX IF NOT EXISTS idx_booking_overlap ON bookings(resource_type,resource_id,start_at,end_at)")
                s.execute("CREATE INDEX IF NOT EXISTS idx_shift_time ON shifts(start_at,end_at)")
                s.execute("CREATE INDEX IF NOT EXISTS idx_help_due ON help_requests(status,due_at,is_urgent)")
            }
        }
        val seeded = scalar("SELECT COUNT(*) FROM inventory_meta WHERE key='relational_seed_v1' AND value='1'") > 0
        if (!seeded) {
            if (venues().isEmpty()) seed()
            update("INSERT OR REPLACE INTO inventory_meta(key,value) VALUES('relational_seed_v1','1')")
        }
        // Existing employees and volunteers remain selectable after upgrading older databases.
        update("""INSERT OR IGNORE INTO responsible_settings(person_type,person_id,enabled)
            SELECT 'employee',id,1 FROM employees
            UNION ALL
            SELECT 'volunteer',id,1 FROM volunteers""")
    }

    actual fun databasePath() = file.absolutePath
    actual fun venues() = query("SELECT id,name,description FROM venues ORDER BY name") { Venue(n("id"), t("name"), t("description")) }
    actual fun addVenue(name: String, description: String): Long {
        required(name); return insert("INSERT INTO venues(name,description) VALUES(?,?)", name.trim(), description.trim())
    }
    actual fun updateVenue(id: Long, name: String, description: String) {
        required(name)
        require(scalar("SELECT COUNT(*) FROM venues WHERE id=?", id) == 1L) { "Площадка не найдена" }
        update("UPDATE venues SET name=?,description=? WHERE id=?", name.trim(), description.trim(), id)
    }
    actual fun rooms() = query("""SELECT r.id,r.venue_id,v.name venue_name,r.name,r.description FROM rooms r JOIN venues v ON v.id=r.venue_id ORDER BY v.name,r.name""") {
        Room(n("id"), n("venue_id"), t("venue_name"), t("name"), t("description"))
    }
    actual fun addRoom(venueId: Long, name: String, description: String): Long {
        required(name); require(scalar("SELECT COUNT(*) FROM venues WHERE id=?", venueId)==1L) { "Выберите площадку" }
        return insert("INSERT INTO rooms(venue_id,name,description) VALUES(?,?,?)", venueId, name.trim(), description.trim())
    }
    actual fun updateRoom(id: Long, venueId: Long, name: String, description: String) {
        required(name)
        require(scalar("SELECT COUNT(*) FROM venues WHERE id=?", venueId)==1L) { "Выберите площадку" }
        tx { db ->
            require(scalar(db, "SELECT COUNT(*) FROM rooms WHERE id=?", id)==1L) { "Помещение не найдено" }
            update(db, "UPDATE rooms SET venue_id=?,name=?,description=? WHERE id=?", venueId, name.trim(), description.trim(), id)
            // Keep the copied venue_id in dependent records synchronized with the room's new parent.
            update(db, "UPDATE shifts SET venue_id=? WHERE room_id=?", venueId, id)
            update(db, "UPDATE help_requests SET venue_id=? WHERE room_id=?", venueId, id)
        }
    }
    actual fun equipment() = query("""
        SELECT e.id,e.name,e.is_broken,e.description,
        EXISTS(SELECT 1 FROM bookings b WHERE b.resource_type='equipment' AND b.resource_id=e.id AND b.closed_at IS NULL) booked
        FROM equipment e ORDER BY e.name
    """.trimIndent()) { Equipment(n("id"),t("name"),i("is_broken")!=0,t("description"),i("booked")!=0) }
    actual fun addEquipment(name: String, isBroken: Boolean, description: String) {
        required(name); insert("INSERT INTO equipment(name,is_broken,description) VALUES(?,?,?)",name.trim(),isBroken.bit(),description.trim())
    }
    actual fun updateEquipment(id: Long, name: String, isBroken: Boolean, description: String) {
        required(name)
        require(scalar("SELECT COUNT(*) FROM equipment WHERE id=?", id) == 1L) { "Оборудование не найдено" }
        update("UPDATE equipment SET name=?,is_broken=?,description=? WHERE id=?", name.trim(), isBroken.bit(), description.trim(), id)
    }
    actual fun setEquipmentBroken(id: Long, isBroken: Boolean) = update("UPDATE equipment SET is_broken=? WHERE id=?",isBroken.bit(),id)

    actual fun organizers() = persons("organizers")
    actual fun addOrganizer(name:String,phone:String,comment:String) = addPerson("organizers",name,phone,comment)
    actual fun employees() = persons("employees")
    actual fun addEmployee(name:String,phone:String,comment:String) = addPerson("employees",name,phone,comment)
    actual fun volunteers() = persons("volunteers")
    actual fun addVolunteer(name:String,phone:String,comment:String) = addPerson("volunteers",name,phone,comment)
    private fun persons(table:String):List<Person> {
        require(table in setOf("organizers","employees","volunteers"))
        return query("SELECT id,name,phone,comment FROM $table ORDER BY name") { Person(n("id"),t("name"),t("phone"),t("comment")) }
    }
    private fun addPerson(table:String,name:String,phone:String,comment:String) {
        require(table in setOf("organizers","employees","volunteers")); required(name)
        val id = insert("INSERT INTO $table(name,phone,comment) VALUES(?,?,?)",name.trim(),phone.trim(),comment.trim())
        if (table == "employees" || table == "volunteers") {
            val type = if (table == "employees") "employee" else "volunteer"
            update("INSERT OR REPLACE INTO responsible_settings(person_type,person_id,enabled) VALUES(?,?,1)",type,id)
        }
    }
    actual fun responsibleOptions() = query("""
        SELECT e.id,'employee' type,e.name,e.phone
        FROM employees e JOIN responsible_settings s ON s.person_type='employee' AND s.person_id=e.id
        WHERE s.enabled=1
        UNION ALL
        SELECT v.id,'volunteer' type,v.name,v.phone
        FROM volunteers v JOIN responsible_settings s ON s.person_type='volunteer' AND s.person_id=v.id
        WHERE s.enabled=1
        ORDER BY name
    """.trimIndent()) {
        ResponsibleOption(n("id"),t("type"),t("name"),t("phone"),true)
    }
    actual fun responsibleDirectory() = query("""
        SELECT e.id,'employee' type,e.name,e.phone,COALESCE(s.enabled,1) enabled
        FROM employees e LEFT JOIN responsible_settings s ON s.person_type='employee' AND s.person_id=e.id
        UNION ALL
        SELECT v.id,'volunteer' type,v.name,v.phone,COALESCE(s.enabled,1) enabled
        FROM volunteers v LEFT JOIN responsible_settings s ON s.person_type='volunteer' AND s.person_id=v.id
        ORDER BY name
    """.trimIndent()) {
        ResponsibleOption(n("id"),t("type"),t("name"),t("phone"),i("enabled") != 0)
    }
    actual fun setResponsibleEnabled(type:String,id:Long,enabled:Boolean) {
        val table = when(type) { "employee" -> "employees"; "volunteer" -> "volunteers"; else -> error("Неизвестный тип ответственного") }
        require(scalar("SELECT COUNT(*) FROM $table WHERE id=?",id)==1L) { "Ответственный не найден" }
        update("INSERT OR REPLACE INTO responsible_settings(person_type,person_id,enabled) VALUES(?,?,?)",type,id,enabled.bit())
    }

    actual fun tasks() = query("SELECT id,name,description FROM tasks ORDER BY name") { Task(n("id"),t("name"),t("description")) }
    actual fun addTask(name:String,description:String) {
        required(name); insert("INSERT INTO tasks(name,description) VALUES(?,?)",name.trim(),description.trim())
    }
    actual fun shifts() = query("""
        SELECT s.id,s.name,s.start_at,s.end_at,s.venue_id,v.name venue_name,s.room_id,COALESCE(r.name,'') room_name,s.description
        FROM shifts s JOIN venues v ON v.id=s.venue_id LEFT JOIN rooms r ON r.id=s.room_id ORDER BY s.start_at
    """.trimIndent()) {
        val sid=n("id")
        Shift(sid,t("name"),t("start_at"),t("end_at"),n("venue_id"),t("venue_name"),nullable("room_id"),t("room_name"),t("description"),shiftPositions(sid))
    }
    private fun shiftPositions(shiftId:Long) = query("""
        SELECT p.id,p.task_id,t.name task_name,p.required_count,
        (SELECT COUNT(*) FROM shift_assignments a WHERE a.position_id=p.id) assigned_count,
        COALESCE((SELECT group_concat(vv.name, ', ') FROM shift_assignments aa JOIN volunteers vv ON vv.id=aa.volunteer_id WHERE aa.position_id=p.id),'') assigned_names
        FROM shift_positions p JOIN tasks t ON t.id=p.task_id WHERE p.shift_id=? ORDER BY t.name
    """.trimIndent(),shiftId) { ShiftPosition(n("id"),n("task_id"),t("task_name"),i("required_count"),i("assigned_count"),t("assigned_names")) }

    actual fun addShift(name:String,startAt:String,endAt:String,venueId:Long,roomId:Long?,taskIds:List<Long>,description:String):Long {
        required(name); interval(startAt,endAt); require(taskIds.isNotEmpty()) { "Добавьте хотя бы одну позицию" }
        require(scalar("SELECT COUNT(*) FROM venues WHERE id=?",venueId)==1L) { "Выберите площадку" }
        if(roomId!=null) require(scalar("SELECT COUNT(*) FROM rooms WHERE id=? AND venue_id=?",roomId,venueId)==1L) { "Помещение не относится к выбранной площадке" }
        return tx { db ->
            val id=insert(db,"INSERT INTO shifts(name,start_at,end_at,venue_id,room_id,description) VALUES(?,?,?,?,?,?)",name.trim(),startAt,endAt,venueId,roomId,description.trim())
            taskIds.distinct().forEach { insert(db,"INSERT INTO shift_positions(shift_id,task_id) VALUES(?,?)",id,it) }
            id
        }
    }
    actual fun addAssignments(shiftId:Long,positionId:Long,volunteerIds:List<Long>) {
        require(volunteerIds.isNotEmpty()) { "Выберите волонтёров" }
        tx { db ->
            val times=db.prepareStatement("SELECT start_at,end_at FROM shifts WHERE id=?").use { p ->
                p.setLong(1,shiftId); p.executeQuery().use { r -> require(r.next()) { "Смена не найдена" }; r.getString(1) to r.getString(2) }
            }
            require(scalar(db,"SELECT COUNT(*) FROM shift_positions WHERE id=? AND shift_id=?",positionId,shiftId)==1L) { "Позиция не принадлежит смене" }
            volunteerIds.distinct().forEach { vid ->
                require(scalar(db,"SELECT COUNT(*) FROM shift_assignments WHERE volunteer_id=? AND shift_id<>? AND start_at<? AND end_at>?",vid,shiftId,times.second,times.first)==0L) {
                    "Волонтёр ${scalarText(db,"SELECT name FROM volunteers WHERE id=?",vid)} уже назначен на пересекающуюся смену"
                }
                insert(db,"INSERT INTO shift_assignments(shift_id,position_id,volunteer_id,start_at,end_at) VALUES(?,?,?,?,?)",shiftId,positionId,vid,times.first,times.second)
            }
        }
    }
    actual fun unfilledPositions() = query("""
        SELECT s.id shift_id,s.name shift_name,v.name venue_name,COALESCE(r.name,'') room_name,
        p.id position_id,t.name task_name,p.required_count,
        (SELECT COUNT(*) FROM shift_assignments a WHERE a.position_id=p.id) assigned_count
        FROM shift_positions p JOIN shifts s ON s.id=p.shift_id JOIN venues v ON v.id=s.venue_id
        LEFT JOIN rooms r ON r.id=s.room_id JOIN tasks t ON t.id=p.task_id
        WHERE (SELECT COUNT(*) FROM shift_assignments a WHERE a.position_id=p.id)<p.required_count
        ORDER BY s.start_at
    """.trimIndent()) {
        UnfilledPosition(n("shift_id"),t("shift_name"),t("venue_name"),t("room_name"),n("position_id"),t("task_name"),i("required_count"),i("assigned_count"))
    }

    actual fun bookings() = query("""
        SELECT b.id,b.resource_type,b.resource_id,b.start_at,b.end_at,b.comment,b.closed_at,o.name organizer_name,
        CASE b.resource_type WHEN 'venue' THEN v.name WHEN 'room' THEN r.name ELSE e.name END resource_name,
        CASE b.resource_type WHEN 'venue' THEN v.name WHEN 'room' THEN rv.name ELSE '' END venue_name,
        CASE WHEN b.resource_type='room' THEN r.name ELSE '' END room_name
        FROM bookings b JOIN organizers o ON o.id=b.organizer_id
        LEFT JOIN venues v ON b.resource_type='venue' AND v.id=b.resource_id
        LEFT JOIN rooms r ON b.resource_type='room' AND r.id=b.resource_id
        LEFT JOIN venues rv ON rv.id=r.venue_id
        LEFT JOIN equipment e ON b.resource_type='equipment' AND e.id=b.resource_id
        ORDER BY b.start_at DESC
    """.trimIndent()) {
        val type=t("resource_type")
        Booking(n("id"),type,when(type){"venue"->"Площадка";"room"->"Помещение";else->"Оборудование"},n("resource_id"),t("resource_name"),t("venue_name"),t("room_name"),t("start_at"),t("end_at"),t("organizer_name"),t("comment"),nullableText("closed_at"))
    }
    actual fun addBooking(resourceType:String,resourceId:Long,startAt:String,endAt:String,organizerId:Long,comment:String):Long {
        require(resourceType in setOf("venue","room","equipment")) { "Неизвестный тип ресурса" }
        interval(startAt,endAt)
        val table=when(resourceType){"venue"->"venues";"room"->"rooms";else->"equipment"}
        return tx { db ->
            require(scalar(db,"SELECT COUNT(*) FROM $table WHERE id=?",resourceId)==1L) { "Ресурс не найден" }
            require(scalar(db,"SELECT COUNT(*) FROM organizers WHERE id=?",organizerId)==1L) { "Выберите организатора" }
            if(resourceType=="equipment") {
                require(scalar(db,"SELECT is_broken FROM equipment WHERE id=?",resourceId)==0L) {
                    "Неисправное оборудование нельзя бронировать"
                }
            }

            // A venue and each of its rooms share the same time-availability constraint.
            // Equipment remains independent and conflicts only with itself.
            val conflicts=scalar(db,"""
                SELECT COUNT(*)
                FROM bookings b
                WHERE b.closed_at IS NULL
                  AND b.start_at < ?
                  AND b.end_at > ?
                  AND (
                    (b.resource_type=? AND b.resource_id=?)
                    OR (
                      ?='venue' AND b.resource_type='room'
                      AND EXISTS (
                        SELECT 1 FROM rooms r
                        WHERE r.id=b.resource_id AND r.venue_id=?
                      )
                    )
                    OR (
                      ?='room' AND b.resource_type='venue'
                      AND b.resource_id=(SELECT venue_id FROM rooms WHERE id=?)
                    )
                  )
            """.trimIndent(),endAt,startAt,resourceType,resourceId,resourceType,resourceId,resourceType,resourceId)
            val conflictMessage=when(resourceType) {
                "venue" -> "Конфликт: площадка или одно из её помещений уже забронировано на это время"
                "room" -> "Конфликт: помещение или вся площадка уже забронированы на это время"
                else -> "Конфликт: оборудование уже забронировано на это время"
            }
            require(conflicts==0L) { conflictMessage }
            insert(db,"INSERT INTO bookings(resource_type,resource_id,start_at,end_at,organizer_id,comment) VALUES(?,?,?,?,?,?)",
                resourceType,resourceId,startAt,endAt,organizerId,comment.trim())
        }
    }
    actual fun closeBooking(id:Long) { update("UPDATE bookings SET closed_at=? WHERE id=? AND closed_at IS NULL",now(),id) }

    actual fun helpWorkTypes() = query("SELECT id,name,'' description FROM help_work_types ORDER BY name") { Task(n("id"),t("name"),t("description")) }
    actual fun addHelpWorkType(name:String) { required(name); insert("INSERT INTO help_work_types(name) VALUES(?)",name.trim()) }
    actual fun helpRequests() = requestQuery(false)
    actual fun dashboardHelpRequests() = requestQuery(true)
    private fun requestQuery(dashboard:Boolean):List<HelpRequest> {
        val where=if(dashboard) "WHERE h.status NOT IN('Выполнена','Отменена')" else ""
        val order=if(dashboard) "CASE WHEN h.responsible_id IS NULL THEN 0 ELSE 1 END, CASE WHEN h.is_urgent=1 OR h.due_at<? THEN 0 ELSE 1 END, h.is_urgent DESC,h.due_at" else "h.created_at DESC"
        val sql="""
            SELECT h.id,h.created_at,h.status,h.work_type_id,w.name work_name,h.venue_id,v.name venue_name,
            h.room_id,COALESCE(r.name,'') room_name,h.due_at,CASE WHEN h.due_at < ? THEN 1 ELSE 0 END AS is_overdue,h.is_urgent,h.responsible_type,h.responsible_id,
            CASE h.responsible_type WHEN 'employee' THEN COALESCE(e.name,'') WHEN 'volunteer' THEN COALESCE(vol.name,'') ELSE '' END responsible_name,
            CASE h.responsible_type WHEN 'employee' THEN COALESCE(e.phone,'') WHEN 'volunteer' THEN COALESCE(vol.phone,'') ELSE '' END responsible_phone,
            h.description,h.completed_at
            FROM help_requests h JOIN help_work_types w ON w.id=h.work_type_id JOIN venues v ON v.id=h.venue_id
            LEFT JOIN rooms r ON r.id=h.room_id
            LEFT JOIN employees e ON h.responsible_type='employee' AND e.id=h.responsible_id
            LEFT JOIN volunteers vol ON h.responsible_type='volunteer' AND vol.id=h.responsible_id
            $where ORDER BY $order
        """.trimIndent()
        return if(dashboard) query(sql,now(),now()){toHelp()} else query(sql,now()){toHelp()}
    }
    private fun ResultSet.toHelp() = HelpRequest(n("id"),t("created_at"),t("status"),n("work_type_id"),t("work_name"),n("venue_id"),t("venue_name"),nullable("room_id"),t("room_name"),t("due_at"),i("is_overdue")!=0,i("is_urgent")!=0,nullableText("responsible_type"),nullable("responsible_id"),t("responsible_name"),t("responsible_phone"),t("description"),nullableText("completed_at"))
    actual fun addHelpRequest(input:HelpRequestInput):Long {
        require(input.status in helpStatuses) { "Недопустимый статус" }; parse(input.createdAt); parse(input.dueAt)
        require(scalar("SELECT COUNT(*) FROM venues WHERE id=?",input.venueId)==1L) { "Выберите площадку" }
        if(input.roomId!=null) require(scalar("SELECT COUNT(*) FROM rooms WHERE id=? AND venue_id=?",input.roomId,input.venueId)==1L) { "Помещение не относится к площадке" }
        if(input.responsibleType!=null && input.responsibleId!=null) {
            val table=when(input.responsibleType){"employee"->"employees";"volunteer"->"volunteers";else->error("Некорректный ответственный")}
            require(scalar("SELECT COUNT(*) FROM $table WHERE id=?",input.responsibleId)==1L) { "Ответственный не найден" }
        } else require(input.responsibleType==null && input.responsibleId==null)
        return insert("""INSERT INTO help_requests(created_at,status,work_type_id,venue_id,room_id,due_at,is_urgent,responsible_type,responsible_id,description,completed_at) VALUES(?,?,?,?,?,?,?,?,?,?,?)""",
            input.createdAt,input.status,input.workTypeId,input.venueId,input.roomId,input.dueAt,input.isUrgent.bit(),input.responsibleType,input.responsibleId,input.description.trim(),if(input.status=="Выполнена") now() else null)
    }
    actual fun updateHelpRequest(id:Long,input:HelpRequestInput) {
        require(input.status in helpStatuses) { "Недопустимый статус" }; parse(input.createdAt); parse(input.dueAt)
        require(scalar("SELECT COUNT(*) FROM help_requests WHERE id=?",id)==1L) { "Заявка не найдена" }
        require(scalar("SELECT COUNT(*) FROM help_work_types WHERE id=?",input.workTypeId)==1L) { "Выберите вид работ" }
        require(scalar("SELECT COUNT(*) FROM venues WHERE id=?",input.venueId)==1L) { "Выберите площадку" }
        if(input.roomId!=null) require(scalar("SELECT COUNT(*) FROM rooms WHERE id=? AND venue_id=?",input.roomId,input.venueId)==1L) { "Помещение не относится к площадке" }
        if(input.responsibleType!=null && input.responsibleId!=null) {
            val table=when(input.responsibleType){"employee"->"employees";"volunteer"->"volunteers";else->error("Некорректный ответственный")}
            require(scalar("SELECT COUNT(*) FROM $table WHERE id=?",input.responsibleId)==1L) { "Ответственный не найден" }
        } else require(input.responsibleType==null && input.responsibleId==null)
        update("UPDATE help_requests SET created_at=?,status=?,work_type_id=?,venue_id=?,room_id=?,due_at=?,is_urgent=?,responsible_type=?,responsible_id=?,description=?,completed_at=? WHERE id=?",
            input.createdAt,input.status,input.workTypeId,input.venueId,input.roomId,input.dueAt,input.isUrgent.bit(),input.responsibleType,input.responsibleId,input.description.trim(),
            if(input.status=="Выполнена") now() else null,id)
    }

    actual fun updateHelpRequestStatus(id:Long,status:String) {
        require(status in helpStatuses) { "Недопустимый статус" }
        update("UPDATE help_requests SET status=?,completed_at=? WHERE id=?",status,if(status=="Выполнена")now() else null,id)
    }

    actual fun foundItems() = query("""
        SELECT f.id,f.found_at,f.name,f.room_id,COALESCE(r.name,'') room_name,f.description,f.status,f.returned_at,f.returned_to
        FROM found_items f LEFT JOIN rooms r ON r.id=f.room_id
        ORDER BY CASE f.status WHEN 'На хранении' THEN 0 ELSE 1 END,f.found_at DESC
    """.trimIndent()) {
        FoundItem(n("id"),t("found_at"),t("name"),nullable("room_id"),t("room_name"),t("description"),t("status"),nullableText("returned_at"),t("returned_to"))
    }
    actual fun addFoundItem(input:FoundItemInput):Long {
        required(input.name); parse(input.foundAt); require(input.status in foundStatuses) { "Недопустимый статус вещи" }
        if(input.status=="Возвращена владельцу") {
            require(!input.returnedAt.isNullOrBlank()) { "Укажите время возврата" }; parse(input.returnedAt)
            require(input.returnedTo.isNotBlank()) { "Укажите получателя вещи" }
        } else require(input.returnedAt.isNullOrBlank() && input.returnedTo.isBlank()) { "Для вещи на хранении не заполняйте возврат" }
        return insert("INSERT INTO found_items(found_at,name,room_id,description,status,returned_at,returned_to) VALUES(?,?,?,?,?,?,?)",input.foundAt,input.name.trim(),input.roomId,input.description.trim(),input.status,input.returnedAt,input.returnedTo.trim())
    }
    actual fun returnFoundItem(id:Long,returnedAt:String,returnedTo:String) {
        parse(returnedAt); required(returnedTo)
        update("UPDATE found_items SET status='Возвращена владельцу',returned_at=?,returned_to=? WHERE id=? AND status='На хранении'",returnedAt,returnedTo.trim(),id)
    }
    actual fun equipmentProblems(filter:String):List<Equipment> {
        val list=equipment()
        return when(filter){"Неисправное"->list.filter{it.isBroken};"Невозвращённое"->list.filter{it.isBooked};else->list.filter{it.isBroken||it.isBooked}}
    }

    private fun seed() {
        val day=LocalDateTime.now().toLocalDate()
        fun at(h:Int,m:Int=0)=day.atTime(h,m).format(dateFormat)
        val v=addVenue("Культурный центр «Открытый берег»","Основная площадка для мероприятий.")
        val v2=addVenue("Загородная площадка «Сосновая»","Площадка для выездных мероприятий.")
        val hall=addRoom(v,"Большой зал","Вместимость 120 человек.")
        val small=addRoom(v,"Малая аудитория","Вместимость 30 человек.")
        addRoom(v2,"Мастерская","Вместимость 18 человек.")
        addEquipment("Проектор Epson EB-X49",false,"HDMI, пульт.")
        addEquipment("Радиомикрофон Shure",false,"Комплект из двух микрофонов.")
        addEquipment("Удлинитель 15 м",true,"Повреждён кабель.")
        val org=insert("INSERT INTO organizers(name,phone,comment) VALUES(?,?,?)","Анна Смирнова","+48 600 111 222","Координатор")
        addOrganizer("Мария Волкова","+48 600 111 224","Организатор программы")
        addEmployee("Павел Орлов","+48 600 111 225","Технический сотрудник")
        val vol1=insert("INSERT INTO volunteers(name,phone,comment) VALUES(?,?,?)","Илья Петров","+48 600 111 223","Техническая поддержка")
        val vol2=insert("INSERT INTO volunteers(name,phone,comment) VALUES(?,?,?)","Елена Ким","+48 600 111 226","Регистрация")
        val t1=insert("INSERT INTO tasks(name,description) VALUES(?,?)","Техническая поддержка","Подключение и настройка оборудования.")
        val t2=insert("INSERT INTO tasks(name,description) VALUES(?,?)","Регистрация гостей","Встреча и регистрация посетителей.")
        val t3=insert("INSERT INTO tasks(name,description) VALUES(?,?)","Навигация","Помощь посетителям.")
        val shift=addShift("Утренняя подготовка",at(9),at(12),v,hall,listOf(t1,t2),"Подготовка площадки.")
        addShift("Вечерняя программа",at(17),at(21),v,hall,listOf(t1,t3),"Поддержка программы.")
        addAssignments(shift,shifts().first{it.id==shift}.positions.first{it.taskId==t1}.id,listOf(vol1))
        addAssignments(shift,shifts().first{it.id==shift}.positions.first{it.taskId==t2}.id,listOf(vol2))
        val projector=scalar("SELECT id FROM equipment WHERE name='Проектор Epson EB-X49'")
        addBooking("equipment",projector,at(10),at(12),org,"Для мастер-класса.")
        addBooking("room",small,at(14),at(17),scalar("SELECT id FROM organizers WHERE name='Мария Волкова'"),"Подготовка аудитории.")
        val w1=insert("INSERT INTO help_work_types(name) VALUES(?)","Техническая помощь")
        val w2=insert("INSERT INTO help_work_types(name) VALUES(?)","Подготовка помещения")
        addHelpRequest(HelpRequestInput(at(9),"Новая",w1,v,hall,at(11),true,null,null,"Не работает проектор."))
        addHelpRequest(HelpRequestInput(at(9),"Назначена",w2,v,small,at(14),false,"employee",scalar("SELECT id FROM employees WHERE name='Павел Орлов'"),"Нужно расставить стулья."))
        addFoundItem(FoundItemInput(at(8,30),"Смартфон Samsung",null,"Чёрный чехол, найден на стойке регистрации.","На хранении",null,""))
    }

    private fun open() = DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}").apply {
        createStatement().use { it.execute("PRAGMA foreign_keys=ON"); it.execute("PRAGMA busy_timeout=5000") }
    }
    private fun now()=LocalDateTime.now().format(dateFormat)
    private fun parse(s:String) { try { LocalDateTime.parse(s,dateFormat) } catch(e:Exception) { throw IllegalArgumentException("Формат даты: ГГГГ-ММ-ДД ЧЧ:ММ") } }
    private fun interval(a:String,b:String) { parse(a);parse(b);require(a<b){"Окончание должно быть позже начала"} }
    private fun required(s:String) { require(s.isNotBlank()){"Заполните обязательное поле"} }
    private fun Boolean.bit()=if(this)1 else 0
    private fun <T> query(sql:String,vararg args:Any?,mapper:ResultSet.()->T):List<T> = open().use { db ->
        db.prepareStatement(sql).use { p -> args.forEachIndexed{i,v->p.setObject(i+1,v)};p.executeQuery().use{r->buildList{while(r.next())add(r.mapper())}} }
    }
    private fun insert(sql:String,vararg args:Any?)=tx{db->insert(db,sql,*args)}
    private fun insert(db:Connection,sql:String,vararg args:Any?):Long {
        db.prepareStatement(sql).use{p->args.forEachIndexed{i,v->p.setObject(i+1,v)};p.executeUpdate()}
        return db.createStatement().use{it.executeQuery("SELECT last_insert_rowid()").use{r->r.next();r.getLong(1)}}
    }
    private fun update(sql:String,vararg args:Any?) { open().use{db->update(db,sql,*args)} }
    private fun update(db:Connection,sql:String,vararg args:Any?) {
        db.prepareStatement(sql).use { p ->
            args.forEachIndexed { i, value -> p.setObject(i + 1, value) }
            p.executeUpdate()
        }
    }
    private fun <T> tx(block:(Connection)->T):T=open().use{db->db.autoCommit=false;try{val x=block(db);db.commit();x}catch(e:Throwable){db.rollback();throw e}finally{db.autoCommit=true}}
    private fun scalar(sql:String,vararg args:Any?)=open().use{scalar(it,sql,*args)}
    private fun scalar(db:Connection,sql:String,vararg args:Any?):Long=db.prepareStatement(sql).use{p->args.forEachIndexed{i,v->p.setObject(i+1,v)};p.executeQuery().use{r->if(r.next())r.getLong(1)else 0L}}
    private fun scalarText(db:Connection,sql:String,vararg args:Any?):String=db.prepareStatement(sql).use{p->args.forEachIndexed{i,v->p.setObject(i+1,v)};p.executeQuery().use{r->if(r.next())r.getString(1)?: "" else ""}}
    private fun ResultSet.t(c:String)=getString(c)?: ""
    private fun ResultSet.n(c:String)=getLong(c)
    private fun ResultSet.i(c:String)=getInt(c)
    private fun ResultSet.nullable(c:String):Long?=getLong(c).let{if(wasNull())null else it}
    private fun ResultSet.nullableText(c:String):String?=getString(c)
}
