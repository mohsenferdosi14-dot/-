package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.JalaliDate
import com.example.core.JalaliDateUtils
import com.example.core.toPersianDigits
import com.example.data.CalendarEvent
import com.example.data.CalendarEventType
import com.example.data.Decision
import com.example.data.Letter
import com.example.data.Meeting
import com.example.data.Mission
import com.example.data.OrgLevel
import com.example.data.OrgUnit
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PersianDropdownSelector
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.GoldMatte
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess

private data class UnifiedCalendarItem(
    val title: String,
    val dateKey: String,
    val timeText: String,
    val kind: String,
    val unitName: String,
    val color: Color,
    val customEvent: CalendarEvent? = null,
)

@Composable
fun CalendarScreen(
    missions: List<Mission>,
    meetings: List<Meeting>,
    letters: List<Letter>,
    decisions: List<Decision>,
    events: List<CalendarEvent>,
    units: List<OrgUnit>,
    onSaveEvent: (CalendarEvent) -> Unit,
    onDeleteEvent: (CalendarEvent) -> Unit,
) {
    val today = remember { JalaliDateUtils.today() }
    var viewYear by remember { mutableIntStateOf(today.year) }
    var viewMonth by remember { mutableIntStateOf(today.month) }
    var selectedDate by remember { mutableStateOf(today) }
    var viewMode by remember { mutableIntStateOf(0) } // 0: ماهانه, 1: هفتگی, 2: روزانه
    var unitFilter by remember { mutableStateOf("همه مدیریت‌ها") }
    var showAddDialog by remember { mutableStateOf(false) }

    val directorates = remember(units) {
        units.filter { it.level == OrgLevel.DIRECTORATE.name || it.level == OrgLevel.OFFICE.name }
    }

    val allItems = remember(missions, meetings, letters, decisions, events, unitFilter) {
        val list = mutableListOf<UnifiedCalendarItem>()
        missions.forEach { m ->
            JalaliDate.fromSlashOrIso(m.endDateJalali)?.let {
                list.add(UnifiedCalendarItem("موعد مأموریت: ${m.title}", it.toIsoKey(), "", "مأموریت", m.unitName, StatusInfo))
            }
        }
        meetings.forEach { m ->
            JalaliDate.fromSlashOrIso(m.dateJalali)?.let {
                list.add(UnifiedCalendarItem("جلسه: ${m.title}", it.toIsoKey(), m.timeText, "جلسه", "", GoldMatte))
            }
        }
        letters.filter { it.responseDeadlineJalali.isNotBlank() }.forEach { l ->
            JalaliDate.fromSlashOrIso(l.responseDeadlineJalali)?.let {
                list.add(UnifiedCalendarItem("مهلت پاسخ: ${l.subject}", it.toIsoKey(), "", "نامه", l.unitName, StatusDanger))
            }
        }
        decisions.filter { it.deadlineJalali.isNotBlank() }.forEach { d ->
            JalaliDate.fromSlashOrIso(d.deadlineJalali)?.let {
                list.add(UnifiedCalendarItem("مصوبه: ${d.text.take(48)}", it.toIsoKey(), "", "مصوبه", d.unitName, StatusSuccess))
            }
        }
        events.forEach { e ->
            JalaliDate.fromSlashOrIso(e.dateJalali)?.let {
                list.add(UnifiedCalendarItem(e.title, it.toIsoKey(), e.timeText, CalendarEventType.safeParse(e.eventType).labelFa, e.unitName, Color(0xFF134A3A), e))
            }
        }
        if (unitFilter == "همه مدیریت‌ها") list else list.filter { it.unitName == unitFilter || it.unitName.isBlank() }
    }

    val itemsByDate = remember(allItems) { allItems.groupBy { it.dateKey } }

    val visibleItems = remember(allItems, selectedDate, viewMode) {
        when (viewMode) {
            2 -> itemsByDate[selectedDate.toIsoKey()].orEmpty()
            1 -> {
                val weekKeys = (-3..3).map { JalaliDateUtils.addDays(selectedDate, it).toIsoKey() }.toSet()
                allItems.filter { it.dateKey in weekKeys }.sortedBy { it.dateKey }
            }
            else -> itemsByDate[selectedDate.toIsoKey()].orEmpty()
        }
    }

    val daysInMonth = JalaliDateUtils.daysInJalaliMonth(viewYear, viewMonth)
    val startWeekday = JalaliDateUtils.firstWeekdayOfMonth(viewYear, viewMonth)

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("رویداد جدید") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("new_event_fab"),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("ماهانه", "هفتگی", "روزانه").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = viewMode == idx,
                            onClick = { viewMode = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3),
                        ) { Text(label) }
                    }
                }
            }

            if (directorates.isNotEmpty()) {
                item {
                    PersianDropdownSelector(
                        label = "فیلتر براساس مدیریت",
                        selectedText = unitFilter,
                        options = listOf("همه مدیریت‌ها") + directorates.map { it.name },
                        onOptionSelected = { unitFilter = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (viewMode == 0) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = {
                                        val (y, m) = JalaliDateUtils.addMonths(viewYear, viewMonth, -1)
                                        viewYear = y; viewMonth = m
                                    },
                                ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "ماه قبل") }

                                Text(
                                    text = "${JalaliDateUtils.monthNames[viewMonth - 1]} ${viewYear.toPersianDigits()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )

                                IconButton(
                                    onClick = {
                                        val (y, m) = JalaliDateUtils.addMonths(viewYear, viewMonth, 1)
                                        viewYear = y; viewMonth = m
                                    },
                                ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "ماه بعد") }
                            }

                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                JalaliDateUtils.weekdayShortNames.forEach { d ->
                                    Text(
                                        text = d,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))

                            val totalCells = startWeekday + daysInMonth
                            val weeks = (totalCells + 6) / 7
                            for (w in 0 until weeks) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    for (c in 0 until 7) {
                                        val cellIdx = w * 7 + c
                                        val dayNum = cellIdx - startWeekday + 1
                                        if (dayNum in 1..daysInMonth) {
                                            val cellDate = JalaliDate(viewYear, viewMonth, dayNum)
                                            val isSelected = cellDate == selectedDate
                                            val isToday = cellDate == today
                                            val dayEvents = itemsByDate[cellDate.toIsoKey()].orEmpty()

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .padding(2.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        when {
                                                            isSelected -> MaterialTheme.colorScheme.primary
                                                            isToday -> MaterialTheme.colorScheme.secondaryContainer
                                                            else -> Color.Transparent
                                                        },
                                                    )
                                                    .clickable { selectedDate = cellDate },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = dayNum.toPersianDigits(),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                        fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    )
                                                    if (dayEvents.isNotEmpty()) {
                                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            dayEvents.take(3).forEach { ev ->
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(4.5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(if (isSelected) GoldMatte else ev.color),
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (viewMode == 1) "برنامه‌های هفته منتهی به ${selectedDate.toPersianDisplay(false)}" else "برنامه‌های ${selectedDate.toPersianDisplay()}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (visibleItems.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "رویدادی برای این تاریخ ثبت نشده",
                        subtitle = "مأموریت‌ها، جلسات، مهلت نامه‌ها و مصوبات به‌صورت خودکار روی تقویم شمسی نمایش داده می‌شوند.",
                    )
                }
            } else {
                items(visibleItems) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(item.color),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                                Text(
                                    text = listOfNotNull(item.kind, item.dateKey.toPersianDigits(), item.timeText.takeIf { it.isNotBlank() }, item.unitName.takeIf { it.isNotBlank() }).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            StatusPill(item.kind, StatusTone.NEUTRAL)
                            item.customEvent?.let { evt ->
                                IconButton(onClick = { onDeleteEvent(evt) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "حذف رویداد", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var timeText by remember { mutableStateOf("10:00") }
        var notes by remember { mutableStateOf("") }
        var eventType by remember { mutableStateOf(CalendarEventType.TASK) }
        var unitName by remember { mutableStateOf(directorates.firstOrNull()?.name.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("ثبت رویداد در ${selectedDate.toPersianDisplay(false)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان رویداد *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = timeText, onValueChange = { timeText = it }, label = { Text("ساعت") }, modifier = Modifier.fillMaxWidth())
                    PersianDropdownSelector(
                        "نوع برنامه",
                        eventType.labelFa,
                        CalendarEventType.entries.map { it.labelFa },
                        { lbl -> eventType = CalendarEventType.entries.first { it.labelFa == lbl } },
                        Modifier.fillMaxWidth(),
                    )
                    if (directorates.isNotEmpty()) {
                        PersianDropdownSelector("مدیریت مرتبط", unitName, directorates.map { it.name }, { unitName = it }, Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveEvent(
                            CalendarEvent(
                                title = title,
                                dateJalali = selectedDate.toIsoKey(),
                                timeText = timeText,
                                eventType = eventType.name,
                                unitId = directorates.firstOrNull { it.name == unitName }?.id.orEmpty(),
                                unitName = unitName,
                                notes = notes,
                            ),
                        )
                        showAddDialog = false
                    },
                    enabled = title.isNotBlank(),
                ) { Text("ثبت در تقویم") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("انصراف") } },
        )
    }
}
