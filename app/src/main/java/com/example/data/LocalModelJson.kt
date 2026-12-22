package com.example.data

import org.json.JSONArray
import org.json.JSONObject

private fun JSONObject.strList(key: String): List<String> {
    val arr = optJSONArray(key) ?: return emptyList()
    return List(arr.length()) { idx -> arr.optString(idx, "") }.filter { it.isNotEmpty() }
}

private fun List<String>.toJsonArray(): JSONArray = JSONArray().apply {
    forEach { put(it) }
}

object LocalModelJson {

    fun OrgUnit.toJson(): String = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("name", name)
        put("level", level)
        put("parentId", parentId)
        put("code", code)
        put("description", description)
        put("proposed", proposed)
        put("active", active)
        put("orderIndex", orderIndex)
        put("createdAtMillis", createdAtMillis)
        put("updatedAtMillis", updatedAtMillis)
    }.toString()

    fun parseOrgUnit(id: String, json: String): OrgUnit = JSONObject(json).let { o ->
        OrgUnit(
            id = id,
            userId = o.optString("userId", "local"),
            name = o.optString("name"),
            level = o.optString("level", OrgLevel.DIRECTORATE.name),
            parentId = o.optString("parentId"),
            code = o.optString("code"),
            description = o.optString("description"),
            proposed = o.optBoolean("proposed", false),
            active = o.optBoolean("active", true),
            orderIndex = o.optLong("orderIndex", 0L),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
            updatedAtMillis = o.optLong("updatedAtMillis", 0L),
        )
    }

    fun Employee.toJson(): String = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("fullName", fullName)
        put("phone", phone)
        put("personnelCode", personnelCode)
        put("directManagerName", directManagerName)
        put("startDateJalali", startDateJalali)
        put("accessRole", accessRole)
        put("active", active)
        put("notes", notes)
        put("createdAtMillis", createdAtMillis)
        put("updatedAtMillis", updatedAtMillis)
    }.toString()

    fun parseEmployee(id: String, json: String): Employee = JSONObject(json).let { o ->
        Employee(
            id = id,
            userId = o.optString("userId", "local"),
            fullName = o.optString("fullName"),
            phone = o.optString("phone"),
            personnelCode = o.optString("personnelCode"),
            directManagerName = o.optString("directManagerName"),
            startDateJalali = o.optString("startDateJalali"),
            accessRole = o.optString("accessRole", AccessRole.SPECIALIST.name),
            active = o.optBoolean("active", true),
            notes = o.optString("notes"),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
            updatedAtMillis = o.optLong("updatedAtMillis", 0L),
        )
    }

    fun Assignment.toJson(): String = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("employeeId", employeeId)
        put("employeeName", employeeName)
        put("unitId", unitId)
        put("unitName", unitName)
        put("title", title)
        put("assignmentRole", assignmentRole)
        put("primaryRole", primaryRole)
        put("approved", approved)
        put("createdAtMillis", createdAtMillis)
        put("updatedAtMillis", updatedAtMillis)
    }.toString()

    fun parseAssignment(id: String, json: String): Assignment = JSONObject(json).let { o ->
        Assignment(
            id = id,
            userId = o.optString("userId", "local"),
            employeeId = o.optString("employeeId"),
            employeeName = o.optString("employeeName"),
            unitId = o.optString("unitId"),
            unitName = o.optString("unitName"),
            title = o.optString("title"),
            assignmentRole = o.optString("assignmentRole", AssignmentRole.STAFF.name),
            primaryRole = o.optBoolean("primaryRole", false),
            approved = o.optBoolean("approved", true),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
            updatedAtMillis = o.optLong("updatedAtMillis", 0L),
        )
    }

    fun Mission.toJson(): String = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("code", code)
        put("title", title)
        put("objectives", objectives)
        put("unitId", unitId)
        put("unitName", unitName)
        put("ownerName", ownerName)
        put("memberNames", memberNames.toJsonArray())
        put("startDateJalali", startDateJalali)
        put("endDateJalali", endDateJalali)
        put("manualLocation", manualLocation)
        put("priority", priority)
        put("status", status)
        put("progressPercent", progressPercent)
        put("resultSummary", resultSummary)
        put("linkedLetterNumber", linkedLetterNumber)
        put("linkedDecisionTitle", linkedDecisionTitle)
        put("reports", reports.toJsonArray())
        put("history", history.toJsonArray())
        put("attachments", attachments.toJsonArray())
        put("createdAtMillis", createdAtMillis)
        put("updatedAtMillis", updatedAtMillis)
    }.toString()

    fun parseMission(id: String, json: String): Mission = JSONObject(json).let { o ->
        Mission(
            id = id,
            userId = o.optString("userId", "local"),
            code = o.optString("code"),
            title = o.optString("title"),
            objectives = o.optString("objectives"),
            unitId = o.optString("unitId"),
            unitName = o.optString("unitName"),
            ownerName = o.optString("ownerName"),
            memberNames = o.strList("memberNames"),
            startDateJalali = o.optString("startDateJalali"),
            endDateJalali = o.optString("endDateJalali"),
            manualLocation = o.optString("manualLocation"),
            priority = o.optString("priority", PriorityLevel.NORMAL.name),
            status = o.optString("status", MissionStatus.INITIAL.name),
            progressPercent = o.optLong("progressPercent", 0L),
            resultSummary = o.optString("resultSummary"),
            linkedLetterNumber = o.optString("linkedLetterNumber"),
            linkedDecisionTitle = o.optString("linkedDecisionTitle"),
            reports = o.strList("reports"),
            history = o.strList("history"),
            attachments = o.strList("attachments"),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
            updatedAtMillis = o.optLong("updatedAtMillis", 0L),
        )
    }

    fun Letter.toJson(): String = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("indicatorNumber", indicatorNumber)
        put("letterNumber", letterNumber)
        put("lockedNumber", lockedNumber)
        put("letterType", letterType)
        put("subject", subject)
        put("summary", summary)
        put("sender", sender)
        put("recipient", recipient)
        put("letterDateJalali", letterDateJalali)
        put("receivedDateJalali", receivedDateJalali)
        put("responseDeadlineJalali", responseDeadlineJalali)
        put("priority", priority)
        put("confidentiality", confidentiality)
        put("unitId", unitId)
        put("unitName", unitName)
        put("assigneeName", assigneeName)
        put("status", status)
        put("requiredActions", requiredActions)
        put("relatedReference", relatedReference)
        put("attachmentNames", attachmentNames.toJsonArray())
        put("aiExtracted", aiExtracted)
        put("createdAtMillis", createdAtMillis)
        put("updatedAtMillis", updatedAtMillis)
    }.toString()

    fun parseLetter(id: String, json: String): Letter = JSONObject(json).let { o ->
        Letter(
            id = id,
            userId = o.optString("userId", "local"),
            indicatorNumber = o.optString("indicatorNumber"),
            letterNumber = o.optString("letterNumber"),
            lockedNumber = o.optBoolean("lockedNumber", false),
            letterType = o.optString("letterType", LetterType.INCOMING.name),
            subject = o.optString("subject"),
            summary = o.optString("summary"),
            sender = o.optString("sender"),
            recipient = o.optString("recipient"),
            letterDateJalali = o.optString("letterDateJalali"),
            receivedDateJalali = o.optString("receivedDateJalali"),
            responseDeadlineJalali = o.optString("responseDeadlineJalali"),
            priority = o.optString("priority", PriorityLevel.NORMAL.name),
            confidentiality = o.optString("confidentiality", ConfidentialityLevel.NORMAL.name),
            unitId = o.optString("unitId"),
            unitName = o.optString("unitName"),
            assigneeName = o.optString("assigneeName"),
            status = o.optString("status", LetterStatus.DRAFT.name),
            requiredActions = o.optString("requiredActions"),
            relatedReference = o.optString("relatedReference"),
            attachmentNames = o.strList("attachmentNames"),
            aiExtracted = o.optBoolean("aiExtracted", false),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
            updatedAtMillis = o.optLong("updatedAtMillis", 0L),
        )
    }

    fun Referral.toJson(): String = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("letterId", letterId)
        put("letterSubject", letterSubject)
        put("fromUnitName", fromUnitName)
        put("toUnitId", toUnitId)
        put("toUnitName", toUnitName)
        put("assigneeName", assigneeName)
        put("referralMode", referralMode)
        put("instruction", instruction)
        put("deadlineJalali", deadlineJalali)
        put("actionResult", actionResult)
        put("status", status)
        put("createdAtMillis", createdAtMillis)
        put("updatedAtMillis", updatedAtMillis)
    }.toString()

    fun parseReferral(id: String, json: String): Referral = JSONObject(json).let { o ->
        Referral(
            id = id,
            userId = o.optString("userId", "local"),
            letterId = o.optString("letterId"),
            letterSubject = o.optString("letterSubject"),
            fromUnitName = o.optString("fromUnitName"),
            toUnitId = o.optString("toUnitId"),
            toUnitName = o.optString("toUnitName"),
            assigneeName = o.optString("assigneeName"),
            referralMode = o.optString("referralMode", ReferralMode.SEQUENTIAL.name),
            instruction = o.optString("instruction"),
            deadlineJalali = o.optString("deadlineJalali"),
            actionResult = o.optString("actionResult"),
            status = o.optString("status", ReferralStatus.PENDING.name),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
            updatedAtMillis = o.optLong("updatedAtMillis", 0L),
        )
    }

    fun Meeting.toJson(): String = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("title", title)
        put("dateJalali", dateJalali)
        put("timeText", timeText)
        put("location", location)
        put("chairName", chairName)
        put("secretaryName", secretaryName)
        put("attendees", attendees.toJsonArray())
        put("absentees", absentees.toJsonArray())
        put("agenda", agenda)
        put("topics", topics)
        put("discussions", discussions)
        put("transcript", transcript)
        put("minutesDraft", minutesDraft)
        put("minutesApproved", minutesApproved)
        put("audioFileName", audioFileName)
        put("consentConfirmed", consentConfirmed)
        put("createdAtMillis", createdAtMillis)
        put("updatedAtMillis", updatedAtMillis)
    }.toString()

    fun parseMeeting(id: String, json: String): Meeting = JSONObject(json).let { o ->
        Meeting(
            id = id,
            userId = o.optString("userId", "local"),
            title = o.optString("title"),
            dateJalali = o.optString("dateJalali"),
            timeText = o.optString("timeText"),
            location = o.optString("location"),
            chairName = o.optString("chairName"),
            secretaryName = o.optString("secretaryName"),
            attendees = o.strList("attendees"),
            absentees = o.strList("absentees"),
            agenda = o.optString("agenda"),
            topics = o.optString("topics"),
            discussions = o.optString("discussions"),
            transcript = o.optString("transcript"),
            minutesDraft = o.optString("minutesDraft"),
            minutesApproved = o.optBoolean("minutesApproved", false),
            audioFileName = o.optString("audioFileName"),
            consentConfirmed = o.optBoolean("consentConfirmed", false),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
            updatedAtMillis = o.optLong("updatedAtMillis", 0L),
        )
    }

    fun Decision.toJson(): String = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("meetingId", meetingId)
        put("meetingTitle", meetingTitle)
        put("text", text)
        put("ownerName", ownerName)
        put("unitId", unitId)
        put("unitName", unitName)
        put("deadlineJalali", deadlineJalali)
        put("progressPercent", progressPercent)
        put("status", status)
        put("resultReport", resultReport)
        put("createdAtMillis", createdAtMillis)
        put("updatedAtMillis", updatedAtMillis)
    }.toString()

    fun parseDecision(id: String, json: String): Decision = JSONObject(json).let { o ->
        Decision(
            id = id,
            userId = o.optString("userId", "local"),
            meetingId = o.optString("meetingId"),
            meetingTitle = o.optString("meetingTitle"),
            text = o.optString("text"),
            ownerName = o.optString("ownerName"),
            unitId = o.optString("unitId"),
            unitName = o.optString("unitName"),
            deadlineJalali = o.optString("deadlineJalali"),
            progressPercent = o.optLong("progressPercent", 0L),
            status = o.optString("status", DecisionStatus.NOT_STARTED.name),
            resultReport = o.optString("resultReport"),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
            updatedAtMillis = o.optLong("updatedAtMillis", 0L),
        )
    }

    fun CalendarEvent.toJson(): String = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("title", title)
        put("dateJalali", dateJalali)
        put("timeText", timeText)
        put("eventType", eventType)
        put("unitId", unitId)
        put("unitName", unitName)
        put("ownerName", ownerName)
        put("notes", notes)
        put("createdAtMillis", createdAtMillis)
        put("updatedAtMillis", updatedAtMillis)
    }.toString()

    fun parseEvent(id: String, json: String): CalendarEvent = JSONObject(json).let { o ->
        CalendarEvent(
            id = id,
            userId = o.optString("userId", "local"),
            title = o.optString("title"),
            dateJalali = o.optString("dateJalali"),
            timeText = o.optString("timeText"),
            eventType = o.optString("eventType", CalendarEventType.TASK.name),
            unitId = o.optString("unitId"),
            unitName = o.optString("unitName"),
            ownerName = o.optString("ownerName"),
            notes = o.optString("notes"),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
            updatedAtMillis = o.optLong("updatedAtMillis", 0L),
        )
    }

    fun AppNotification.toJson(): String = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("title", title)
        put("message", message)
        put("category", category)
        put("relatedId", relatedId)
        put("read", read)
        put("dateJalali", dateJalali)
        put("createdAtMillis", createdAtMillis)
        put("updatedAtMillis", updatedAtMillis)
    }.toString()

    fun parseNotification(id: String, json: String): AppNotification = JSONObject(json).let { o ->
        AppNotification(
            id = id,
            userId = o.optString("userId", "local"),
            title = o.optString("title"),
            message = o.optString("message"),
            category = o.optString("category", NotificationCategory.SYSTEM.name),
            relatedId = o.optString("relatedId"),
            read = o.optBoolean("read", false),
            dateJalali = o.optString("dateJalali"),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
            updatedAtMillis = o.optLong("updatedAtMillis", 0L),
        )
    }

    fun ActivityLog.toJson(): String = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("action", action)
        put("entityType", entityType)
        put("entityTitle", entityTitle)
        put("actorName", actorName)
        put("details", details)
        put("dateJalali", dateJalali)
        put("createdAtMillis", createdAtMillis)
    }.toString()

    fun parseActivityLog(id: String, json: String): ActivityLog = JSONObject(json).let { o ->
        ActivityLog(
            id = id,
            userId = o.optString("userId", "local"),
            action = o.optString("action"),
            entityType = o.optString("entityType"),
            entityTitle = o.optString("entityTitle"),
            actorName = o.optString("actorName"),
            details = o.optString("details"),
            dateJalali = o.optString("dateJalali"),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
        )
    }

    fun WorkspaceSettings.toJson(): String = JSONObject().apply {
        put("id", id)
        put("userId", userId)
        put("organizationTitle", organizationTitle)
        put("indicatorPrefix", indicatorPrefix)
        put("indicatorYear", indicatorYear)
        put("indicatorCounter", indicatorCounter)
        put("seeded", seeded)
        put("notificationsEnabled", notificationsEnabled)
        put("darkTheme", darkTheme)
        put("dashboardHiddenCards", dashboardHiddenCards.toJsonArray())
        put("createdAtMillis", createdAtMillis)
        put("updatedAtMillis", updatedAtMillis)
    }.toString()

    fun parseSettings(id: String, json: String): WorkspaceSettings = JSONObject(json).let { o ->
        WorkspaceSettings(
            id = id,
            userId = o.optString("userId", "local"),
            organizationTitle = o.optString("organizationTitle", "معاونت سازمانی همراه‌کار"),
            indicatorPrefix = o.optString("indicatorPrefix", "م/ح"),
            indicatorYear = o.optString("indicatorYear", "1405"),
            indicatorCounter = o.optLong("indicatorCounter", 1000L),
            seeded = o.optBoolean("seeded", false),
            notificationsEnabled = o.optBoolean("notificationsEnabled", true),
            darkTheme = o.optBoolean("darkTheme", false),
            dashboardHiddenCards = o.strList("dashboardHiddenCards"),
            createdAtMillis = o.optLong("createdAtMillis", 0L),
            updatedAtMillis = o.optLong("updatedAtMillis", 0L),
        )
    }
}
