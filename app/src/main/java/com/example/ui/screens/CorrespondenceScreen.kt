package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ForwardToInbox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.JalaliDateUtils
import com.example.core.MediaHelper
import com.example.core.toPersianDigits
import com.example.data.AiLetterExtraction
import com.example.data.ConfidentialityLevel
import com.example.data.Employee
import com.example.data.Letter
import com.example.data.LetterStatus
import com.example.data.LetterType
import com.example.data.OrgLevel
import com.example.data.OrgUnit
import com.example.data.PriorityLevel
import com.example.data.Referral
import com.example.data.ReferralMode
import com.example.data.ReferralStatus
import com.example.ui.AiTaskState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PersianDropdownSelector
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.ForestDeepest
import com.example.ui.theme.GoldMatte

@Composable
fun CorrespondenceScreen(
    letters: List<Letter>,
    referrals: List<Referral>,
    units: List<OrgUnit>,
    employees: List<Employee>,
    aiState: AiTaskState<AiLetterExtraction>,
    onAnalyzeLetter: (String, Bitmap?) -> Unit,
    onResetAi: () -> Unit,
    onSaveLetter: (Letter, Boolean) -> Unit,
    onRegisterIndicator: (Letter) -> Unit,
    onDeleteLetter: (Letter) -> Unit,
    onCreateReferral: (Referral) -> Unit,
    onUpdateReferral: (Referral, ReferralStatus, String) -> Unit,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0: نامه‌ها, 1: ارجاعات, 2: نامه‌خوان هوشمند
    var searchQuery by remember { mutableStateOf("") }

    var editingLetter by remember { mutableStateOf<Pair<Letter, Boolean>?>(null) }
    var referringLetter by remember { mutableStateOf<Letter?>(null) }
    var deletingLetter by remember { mutableStateOf<Letter?>(null) }
    var updatingReferral by remember { mutableStateOf<Referral?>(null) }

    val directorates = remember(units) {
        units.filter { it.level == OrgLevel.DIRECTORATE.name || it.level == OrgLevel.OFFICE.name }
    }

    val filteredLetters = remember(letters, searchQuery) {
        letters.filter { l ->
            searchQuery.isBlank() ||
                l.subject.contains(searchQuery, ignoreCase = true) ||
                l.indicatorNumber.contains(searchQuery, ignoreCase = true) ||
                l.letterNumber.contains(searchQuery, ignoreCase = true) ||
                l.sender.contains(searchQuery, ignoreCase = true) ||
                l.recipient.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        floatingActionButton = {
            if (selectedTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = {
                        val today = JalaliDateUtils.today().toIsoKey()
                        editingLetter = Letter(
                            letterDateJalali = today,
                            receivedDateJalali = today,
                            letterType = LetterType.INCOMING.name,
                            priority = PriorityLevel.NORMAL.name,
                            status = LetterStatus.DRAFT.name,
                        ) to true
                    },
                    icon = { Icon(Icons.Rounded.Add, null) },
                    text = { Text("ثبت نامه") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("new_letter_fab"),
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
                listOf("مکاتبات (${letters.size.toPersianDigits()})", "ارجاعات (${referrals.size.toPersianDigits()})", "نامه‌خوان هوشمند").forEachIndexed { idx, label ->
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
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("جست‌وجو بر اساس شماره اندیکاتور، موضوع، فرستنده...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, "جست‌وجو") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    if (filteredLetters.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Rounded.Mail,
                            title = "نامه‌ای ثبت نشده است",
                            subtitle = "نامه‌های Word، PDF یا پیش‌نویس‌ها را ثبت کنید و از دفتر اندیکاتور شماره قفل‌شده بگیرید.",
                            actionLabel = "استفاده از نامه‌خوان هوشمند",
                            onActionClick = { selectedTab = 2 },
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 96.dp),
                        ) {
                            items(filteredLetters, key = { it.id }) { letter ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (letter.lockedNumber) {
                                                    Icon(Icons.Rounded.Lock, "شماره قفل‌شده", tint = GoldMatte, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = letter.indicatorNumber.toPersianDigits(),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                } else {
                                                    Text("پیش‌نویس (بدون شماره رسمی)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (letter.aiExtracted) StatusPill("AI", StatusTone.GOLD)
                                                if (letter.confidentiality == ConfidentialityLevel.CONFIDENTIAL.name) {
                                                    StatusPill("محرمانه", StatusTone.DANGER)
                                                }
                                                StatusPill(LetterType.safeParse(letter.letterType).labelFa, StatusTone.INFO)
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(letter.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (letter.summary.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(letter.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "از: ${letter.sender.ifBlank { "—" }} • به: ${letter.recipient.ifBlank { "—" }} • ${letter.letterDateJalali.toPersianDigits()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (letter.attachmentNames.isNotEmpty()) {
                                            Spacer(Modifier.height(4.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.AttachFile, null, modifier = Modifier.size(14.dp), tint = GoldMatte)
                                                Spacer(Modifier.width(4.dp))
                                                Text(letter.attachmentNames.joinToString("، "), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (!letter.lockedNumber) {
                                                OutlinedButton(
                                                    onClick = { onRegisterIndicator(letter) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                ) {
                                                    Icon(Icons.Rounded.Numbers, null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("ثبت اندیکاتور", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { referringLetter = letter },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            ) {
                                                Icon(Icons.Rounded.ForwardToInbox, null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("ارجاع", style = MaterialTheme.typography.labelSmall)
                                            }
                                            Spacer(Modifier.weight(1f))
                                            if (!letter.lockedNumber) {
                                                IconButton(onClick = { deletingLetter = letter }) {
                                                    Icon(Icons.Rounded.DeleteOutline, "حذف پیش‌نویس", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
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
                    if (referrals.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Rounded.ForwardToInbox,
                            title = "ارجاعی ثبت نشده است",
                            subtitle = "از بخش مکاتبات، نامه‌ها را به‌صورت متوالی یا موازی به مدیریت‌ها ارجاع دهید.",
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 32.dp),
                        ) {
                            items(referrals, key = { it.id }) { ref ->
                                val rStatus = ReferralStatus.safeParse(ref.status)
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { updatingReferral = ref },
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            StatusPill(ReferralMode.safeParse(ref.referralMode).labelFa, StatusTone.GOLD)
                                            StatusPill(
                                                label = rStatus.labelFa,
                                                tone = when (rStatus) {
                                                    ReferralStatus.COMPLETED -> StatusTone.SUCCESS
                                                    ReferralStatus.OVERDUE -> StatusTone.DANGER
                                                    ReferralStatus.IN_PROGRESS -> StatusTone.INFO
                                                    ReferralStatus.PENDING -> StatusTone.WARNING
                                                },
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(ref.letterSubject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("مقصد: ${ref.toUnitName} • مسئول: ${ref.assigneeName.ifBlank { "مدیر واحد" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (ref.instruction.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text("دستور ارجاع: ${ref.instruction}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (ref.actionResult.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text("نتیجه اقدام: ${ref.actionResult}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    SmartLetterReaderTab(
                        aiState = aiState,
                        directorates = directorates,
                        onAnalyze = onAnalyzeLetter,
                        onReset = onResetAi,
                        onApproveDraft = { extraction, attachmentName ->
                            val matchedUnit = directorates.firstOrNull {
                                extraction.suggestedUnitName.isNotBlank() && it.name.contains(extraction.suggestedUnitName)
                            } ?: directorates.firstOrNull()
                            onSaveLetter(
                                Letter(
                                    letterNumber = extraction.letterNumber,
                                    letterDateJalali = extraction.letterDateJalali.ifBlank { JalaliDateUtils.today().toIsoKey() },
                                    receivedDateJalali = JalaliDateUtils.today().toIsoKey(),
                                    responseDeadlineJalali = extraction.responseDeadlineJalali,
                                    sender = extraction.sender,
                                    recipient = extraction.recipient,
                                    subject = extraction.subject.ifBlank { "نامه استخراج‌شده" },
                                    summary = extraction.summary,
                                    letterType = extraction.suggestedType.name,
                                    priority = extraction.suggestedPriority.name,
                                    requiredActions = extraction.requiredActions,
                                    relatedReference = extraction.relatedHint,
                                    unitId = matchedUnit?.id.orEmpty(),
                                    unitName = matchedUnit?.name.orEmpty(),
                                    status = LetterStatus.DRAFT.name,
                                    attachmentNames = if (attachmentName.isNotBlank()) listOf(attachmentName) else emptyList(),
                                    aiExtracted = true,
                                ),
                                true,
                            )
                            onResetAi()
                            selectedTab = 0
                        },
                        onPickPdfOrDoc = { uri, onLoaded ->
                            val name = MediaHelper.getDisplayName(context, uri)
                            val mime = MediaHelper.getMimeType(context, uri)
                            val bmp = if (mime.contains("pdf", ignoreCase = true) || name.endsWith(".pdf", true)) {
                                MediaHelper.renderPdfFirstPage(context, uri)
                            } else null
                            val txt = if (mime.contains("text", ignoreCase = true) || name.endsWith(".txt", true)) {
                                MediaHelper.readTextSafely(context, uri)
                            } else null
                            onLoaded(name, bmp, txt)
                        },
                        onPickImage = { uri, onLoaded ->
                            val name = MediaHelper.getDisplayName(context, uri)
                            val bmp = MediaHelper.decodeScaledBitmap(context, uri)
                            onLoaded(name, bmp)
                        },
                    )
                }
            }
        }
    }

    editingLetter?.let { (letter, isNew) ->
        LetterEditorDialog(
            letter = letter,
            directorates = directorates,
            onSave = {
                onSaveLetter(it, isNew)
                editingLetter = null
            },
            onDismiss = { editingLetter = null },
        )
    }

    referringLetter?.let { letter ->
        if (directorates.isNotEmpty()) {
            CreateReferralDialog(
                letter = letter,
                directorates = directorates,
                employees = employees,
                onSave = {
                    onCreateReferral(it)
                    referringLetter = null
                },
                onDismiss = { referringLetter = null },
            )
        } else {
            referringLetter = null
        }
    }

    updatingReferral?.let { ref ->
        UpdateReferralDialog(
            referral = ref,
            onSave = { status, result ->
                onUpdateReferral(ref, status, result)
                updatingReferral = null
            },
            onDismiss = { updatingReferral = null },
        )
    }

    deletingLetter?.let { letter ->
        ConfirmDeleteDialog(
            title = "حذف پیش‌نویس نامه",
            message = "آیا از حذف «${letter.subject}» اطمینان دارید؟",
            onConfirm = {
                onDeleteLetter(letter)
                deletingLetter = null
            },
            onDismiss = { deletingLetter = null },
        )
    }
}

@Composable
private fun SmartLetterReaderTab(
    aiState: AiTaskState<AiLetterExtraction>,
    directorates: List<OrgUnit>,
    onAnalyze: (String, Bitmap?) -> Unit,
    onReset: () -> Unit,
    onApproveDraft: (AiLetterExtraction, String) -> Unit,
    onPickPdfOrDoc: (Uri, (String, Bitmap?, String?) -> Unit) -> Unit,
    onPickImage: (Uri, (String, Bitmap?) -> Unit) -> Unit,
) {
    var inputText by remember { mutableStateOf("") }
    var attachedName by remember { mutableStateOf("") }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val docLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onPickPdfOrDoc(uri) { name, bmp, txt ->
                attachedName = name
                pageBitmap = bmp
                if (!txt.isNullOrBlank()) inputText = txt
            }
        }
    }
    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onPickImage(uri) { name, bmp ->
                attachedName = name
                pageBitmap = bmp
            }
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
                Icon(Icons.Rounded.AutoAwesome, null, tint = GoldMatte, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "نامه‌خوان هوشمند فقط پیش‌نویس استخراج می‌کند؛ ثبت نهایی، شماره‌گذاری اندیکاتور و ارجاع رسمی فقط با تأیید شما انجام می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { docLauncher.launch(arrayOf("application/pdf", "text/plain", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.AttachFile, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("انتخاب PDF / سند", maxLines = 1)
            }
            OutlinedButton(
                onClick = { photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.Image, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("تصویر اسکن نامه", maxLines = 1)
            }
        }

        if (attachedName.isNotBlank()) {
            StatusPill("فایل بارگذاری‌شده: $attachedName", StatusTone.SUCCESS)
        }

        OutlinedTextField(
            value = inputText,
            onValueChange = { inputText = it },
            label = { Text("متن نامه یا توضیحات تکمیلی (اختیاری در صورت بارگذاری تصویر/PDF)") },
            minLines = 4,
            maxLines = 8,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            onClick = { onAnalyze(inputText, pageBitmap) },
            enabled = aiState !is AiTaskState.Loading && (inputText.isNotBlank() || pageBitmap != null),
            colors = ButtonDefaults.buttonColors(containerColor = GoldMatte, contentColor = ForestDeepest),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("ai_analyze_letter_button"),
        ) {
            if (aiState is AiTaskState.Loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ForestDeepest)
                Spacer(Modifier.width(10.dp))
                Text("در حال تحلیل هوشمند نامه...")
            } else {
                Icon(Icons.Rounded.AutoAwesome, null)
                Spacer(Modifier.width(8.dp))
                Text("تحلیل هوشمند و ساخت پیش‌نویس", fontWeight = FontWeight.Bold)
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
                var draft by remember(res) { mutableStateOf(res) }
                LaunchedEffect(res) { draft = res }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, GoldMatte),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("پیش‌نویس استخراج‌شده (قابل ویرایش پیش از تأیید)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = draft.subject, onValueChange = { draft = draft.copy(subject = it) }, label = { Text("موضوع") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = draft.letterNumber, onValueChange = { draft = draft.copy(letterNumber = it) }, label = { Text("شماره نامه") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = draft.letterDateJalali, onValueChange = { draft = draft.copy(letterDateJalali = it) }, label = { Text("تاریخ شمسی") }, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = draft.sender, onValueChange = { draft = draft.copy(sender = it) }, label = { Text("فرستنده") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = draft.recipient, onValueChange = { draft = draft.copy(recipient = it) }, label = { Text("گیرنده") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = draft.summary, onValueChange = { draft = draft.copy(summary = it) }, label = { Text("خلاصه") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = draft.requiredActions, onValueChange = { draft = draft.copy(requiredActions = it) }, label = { Text("اقدامات موردنیاز") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                        if (draft.suggestedUnitName.isNotBlank()) {
                            StatusPill("مدیریت پیشنهادی: ${draft.suggestedUnitName}", StatusTone.INFO)
                        }
                        if (draft.relatedHint.isNotBlank()) {
                            Text("ارتباط احتمالی: ${draft.relatedHint}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = onReset, modifier = Modifier.weight(1f)) { Text("انصراف") }
                            Button(
                                onClick = { onApproveDraft(draft, attachedName) },
                                modifier = Modifier.weight(2f),
                            ) {
                                Text("تأیید و ثبت در پیش‌نویس‌ها")
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LetterEditorDialog(
    letter: Letter,
    directorates: List<OrgUnit>,
    onSave: (Letter) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var subject by remember { mutableStateOf(letter.subject) }
    var letterNumber by remember { mutableStateOf(letter.letterNumber) }
    var sender by remember { mutableStateOf(letter.sender) }
    var recipient by remember { mutableStateOf(letter.recipient) }
    var dateJalali by remember { mutableStateOf(letter.letterDateJalali) }
    var deadline by remember { mutableStateOf(letter.responseDeadlineJalali) }
    var summary by remember { mutableStateOf(letter.summary) }
    var type by remember { mutableStateOf(LetterType.safeParse(letter.letterType)) }
    var priority by remember { mutableStateOf(PriorityLevel.safeParse(letter.priority)) }
    var confidentiality by remember { mutableStateOf(ConfidentialityLevel.safeParse(letter.confidentiality)) }
    var unitName by remember { mutableStateOf(letter.unitName.ifBlank { directorates.firstOrNull()?.name.orEmpty() }) }
    var attachments by remember { mutableStateOf(letter.attachmentNames) }

    val attachLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            attachments = attachments + MediaHelper.getDisplayName(context, uri)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت نامه در دبیرخانه") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("موضوع نامه *") }, modifier = Modifier.fillMaxWidth())
                PersianDropdownSelector(
                    label = "نوع نامه",
                    selectedText = type.labelFa,
                    options = LetterType.entries.map { it.labelFa },
                    onOptionSelected = { lbl -> type = LetterType.entries.first { it.labelFa == lbl } },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = letterNumber, onValueChange = { letterNumber = it }, label = { Text("شماره نامه") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = dateJalali, onValueChange = { dateJalali = it }, label = { Text("تاریخ (شمسی)") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = sender, onValueChange = { sender = it }, label = { Text("فرستنده") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("گیرنده") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("مهلت پاسخ (شمسی)") }, modifier = Modifier.fillMaxWidth())
                PersianDropdownSelector(
                    label = "سطح محرمانگی",
                    selectedText = confidentiality.labelFa,
                    options = ConfidentialityLevel.entries.map { it.labelFa },
                    onOptionSelected = { lbl -> confidentiality = ConfidentialityLevel.entries.first { it.labelFa == lbl } },
                    modifier = Modifier.fillMaxWidth(),
                )
                PersianDropdownSelector(
                    label = "اولویت",
                    selectedText = priority.labelFa,
                    options = PriorityLevel.entries.map { it.labelFa },
                    onOptionSelected = { lbl -> priority = PriorityLevel.entries.first { it.labelFa == lbl } },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (directorates.isNotEmpty()) {
                    PersianDropdownSelector(
                        label = "مدیریت مرتبط",
                        selectedText = unitName,
                        options = directorates.map { it.name },
                        onOptionSelected = { unitName = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("خلاصه نامه") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { attachLauncher.launch(arrayOf("application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.AttachFile, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("پیوست فایل Word / PDF (${attachments.size.toPersianDigits()})")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val unitId = directorates.firstOrNull { it.name == unitName }?.id.orEmpty()
                    onSave(
                        letter.copy(
                            subject = subject,
                            letterNumber = letterNumber,
                            sender = sender,
                            recipient = recipient,
                            letterDateJalali = dateJalali,
                            responseDeadlineJalali = deadline,
                            summary = summary,
                            letterType = type.name,
                            priority = priority.name,
                            confidentiality = confidentiality.name,
                            unitId = unitId,
                            unitName = unitName,
                            attachmentNames = attachments,
                        ),
                    )
                },
                enabled = subject.isNotBlank(),
            ) { Text("ثبت پیش‌نویس") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}

@Composable
private fun CreateReferralDialog(
    letter: Letter,
    directorates: List<OrgUnit>,
    employees: List<Employee>,
    onSave: (Referral) -> Unit,
    onDismiss: () -> Unit,
) {
    var targetUnit by remember { mutableStateOf(directorates.first()) }
    var assignee by remember { mutableStateOf(employees.firstOrNull()?.fullName.orEmpty()) }
    var mode by remember { mutableStateOf(ReferralMode.SEQUENTIAL) }
    var instruction by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf(JalaliDateUtils.addDays(JalaliDateUtils.today(), 3).toIsoKey()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ارجاع نامه اداری") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(letter.subject, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                PersianDropdownSelector(
                    label = "مدیریت مقصد",
                    selectedText = targetUnit.name,
                    options = directorates.map { it.name },
                    onOptionSelected = { nm -> targetUnit = directorates.first { it.name == nm } },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (employees.isNotEmpty()) {
                    PersianDropdownSelector(
                        label = "مسئول اقدام",
                        selectedText = assignee,
                        options = employees.map { it.fullName },
                        onOptionSelected = { assignee = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                PersianDropdownSelector(
                    label = "نوع گردش ارجاع",
                    selectedText = mode.labelFa,
                    options = ReferralMode.entries.map { it.labelFa },
                    onOptionSelected = { lbl -> mode = ReferralMode.entries.first { it.labelFa == lbl } },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = instruction, onValueChange = { instruction = it }, label = { Text("دستور ارجاع") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("مهلت اقدام (شمسی)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Referral(
                            letterId = letter.id,
                            letterSubject = letter.subject,
                            fromUnitName = letter.unitName.ifBlank { "دبیرخانه مرکزی" },
                            toUnitId = targetUnit.id,
                            toUnitName = targetUnit.name,
                            assigneeName = assignee,
                            referralMode = mode.name,
                            instruction = instruction,
                            deadlineJalali = deadline,
                            status = ReferralStatus.PENDING.name,
                        ),
                    )
                },
            ) {
                Icon(Icons.Rounded.Send, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("ثبت ارجاع")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}

@Composable
private fun UpdateReferralDialog(
    referral: Referral,
    onSave: (ReferralStatus, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var status by remember { mutableStateOf(ReferralStatus.safeParse(referral.status)) }
    var result by remember { mutableStateOf(referral.actionResult) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت نتیجه اقدام ارجاع") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(referral.letterSubject, style = MaterialTheme.typography.bodySmall)
                PersianDropdownSelector(
                    label = "وضعیت ارجاع",
                    selectedText = status.labelFa,
                    options = ReferralStatus.entries.map { it.labelFa },
                    onOptionSelected = { lbl -> status = ReferralStatus.entries.first { it.labelFa == lbl } },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = result, onValueChange = { result = it }, label = { Text("نتیجه اقدام / پاسخ") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onSave(status, result) }) { Text("ذخیره نتیجه") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}
