package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.JalaliDateUtils
import com.example.core.MediaHelper
import com.example.core.MeetingAudioRecorder
import com.example.core.toPersianDigits
import com.example.data.AiMeetingExtraction
import com.example.data.Decision
import com.example.data.DecisionStatus
import com.example.data.Employee
import com.example.data.Meeting
import com.example.data.OrgLevel
import com.example.data.OrgUnit
import com.example.ui.AiTaskState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PersianDropdownSelector
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.ForestDeepest
import com.example.ui.theme.GoldMatte
import com.example.ui.theme.StatusDanger

@Composable
fun MeetingsScreen(
    meetings: List<Meeting>,
    decisions: List<Decision>,
    units: List<OrgUnit>,
    employees: List<Employee>,
    aiState: AiTaskState<AiMeetingExtraction>,
    onAnalyzeMeeting: (String, String, ByteArray?, String?) -> Unit,
    onResetAi: () -> Unit,
    onSaveMeeting: (Meeting, Boolean) -> Unit,
    onDeleteMeeting: (Meeting) -> Unit,
    onSaveDecision: (Decision, Boolean) -> Unit,
    onDeleteDecision: (Decision) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: جلسات, 1: مصوبات, 2: ضبط و پردازش هوشمند
    var editingMeeting by remember { mutableStateOf<Pair<Meeting, Boolean>?>(null) }
    var deletingMeeting by remember { mutableStateOf<Meeting?>(null) }
    var editingDecision by remember { mutableStateOf<Pair<Decision, Boolean>?>(null) }
    var deletingDecision by remember { mutableStateOf<Decision?>(null) }

    val directorates = remember(units) {
        units.filter { it.level == OrgLevel.DIRECTORATE.name || it.level == OrgLevel.OFFICE.name }
    }

    Scaffold(
        floatingActionButton = {
            if (selectedTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingMeeting = Meeting(
                            dateJalali = JalaliDateUtils.today().toIsoKey(),
                            timeText = JalaliDateUtils.nowTimeFormatted(),
                            location = "سالن جلسات معاونت",
                        ) to true
                    },
                    icon = { Icon(Icons.Rounded.Add, null) },
                    text = { Text("جلسه جدید") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("new_meeting_fab"),
                )
            } else if (selectedTab == 1) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingDecision = Decision(
                            deadlineJalali = JalaliDateUtils.addDays(JalaliDateUtils.today(), 7).toIsoKey(),
                            status = DecisionStatus.NOT_STARTED.name,
                        ) to true
                    },
                    icon = { Icon(Icons.Rounded.Add, null) },
                    text = { Text("مصوبه جدید") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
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
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("جلسات (${meetings.size.toPersianDigits()})", "مصوبات (${decisions.size.toPersianDigits()})", "پردازش صوت").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 3),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            when (selectedTab) {
                0 -> {
                    if (meetings.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Rounded.Groups,
                            title = "جلسه‌ای ثبت نشده است",
                            subtitle = "جلسات شورای داخلی معاونت، صورت‌جلسات و مصوبات را با پشتیبانی از ضبط صوت و هوش مصنوعی مدیریت کنید.",
                            actionLabel = "شروع پردازش هوشمند صوت",
                            onActionClick = { selectedTab = 2 },
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 96.dp),
                        ) {
                            items(meetings, key = { it.id }) { m ->
                                val linkedDecCount = decisions.count { it.meetingId == m.id }
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingMeeting = m to false },
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${m.dateJalali.toPersianDigits()} • ${m.timeText}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            StatusPill(
                                                label = if (m.minutesApproved) "صورت‌جلسه تأییدشده" else "پیش‌نویس",
                                                tone = if (m.minutesApproved) StatusTone.SUCCESS else StatusTone.WARNING,
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(m.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "رئیس جلسه: ${m.chairName.ifBlank { "—" }} • محل: ${m.location.ifBlank { "—" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (m.minutesDraft.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(m.minutesDraft, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            StatusPill("${linkedDecCount.toPersianDigits()} مصوبه", StatusTone.INFO)
                                            Row {
                                                if (!m.minutesApproved) {
                                                    TextButton(onClick = { onSaveMeeting(m.copy(minutesApproved = true), false) }) {
                                                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("تأیید نهایی")
                                                    }
                                                }
                                                IconButton(onClick = { deletingMeeting = m }) {
                                                    Icon(Icons.Rounded.DeleteOutline, "حذف جلسه", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (decisions.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Rounded.Gavel,
                            title = "مصوبه‌ای ثبت نشده است",
                            subtitle = "مصوبات شورا را دستی یا از طریق پردازش هوشمند صوت جلسه اضافه کنید.",
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 96.dp),
                        ) {
                            items(decisions, key = { it.id }) { dec ->
                                val dStatus = DecisionStatus.safeParse(dec.status)
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingDecision = dec to false },
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(dec.meetingTitle.ifBlank { "مصوبه مستقل" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Spacer(Modifier.width(8.dp))
                                            StatusPill(
                                                label = dStatus.labelFa,
                                                tone = when (dStatus) {
                                                    DecisionStatus.COMPLETED -> StatusTone.SUCCESS
                                                    DecisionStatus.OVERDUE, DecisionStatus.CANCELLED -> StatusTone.DANGER
                                                    DecisionStatus.IN_PROGRESS -> StatusTone.INFO
                                                    DecisionStatus.NOT_STARTED -> StatusTone.WARNING
                                                },
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(dec.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                                        Spacer(Modifier.height(6.dp))
                                        Text("مسئول: ${dec.ownerName.ifBlank { "—" }} • مهلت: ${dec.deadlineJalali.toPersianDigits()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.height(8.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            LinearProgressIndicator(
                                                progress = { dec.progressPercent.coerceIn(0L, 100L) / 100f },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp)),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("${dec.progressPercent.toPersianDigits()}٪", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            IconButton(onClick = { deletingDecision = dec }) {
                                                Icon(Icons.Rounded.DeleteOutline, "حذف مصوبه", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    SmartMeetingProcessorTab(
                        aiState = aiState,
                        directorates = directorates,
                        onAnalyze = onAnalyzeMeeting,
                        onReset = onResetAi,
                        onSaveResult = { title, extraction, audioName, consentConfirmed ->
                            onSaveMeeting(
                                Meeting(
                                    title = title.ifBlank { "جلسه شورای داخلی معاونت" },
                                    dateJalali = JalaliDateUtils.today().toIsoKey(),
                                    timeText = JalaliDateUtils.nowTimeFormatted(),
                                    location = "سالن جلسات معاونت",
                                    topics = extraction.topicsSummary,
                                    transcript = extraction.transcript,
                                    minutesDraft = extraction.minutesDraft,
                                    minutesApproved = false,
                                    audioFileName = audioName,
                                    consentConfirmed = consentConfirmed,
                                ),
                                true,
                            )
                            extraction.decisions.forEach { d ->
                                val unitMatch = directorates.firstOrNull { d.suggestedUnit.isNotBlank() && it.name.contains(d.suggestedUnit) }
                                onSaveDecision(
                                    Decision(
                                        meetingTitle = title.ifBlank { "جلسه شورای داخلی معاونت" },
                                        text = d.text,
                                        ownerName = d.suggestedOwner,
                                        unitId = unitMatch?.id.orEmpty(),
                                        unitName = unitMatch?.name ?: d.suggestedUnit,
                                        deadlineJalali = d.suggestedDeadlineJalali.ifBlank { JalaliDateUtils.addDays(JalaliDateUtils.today(), 7).toIsoKey() },
                                        status = DecisionStatus.NOT_STARTED.name,
                                    ),
                                    true,
                                )
                            }
                            onResetAi()
                            selectedTab = 0
                        },
                    )
                }
            }
        }
    }

    editingMeeting?.let { (m, isNew) ->
        MeetingEditorDialog(
            meeting = m,
            isNew = isNew,
            onSave = {
                onSaveMeeting(it, isNew)
                editingMeeting = null
            },
            onDismiss = { editingMeeting = null },
        )
    }

    deletingMeeting?.let { m ->
        ConfirmDeleteDialog(
            title = "حذف جلسه",
            message = "آیا از حذف جلسه «${m.title}» اطمینان دارید؟",
            onConfirm = {
                onDeleteMeeting(m)
                deletingMeeting = null
            },
            onDismiss = { deletingMeeting = null },
        )
    }

    editingDecision?.let { (d, isNew) ->
        DecisionEditorDialog(
            decision = d,
            directorates = directorates,
            employees = employees,
            onSave = {
                onSaveDecision(it, isNew)
                editingDecision = null
            },
            onDismiss = { editingDecision = null },
        )
    }

    deletingDecision?.let { d ->
        ConfirmDeleteDialog(
            title = "حذف مصوبه",
            message = "آیا از حذف این مصوبه اطمینان دارید؟",
            onConfirm = {
                onDeleteDecision(d)
                deletingDecision = null
            },
            onDismiss = { deletingDecision = null },
        )
    }
}

@Composable
private fun SmartMeetingProcessorTab(
    aiState: AiTaskState<AiMeetingExtraction>,
    directorates: List<OrgUnit>,
    onAnalyze: (String, String, ByteArray?, String?) -> Unit,
    onReset: () -> Unit,
    onSaveResult: (String, AiMeetingExtraction, String, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val recorder = remember(context) { MeetingAudioRecorder(context) }
    DisposableEffect(Unit) { onDispose { recorder.release() } }

    var meetingTitle by remember { mutableStateOf("") }
    var transcriptInput by remember { mutableStateOf("") }
    var consentConfirmed by remember { mutableStateOf(false) }
    var showConsentDialog by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var audioBytes by remember { mutableStateOf<ByteArray?>(null) }
    var audioMime by remember { mutableStateOf<String?>(null) }
    var audioFileName by remember { mutableStateOf("") }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            recorder.startRecording().onSuccess {
                isRecording = true
                audioFileName = it.name
                permissionDeniedNote = false
            }
        } else {
            permissionDeniedNote = true
        }
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            audioFileName = MediaHelper.getDisplayName(context, uri)
            audioMime = MediaHelper.getMimeType(context, uri)
            audioBytes = MediaHelper.readBytesSafely(context, uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, GoldMatte.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Mic, null, tint = GoldMatte, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "ضبط جلسه تنها با اطلاع و مجوز حاضران انجام می‌شود. پس از پردازش هوش مصنوعی، پیش‌نویس صورت‌جلسه و مصوبات برای تأیید شما نمایش داده می‌شوند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }

        OutlinedTextField(
            value = meetingTitle,
            onValueChange = { meetingTitle = it },
            label = { Text("عنوان جلسه") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    if (isRecording) {
                        val file = recorder.stopRecording()
                        isRecording = false
                        if (file != null) {
                            audioBytes = file.readBytes().takeIf { it.size <= 18_000_000 }
                            audioMime = "audio/mp4"
                            audioFileName = file.name
                        }
                    } else if (!consentConfirmed) {
                        showConsentDialog = true
                    } else {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            recorder.startRecording().onSuccess {
                                isRecording = true
                                audioFileName = it.name
                            }
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecording) StatusDanger else MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.weight(1f),
            ) {
                Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isRecording) "توقف ضبط" else "ضبط صدا")
            }

            OutlinedButton(
                onClick = { audioPicker.launch(arrayOf("audio/*")) },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.AudioFile, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("بارگذاری صوت")
            }
        }

        if (permissionDeniedNote) {
            StatusPill("مجوز میکروفون رد شد؛ می‌توانید فایل صوتی یا متن جلسه را وارد کنید.", StatusTone.WARNING)
        }
        if (audioFileName.isNotBlank()) {
            StatusPill("فایل صوتی آماده: $audioFileName", StatusTone.SUCCESS)
        }

        OutlinedTextField(
            value = transcriptInput,
            onValueChange = { transcriptInput = it },
            label = { Text("متن یا یادداشت مذاکرات جلسه (اختیاری در صورت بارگذاری/ضبط صوت)") },
            minLines = 4,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            onClick = { onAnalyze(meetingTitle, transcriptInput, audioBytes, audioMime) },
            enabled = aiState !is AiTaskState.Loading && (transcriptInput.isNotBlank() || audioBytes != null),
            colors = ButtonDefaults.buttonColors(containerColor = GoldMatte, contentColor = ForestDeepest),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("ai_process_meeting_button"),
        ) {
            if (aiState is AiTaskState.Loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ForestDeepest)
                Spacer(Modifier.width(10.dp))
                Text("در حال تبدیل صوت و استخراج مصوبات...")
            } else {
                Icon(Icons.Rounded.AutoAwesome, null)
                Spacer(Modifier.width(8.dp))
                Text("پردازش هوشمند و استخراج صورت‌جلسه", fontWeight = FontWeight.Bold)
            }
        }

        when (aiState) {
            is AiTaskState.Error -> {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(aiState.message, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }
            is AiTaskState.Success -> {
                val res = aiState.data
                var editableMinutes by remember(res) { mutableStateOf(res.minutesDraft) }
                var editableTranscript by remember(res) { mutableStateOf(res.transcript) }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, GoldMatte),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("خروجی پیش‌نویس هوشمند (قابل اصلاح پیش از تأیید)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = editableTranscript, onValueChange = { editableTranscript = it }, label = { Text("متن پیاده‌سازی‌شده") }, maxLines = 5, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = editableMinutes, onValueChange = { editableMinutes = it }, label = { Text("پیش‌نویس صورت‌جلسه") }, maxLines = 6, modifier = Modifier.fillMaxWidth())
                        if (res.decisions.isNotEmpty()) {
                            Text("مصوبات استخراج‌شده (${res.decisions.size.toPersianDigits()}):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            res.decisions.forEach { d ->
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text("• ${d.text}", style = MaterialTheme.typography.bodySmall)
                                        Text("مسئول پیشنهادی: ${d.suggestedOwner.ifBlank { "—" }} | مهلت: ${d.suggestedDeadlineJalali.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = onReset, modifier = Modifier.weight(1f)) { Text("انصراف") }
                            Button(
                                onClick = {
                                    onSaveResult(
                                        meetingTitle,
                                        res.copy(transcript = editableTranscript, minutesDraft = editableMinutes),
                                        audioFileName,
                                        consentConfirmed,
                                    )
                                },
                                modifier = Modifier.weight(2f),
                            ) {
                                Text("ذخیره صورت‌جلسه و مصوبات")
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = { showConsentDialog = false },
            title = { Text("تأیید اطلاع و مجوز حاضران") },
            text = { Text("آیا تمام اعضای حاضر در جلسه از ضبط صدا برای تهیه پیش‌نویس صورت‌جلسه مطلع هستند و موافقت خود را اعلام کرده‌اند؟") },
            confirmButton = {
                Button(
                    onClick = {
                        consentConfirmed = true
                        showConsentDialog = false
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            recorder.startRecording().onSuccess {
                                isRecording = true
                                audioFileName = it.name
                            }
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                ) { Text("بله، تأیید و شروع ضبط") }
            },
            dismissButton = { TextButton(onClick = { showConsentDialog = false }) { Text("انصراف") } },
        )
    }
}

@Composable
private fun MeetingEditorDialog(
    meeting: Meeting,
    isNew: Boolean,
    onSave: (Meeting) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(meeting.title) }
    var dateJalali by remember { mutableStateOf(meeting.dateJalali) }
    var timeText by remember { mutableStateOf(meeting.timeText) }
    var location by remember { mutableStateOf(meeting.location) }
    var chair by remember { mutableStateOf(meeting.chairName) }
    var secretary by remember { mutableStateOf(meeting.secretaryName) }
    var attendeesText by remember { mutableStateOf(meeting.attendees.joinToString("، ")) }
    var agenda by remember { mutableStateOf(meeting.agenda) }
    var discussions by remember { mutableStateOf(meeting.discussions) }
    var minutesDraft by remember { mutableStateOf(meeting.minutesDraft) }
    var approved by remember { mutableStateOf(meeting.minutesApproved) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "ثبت جلسه شورا" else "ویرایش و صورت‌جلسه") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان جلسه *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dateJalali, onValueChange = { dateJalali = it }, label = { Text("تاریخ (شمسی)") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = timeText, onValueChange = { timeText = it }, label = { Text("ساعت") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("محل برگزاری") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = chair, onValueChange = { chair = it }, label = { Text("رئیس جلسه") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = secretary, onValueChange = { secretary = it }, label = { Text("دبیر جلسه") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = attendeesText, onValueChange = { attendeesText = it }, label = { Text("حاضران (با ویرگول)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = agenda, onValueChange = { agenda = it }, label = { Text("دستور جلسه") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = discussions, onValueChange = { discussions = it }, label = { Text("مذاکرات") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = minutesDraft, onValueChange = { minutesDraft = it }, label = { Text("صورت‌جلسه") }, maxLines = 5, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = approved, onCheckedChange = { approved = it })
                    Text("تأیید نهایی صورت‌جلسه")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val att = attendeesText.split("،", ",").map { it.trim() }.filter { it.isNotBlank() }
                    onSave(meeting.copy(title = title, dateJalali = dateJalali, timeText = timeText, location = location, chairName = chair, secretaryName = secretary, attendees = att, agenda = agenda, discussions = discussions, minutesDraft = minutesDraft, minutesApproved = approved))
                },
                enabled = title.isNotBlank(),
            ) { Text("ذخیره جلسه") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}

@Composable
private fun DecisionEditorDialog(
    decision: Decision,
    directorates: List<OrgUnit>,
    employees: List<Employee>,
    onSave: (Decision) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(decision.text) }
    var owner by remember { mutableStateOf(decision.ownerName.ifBlank { employees.firstOrNull()?.fullName.orEmpty() }) }
    var unitName by remember { mutableStateOf(decision.unitName.ifBlank { directorates.firstOrNull()?.name.orEmpty() }) }
    var deadline by remember { mutableStateOf(decision.deadlineJalali) }
    var status by remember { mutableStateOf(DecisionStatus.safeParse(decision.status)) }
    var progress by remember { mutableFloatStateOf(decision.progressPercent.toFloat()) }
    var report by remember { mutableStateOf(decision.resultReport) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مدیریت مصوبه شورا") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("متن مصوبه *") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                if (employees.isNotEmpty()) {
                    PersianDropdownSelector("مسئول اجرا", owner, employees.map { it.fullName }, { owner = it }, Modifier.fillMaxWidth())
                }
                if (directorates.isNotEmpty()) {
                    PersianDropdownSelector("مدیریت مسئول", unitName, directorates.map { it.name }, { unitName = it }, Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("مهلت انجام (شمسی)") }, modifier = Modifier.fillMaxWidth())
                PersianDropdownSelector(
                    "وضعیت اجرا",
                    status.labelFa,
                    DecisionStatus.entries.map { it.labelFa },
                    { lbl -> status = DecisionStatus.entries.first { it.labelFa == lbl } },
                    Modifier.fillMaxWidth(),
                )
                Text("میزان پیشرفت: ${progress.toInt().toPersianDigits()}٪", style = MaterialTheme.typography.bodySmall)
                Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)
                OutlinedTextField(value = report, onValueChange = { report = it }, label = { Text("گزارش نتیجه") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val unitId = directorates.firstOrNull { it.name == unitName }?.id.orEmpty()
                    onSave(decision.copy(text = text, ownerName = owner, unitId = unitId, unitName = unitName, deadlineJalali = deadline, status = status.name, progressPercent = progress.toLong(), resultReport = report))
                },
                enabled = text.isNotBlank(),
            ) { Text("ذخیره مصوبه") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}
