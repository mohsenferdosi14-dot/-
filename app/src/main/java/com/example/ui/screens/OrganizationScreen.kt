package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.JalaliDateUtils
import com.example.core.toPersianDigits
import com.example.data.AccessRole
import com.example.data.Assignment
import com.example.data.AssignmentRole
import com.example.data.Employee
import com.example.data.Mission
import com.example.data.OrgLevel
import com.example.data.OrgUnit
import com.example.data.OrganizationSeedData
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PersianDropdownSelector
import com.example.ui.components.StatusPill
import com.example.ui.components.StatusTone
import com.example.ui.theme.GoldMatte

@Composable
fun OrganizationScreen(
    units: List<OrgUnit>,
    employees: List<Employee>,
    assignments: List<Assignment>,
    missions: List<Mission>,
    onSaveUnit: (OrgUnit, Boolean) -> Unit,
    onDeleteUnit: (OrgUnit) -> Unit,
    onSaveEmployee: (Employee, Boolean) -> Unit,
    onDeleteEmployee: (Employee) -> Unit,
    onSaveAssignment: (Assignment, Boolean) -> Unit,
    onDeleteAssignment: (Assignment) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedUnitId by remember { mutableStateOf<String?>(null) }

    var editingUnit by remember { mutableStateOf<Pair<OrgUnit, Boolean>?>(null) }
    var deletingUnit by remember { mutableStateOf<OrgUnit?>(null) }
    var editingEmployee by remember { mutableStateOf<Pair<Employee, Boolean>?>(null) }
    var deletingEmployee by remember { mutableStateOf<Employee?>(null) }
    var addingAssignmentFor by remember { mutableStateOf<Employee?>(null) }

    val topUnits = remember(units, searchQuery) {
        units.filter {
            (it.level == OrgLevel.DIRECTORATE.name || it.level == OrgLevel.OFFICE.name) &&
                (searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true) ||
                    assignments.any { a -> a.unitId == it.id && a.employeeName.contains(searchQuery, ignoreCase = true) })
        }.sortedBy { it.orderIndex }
    }

    val filteredEmployees = remember(employees, assignments, searchQuery) {
        employees.filter { emp ->
            searchQuery.isBlank() ||
                emp.fullName.contains(searchQuery, ignoreCase = true) ||
                emp.personnelCode.contains(searchQuery, ignoreCase = true) ||
                assignments.any { it.employeeId == emp.id && (it.title.contains(searchQuery, ignoreCase = true) || it.unitName.contains(searchQuery, ignoreCase = true)) }
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (selectedTab == 0) {
                        editingUnit = OrgUnit(
                            level = OrgLevel.DIRECTORATE.name,
                            parentId = OrganizationSeedData.rootDeputyId,
                            code = (topUnits.size + 1).toString().padStart(2, '0'),
                            orderIndex = (units.size + 1).toLong(),
                        ) to true
                    } else {
                        editingEmployee = Employee(
                            startDateJalali = JalaliDateUtils.today().toIsoKey(),
                            accessRole = AccessRole.SPECIALIST.name,
                        ) to true
                    }
                },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == 0) Icons.Rounded.Add else Icons.Rounded.PersonAdd,
                        contentDescription = null,
                    )
                },
                text = { Text(if (selectedTab == 0) "افزودن واحد" else "افزودن نیرو") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("org_fab_button"),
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
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("ساختار مدیریت‌ها (${topUnits.size.toPersianDigits()})", "پرونده نیروها (${employees.size.toPersianDigits()})").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 2),
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(if (selectedTab == 0) "جست‌وجوی مدیریت، زیرواحد یا مدیر..." else "جست‌وجوی نام، کد پرسنلی یا سمت...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "جست‌وجو") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("org_search_input"),
            )
            Spacer(Modifier.height(12.dp))

            if (selectedTab == 0) {
                if (topUnits.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.AccountTree,
                        title = "واحد سازمانی یافت نشد",
                        subtitle = "برای ایجاد مدیریت یا واحد جدید از دکمه پایین استفاده کنید.",
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 96.dp),
                    ) {
                        items(topUnits, key = { it.id }) { dir ->
                            val isExpanded = expandedUnitId == dir.id
                            val subUnits = units.filter { it.parentId == dir.id }.sortedBy { it.orderIndex }
                            val dirAssignments = assignments.filter { it.unitId == dir.id }
                            val director = dirAssignments.firstOrNull { it.assignmentRole == AssignmentRole.DIRECTOR.name }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { expandedUnitId = if (isExpanded) null else dir.id },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = dir.code.ifBlank { "—" }.toPersianDigits(),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = dir.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = director?.let { "${it.employeeName} • ${dirAssignments.size.toPersianDigits()} عضو • ${subUnits.size.toPersianDigits()} زیرواحد" }
                                                    ?: "${dirAssignments.size.toPersianDigits()} عضو • ${subUnits.size.toPersianDigits()} زیرواحد",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (!dir.active) {
                                            StatusPill("غیرفعال", StatusTone.NEUTRAL)
                                        }
                                        IconButton(onClick = { expandedUnitId = if (isExpanded) null else dir.id }) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = "باز و بسته کردن",
                                            )
                                        }
                                    }

                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(modifier = Modifier.padding(top = 12.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                TextButton(
                                                    onClick = { editingUnit = dir to false },
                                                ) {
                                                    Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("ویرایش")
                                                }
                                                TextButton(
                                                    onClick = {
                                                        editingUnit = OrgUnit(
                                                            level = OrgLevel.SUBUNIT.name,
                                                            parentId = dir.id,
                                                            code = "${dir.code}-${subUnits.size + 1}",
                                                            proposed = true,
                                                            orderIndex = (units.size + 1).toLong(),
                                                        ) to true
                                                    },
                                                ) {
                                                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("زیرواحد جدید")
                                                }
                                                TextButton(onClick = { deletingUnit = dir }) {
                                                    Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("حذف", color = MaterialTheme.colorScheme.error)
                                                }
                                            }

                                            if (dirAssignments.isNotEmpty()) {
                                                Text(
                                                    text = "اعضا و مسئولان",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(vertical = 4.dp),
                                                )
                                                dirAssignments.forEach { asg ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(Icons.Rounded.Badge, null, tint = GoldMatte, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(
                                                                text = "${asg.employeeName} — ${asg.title}",
                                                                style = MaterialTheme.typography.bodySmall,
                                                            )
                                                        }
                                                        StatusPill(
                                                            label = AssignmentRole.safeParse(asg.assignmentRole).labelFa,
                                                            tone = if (asg.assignmentRole == AssignmentRole.DIRECTOR.name) StatusTone.GOLD else StatusTone.INFO,
                                                        )
                                                    }
                                                }
                                            }

                                            if (subUnits.isNotEmpty()) {
                                                Spacer(Modifier.height(8.dp))
                                                Text(
                                                    text = "زیرواحدها (${subUnits.size.toPersianDigits()})",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(vertical = 4.dp),
                                                )
                                                subUnits.forEach { sub ->
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 3.dp),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(sub.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                                                if (sub.proposed) {
                                                                    Text("پیشنهادی • قابل تأیید یا ویرایش", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                                                }
                                                            }
                                                            if (sub.proposed) {
                                                                IconButton(
                                                                    onClick = { onSaveUnit(sub.copy(proposed = false), false) },
                                                                ) {
                                                                    Icon(Icons.Rounded.CheckCircle, "تأیید زیرواحد", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                                                }
                                                            }
                                                            IconButton(onClick = { editingUnit = sub to false }) {
                                                                Icon(Icons.Rounded.Edit, "ویرایش زیرواحد", modifier = Modifier.size(18.dp))
                                                            }
                                                            IconButton(onClick = { deletingUnit = sub }) {
                                                                Icon(Icons.Rounded.DeleteOutline, "حذف زیرواحد", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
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
                    }
                }
            } else {
                if (filteredEmployees.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Groups,
                        title = "نیرویی یافت نشد",
                        subtitle = "برای ثبت پرونده جدید از دکمه پایین استفاده کنید.",
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 96.dp),
                    ) {
                        items(filteredEmployees, key = { it.id }) { emp ->
                            val empAssignments = assignments.filter { it.employeeId == emp.id }
                            val empMissionsCount = missions.count {
                                it.ownerName == emp.fullName || emp.fullName in it.memberNames
                            }
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = emp.fullName.take(1),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(emp.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Spacer(Modifier.width(8.dp))
                                                if (empAssignments.size > 1) {
                                                    StatusPill("${empAssignments.size.toPersianDigits()} مسئولیت", StatusTone.GOLD)
                                                }
                                            }
                                            Text(
                                                text = "${AccessRole.safeParse(emp.accessRole).labelFa} • ${empMissionsCount.toPersianDigits()} مأموریت",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(onClick = { editingEmployee = emp to false }) {
                                            Icon(Icons.Rounded.Edit, "ویرایش پرونده", modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { deletingEmployee = emp }) {
                                            Icon(Icons.Rounded.DeleteOutline, "حذف پرونده", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                        }
                                    }

                                    Spacer(Modifier.height(8.dp))
                                    empAssignments.forEach { asg ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(asg.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                                    Text(asg.unitName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                IconButton(onClick = { onDeleteAssignment(asg) }) {
                                                    Icon(Icons.Rounded.DeleteOutline, "حذف سمت", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                    TextButton(onClick = { addingAssignmentFor = emp }) {
                                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("افزودن مسئولیت به همین پروفایل")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingUnit?.let { (unit, isNew) ->
        UnitEditorDialog(
            unit = unit,
            isNew = isNew,
            onSave = {
                onSaveUnit(it, isNew)
                editingUnit = null
            },
            onDismiss = { editingUnit = null },
        )
    }

    deletingUnit?.let { unit ->
        ConfirmDeleteDialog(
            title = "حذف واحد سازمانی",
            message = "آیا از حذف «${unit.name}» اطمینان دارید؟",
            onConfirm = {
                onDeleteUnit(unit)
                deletingUnit = null
            },
            onDismiss = { deletingUnit = null },
        )
    }

    editingEmployee?.let { (emp, isNew) ->
        EmployeeEditorDialog(
            employee = emp,
            isNew = isNew,
            onSave = {
                onSaveEmployee(it, isNew)
                editingEmployee = null
            },
            onDismiss = { editingEmployee = null },
        )
    }

    deletingEmployee?.let { emp ->
        ConfirmDeleteDialog(
            title = "حذف پرونده نیرو",
            message = "آیا از حذف پرونده «${emp.fullName}» اطمینان دارید؟",
            onConfirm = {
                onDeleteEmployee(emp)
                deletingEmployee = null
            },
            onDismiss = { deletingEmployee = null },
        )
    }

    addingAssignmentFor?.let { emp ->
        val dirOptions = units.filter { it.level == OrgLevel.DIRECTORATE.name || it.level == OrgLevel.OFFICE.name }
        if (dirOptions.isNotEmpty()) {
            AssignmentEditorDialog(
                employee = emp,
                unitOptions = dirOptions,
                onSave = {
                    onSaveAssignment(it, true)
                    addingAssignmentFor = null
                },
                onDismiss = { addingAssignmentFor = null },
            )
        } else {
            addingAssignmentFor = null
        }
    }
}

@Composable
private fun UnitEditorDialog(
    unit: OrgUnit,
    isNew: Boolean,
    onSave: (OrgUnit) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(unit.name) }
    var code by remember { mutableStateOf(unit.code) }
    var description by remember { mutableStateOf(unit.description) }
    var active by remember { mutableStateOf(unit.active) }
    var proposed by remember { mutableStateOf(unit.proposed) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "ثبت واحد سازمانی" else "ویرایش واحد سازمانی") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام واحد / مدیریت *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("کد سازمانی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("فعال")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = !proposed, onCheckedChange = { proposed = !it })
                    Text("تأییدشده در چارت رسمی")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(unit.copy(name = name, code = code, description = description, active = active, proposed = proposed)) },
                enabled = name.isNotBlank(),
            ) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}

@Composable
private fun EmployeeEditorDialog(
    employee: Employee,
    isNew: Boolean,
    onSave: (Employee) -> Unit,
    onDismiss: () -> Unit,
) {
    var fullName by remember { mutableStateOf(employee.fullName) }
    var phone by remember { mutableStateOf(employee.phone) }
    var personnelCode by remember { mutableStateOf(employee.personnelCode) }
    var manager by remember { mutableStateOf(employee.directManagerName) }
    var startDate by remember { mutableStateOf(employee.startDateJalali) }
    var role by remember { mutableStateOf(AccessRole.safeParse(employee.accessRole)) }
    var notes by remember { mutableStateOf(employee.notes) }
    var active by remember { mutableStateOf(employee.active) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "ثبت پرونده نیروی جدید" else "ویرایش پرونده نیرو") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("نام و نام خانوادگی *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره تماس") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = personnelCode, onValueChange = { personnelCode = it }, label = { Text("کد پرسنلی") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = manager, onValueChange = { manager = it }, label = { Text("مدیر مستقیم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("تاریخ شروع همکاری (شمسی)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                PersianDropdownSelector(
                    label = "سطح دسترسی",
                    selectedText = role.labelFa,
                    options = AccessRole.entries.map { it.labelFa },
                    onOptionSelected = { lbl -> role = AccessRole.entries.first { it.labelFa == lbl } },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات پرونده") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("وضعیت فعال")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        employee.copy(
                            fullName = fullName,
                            phone = phone,
                            personnelCode = personnelCode,
                            directManagerName = manager,
                            startDateJalali = startDate,
                            accessRole = role.name,
                            notes = notes,
                            active = active,
                        ),
                    )
                },
                enabled = fullName.isNotBlank(),
            ) { Text("ذخیره پرونده") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}

@Composable
private fun AssignmentEditorDialog(
    employee: Employee,
    unitOptions: List<OrgUnit>,
    onSave: (Assignment) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedUnit by remember { mutableStateOf(unitOptions.first()) }
    var title by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(AssignmentRole.STAFF) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن مسئولیت برای ${employee.fullName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PersianDropdownSelector(
                    label = "مدیریت / واحد",
                    selectedText = selectedUnit.name,
                    options = unitOptions.map { it.name },
                    onOptionSelected = { nm -> selectedUnit = unitOptions.first { it.name == nm } },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان سمت / مسئولیت *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                PersianDropdownSelector(
                    label = "نوع مسئولیت",
                    selectedText = role.labelFa,
                    options = AssignmentRole.entries.map { it.labelFa },
                    onOptionSelected = { lbl -> role = AssignmentRole.entries.first { it.labelFa == lbl } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Assignment(
                            employeeId = employee.id,
                            employeeName = employee.fullName,
                            unitId = selectedUnit.id,
                            unitName = selectedUnit.name,
                            title = title,
                            assignmentRole = role.name,
                            primaryRole = false,
                            approved = true,
                        ),
                    )
                },
                enabled = title.isNotBlank(),
            ) { Text("اتصال به پروفایل") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}
