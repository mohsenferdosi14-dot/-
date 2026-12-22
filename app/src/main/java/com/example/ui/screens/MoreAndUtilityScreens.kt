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
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import com.example.core.LocalAccountState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.toPersianDigits
import com.example.data.ActivityLog
import com.example.data.AppNotification
import com.example.data.NotificationCategory
import com.example.data.WorkspaceSettings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.GoldMatte

@Composable
fun MoreHubScreen(
    accountState: LocalAccountState,
    unreadNotificationsCount: Int,
    onNavigateToOrg: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToActivityLogs: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onOpenCredentialSetup: () -> Unit,
    onLockApp: () -> Unit,
) {
    val displayName = accountState.displayName.ifBlank { accountState.username.ifBlank { "مدیر سامانه" } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(GoldMatte),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = displayName.take(1),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                        val subtitle = when {
                            accountState.credentialsConfigured -> "نام کاربری: ${accountState.username} • محافظت‌شده با رمز"
                            else -> "نام کاربری و رمز عبور هنوز تنظیم نشده است"
                        }
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f))
                    }
                }
            }
        }

        item { HubMenuRow("ساختار سازمانی و پرونده نیروها", "۱۱ مدیریت، زیرواحدها و مسئولیت‌های چندگانه", Icons.Rounded.AccountTree, onClick = onNavigateToOrg) }
        item { HubMenuRow("تقویم شمسی یکپارچه", "نمای ماهانه، هفتگی و روزانه تمام موعدها", Icons.Rounded.CalendarMonth, onClick = onNavigateToCalendar) }
        item { HubMenuRow("گزارش‌گیری و ارزیابی عملکرد", "تحلیل مدیریت‌ها و خروجی PDF و Excel", Icons.Rounded.Assessment, onClick = onNavigateToReports) }
        item {
            HubMenuRow(
                "اعلان‌ها و پیام‌ها",
                if (unreadNotificationsCount > 0) "${unreadNotificationsCount.toPersianDigits()} اعلان خوانده‌نشده" else "همه اعلان‌ها خوانده شده",
                Icons.Rounded.Notifications,
                badge = if (unreadNotificationsCount > 0) unreadNotificationsCount.toPersianDigits() else null,
                onClick = onNavigateToNotifications,
            )
        }
        item { HubMenuRow("تاریخچه فعالیت‌ها (Audit Log)", "ثبت غیرقابل ویرایش تمام عملیات سامانه", Icons.Rounded.History, onClick = onNavigateToActivityLogs) }
        item { HubMenuRow("تنظیمات سامانه و اندیکاتور", "الگوی شماره‌گذاری، امنیت ورود و پوسته", Icons.Rounded.Settings, onClick = onNavigateToSettings) }

        item {
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onOpenCredentialSetup,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("manage_local_account_button"),
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.ManageAccounts, null)
                Spacer(Modifier.width(8.dp))
                Text(if (accountState.credentialsConfigured) "تغییر نام کاربری یا رمز عبور" else "تعیین نام کاربری و رمز عبور")
            }
        }

        if (accountState.credentialsConfigured) {
            item {
                OutlinedButton(
                    onClick = onLockApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("lock_app_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("قفل سامانه و خروج از نشست")
                }
            }
        }
    }
}

@Composable
private fun HubMenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badge: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (badge != null) {
                StatusPill(badge, StatusTone.GOLD)
                Spacer(Modifier.width(6.dp))
            }
            Icon(Icons.Rounded.ChevronLeft, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "خوانده‌نشده: ${notifications.count { !it.read }.toPersianDigits()}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onMarkAllRead) {
                Icon(Icons.Rounded.DoneAll, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("خواندن همه")
            }
        }
        if (notifications.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Notifications,
                title = "اعلانی وجود ندارد",
                subtitle = "اعلان‌های مأموریت، ارجاع نامه، جلسه و مصوبات اینجا نمایش داده می‌شوند.",
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
                items(notifications, key = { it.id }) { n ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (n.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, if (n.read) MaterialTheme.colorScheme.outlineVariant else GoldMatte.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (!n.read) onMarkRead(n.id) },
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                StatusPill(NotificationCategory.safeParse(n.category).labelFa, if (n.read) StatusTone.NEUTRAL else StatusTone.GOLD)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text(n.dateJalali.toPersianDigits(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityLogsScreen(logs: List<ActivityLog>) {
    if (logs.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(
                icon = Icons.Rounded.History,
                title = "سابقه‌ای ثبت نشده است",
                subtitle = "تمام تغییرات سامانه به‌صورت امن و غیرقابل حذف ثبت می‌شوند.",
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(logs, key = { it.id }) { log ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${log.action} • ${log.entityTitle}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            StatusPill(log.entityType, StatusTone.INFO)
                        }
                        if (log.details.isNotBlank()) {
                            Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${log.actorName} | ${log.dateJalali.toPersianDigits()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: WorkspaceSettings,
    accountState: LocalAccountState,
    onSaveSettings: (WorkspaceSettings) -> Unit,
    onOpenCredentialSetup: () -> Unit,
    onToggleRequireSetup: (Boolean) -> Unit,
    onLockApp: () -> Unit,
) {
    var orgTitle by remember(settings.organizationTitle) { mutableStateOf(settings.organizationTitle) }
    var prefix by remember(settings.indicatorPrefix) { mutableStateOf(settings.indicatorPrefix) }
    var year by remember(settings.indicatorYear) { mutableStateOf(settings.indicatorYear) }
    var notificationsEnabled by remember(settings.notificationsEnabled) { mutableStateOf(settings.notificationsEnabled) }
    var darkTheme by remember(settings.darkTheme) { mutableStateOf(settings.darkTheme) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("امنیت و حساب کاربری محلی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (accountState.credentialsConfigured) {
                            "نام کاربری فعال: ${accountState.username} (رمز عبور به‌صورت امن هش‌شده روی دستگاه ذخیره است)"
                        } else {
                            "هنوز نام کاربری و رمز عبور تعیین نشده است. از ورود بعدی برنامه تکمیل آن را الزامی می‌کند."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!accountState.credentialsConfigured) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("الزام تعیین رمز در ورود بعدی", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(
                                checked = accountState.requireSetupNextLaunch,
                                onCheckedChange = onToggleRequireSetup,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenCredentialSetup,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(if (accountState.credentialsConfigured) "تغییر رمز / نام کاربری" else "تعیین نام کاربری و رمز")
                        }
                        if (accountState.credentialsConfigured) {
                            OutlinedButton(
                                onClick = onLockApp,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("قفل الآن")
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("هویت سازمانی و دفتر اندیکاتور", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = orgTitle, onValueChange = { orgTitle = it }, label = { Text("عنوان معاونت") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = prefix, onValueChange = { prefix = it }, label = { Text("پیشوند اندیکاتور") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = year, onValueChange = { year = it.take(4) }, label = { Text("سال شمسی") }, modifier = Modifier.weight(1f))
                    }
                    Text(
                        text = "نمونه شماره بعدی: $year/$prefix/${settings.indicatorCounter + 1}".toPersianDigits(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DarkMode, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("پوسته تاریک مدیریتی")
                        }
                        Switch(checked = darkTheme, onCheckedChange = { darkTheme = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Notifications, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("دریافت اعلان‌های داخلی")
                        }
                        Switch(checked = notificationsEnabled, onCheckedChange = { notificationsEnabled = it })
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    onSaveSettings(
                        settings.copy(
                            organizationTitle = orgTitle.ifBlank { "معاونت سازمانی همراه‌کار" },
                            indicatorPrefix = prefix.ifBlank { "م/ح" },
                            indicatorYear = year.take(4).ifBlank { "1405" },
                            notificationsEnabled = notificationsEnabled,
                            darkTheme = darkTheme,
                        ),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("ذخیره تنظیمات سامانه")
            }
        }
    }
}
