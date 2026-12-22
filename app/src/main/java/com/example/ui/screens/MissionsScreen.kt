package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.JalaliDateUtils
import com.example.core.toPersianDigits
import com.example.data.Decision
import com.example.data.Employee
import com.example.data.Letter
import com.example.data.Mission
import com.example.data.MissionStatus
import com.example.data.OrgLevel
import com.example.data.OrgUnit
import com.example.data.PriorityLevel
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PersianDropdownSelector
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.GoldMatte

@Composable
fun MissionsScreen(
    missions: List<Mission>,
    units: List<OrgUnit>,
    employees: List<Employee>,
    letters: List<Letter>,
    decisions: List<Decision>,
    onSaveMission: (Mission, Boolean) -> Unit,
    onDeleteMission: (Mission) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf("همه") }
    var editingMission by remember { mutableStateOf<Pair<Mission, Boolean>?>(null) }
    var viewingMission by remember { mutableStateOf<Mission?>(null) }
    var deletingMission by remember { mutableStateOf<Mission?>(null) }

    val directorates = remember(units) {
        units.filter { it.level == OrgLevel.DIRECTORATE.name || it.level == OrgLevel.OFFICE.name }
    }

    val filteredMissions = remember(missions, searchQuery, selectedStatusFilter) {
        missions.filter { m ->
            val matchQuery = searchQuery.isBlank() ||
                m.title.contains(searchQuery, ignoreCase = true) ||
                m.code.contains(searchQuery, ignoreCase = true) ||
                m.ownerName.contains(searchQuery, ignoreCase = true) ||
                m.manualLocation.contains(searchQuery, ignoreCase = true)
            val matchStatus = when (selectedStatusFilter) {
                "همه" -> true
                "معوق" -> m.status != MissionStatus.COMPLETED.name &&
                    m.status != MissionStatus.CANCELLED.name &&
                    (JalaliDateUtils.daysUntil(m.endDateJalali) ?: 1) < 0
                else -> MissionStatus.safeParse(m.status).labelFa == selectedStatusFilter
            }
            matchQuery && matchStatus
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    val today = JalaliDateUtils.today()
                    val end = JalaliDateUtils.addDays(today, 7)
                    editingMission = Mission(
                        startDateJalali = today.toIsoKey(),
                        endDateJalali = end.toIsoKey(),
                        status = MissionStatus.INITIAL.name,
                        priority = PriorityLevel.NORMAL.name,
                    ) to true
                },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("مأموریت جدید") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("new_mission_fab"),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("جست‌وجوی عنوان، شناسه، مسئول یا محل...") },
                leadingIcon = { Icon(Icons.Rounded.Search, "جست‌وجو") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val filterOptions = listOf("همه", "معوق") + MissionStatus.entries.map { it.labelFa }
                items(filterOptions) { status ->
                    FilterChip(
                        selected = selectedStatusFilter == status,
                        onClick = { selectedStatusFilter = status },
                        label = { Text(status, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (filteredMissions.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.RocketLaunch,
                    title = "مأموریتی ثبت نشده است",
                    subtitle = "مأموریت‌های سازمانی با محل دستی (بدون ردیابی GPS)، پیشرفت و گزارش مرحله‌ای را اینجا مدیریت کنید.",
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp),
                ) {
                    items(filteredMissions, key = { it.id }) { m ->
                        val status = MissionStatus.safeParse(m.status)
                        val priority = PriorityLevel.safeParse(m.priority)
                        val isOverdue = m.status != MissionStatus.COMPLETED.name &&
                            m.status != MissionStatus.CANCELLED.name &&
                            (JalaliDateUtils.daysUntil(m.endDateJalali) ?: 1) < 0

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewingMission = m },
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = m.code.toPersianDigits(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (isOverdue) StatusPill("معوق", StatusTone.DANGER)
                                        StatusPill(
                                            label = priority.labelFa,
                                            tone = when (priority) {
                                                PriorityLevel.URGENT -> StatusTone.DANGER
                                                PriorityLevel.IMPORTANT -> StatusTone.GOLD
                                                PriorityLevel.NORMAL -> StatusTone.NEUTRAL
                                            },
                                        )
                                        StatusPill(
                                            label = status.labelFa,
                                            tone = when (status) {
                                                MissionStatus.COMPLETED -> StatusTone.SUCCESS
                                                MissionStatus.IN_PROGRESS, MissionStatus.APPROVED -> StatusTone.INFO
                                                MissionStatus.PAUSED, MissionStatus.PENDING_APPROVAL -> StatusTone.WARNING
                                                MissionStatus.CANCELLED -> StatusTone.DANGER
                                                MissionStatus.INITIAL -> StatusTone.NEUTRAL
                                            },
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = m.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (m.ownerName.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Person, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(Modifier.width(4.dp))
                                            Text(m.ownerName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    if (m.manualLocation.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.LocationOn, null, modifier = Modifier.size(14.dp), tint = GoldMatte)
                                            Spacer(Modifier.width(4.dp))
                                            Text(m.manualLocation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    LinearProgressIndicator(
                                        progress = { (m.progressPercent.coerceIn(0L, 100L) / 100f) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "${m.progressPercent.toPersianDigits()}٪",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${m.startDateJalali.toPersianDigits()} تا ${m.endDateJalali.toPersianDigits()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { editingMission = m to false }) {
                                            Icon(Icons.Rounded.Edit, "ویرایش مأموریت", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { deletingMission = m }) {
                                            Icon(Icons.Rounded.DeleteOutline, "حذف مأموریت", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingMission?.let { (mission, isNew) ->
        MissionEditorDialog(
            mission = mission,
            isNew = isNew,
            directorates = directorates,
            employees = employees,
            letters = letters,
            decisions = decisions,
            onSave = {
                onSaveMission(it, isNew)
                editingMission = null
            },
            onDismiss = { editingMission = null },
        )
    }

    viewingMission?.let { m ->
        val fresh = missions.firstOrNull { it.id == m.id } ?: m
        MissionDetailDialog(
            mission = fresh,
            onAddReport = { reportText ->
                val stamped = "${JalaliDateUtils.today().toSlashFormat()} • $reportText"
                onSaveMission(fresh.copy(reports = fresh.reports + stamped), false)
            },
            onEdit = {
                viewingMission = null
                editingMission = fresh to false
            },
            onDismiss = { viewingMission = null },
        )
    }

    deletingMission?.let { m ->
        ConfirmDeleteDialog(
            title = "حذف مأموریت",
            message = "آیا از حذف مأموریت «${m.title}» اطمینان دارید؟",
            onConfirm = {
                onDeleteMission(m)
                deletingMission = null
            },
            onDismiss = { deletingMission = null },
        )
    }
}

@Composable
private fun MissionEditorDialog(
    mission: Mission,
    isNew: Boolean,
    directorates: List<OrgUnit>,
    employees: List<Employee>,
    letters: List<Letter>,
    decisions: List<Decision>,
    onSave: (Mission) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(mission.title) }
    var objectives by remember { mutableStateOf(mission.objectives) }
    var selectedUnitName by remember { mutableStateOf(mission.unitName.ifBlank { directorates.firstOrNull()?.name.orEmpty() }) }
    var ownerName by remember { mutableStateOf(mission.ownerName.ifBlank { employees.firstOrNull()?.fullName.orEmpty() }) }
    var teamText by remember { mutableStateOf(mission.memberNames.joinToString("، ")) }
    var startDate by remember { mutableStateOf(mission.startDateJalali) }
    var endDate by remember { mutableStateOf(mission.endDateJalali) }
    var manualLocation by remember { mutableStateOf(mission.manualLocation) }
    var priority by remember { mutableStateOf(PriorityLevel.safeParse(mission.priority)) }
    var status by remember { mutableStateOf(MissionStatus.safeParse(mission.status)) }
    var progress by remember { mutableFloatStateOf(mission.progressPercent.toFloat()) }
    var resultSummary by remember { mutableStateOf(mission.resultSummary) }
    var linkedLetter by remember { mutableStateOf(mission.linkedLetterNumber) }
    var linkedDecision by remember { mutableStateOf(mission.linkedDecisionTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "ثبت مأموریت سازمانی" else "ویرایش مأموریت") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان مأموریت *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = objectives, onValueChange = { objectives = it }, label = { Text("شرح و اهداف") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                if (directorates.isNotEmpty()) {
                    PersianDropdownSelector(
                        label = "مدیریت درخواست‌کننده",
                        selectedText = selectedUnitName,
                        options = directorates.map { it.name },
                        onOptionSelected = { selectedUnitName = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (employees.isNotEmpty()) {
                    PersianDropdownSelector(
                        label = "مسئول مأموریت",
                        selectedText = ownerName,
                        options = employees.map { it.fullName },
                        onOptionSelected = { ownerName = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(value = teamText, onValueChange = { teamText = it }, label = { Text("اعضای تیم (با ویرگول جدا کنید)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = manualLocation, onValueChange = { manualLocation = it }, label = { Text("محل مأموریت (ثبت دستی — بدون GPS)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("شروع (شمسی)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("پایان (شمسی)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                PersianDropdownSelector(
                    label = "اولویت",
                    selectedText = priority.labelFa,
                    options = PriorityLevel.entries.map { it.labelFa },
                    onOptionSelected = { lbl -> priority = PriorityLevel.entries.first { it.labelFa == lbl } },
                    modifier = Modifier.fillMaxWidth(),
                )
                PersianDropdownSelector(
                    label = "وضعیت",
                    selectedText = status.labelFa,
                    options = MissionStatus.entries.map { it.labelFa },
                    onOptionSelected = { lbl -> status = MissionStatus.entries.first { it.labelFa == lbl } },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("میزان پیشرفت: ${progress.toInt().toPersianDigits()}٪", style = MaterialTheme.typography.bodySmall)
                Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)
                if (letters.isNotEmpty()) {
                    PersianDropdownSelector(
                        label = "اتصال به نامه اداری (اختیاری)",
                        selectedText = linkedLetter.ifBlank { "بدون اتصال" },
                        options = listOf("بدون اتصال") + letters.map { it.indicatorNumber.ifBlank { it.subject.take(28) } },
                        onOptionSelected = { linkedLetter = if (it == "بدون اتصال") "" else it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (decisions.isNotEmpty()) {
                    PersianDropdownSelector(
                        label = "اتصال به مصوبه شورا (اختیاری)",
                        selectedText = linkedDecision.ifBlank { "بدون اتصال" },
                        options = listOf("بدون اتصال") + decisions.map { it.text.take(40) },
                        onOptionSelected = { linkedDecision = if (it == "بدون اتصال") "" else it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(value = resultSummary, onValueChange = { resultSummary = it }, label = { Text("نتیجه نهایی") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val unitId = directorates.firstOrNull { it.name == selectedUnitName }?.id.orEmpty()
                    val members = teamText.split("،", ",").map { it.trim() }.filter { it.isNotBlank() }
                    onSave(
                        mission.copy(
                            title = title,
                            objectives = objectives,
                            unitId = unitId,
                            unitName = selectedUnitName,
                            ownerName = ownerName,
                            memberNames = members,
                            startDateJalali = startDate,
                            endDateJalali = endDate,
                            manualLocation = manualLocation,
                            priority = priority.name,
                            status = status.name,
                            progressPercent = progress.toLong(),
                            resultSummary = resultSummary,
                            linkedLetterNumber = linkedLetter,
                            linkedDecisionTitle = linkedDecision,
                        ),
                    )
                },
                enabled = title.isNotBlank(),
            ) { Text("ذخیره مأموریت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}

@Composable
private fun MissionDetailDialog(
    mission: Mission,
    onAddReport: (String) -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
) {
    var reportDraft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(mission.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("شناسه: ${mission.code.toPersianDigits()} | ${MissionStatus.safeParse(mission.status).labelFa}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                if (mission.objectives.isNotBlank()) {
                    Text(mission.objectives, style = MaterialTheme.typography.bodySmall)
                }
                Text("مسئول: ${mission.ownerName.ifBlank { "—" }} | واحد: ${mission.unitName.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                Text("محل مأموریت (دستی): ${mission.manualLocation.ifBlank { "ثبت‌نشده" }}", style = MaterialTheme.typography.bodySmall)
                if (mission.linkedLetterNumber.isNotBlank() || mission.linkedDecisionTitle.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Link, null, modifier = Modifier.size(16.dp), tint = GoldMatte)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = listOfNotNull(
                                mission.linkedLetterNumber.takeIf { it.isNotBlank() }?.let { "نامه: $it" },
                                mission.linkedDecisionTitle.takeIf { it.isNotBlank() }?.let { "مصوبه: $it" },
                            ).joinToString(" | "),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                Text("گزارش‌های مرحله‌ای (${mission.reports.size.toPersianDigits()})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                mission.reports.forEach { rep ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(rep, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
                    }
                }
                OutlinedTextField(
                    value = reportDraft,
                    onValueChange = { reportDraft = it },
                    label = { Text("افزودن گزارش مرحله‌ای جدید") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = {
                        if (reportDraft.isNotBlank()) {
                            onAddReport(reportDraft.trim())
                            reportDraft = ""
                        }
                    },
                    enabled = reportDraft.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.NoteAdd, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ثبت گزارش پیشرفت")
                }
                if (mission.history.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("تاریخچه تغییرات", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    mission.history.takeLast(6).reversed().forEach { h ->
                        Text("• $h", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onEdit) { Text("ویرایش کامل") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
    )
}
