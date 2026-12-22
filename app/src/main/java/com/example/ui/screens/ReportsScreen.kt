package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.JalaliDateUtils
import com.example.core.ReportExporter
import com.example.core.toPersianDigits
import com.example.data.Decision
import com.example.data.DecisionStatus
import com.example.data.Employee
import com.example.data.Letter
import com.example.data.Meeting
import com.example.data.Mission
import com.example.data.MissionStatus
import com.example.data.OrgLevel
import com.example.data.OrgUnit
import com.example.data.Referral
import com.example.data.ReferralStatus
import com.example.ui.components.ExecutiveStatCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.ForestDark
import com.example.ui.theme.GoldMatte
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess

@Composable
fun ReportsScreen(
    units: List<OrgUnit>,
    employees: List<Employee>,
    missions: List<Mission>,
    letters: List<Letter>,
    referrals: List<Referral>,
    meetings: List<Meeting>,
    decisions: List<Decision>,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedUnitFilter by remember { mutableStateOf("همه مدیریت‌ها") }

    val directorates = remember(units) {
        units.filter { it.level == OrgLevel.DIRECTORATE.name || it.level == OrgLevel.OFFICE.name }
    }

    val filteredMissions = remember(missions, selectedUnitFilter) {
        if (selectedUnitFilter == "همه مدیریت‌ها") missions else missions.filter { it.unitName == selectedUnitFilter }
    }
    val filteredDecisions = remember(decisions, selectedUnitFilter) {
        if (selectedUnitFilter == "همه مدیریت‌ها") decisions else decisions.filter { it.unitName == selectedUnitFilter }
    }

    val missionCompletionPct = remember(filteredMissions) {
        if (filteredMissions.isEmpty()) 0 else {
            (filteredMissions.count { it.status == MissionStatus.COMPLETED.name } * 100) / filteredMissions.size
        }
    }
    val decisionCompletionPct = remember(filteredDecisions) {
        if (filteredDecisions.isEmpty()) 0 else {
            (filteredDecisions.count { it.status == DecisionStatus.COMPLETED.name } * 100) / filteredDecisions.size
        }
    }
    val referralDoneCount = remember(referrals) { referrals.count { it.status == ReferralStatus.COMPLETED.name } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Real Export Actions (PDF + Excel CSV)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("خروجی رسمی گزارش عملکرد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "تاریخ گزارش: ${JalaliDateUtils.todayWithWeekday()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val lines = mutableListOf(
                                    "تعداد مدیریت‌ها و واحدها: ${units.size}",
                                    "تعداد کل نیروها (پروفایل یکتا): ${employees.size}",
                                    "تعداد کل مأموریت‌ها: ${filteredMissions.size} | درصد انجام: $missionCompletionPct%",
                                    "تعداد مکاتبات اداری: ${letters.size} | ارجاعات انجام‌شده: $referralDoneCount از ${referrals.size}",
                                    "تعداد جلسات شورا: ${meetings.size} | مصوبات انجام‌شده: $decisionCompletionPct%",
                                    "--- خلاصه عملکرد مدیریت‌ها ---",
                                )
                                directorates.forEach { d ->
                                    val cnt = missions.count { it.unitId == d.id }
                                    val done = missions.count { it.unitId == d.id && it.status == MissionStatus.COMPLETED.name }
                                    lines.add("${d.name}: $done از $cnt مأموریت تکمیل‌شده")
                                }
                                ReportExporter.sharePdfReport(
                                    context,
                                    "گزارش عملکرد معاونت - همراه‌کار",
                                    JalaliDateUtils.todayWithWeekday(),
                                    lines,
                                ).onFailure { onShowMessage("خطا در تولید فایل PDF") }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ForestDark),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_pdf_button"),
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("خروجی PDF")
                        }

                        OutlinedButton(
                            onClick = {
                                val headers = listOf("مدیریت", "کل مأموریت‌ها", "انجام‌شده", "مصوبات", "نامه‌های مرتبط")
                                val rows = directorates.map { d ->
                                    listOf(
                                        d.name,
                                        missions.count { it.unitId == d.id }.toString(),
                                        missions.count { it.unitId == d.id && it.status == MissionStatus.COMPLETED.name }.toString(),
                                        decisions.count { it.unitId == d.id }.toString(),
                                        letters.count { it.unitId == d.id }.toString(),
                                    )
                                }
                                ReportExporter.shareCsvReport(context, "گزارش اکسل همراه‌کار", headers, rows)
                                    .onFailure { onShowMessage("خطا در تولید فایل Excel/CSV") }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_csv_button"),
                        ) {
                            Icon(Icons.Rounded.TableChart, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("خروجی Excel")
                        }
                    }
                }
            }
        }

        // KPI Summary Row
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ExecutiveStatCard(
                    title = "درصد انجام مأموریت‌ها",
                    value = "$missionCompletionPct٪",
                    icon = Icons.Rounded.Assessment,
                    accentColor = StatusSuccess,
                    subtitle = "${filteredMissions.size.toPersianDigits()} مأموریت",
                    modifier = Modifier.weight(1f),
                )
                ExecutiveStatCard(
                    title = "اجرای مصوبات شورا",
                    value = "$decisionCompletionPct٪",
                    icon = Icons.Rounded.Description,
                    accentColor = StatusInfo,
                    subtitle = "${filteredDecisions.size.toPersianDigits()} مصوبه",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item { SectionHeader(title = "گزارش عملکرد به تفکیک مدیریت") }

        items(directorates, key = { it.id }) { dir ->
            val dirMissions = missions.filter { it.unitId == dir.id }
            val dirDecisions = decisions.filter { it.unitId == dir.id }
            val dirLetters = letters.filter { it.unitId == dir.id }
            val avgProgress = if (dirMissions.isNotEmpty()) {
                dirMissions.map { it.progressPercent.toFloat() }.average().toFloat()
            } else 0f

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(dir.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusPill("${avgProgress.toInt().toPersianDigits()}٪", if (avgProgress >= 70f) StatusTone.SUCCESS else StatusTone.GOLD)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "مأموریت: ${dirMissions.size.toPersianDigits()} | نامه: ${dirLetters.size.toPersianDigits()} | مصوبه: ${dirDecisions.size.toPersianDigits()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                    ) {
                        drawRoundRect(trackColor, Offset.Zero, size, CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                        val w = size.width * (avgProgress.coerceIn(0f, 100f) / 100f)
                        if (w > 0f) {
                            drawRoundRect(GoldMatte, Offset.Zero, Size(w, size.height), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
                        }
                    }
                }
            }
        }
    }
}
