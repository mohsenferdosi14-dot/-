package com.example.data

import androidx.room.withTransaction
import com.example.core.JalaliDateUtils
import com.example.data.LocalModelJson.toJson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class HamrahKarRepository(
    private val db: HamrahKarDatabase,
    private val actorNameProvider: () -> String = { "مدیر سامانه" },
) {
    private val dao = db.workspaceDao()

    private fun actorDisplayName(): String = actorNameProvider().ifBlank { "مدیر سامانه" }

    private fun safeId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private fun <T> observe(collection: String, parser: (id: String, json: String) -> T): Flow<List<T>> =
        dao.observeCollection(collection).map { rows ->
            rows.mapNotNull { row ->
                runCatching { parser(row.id, row.payload) }.getOrNull()
            }
        }

    fun observeUnits(): Flow<List<OrgUnit>> = observe(COL_UNITS, LocalModelJson::parseOrgUnit)
    fun observeEmployees(): Flow<List<Employee>> = observe(COL_EMPLOYEES, LocalModelJson::parseEmployee)
    fun observeAssignments(): Flow<List<Assignment>> = observe(COL_ASSIGNMENTS, LocalModelJson::parseAssignment)
    fun observeMissions(): Flow<List<Mission>> = observe(COL_MISSIONS, LocalModelJson::parseMission)
    fun observeLetters(): Flow<List<Letter>> = observe(COL_LETTERS, LocalModelJson::parseLetter)
    fun observeReferrals(): Flow<List<Referral>> = observe(COL_REFERRALS, LocalModelJson::parseReferral)
    fun observeMeetings(): Flow<List<Meeting>> = observe(COL_MEETINGS, LocalModelJson::parseMeeting)
    fun observeDecisions(): Flow<List<Decision>> = observe(COL_DECISIONS, LocalModelJson::parseDecision)
    fun observeEvents(): Flow<List<CalendarEvent>> = observe(COL_EVENTS, LocalModelJson::parseEvent)
    fun observeNotifications(): Flow<List<AppNotification>> = observe(COL_NOTIFICATIONS, LocalModelJson::parseNotification)
    fun observeActivityLogs(): Flow<List<ActivityLog>> = observe(COL_LOGS, LocalModelJson::parseActivityLog)
    fun observeSettings(): Flow<WorkspaceSettings?> =
        observe(COL_SETTINGS, LocalModelJson::parseSettings).map { list ->
            list.firstOrNull { it.id == "workspace" } ?: list.firstOrNull()
        }

    private suspend fun <T> runMutation(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private suspend fun logActivityInternal(
        action: String,
        entityType: String,
        entityTitle: String,
        details: String,
    ) {
        val now = System.currentTimeMillis()
        val id = safeId("log")
        val log = ActivityLog(
            id = id,
            userId = LOCAL_UID,
            action = action.take(80),
            entityType = entityType.take(80),
            entityTitle = entityTitle.take(220),
            actorName = actorDisplayName().take(140),
            details = details.take(1000),
            dateJalali = JalaliDateUtils.today().toIsoKey(),
            createdAtMillis = now,
        )
        dao.upsert(WorkspaceRecordEntity(COL_LOGS, id, log.toJson(), now))
    }

    private suspend fun addNotificationInternal(
        title: String,
        message: String,
        category: NotificationCategory,
        relatedId: String = "",
    ) {
        val now = System.currentTimeMillis()
        val id = safeId("ntf")
        val n = AppNotification(
            id = id,
            userId = LOCAL_UID,
            title = title.take(180),
            message = message.take(1000),
            category = category.name,
            relatedId = relatedId.take(128),
            read = false,
            dateJalali = JalaliDateUtils.today().toIsoKey(),
            createdAtMillis = now,
            updatedAtMillis = now,
        )
        dao.upsert(WorkspaceRecordEntity(COL_NOTIFICATIONS, id, n.toJson(), now))
    }

    suspend fun seedInitialOrganizationIfNeeded(): Result<Boolean> = runMutation {
        val existingRow = dao.getRecord(COL_SETTINGS, "workspace")
        if (existingRow != null) {
            val parsed = runCatching { LocalModelJson.parseSettings(existingRow.id, existingRow.payload) }.getOrNull()
            if (parsed?.seeded == true) return@runMutation false
        }

        val now = System.currentTimeMillis()
        val todayIso = JalaliDateUtils.today().toIsoKey()
        val records = mutableListOf<WorkspaceRecordEntity>()

        val deputy = OrgUnit(
            id = OrganizationSeedData.rootDeputyId,
            userId = LOCAL_UID,
            name = "معاونت سازمانی همراه‌کار",
            level = OrgLevel.DEPUTY.name,
            parentId = "",
            code = "00",
            description = "سطح عالی راهبری و هماهنگی معاونت",
            proposed = false,
            active = true,
            orderIndex = 0L,
            createdAtMillis = now,
            updatedAtMillis = now,
        )
        records.add(WorkspaceRecordEntity(COL_UNITS, deputy.id, deputy.toJson(), now))

        val office = OrgUnit(
            id = OrganizationSeedData.directOfficeId,
            userId = LOCAL_UID,
            name = "دفتر مستقیم معاونت",
            level = OrgLevel.OFFICE.name,
            parentId = OrganizationSeedData.rootDeputyId,
            code = "00-1",
            description = "نیروهای مستقیم دفتر مسئول معاونت",
            proposed = false,
            active = true,
            orderIndex = 1L,
            createdAtMillis = now,
            updatedAtMillis = now,
        )
        records.add(WorkspaceRecordEntity(COL_UNITS, office.id, office.toJson(), now))

        val createdEmployees = mutableSetOf<String>()
        fun enqueueEmployee(fullName: String) {
            val empId = OrganizationSeedData.employeeStableId(fullName)
            if (createdEmployees.add(empId)) {
                val emp = Employee(
                    id = empId,
                    userId = LOCAL_UID,
                    fullName = fullName,
                    phone = "",
                    personnelCode = "",
                    directManagerName = if (fullName == "محسن فردوسی" || fullName == "آقای عابدی" || fullName == "علی افضلی") "مسئول معاونت" else "مدیر مربوطه",
                    startDateJalali = todayIso,
                    accessRole = OrganizationSeedData.employeeDefaultRole(fullName).name,
                    active = true,
                    notes = "",
                    createdAtMillis = now,
                    updatedAtMillis = now,
                )
                records.add(WorkspaceRecordEntity(COL_EMPLOYEES, emp.id, emp.toJson(), now))
            }
        }

        enqueueEmployee("علی افضلی")
        val afzaliAsg = Assignment(
            id = "asg_afzali_office",
            userId = LOCAL_UID,
            employeeId = OrganizationSeedData.employeeStableId("علی افضلی"),
            employeeName = "علی افضلی",
            unitId = OrganizationSeedData.directOfficeId,
            unitName = "دفتر مستقیم معاونت",
            title = "راننده مسئول معاونت",
            assignmentRole = AssignmentRole.DRIVER.name,
            primaryRole = true,
            approved = true,
            createdAtMillis = now,
            updatedAtMillis = now,
        )
        records.add(WorkspaceRecordEntity(COL_ASSIGNMENTS, afzaliAsg.id, afzaliAsg.toJson(), now))

        val primaryAssigned = mutableSetOf<String>()
        OrganizationSeedData.directorates.forEachIndexed { idx, dir ->
            val order = (idx + 2).toLong()
            val dirUnit = OrgUnit(
                id = dir.id,
                userId = LOCAL_UID,
                name = dir.name,
                level = OrgLevel.DIRECTORATE.name,
                parentId = OrganizationSeedData.rootDeputyId,
                code = dir.code,
                description = "مدیریت رسمی زیرمجموعه معاونت",
                proposed = false,
                active = true,
                orderIndex = order,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
            records.add(WorkspaceRecordEntity(COL_UNITS, dirUnit.id, dirUnit.toJson(), now))

            enqueueEmployee(dir.directorName)
            val dirEmpId = OrganizationSeedData.employeeStableId(dir.directorName)
            val isPrimary = primaryAssigned.add(dirEmpId)
            val dirAsg = Assignment(
                id = "asg_${dir.id}_dir",
                userId = LOCAL_UID,
                employeeId = dirEmpId,
                employeeName = dir.directorName,
                unitId = dir.id,
                unitName = dir.name,
                title = dir.directorTitle,
                assignmentRole = AssignmentRole.DIRECTOR.name,
                primaryRole = isPrimary,
                approved = true,
                createdAtMillis = now,
                updatedAtMillis = now,
            )
            records.add(WorkspaceRecordEntity(COL_ASSIGNMENTS, dirAsg.id, dirAsg.toJson(), now))

            dir.staffNames.forEachIndexed { sIdx, (staffName, staffRole) ->
                enqueueEmployee(staffName)
                val sEmpId = OrganizationSeedData.employeeStableId(staffName)
                val sPrimary = primaryAssigned.add(sEmpId)
                val sAsg = Assignment(
                    id = "asg_${dir.id}_s$sIdx",
                    userId = LOCAL_UID,
                    employeeId = sEmpId,
                    employeeName = staffName,
                    unitId = dir.id,
                    unitName = dir.name,
                    title = staffRole,
                    assignmentRole = if (staffRole.contains("مسئول")) AssignmentRole.HEAD.name else AssignmentRole.STAFF.name,
                    primaryRole = sPrimary,
                    approved = true,
                    createdAtMillis = now,
                    updatedAtMillis = now,
                )
                records.add(WorkspaceRecordEntity(COL_ASSIGNMENTS, sAsg.id, sAsg.toJson(), now))
            }

            dir.proposedSubUnits.forEachIndexed { uIdx, subName ->
                val sub = OrgUnit(
                    id = "sub_${dir.id}_$uIdx",
                    userId = LOCAL_UID,
                    name = subName,
                    level = OrgLevel.SUBUNIT.name,
                    parentId = dir.id,
                    code = "${dir.code}-${uIdx + 1}",
                    description = "زیرواحد پیشنهادی (قابل ویرایش، حذف یا تأیید نهایی)",
                    proposed = true,
                    active = true,
                    orderIndex = ((idx + 1) * 10 + uIdx).toLong(),
                    createdAtMillis = now,
                    updatedAtMillis = now,
                )
                records.add(WorkspaceRecordEntity(COL_UNITS, sub.id, sub.toJson(), now))
            }
        }

        val jalaliYear = JalaliDateUtils.today().year.toString()
        val settings = WorkspaceSettings(
            id = "workspace",
            userId = LOCAL_UID,
            organizationTitle = "معاونت سازمانی همراه‌کار",
            indicatorPrefix = "م/ح",
            indicatorYear = jalaliYear,
            indicatorCounter = 1000L,
            seeded = true,
            notificationsEnabled = true,
            darkTheme = false,
            dashboardHiddenCards = emptyList(),
            createdAtMillis = now,
            updatedAtMillis = now,
        )
        records.add(WorkspaceRecordEntity(COL_SETTINGS, settings.id, settings.toJson(), now))

        val welcome = AppNotification(
            id = "ntf_welcome",
            userId = LOCAL_UID,
            title = "خوش آمدید به سامانه همراه‌کار",
            message = "ساختار اولیه ۱۱ مدیریت، ۱۵ پرونده نیروی یکتا و ۴۴ زیرواحد پیشنهادی بارگذاری شد.",
            category = NotificationCategory.SYSTEM.name,
            relatedId = "",
            read = false,
            dateJalali = todayIso,
            createdAtMillis = now,
            updatedAtMillis = now,
        )
        records.add(WorkspaceRecordEntity(COL_NOTIFICATIONS, welcome.id, welcome.toJson(), now))

        db.withTransaction {
            dao.upsertAll(records)
        }
        logActivityInternal(
            action = "مقداردهی اولیه",
            entityType = "ساختار سازمانی",
            entityTitle = "۱۱ مدیریت، ۱۵ نیرو و ۴۴ زیرواحد پیشنهادی",
            details = "پروفایل‌های چندسمتی به‌صورت یکتا روی دستگاه ثبت شدند.",
        )
        true
    }

    // --- OrgUnit CRUD ---
    suspend fun saveUnit(unit: OrgUnit, isNew: Boolean): Result<String> = runMutation {
        val now = System.currentTimeMillis()
        val id = if (isNew || unit.id.isBlank()) safeId("unit") else unit.id
        val saved = unit.copy(
            id = id,
            userId = LOCAL_UID,
            name = unit.name.trim().take(160),
            parentId = unit.parentId.take(128),
            code = unit.code.trim().take(40),
            description = unit.description.trim().take(1000),
            orderIndex = unit.orderIndex.coerceIn(0L, 10000L),
            createdAtMillis = if (isNew || unit.createdAtMillis == 0L) now else unit.createdAtMillis,
            updatedAtMillis = now,
        )
        dao.upsert(WorkspaceRecordEntity(COL_UNITS, id, saved.toJson(), now))
        logActivityInternal(if (isNew) "ایجاد" else "ویرایش", "واحد سازمانی", saved.name, "کد: ${saved.code}")
        id
    }

    suspend fun deleteUnit(unit: OrgUnit): Result<Unit> = runMutation {
        dao.deleteRecord(COL_UNITS, unit.id)
        logActivityInternal("حذف", "واحد سازمانی", unit.name, "حذف واحد از ساختار")
    }

    // --- Employee & Assignment CRUD ---
    suspend fun saveEmployee(employee: Employee, isNew: Boolean): Result<String> = runMutation {
        val now = System.currentTimeMillis()
        val id = if (isNew || employee.id.isBlank()) safeId("emp") else employee.id
        val saved = employee.copy(
            id = id,
            userId = LOCAL_UID,
            fullName = employee.fullName.trim().take(140),
            phone = employee.phone.trim().take(32),
            personnelCode = employee.personnelCode.trim().take(40),
            directManagerName = employee.directManagerName.trim().take(140),
            startDateJalali = employee.startDateJalali.trim().take(20),
            notes = employee.notes.trim().take(1500),
            createdAtMillis = if (isNew || employee.createdAtMillis == 0L) now else employee.createdAtMillis,
            updatedAtMillis = now,
        )
        dao.upsert(WorkspaceRecordEntity(COL_EMPLOYEES, id, saved.toJson(), now))
        logActivityInternal(
            if (isNew) "ثبت نیرو" else "ویرایش نیرو",
            "پرونده پرسنلی",
            saved.fullName,
            "نقش: ${AccessRole.safeParse(saved.accessRole).labelFa}",
        )
        id
    }

    suspend fun deleteEmployee(employee: Employee): Result<Unit> = runMutation {
        dao.deleteRecord(COL_EMPLOYEES, employee.id)
        logActivityInternal("حذف نیرو", "پرونده پرسنلی", employee.fullName, "")
    }

    suspend fun saveAssignment(assignment: Assignment, isNew: Boolean): Result<String> = runMutation {
        val now = System.currentTimeMillis()
        val id = if (isNew || assignment.id.isBlank()) safeId("asg") else assignment.id
        val saved = assignment.copy(
            id = id,
            userId = LOCAL_UID,
            employeeId = assignment.employeeId.take(128),
            employeeName = assignment.employeeName.trim().take(140),
            unitId = assignment.unitId.take(128),
            unitName = assignment.unitName.trim().take(160),
            title = assignment.title.trim().take(160),
            createdAtMillis = if (isNew || assignment.createdAtMillis == 0L) now else assignment.createdAtMillis,
            updatedAtMillis = now,
        )
        dao.upsert(WorkspaceRecordEntity(COL_ASSIGNMENTS, id, saved.toJson(), now))
        logActivityInternal(
            if (isNew) "تخصیص مسئولیت" else "ویرایش مسئولیت",
            "سمت سازمانی",
            "${saved.employeeName} - ${saved.title}",
            saved.unitName,
        )
        id
    }

    suspend fun deleteAssignment(assignment: Assignment): Result<Unit> = runMutation {
        dao.deleteRecord(COL_ASSIGNMENTS, assignment.id)
        logActivityInternal(
            "حذف مسئولیت",
            "سمت سازمانی",
            "${assignment.employeeName} - ${assignment.title}",
            assignment.unitName,
        )
    }

    // --- Mission CRUD ---
    suspend fun saveMission(mission: Mission, isNew: Boolean): Result<String> = runMutation {
        val now = System.currentTimeMillis()
        val id = if (isNew || mission.id.isBlank()) safeId("mis") else mission.id
        val todayDisplay = JalaliDateUtils.today().toSlashFormat()
        val code = mission.code.ifBlank {
            "م-${JalaliDateUtils.today().year}-${(now % 10000).toString().padStart(4, '0')}"
        }
        val historyEntry = if (isNew) {
            "$todayDisplay • ثبت مأموریت با وضعیت «${MissionStatus.safeParse(mission.status).labelFa}»"
        } else {
            "$todayDisplay • به‌روزرسانی به «${MissionStatus.safeParse(mission.status).labelFa}» (${mission.progressPercent}%)"
        }
        val saved = mission.copy(
            id = id,
            userId = LOCAL_UID,
            code = code.take(50),
            title = mission.title.trim().take(200),
            objectives = mission.objectives.trim().take(2500),
            unitId = mission.unitId.take(128),
            unitName = mission.unitName.trim().take(160),
            ownerName = mission.ownerName.trim().take(140),
            memberNames = mission.memberNames.take(25),
            startDateJalali = mission.startDateJalali.trim().take(20),
            endDateJalali = mission.endDateJalali.trim().take(20),
            manualLocation = mission.manualLocation.trim().take(200),
            progressPercent = mission.progressPercent.coerceIn(0L, 100L),
            resultSummary = mission.resultSummary.trim().take(2000),
            linkedLetterNumber = mission.linkedLetterNumber.trim().take(80),
            linkedDecisionTitle = mission.linkedDecisionTitle.trim().take(200),
            reports = mission.reports.take(40),
            history = (mission.history + historyEntry).takeLast(50),
            attachments = mission.attachments.take(25),
            createdAtMillis = if (isNew || mission.createdAtMillis == 0L) now else mission.createdAtMillis,
            updatedAtMillis = now,
        )
        dao.upsert(WorkspaceRecordEntity(COL_MISSIONS, id, saved.toJson(), now))
        if (isNew) {
            addNotificationInternal(
                "مأموریت جدید: ${saved.title.take(60)}",
                "مسئول: ${saved.ownerName.ifBlank { "تعیین‌نشده" }} | مهلت: ${saved.endDateJalali}",
                NotificationCategory.MISSION,
                id,
            )
            logActivityInternal("ایجاد مأموریت", "مأموریت", saved.title, "مسئول: ${saved.ownerName}")
        } else {
            logActivityInternal("ویرایش مأموریت", "مأموریت", saved.title, "وضعیت: ${MissionStatus.safeParse(saved.status).labelFa}")
        }
        id
    }

    suspend fun deleteMission(mission: Mission): Result<Unit> = runMutation {
        dao.deleteRecord(COL_MISSIONS, mission.id)
        logActivityInternal("حذف مأموریت", "مأموریت", mission.title, mission.code)
    }

    // --- Correspondence & Atomic Indikator Registry ---
    suspend fun saveLetter(letter: Letter, isNew: Boolean): Result<String> = runMutation {
        val now = System.currentTimeMillis()
        val id = if (isNew || letter.id.isBlank()) safeId("ltr") else letter.id
        val existing = if (!isNew) {
            dao.getRecord(COL_LETTERS, id)?.let { LocalModelJson.parseLetter(it.id, it.payload) }
        } else null
        val keepLocked = existing?.lockedNumber == true
        val saved = letter.copy(
            id = id,
            userId = LOCAL_UID,
            indicatorNumber = if (keepLocked) existing!!.indicatorNumber else letter.indicatorNumber.trim().take(80),
            lockedNumber = keepLocked,
            letterNumber = letter.letterNumber.trim().take(80),
            subject = letter.subject.trim().take(240),
            summary = letter.summary.trim().take(2500),
            sender = letter.sender.trim().take(180),
            recipient = letter.recipient.trim().take(180),
            letterDateJalali = letter.letterDateJalali.trim().take(20),
            receivedDateJalali = letter.receivedDateJalali.trim().take(20),
            responseDeadlineJalali = letter.responseDeadlineJalali.trim().take(20),
            unitId = letter.unitId.take(128),
            unitName = letter.unitName.trim().take(160),
            assigneeName = letter.assigneeName.trim().take(140),
            requiredActions = letter.requiredActions.trim().take(2000),
            relatedReference = letter.relatedReference.trim().take(180),
            attachmentNames = letter.attachmentNames.take(20),
            createdAtMillis = if (isNew || existing == null) now else existing.createdAtMillis,
            updatedAtMillis = now,
        )
        dao.upsert(WorkspaceRecordEntity(COL_LETTERS, id, saved.toJson(), now))
        logActivityInternal(
            if (isNew) "ثبت نامه" else "ویرایش نامه",
            "مکاتبات اداری",
            saved.subject,
            if (saved.aiExtracted && isNew) "تأیید پیش‌نویس نامه‌خوان هوشمند" else "وضعیت: ${LetterStatus.safeParse(saved.status).labelFa}",
        )
        id
    }

    suspend fun registerIndicatorNumber(letter: Letter): Result<String> = runMutation {
        val assignedNumber = db.withTransaction {
            val now = System.currentTimeMillis()
            val letterRow = dao.getRecord(COL_LETTERS, letter.id)
                ?: throw IllegalStateException("نامه مورد نظر یافت نشد.")
            val currentLetter = LocalModelJson.parseLetter(letterRow.id, letterRow.payload)
            if (currentLetter.lockedNumber) {
                return@withTransaction currentLetter.indicatorNumber
            }

            val settingsRow = dao.getRecord(COL_SETTINGS, "workspace")
            val currentSettings = settingsRow?.let { LocalModelJson.parseSettings(it.id, it.payload) }
                ?: WorkspaceSettings(id = "workspace", seeded = true)

            val prefix = currentSettings.indicatorPrefix.ifBlank { "م/ح" }
            val year = currentSettings.indicatorYear.ifBlank { JalaliDateUtils.today().year.toString() }
            val nextCounter = currentSettings.indicatorCounter + 1L
            val indicator = "$year/$prefix/$nextCounter"

            val updatedSettings = currentSettings.copy(indicatorCounter = nextCounter, updatedAtMillis = now)
            val updatedLetter = currentLetter.copy(
                indicatorNumber = indicator,
                lockedNumber = true,
                status = LetterStatus.REGISTERED.name,
                updatedAtMillis = now,
            )
            dao.upsert(WorkspaceRecordEntity(COL_SETTINGS, "workspace", updatedSettings.toJson(), now))
            dao.upsert(WorkspaceRecordEntity(COL_LETTERS, updatedLetter.id, updatedLetter.toJson(), now))
            indicator
        }
        addNotificationInternal(
            "شماره‌گذاری اندیکاتور انجام شد",
            "نامه «${letter.subject.take(50)}» با شماره $assignedNumber ثبت رسمی و قفل شد.",
            NotificationCategory.LETTER,
            letter.id,
        )
        logActivityInternal("ثبت اندیکاتور", "دفتر اندیکاتور", letter.subject, "شماره رسمی قفل‌شده: $assignedNumber")
        assignedNumber
    }

    suspend fun deleteLetter(letter: Letter): Result<Unit> = runMutation {
        val existing = dao.getRecord(COL_LETTERS, letter.id)?.let { LocalModelJson.parseLetter(it.id, it.payload) }
        if (letter.lockedNumber || existing?.lockedNumber == true) {
            throw IllegalStateException("نامه دارای شماره اندیکاتور قفل‌شده است و حذف آن مجاز نیست.")
        }
        dao.deleteRecord(COL_LETTERS, letter.id)
        logActivityInternal("حذف پیش‌نویس نامه", "مکاتبات اداری", letter.subject, "")
    }

    // --- Referrals ---
    suspend fun createReferral(referral: Referral): Result<String> = runMutation {
        val now = System.currentTimeMillis()
        val id = safeId("ref")
        val saved = referral.copy(
            id = id,
            userId = LOCAL_UID,
            letterId = referral.letterId.take(128),
            letterSubject = referral.letterSubject.trim().take(240),
            fromUnitName = referral.fromUnitName.trim().take(160),
            toUnitId = referral.toUnitId.take(128),
            toUnitName = referral.toUnitName.trim().take(160),
            assigneeName = referral.assigneeName.trim().take(140),
            instruction = referral.instruction.trim().take(1500),
            deadlineJalali = referral.deadlineJalali.trim().take(20),
            actionResult = referral.actionResult.trim().take(2000),
            createdAtMillis = now,
            updatedAtMillis = now,
        )
        db.withTransaction {
            dao.upsert(WorkspaceRecordEntity(COL_REFERRALS, id, saved.toJson(), now))
            if (saved.letterId.isNotBlank()) {
                val letterRow = dao.getRecord(COL_LETTERS, saved.letterId)
                if (letterRow != null) {
                    val l = LocalModelJson.parseLetter(letterRow.id, letterRow.payload)
                        .copy(status = LetterStatus.REFERRED.name, updatedAtMillis = now)
                    dao.upsert(WorkspaceRecordEntity(COL_LETTERS, l.id, l.toJson(), now))
                }
            }
        }
        addNotificationInternal(
            "ارجاع نامه به ${saved.toUnitName}",
            "موضوع: ${saved.letterSubject.take(60)} | مهلت: ${saved.deadlineJalali}",
            NotificationCategory.REFERRAL,
            saved.letterId,
        )
        logActivityInternal(
            "ارجاع نامه",
            "گردش مکاتبات",
            saved.letterSubject,
            "مقصد: ${saved.toUnitName} (${ReferralMode.safeParse(saved.referralMode).labelFa})",
        )
        id
    }

    suspend fun updateReferralStatus(referral: Referral, newStatus: ReferralStatus, actionResult: String): Result<Unit> = runMutation {
        val now = System.currentTimeMillis()
        val saved = referral.copy(
            status = newStatus.name,
            actionResult = actionResult.trim().take(2000),
            updatedAtMillis = now,
        )
        dao.upsert(WorkspaceRecordEntity(COL_REFERRALS, referral.id, saved.toJson(), now))
        logActivityInternal("ثبت اقدام ارجاع", "گردش مکاتبات", referral.letterSubject, newStatus.labelFa)
    }

    // --- Meetings & Decisions ---
    suspend fun saveMeeting(meeting: Meeting, isNew: Boolean): Result<String> = runMutation {
        val now = System.currentTimeMillis()
        val id = if (isNew || meeting.id.isBlank()) safeId("mtg") else meeting.id
        val saved = meeting.copy(
            id = id,
            userId = LOCAL_UID,
            title = meeting.title.trim().take(220),
            dateJalali = meeting.dateJalali.trim().take(20),
            timeText = meeting.timeText.trim().take(20),
            location = meeting.location.trim().take(200),
            chairName = meeting.chairName.trim().take(140),
            secretaryName = meeting.secretaryName.trim().take(140),
            attendees = meeting.attendees.take(50),
            absentees = meeting.absentees.take(40),
            agenda = meeting.agenda.trim().take(2500),
            topics = meeting.topics.trim().take(2500),
            discussions = meeting.discussions.trim().take(6000),
            transcript = meeting.transcript.take(25000),
            minutesDraft = meeting.minutesDraft.take(10000),
            audioFileName = meeting.audioFileName.take(200),
            createdAtMillis = if (isNew || meeting.createdAtMillis == 0L) now else meeting.createdAtMillis,
            updatedAtMillis = now,
        )
        dao.upsert(WorkspaceRecordEntity(COL_MEETINGS, id, saved.toJson(), now))
        if (isNew) {
            addNotificationInternal(
                "جلسه جدید: ${saved.title.take(60)}",
                "تاریخ: ${saved.dateJalali} ساعت ${saved.timeText} | محل: ${saved.location}",
                NotificationCategory.MEETING,
                id,
            )
            logActivityInternal("ثبت جلسه", "شورای داخلی", saved.title, "تاریخ: ${saved.dateJalali}")
        } else {
            logActivityInternal(
                if (saved.minutesApproved) "تأیید صورت‌جلسه" else "ویرایش جلسه",
                "شورای داخلی",
                saved.title,
                "",
            )
        }
        id
    }

    suspend fun deleteMeeting(meeting: Meeting): Result<Unit> = runMutation {
        dao.deleteRecord(COL_MEETINGS, meeting.id)
        logActivityInternal("حذف جلسه", "شورای داخلی", meeting.title, "")
    }

    suspend fun saveDecision(decision: Decision, isNew: Boolean): Result<String> = runMutation {
        val now = System.currentTimeMillis()
        val id = if (isNew || decision.id.isBlank()) safeId("dec") else decision.id
        val saved = decision.copy(
            id = id,
            userId = LOCAL_UID,
            meetingId = decision.meetingId.take(128),
            meetingTitle = decision.meetingTitle.trim().take(220),
            text = decision.text.trim().take(2000),
            ownerName = decision.ownerName.trim().take(140),
            unitId = decision.unitId.take(128),
            unitName = decision.unitName.trim().take(160),
            deadlineJalali = decision.deadlineJalali.trim().take(20),
            progressPercent = decision.progressPercent.coerceIn(0L, 100L),
            resultReport = decision.resultReport.trim().take(2000),
            createdAtMillis = if (isNew || decision.createdAtMillis == 0L) now else decision.createdAtMillis,
            updatedAtMillis = now,
        )
        dao.upsert(WorkspaceRecordEntity(COL_DECISIONS, id, saved.toJson(), now))
        if (isNew) {
            addNotificationInternal(
                "مصوبه جدید: ${saved.text.take(55)}",
                "مجری: ${saved.ownerName.ifBlank { saved.unitName }} | مهلت: ${saved.deadlineJalali}",
                NotificationCategory.DECISION,
                id,
            )
        }
        logActivityInternal(if (isNew) "ثبت مصوبه" else "ویرایش مصوبه", "مصوبات شورا", saved.text.take(80), DecisionStatus.safeParse(saved.status).labelFa)
        id
    }

    suspend fun deleteDecision(decision: Decision): Result<Unit> = runMutation {
        dao.deleteRecord(COL_DECISIONS, decision.id)
        logActivityInternal("حذف مصوبه", "مصوبات شورا", decision.text.take(80), "")
    }

    // --- Calendar Events ---
    suspend fun saveEvent(event: CalendarEvent): Result<String> = runMutation {
        val now = System.currentTimeMillis()
        val id = if (event.id.isBlank()) safeId("evt") else event.id
        val saved = event.copy(
            id = id,
            userId = LOCAL_UID,
            title = event.title.trim().take(200),
            dateJalali = event.dateJalali.trim().take(20),
            timeText = event.timeText.trim().take(20),
            unitId = event.unitId.take(128),
            unitName = event.unitName.trim().take(160),
            ownerName = event.ownerName.trim().take(140),
            notes = event.notes.trim().take(1000),
            createdAtMillis = if (event.createdAtMillis == 0L) now else event.createdAtMillis,
            updatedAtMillis = now,
        )
        dao.upsert(WorkspaceRecordEntity(COL_EVENTS, id, saved.toJson(), now))
        logActivityInternal("ثبت رویداد", "تقویم شمسی", saved.title, saved.dateJalali)
        id
    }

    suspend fun deleteEvent(event: CalendarEvent): Result<Unit> = runMutation {
        dao.deleteRecord(COL_EVENTS, event.id)
        logActivityInternal("حذف رویداد", "تقویم شمسی", event.title, "")
    }

    // --- Notifications ---
    suspend fun markNotificationRead(id: String): Result<Unit> = runMutation {
        val row = dao.getRecord(COL_NOTIFICATIONS, id) ?: return@runMutation
        val now = System.currentTimeMillis()
        val updated = LocalModelJson.parseNotification(row.id, row.payload).copy(read = true, updatedAtMillis = now)
        dao.upsert(WorkspaceRecordEntity(COL_NOTIFICATIONS, id, updated.toJson(), now))
    }

    suspend fun markAllNotificationsRead(ids: List<String>): Result<Unit> = runMutation {
        val now = System.currentTimeMillis()
        db.withTransaction {
            ids.forEach { id ->
                val row = dao.getRecord(COL_NOTIFICATIONS, id)
                if (row != null) {
                    val updated = LocalModelJson.parseNotification(row.id, row.payload).copy(read = true, updatedAtMillis = now)
                    dao.upsert(WorkspaceRecordEntity(COL_NOTIFICATIONS, id, updated.toJson(), now))
                }
            }
        }
    }

    // --- Settings ---
    suspend fun updateSettings(updated: WorkspaceSettings): Result<Unit> = runMutation {
        val now = System.currentTimeMillis()
        val existingRow = dao.getRecord(COL_SETTINGS, "workspace")
        val existing = existingRow?.let { LocalModelJson.parseSettings(it.id, it.payload) }
        val saved = updated.copy(
            id = "workspace",
            userId = LOCAL_UID,
            organizationTitle = updated.organizationTitle.trim().take(180).ifBlank { "معاونت سازمانی همراه‌کار" },
            indicatorPrefix = updated.indicatorPrefix.trim().take(24).ifBlank { "م/ح" },
            indicatorYear = updated.indicatorYear.trim().take(4).ifBlank { JalaliDateUtils.today().year.toString() },
            indicatorCounter = maxOf(updated.indicatorCounter, existing?.indicatorCounter ?: 1000L),
            seeded = true,
            createdAtMillis = existing?.createdAtMillis?.takeIf { it > 0L } ?: now,
            updatedAtMillis = now,
        )
        dao.upsert(WorkspaceRecordEntity(COL_SETTINGS, "workspace", saved.toJson(), now))
        logActivityInternal("به‌روزرسانی تنظیمات", "تنظیمات سامانه", saved.organizationTitle, "الگوی اندیکاتور: ${saved.indicatorYear}/${saved.indicatorPrefix}")
    }

    companion object {
        private const val LOCAL_UID = "local"
        private const val COL_UNITS = "units"
        private const val COL_EMPLOYEES = "employees"
        private const val COL_ASSIGNMENTS = "assignments"
        private const val COL_MISSIONS = "missions"
        private const val COL_LETTERS = "letters"
        private const val COL_REFERRALS = "referrals"
        private const val COL_MEETINGS = "meetings"
        private const val COL_DECISIONS = "decisions"
        private const val COL_EVENTS = "events"
        private const val COL_NOTIFICATIONS = "notifications"
        private const val COL_LOGS = "activityLogs"
        private const val COL_SETTINGS = "settings"
    }
}
