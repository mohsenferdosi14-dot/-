package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.ForwardToInbox
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.JalaliDateUtils
import com.example.core.toPersianDigits
import com.example.data.ActivityLog
import com.example.data.AppNotification
import com.example.data.Decision
import com.example.data.DecisionStatus
import com.example.data.Employee
import com.example.data.Letter
import com.example.data.LetterType
import com.example.data.Mission
import com.example.data.MissionStatus
import com.example.data.OrgLevel
import com.example.data.OrgUnit
import com.example.data.Referral
import com.example.data.ReferralStatus
import com.example.data.WorkspaceSettings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExecutiveStatCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.components.SyncStatusBadge
import com.example.ui.theme.ForestDark
import com.example.ui.theme.ForestDeepest
import com.example.ui.theme.GoldMatte
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

enum class DashboardCardKey(val labelFa: String) {
    EMPLOYEES("تعداد نیروها"),
    DIRECTORATES("مدیریت‌ها و واحدها"),
    ACTIVE_MISSIONS("مأموریت‌های فعال"),
    DONE_MISSIONS("مأموریت‌های انجام‌شده"),
    OVERDUE_MISSIONS("مأموریت‌های معوق"),
    INCOMING_LETTERS("نامه‌های وارده"),
    OUTGOING_LETTERS("نامه‌های صادره"),
    PENDING_REFERRALS("ارجاعات در انتظار اقدام"),
    DECISIONS("مصوبات در حال پیگیری"),
}

@Composable
fun DashboardScreen(
    userDisplayName: String,
    isOnline: Boolean,
    seedingInProgress: Boolean,
    units: List<OrgUnit>,
    employees: List<Employee>,
    missions: List<Mission>,
    letters: List<Letter>,
    referrals: List<Referral>,
    decisions: List<Decision>,
    notifications: List<AppNotification>,
    activityLogs: List<ActivityLog>,
    settings: WorkspaceSettings,
    showAccountSetupReminder: Boolean = false,
    onSetupAccountClick: () -> Unit = {},
    onSaveHiddenCards: (List<String>) -> Unit,
    onNavigateToOrg: () -> Unit,
    onNavigateToMissions: () -> Unit,
    onNavigateToCorrespondence: () -> Unit,
    onNavigateToMeetings: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToActivityLogs: () -> Unit,
    onSeedRetry: () -> Unit,
) {
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var chartRange by remember { mutableStateOf("همه") }

    val directorates = remember(units) {
        units.filter { it.level == OrgLevel.DIRECTORATE.name && it.active }
    }
    val activeUnitsCount = remember(units) { units.count { it.active } }
    val activeEmployeesCount = remember(employees) { employees.count { it.active } }
    val activeMissionsCount = remember(missions) {
        missions.count {
            it.status in listOf(
                MissionStatus.INITIAL.name,
                MissionStatus.PENDING_APPROVAL.name,
                MissionStatus.APPROVED.name,
                MissionStatus.IN_PROGRESS.name,
            )
        }
    }
    val doneMissionsCount = remember(missions) { missions.count { it.status == MissionStatus.COMPLETED.name } }
    val overdueMissionsCount = remember(missions) {
        missions.count {
            it.status != MissionStatus.COMPLETED.name &&
                it.status != MissionStatus.CANCELLED.name &&
                (JalaliDateUtils.daysUntil(it.endDateJalali) ?: 1) < 0
        }
    }
    val incomingLettersCount = remember(letters) { letters.count { it.letterType == LetterType.INCOMING.name } }
    val outgoingLettersCount = remember(letters) { letters.count { it.letterType == LetterType.OUTGOING.name } }
    val pendingReferralsCount = remember(referrals) {
        referrals.count { it.status == ReferralStatus.PENDING.name || it.status == ReferralStatus.OVERDUE.name }
    }
    val activeDecisionsCount = remember(decisions) {
        decisions.count { it.status == DecisionStatus.IN_PROGRESS.name || it.status == DecisionStatus.OVERDUE.name || it.status == DecisionStatus.NOT_STARTED.name }
    }
    val unreadCount = remember(notifications) { notifications.count { !it.read } }
    val hiddenSet = remember(settings.dashboardHiddenCards) { settings.dashboardHiddenCards.toSet() }

    val visibleCards = remember(
        hiddenSet, activeEmployeesCount, directorates.size, activeUnitsCount,
        activeMissionsCount, doneMissionsCount, overdueMissionsCount,
        incomingLettersCount, outgoingLettersCount, pendingReferralsCount, activeDecisionsCount,
    ) {
        listOf(
            Triple(DashboardCardKey.EMPLOYEES, activeEmployeesCount.toString(), Icons.Rounded.Groups) to Triple(ForestDark, "پروفایل یکتا", onNavigateToOrg),
            Triple(DashboardCardKey.DIRECTORATES, directorates.size.toString(), Icons.Rounded.AccountTree) to Triple(GoldMatte, "${activeUnitsCount.toPersianDigits()} واحد کل", onNavigateToOrg),
            Triple(DashboardCardKey.ACTIVE_MISSIONS, activeMissionsCount.toString(), Icons.Rounded.RocketLaunch) to Triple(StatusInfo, "در حال پیگیری", onNavigateToMissions),
            Triple(DashboardCardKey.DONE_MISSIONS, doneMissionsCount.toString(), Icons.Rounded.CheckCircle) to Triple(StatusSuccess, "تکمیل‌شده", onNavigateToMissions),
            Triple(DashboardCardKey.OVERDUE_MISSIONS, overdueMissionsCount.toString(), Icons.Rounded.WarningAmber) to Triple(StatusDanger, "نیازمند توجه", onNavigateToMissions),
            Triple(DashboardCardKey.INCOMING_LETTERS, incomingLettersCount.toString(), Icons.Rounded.Mail) to Triple(ForestDark, "دبیرخانه", onNavigateToCorrespondence),
            Triple(DashboardCardKey.OUTGOING_LETTERS, outgoingLettersCount.toString(), Icons.Rounded.Description) to Triple(GoldMatte, "اندیکاتور", onNavigateToCorrespondence),
            Triple(DashboardCardKey.PENDING_REFERRALS, pendingReferralsCount.toString(), Icons.Rounded.ForwardToInbox) to Triple(StatusWarning, "در انتظار اقدام", onNavigateToCorrespondence),
            Triple(DashboardCardKey.DECISIONS, activeDecisionsCount.toString(), Icons.Rounded.Gavel) to Triple(StatusInfo, "شورای داخلی", onNavigateToMeetings),
        ).filter { it.first.first.name !in hiddenSet }
    }

    // Upcoming deadlines across missions, letters, and decisions
    val upcomingItems = remember(missions, letters, decisions) {
        val list = mutableListOf<UpcomingDeadlineItem>()
        missions.filter { it.status != MissionStatus.COMPLETED.name && it.status != MissionStatus.CANCELLED.name && it.endDateJalali.isNotBlank() }
            .forEach { m ->
                val days = JalaliDateUtils.daysUntil(m.endDateJalali) ?: 99
                if (days <= 14) list.add(UpcomingDeadlineItem("مأموریت", m.title, m.endDateJalali, days))
            }
        letters.filter { it.responseDeadlineJalali.isNotBlank() }
            .forEach { l ->
                val days = JalaliDateUtils.daysUntil(l.responseDeadlineJalali) ?: 99
                if (days <= 14) list.add(UpcomingDeadlineItem("نامه", l.subject, l.responseDeadlineJalali, days))
            }
        decisions.filter { it.status != DecisionStatus.COMPLETED.name && it.status != DecisionStatus.CANCELLED.name && it.deadlineJalali.isNotBlank() }
            .forEach { d ->
                val days = JalaliDateUtils.daysUntil(d.deadlineJalali) ?: 99
                if (days <= 14) list.add(UpcomingDeadlineItem("مصوبه", d.text, d.deadlineJalali, days))
            }
        list.sortedBy { it.daysLeft }.take(5)
    }

    // Directorate performance chart data
    val performanceData = remember(directorates, missions, decisions, chartRange) {
        val currentYear = JalaliDateUtils.today().year.toString()
        val currentMonthPrefix = "%04d-%02d".format(JalaliDateUtils.today().year, JalaliDateUtils.today().month)
        val filteredMissions = when (chartRange) {
            "ماه جاری" -> missions.filter { it.startDateJalali.replace("/", "-").startsWith(currentMonthPrefix) }
            "سال جاری" -> missions.filter { it.startDateJalali.startsWith(currentYear) }
            else -> missions
        }
        directorates.take(6).map { dir ->
            val dirMissions = filteredMissions.filter { it.unitId == dir.id }
            val avgProgress = if (dirMissions.isNotEmpty()) {
                dirMissions.map { it.progressPercent.toFloat() }.average().toFloat()
            } else {
                val dirDecs = decisions.filter { it.unitId == dir.id }
                if (dirDecs.isNotEmpty()) dirDecs.map { it.progressPercent.toFloat() }.average().toFloat() else 0f
            }
            dir.name.removePrefix("مدیریت ").take(18) to avgProgress
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Executive Hero Header
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = ForestDark),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner_1797932704533),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        ForestDeepest.copy(alpha = 0.88f),
                                        ForestDark.copy(alpha = 0.60f),
                                        ForestDeepest.copy(alpha = 0.35f),
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SyncStatusBadge(isOnline = isOnline)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { showCustomizeDialog = true },
                                    modifier = Modifier.testTag("customize_dashboard_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "شخصی‌سازی داشبورد",
                                        tint = GoldSoft,
                                    )
                                }
                                IconButton(
                                    onClick = onNavigateToNotifications,
                                    modifier = Modifier.testTag("notifications_bell_button"),
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadCount > 0) {
                                                Badge(containerColor = GoldMatte, contentColor = ForestDeepest) {
                                                    Text(unreadCount.toPersianDigits())
                                                }
                                            }
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Notifications,
                                            contentDescription = "اعلان‌ها",
                                            tint = PureWhite,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "سلام، ${userDisplayName.ifBlank { "مدیر محترم" }}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = settings.organizationTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = GoldSoft,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Event,
                                contentDescription = null,
                                tint = PureWhite.copy(alpha = 0.8f),
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = JalaliDateUtils.todayWithWeekday(),
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.86f),
                            )
                        }
                    }
                }
            }
        }

        if (showAccountSetupReminder) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GoldSoft.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, GoldMatte),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onSetupAccountClick)
                        .testTag("dashboard_setup_account_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PendingActions,
                            contentDescription = null,
                            tint = ForestDark,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تعیین نام کاربری و رمز عبور",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "از ورود بعدی الزامی می‌شود؛ برای فعال‌سازی قفل امن هم‌اکنون ضربه بزنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill("تنظیم", StatusTone.GOLD)
                    }
                }
            }
        }

        if (seedingInProgress) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "در حال بارگذاری ساختار اولیه ۱۱ مدیریت و ۱۵ پرونده نیرو...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        // Quick Actions strip
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                item {
                    QuickActionPill("مأموریت جدید", Icons.Rounded.RocketLaunch, onNavigateToMissions)
                }
                item {
                    QuickActionPill("نامه‌خوان هوشمند", Icons.Rounded.AutoAwesome, onNavigateToCorrespondence, goldAccent = true)
                }
                item {
                    QuickActionPill("جلسه شورا", Icons.Rounded.Gavel, onNavigateToMeetings)
                }
                item {
                    QuickActionPill("ساختار سازمانی", Icons.Rounded.AccountTree, onNavigateToOrg)
                }
                item {
                    QuickActionPill("تقویم شمسی", Icons.Rounded.Schedule, onNavigateToCalendar)
                }
                item {
                    QuickActionPill("گزارش عملکرد", Icons.Rounded.AssignmentTurnedIn, onNavigateToReports)
                }
            }
        }

        // KPI Grid
        item {
            SectionHeader(
                title = "نمای کلی معاونت",
                actionLabel = "شخصی‌سازی",
                onActionClick = { showCustomizeDialog = true },
            )
        }

        if (visibleCards.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Tune,
                    title = "کارتی انتخاب نشده است",
                    subtitle = "برای نمایش آمارهای کلیدی از دکمه شخصی‌سازی استفاده کنید.",
                    actionLabel = "انتخاب کارت‌ها",
                    onActionClick = { showCustomizeDialog = true },
                )
            }
        } else {
            val rows = visibleCards.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { (left, right) ->
                        val (key, value, icon) = left
                        val (accent, sub, nav) = right
                        ExecutiveStatCard(
                            title = key.labelFa,
                            value = value,
                            icon = icon,
                            accentColor = accent,
                            subtitle = sub,
                            onClick = nav,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Initial seed fallback if workspace still has 0 units
        if (!seedingInProgress && units.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountTree,
                    title = "ساختار اولیه بارگذاری نشده است",
                    subtitle = "با یک کلیک ۱۱ مدیریت، ۱۵ پرونده نیروی یکتا و ۴۴ زیرواحد پیشنهادی را ایجاد کنید.",
                    actionLabel = "بارگذاری ساختار معاونت",
                    onActionClick = onSeedRetry,
                )
            }
        }

        // Directorate Performance Bar Chart
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "نمودار عملکرد مدیریت‌ها",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        TextButton(onClick = onNavigateToReports) {
                            Text("گزارش کامل")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("همه", "ماه جاری", "سال جاری").forEach { range ->
                            FilterChip(
                                selected = chartRange == range,
                                onClick = { chartRange = range },
                                label = { Text(range, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (performanceData.isEmpty()) {
                        Text(
                            text = "پس از ثبت مأموریت‌ها و مصوبات، نمودار عملکرد به‌صورت زنده محاسبه می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val barColor = MaterialTheme.colorScheme.primary
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        val accentColor = GoldMatte
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            performanceData.forEachIndexed { idx, (label, percent) ->
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "${percent.toInt().toPersianDigits()}٪",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = barColor,
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp),
                                    ) {
                                        drawRoundRect(
                                            color = trackColor,
                                            topLeft = Offset.Zero,
                                            size = size,
                                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                        )
                                        val fillWidth = (size.width * (percent.coerceIn(0f, 100f) / 100f))
                                        if (fillWidth > 0f) {
                                            drawRoundRect(
                                                color = if (idx % 2 == 0) barColor else accentColor,
                                                topLeft = Offset.Zero,
                                                size = Size(fillWidth, size.height),
                                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Deadlines
        item {
            SectionHeader(
                title = "موعدهای نزدیک و معوق",
                actionLabel = "تقویم شمسی",
                onActionClick = onNavigateToCalendar,
            )
        }
        if (upcomingItems.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.PendingActions,
                    title = "موعد فوری در ۱۴ روز آینده ثبت نشده",
                    subtitle = "مأموریت‌ها، نامه‌ها و مصوبات دارای مهلت پاسخ در این بخش نمایش داده می‌شوند.",
                )
            }
        } else {
            items(upcomingItems) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${item.kind} • ${item.dateJalali.toPersianDigits()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            label = JalaliDateUtils.formatRelativeDeadline(item.dateJalali),
                            tone = when {
                                item.daysLeft < 0 -> StatusTone.DANGER
                                item.daysLeft <= 2 -> StatusTone.WARNING
                                else -> StatusTone.INFO
                            },
                        )
                    }
                }
            }
        }

        // Recent Activity Logs
        item {
            SectionHeader(
                title = "فعالیت‌های اخیر سامانه",
                actionLabel = "مشاهده تاریخچه",
                onActionClick = onNavigateToActivityLogs,
            )
        }
        if (activityLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.History,
                    title = "فعالیتی ثبت نشده است",
                    subtitle = "تمام عملیات ثبت، ویرایش، ارجاع و تأیید به‌صورت خودکار در تاریخچه امن ثبت می‌شوند.",
                )
            }
        } else {
            items(activityLogs.take(5)) { log ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${log.action} • ${log.entityTitle}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${log.entityType} | ${log.dateJalali.toPersianDigits()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCustomizeDialog) {
        var draftHidden by remember { mutableStateOf(settings.dashboardHiddenCards.toSet()) }
        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text("شخصی‌سازی کارت‌های داشبورد") },
            text = {
                Column {
                    DashboardCardKey.entries.forEach { key ->
                        val checked = key.name !in draftHidden
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    draftHidden = if (checked) draftHidden + key.name else draftHidden - key.name
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    draftHidden = if (isChecked) draftHidden - key.name else draftHidden + key.name
                                },
                            )
                            Text(key.labelFa, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveHiddenCards(draftHidden.toList())
                        showCustomizeDialog = false
                    },
                ) {
                    Text("ذخیره چیدمان")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomizeDialog = false }) {
                    Text("انصراف")
                }
            },
        )
    }
}

private data class UpcomingDeadlineItem(
    val kind: String,
    val title: String,
    val dateJalali: String,
    val daysLeft: Int,
)

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    goldAccent: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (goldAccent) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (goldAccent) GoldMatte.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (goldAccent) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
