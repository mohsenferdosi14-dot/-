package com.example.data

enum class OrgLevel(val labelFa: String) {
    ORGANIZATION("سطح کل سامانه"),
    DEPUTY("معاونت"),
    DIRECTORATE("مدیریت"),
    UNIT("واحد"),
    SUBUNIT("زیرمجموعه"),
    OFFICE("دفتر مستقیم");

    companion object {
        fun safeParse(raw: String): OrgLevel =
            entries.firstOrNull { it.name == raw } ?: UNIT
    }
}

enum class AccessRole(val labelFa: String) {
    SUPER_ADMIN("مدیر کل سامانه"),
    DEPUTY_HEAD("مسئول معاونت"),
    DIRECTOR("مدیر مدیریت"),
    UNIT_HEAD("مسئول واحد"),
    SPECIALIST("کارشناس"),
    SECRETARIAT("مسئول دبیرخانه"),
    VIEWER("کاربر مشاهده‌گر");

    companion object {
        fun safeParse(raw: String): AccessRole =
            entries.firstOrNull { it.name == raw } ?: SPECIALIST
    }
}

enum class AssignmentRole(val labelFa: String) {
    DIRECTOR("مدیر / مسئول"),
    HEAD("مسئول دفتر / واحد"),
    STAFF("نیرو / کارشناس"),
    DRIVER("راننده مسئول معاونت");

    companion object {
        fun safeParse(raw: String): AssignmentRole =
            entries.firstOrNull { it.name == raw } ?: STAFF
    }
}

enum class PriorityLevel(val labelFa: String) {
    NORMAL("عادی"),
    IMPORTANT("مهم"),
    URGENT("فوری");

    companion object {
        fun safeParse(raw: String): PriorityLevel =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class MissionStatus(val labelFa: String) {
    INITIAL("ثبت اولیه"),
    PENDING_APPROVAL("در انتظار تأیید"),
    APPROVED("تأییدشده"),
    IN_PROGRESS("در حال اجرا"),
    PAUSED("متوقف‌شده"),
    COMPLETED("انجام‌شده"),
    CANCELLED("لغوشده");

    companion object {
        fun safeParse(raw: String): MissionStatus =
            entries.firstOrNull { it.name == raw } ?: INITIAL
    }
}

enum class LetterType(val labelFa: String) {
    INCOMING("نامه وارده"),
    OUTGOING("نامه صادره"),
    INTERNAL("نامه داخلی"),
    CONFIDENTIAL("نامه محرمانه"),
    URGENT("نامه فوری"),
    REPLY("پاسخ نامه"),
    CIRCULAR("بخشنامه"),
    DIRECTIVE("دستورالعمل"),
    DRAFT("پیش‌نویس");

    companion object {
        fun safeParse(raw: String): LetterType =
            entries.firstOrNull { it.name == raw } ?: INCOMING
    }
}

enum class ConfidentialityLevel(val labelFa: String) {
    NORMAL("عادی"),
    RESTRICTED("محدود"),
    CONFIDENTIAL("محرمانه");

    companion object {
        fun safeParse(raw: String): ConfidentialityLevel =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class LetterStatus(val labelFa: String) {
    DRAFT("پیش‌نویس"),
    REGISTERED("ثبت‌شده در اندیکاتور"),
    REFERRED("ارجاع‌شده"),
    IN_ACTION("در حال اقدام"),
    ANSWERED("پاسخ‌داده‌شده"),
    ARCHIVED("بایگانی‌شده");

    companion object {
        fun safeParse(raw: String): LetterStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class ReferralMode(val labelFa: String) {
    SEQUENTIAL("ارجاع متوالی"),
    PARALLEL("ارجاع موازی");

    companion object {
        fun safeParse(raw: String): ReferralMode =
            entries.firstOrNull { it.name == raw } ?: SEQUENTIAL
    }
}

enum class ReferralStatus(val labelFa: String) {
    PENDING("در انتظار اقدام"),
    IN_PROGRESS("در حال بررسی"),
    COMPLETED("اقدام‌شده"),
    OVERDUE("معوق");

    companion object {
        fun safeParse(raw: String): ReferralStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class DecisionStatus(val labelFa: String) {
    NOT_STARTED("انجام‌نشده"),
    IN_PROGRESS("در حال اجرا"),
    COMPLETED("انجام‌شده"),
    OVERDUE("معوق"),
    CANCELLED("لغوشده");

    companion object {
        fun safeParse(raw: String): DecisionStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_STARTED
    }
}

enum class CalendarEventType(val labelFa: String) {
    TASK("وظیفه"),
    FOLLOW_UP("پیگیری"),
    REMINDER("یادآوری"),
    EVENT("رویداد سازمانی");

    companion object {
        fun safeParse(raw: String): CalendarEventType =
            entries.firstOrNull { it.name == raw } ?: TASK
    }
}

enum class NotificationCategory(val labelFa: String) {
    MISSION("مأموریت"),
    LETTER("مکاتبات"),
    REFERRAL("ارجاع"),
    MEETING("جلسه"),
    DECISION("مصوبه"),
    SYSTEM("سامانه");

    companion object {
        fun safeParse(raw: String): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

data class OrgUnit(
    val id: String = "",
    val userId: String = "local",
    val name: String = "",
    val level: String = OrgLevel.DIRECTORATE.name,
    val parentId: String = "",
    val code: String = "",
    val description: String = "",
    val proposed: Boolean = false,
    val active: Boolean = true,
    val orderIndex: Long = 0L,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

data class Employee(
    val id: String = "",
    val userId: String = "local",
    val fullName: String = "",
    val phone: String = "",
    val personnelCode: String = "",
    val directManagerName: String = "",
    val startDateJalali: String = "",
    val accessRole: String = AccessRole.SPECIALIST.name,
    val active: Boolean = true,
    val notes: String = "",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

data class Assignment(
    val id: String = "",
    val userId: String = "local",
    val employeeId: String = "",
    val employeeName: String = "",
    val unitId: String = "",
    val unitName: String = "",
    val title: String = "",
    val assignmentRole: String = AssignmentRole.STAFF.name,
    val primaryRole: Boolean = false,
    val approved: Boolean = true,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

data class Mission(
    val id: String = "",
    val userId: String = "local",
    val code: String = "",
    val title: String = "",
    val objectives: String = "",
    val unitId: String = "",
    val unitName: String = "",
    val ownerName: String = "",
    val memberNames: List<String> = emptyList(),
    val startDateJalali: String = "",
    val endDateJalali: String = "",
    val manualLocation: String = "",
    val priority: String = PriorityLevel.NORMAL.name,
    val status: String = MissionStatus.INITIAL.name,
    val progressPercent: Long = 0L,
    val resultSummary: String = "",
    val linkedLetterNumber: String = "",
    val linkedDecisionTitle: String = "",
    val reports: List<String> = emptyList(),
    val history: List<String> = emptyList(),
    val attachments: List<String> = emptyList(),
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

data class Letter(
    val id: String = "",
    val userId: String = "local",
    val indicatorNumber: String = "",
    val letterNumber: String = "",
    val lockedNumber: Boolean = false,
    val letterType: String = LetterType.INCOMING.name,
    val subject: String = "",
    val summary: String = "",
    val sender: String = "",
    val recipient: String = "",
    val letterDateJalali: String = "",
    val receivedDateJalali: String = "",
    val responseDeadlineJalali: String = "",
    val priority: String = PriorityLevel.NORMAL.name,
    val confidentiality: String = ConfidentialityLevel.NORMAL.name,
    val unitId: String = "",
    val unitName: String = "",
    val assigneeName: String = "",
    val status: String = LetterStatus.DRAFT.name,
    val requiredActions: String = "",
    val relatedReference: String = "",
    val attachmentNames: List<String> = emptyList(),
    val aiExtracted: Boolean = false,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

data class Referral(
    val id: String = "",
    val userId: String = "local",
    val letterId: String = "",
    val letterSubject: String = "",
    val fromUnitName: String = "",
    val toUnitId: String = "",
    val toUnitName: String = "",
    val assigneeName: String = "",
    val referralMode: String = ReferralMode.SEQUENTIAL.name,
    val instruction: String = "",
    val deadlineJalali: String = "",
    val actionResult: String = "",
    val status: String = ReferralStatus.PENDING.name,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

data class Meeting(
    val id: String = "",
    val userId: String = "local",
    val title: String = "",
    val dateJalali: String = "",
    val timeText: String = "",
    val location: String = "",
    val chairName: String = "",
    val secretaryName: String = "",
    val attendees: List<String> = emptyList(),
    val absentees: List<String> = emptyList(),
    val agenda: String = "",
    val topics: String = "",
    val discussions: String = "",
    val transcript: String = "",
    val minutesDraft: String = "",
    val minutesApproved: Boolean = false,
    val audioFileName: String = "",
    val consentConfirmed: Boolean = false,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

data class Decision(
    val id: String = "",
    val userId: String = "local",
    val meetingId: String = "",
    val meetingTitle: String = "",
    val text: String = "",
    val ownerName: String = "",
    val unitId: String = "",
    val unitName: String = "",
    val deadlineJalali: String = "",
    val progressPercent: Long = 0L,
    val status: String = DecisionStatus.NOT_STARTED.name,
    val resultReport: String = "",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

data class CalendarEvent(
    val id: String = "",
    val userId: String = "local",
    val title: String = "",
    val dateJalali: String = "",
    val timeText: String = "",
    val eventType: String = CalendarEventType.TASK.name,
    val unitId: String = "",
    val unitName: String = "",
    val ownerName: String = "",
    val notes: String = "",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

data class AppNotification(
    val id: String = "",
    val userId: String = "local",
    val title: String = "",
    val message: String = "",
    val category: String = NotificationCategory.SYSTEM.name,
    val relatedId: String = "",
    val read: Boolean = false,
    val dateJalali: String = "",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

data class ActivityLog(
    val id: String = "",
    val userId: String = "local",
    val action: String = "",
    val entityType: String = "",
    val entityTitle: String = "",
    val actorName: String = "",
    val details: String = "",
    val dateJalali: String = "",
    val createdAtMillis: Long = 0L,
)

data class WorkspaceSettings(
    val id: String = "workspace",
    val userId: String = "local",
    val organizationTitle: String = "معاونت سازمانی همراه‌کار",
    val indicatorPrefix: String = "م/ح",
    val indicatorYear: String = "1405",
    val indicatorCounter: Long = 1000L,
    val seeded: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val darkTheme: Boolean = false,
    val dashboardHiddenCards: List<String> = emptyList(),
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
)

// AI extraction result models (strictly draft suggestions requiring user confirmation)
data class AiLetterExtraction(
    val letterNumber: String = "",
    val letterDateJalali: String = "",
    val sender: String = "",
    val recipient: String = "",
    val subject: String = "",
    val suggestedType: LetterType = LetterType.INCOMING,
    val suggestedPriority: PriorityLevel = PriorityLevel.NORMAL,
    val summary: String = "",
    val requiredActions: String = "",
    val responseDeadlineJalali: String = "",
    val suggestedUnitName: String = "",
    val relatedHint: String = "",
)

data class AiExtractedDecision(
    val text: String = "",
    val suggestedOwner: String = "",
    val suggestedUnit: String = "",
    val suggestedDeadlineJalali: String = "",
)

data class AiMeetingExtraction(
    val transcript: String = "",
    val topicsSummary: String = "",
    val minutesDraft: String = "",
    val decisions: List<AiExtractedDecision> = emptyList(),
)
