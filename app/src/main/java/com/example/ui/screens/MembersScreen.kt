package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AgeGroup
import com.example.data.AttendanceRecord
import com.example.data.Swayamsevak
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun MembersScreen(
    members: List<Swayamsevak>,
    attendanceRecords: List<AttendanceRecord>,
    onAddMember: (Swayamsevak) -> Unit,
    onUpdateMember: (Swayamsevak) -> Unit,
    onDeleteMember: (String) -> Unit,
    onSaveAttendance: (
        dateKey: String,
        year: Int,
        month: Int,
        presentMemberIds: List<String>,
        totalMembers: Int,
        notes: String
    ) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingMember by remember { mutableStateOf<Swayamsevak?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("তথ্যভাণ্ডার (${members.size})") },
                    icon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
                    modifier = Modifier.testTag("members_tab_directory")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("উপস্থিতি") },
                    icon = { Icon(Icons.Rounded.HowToReg, contentDescription = null) },
                    modifier = Modifier.testTag("members_tab_attendance")
                )
            }

            if (selectedTab == 0) {
                DirectorySubView(
                    members = members,
                    onEdit = { editingMember = it },
                    onDelete = onDeleteMember
                )
            } else {
                AttendanceSubView(
                    members = members.filter { it.active },
                    attendanceRecords = attendanceRecords,
                    onSaveAttendance = onSaveAttendance
                )
            }
        }

        if (selectedTab == 0) {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                text = { Text("নতুন সদস্য") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_member_fab")
            )
        }
    }

    if (showAddDialog) {
        MemberFormDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = {
                onAddMember(it)
                showAddDialog = false
            }
        )
    }

    if (editingMember != null) {
        MemberFormDialog(
            initial = editingMember,
            onDismiss = { editingMember = null },
            onSave = {
                onUpdateMember(it)
                editingMember = null
            }
        )
    }
}

@Composable
private fun DirectorySubView(
    members: List<Swayamsevak>,
    onEdit: (Swayamsevak) -> Unit,
    onDelete: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<AgeGroup?>(null) }
    var deleteCandidate by remember { mutableStateOf<Swayamsevak?>(null) }

    val filtered = remember(members, searchQuery, selectedGroup) {
        members.filter { m ->
            val matchesGroup = selectedGroup == null || m.ageGroupEnum() == selectedGroup
            val matchesQuery = searchQuery.isBlank() ||
                m.name.contains(searchQuery, ignoreCase = true) ||
                m.phone.contains(searchQuery, ignoreCase = true) ||
                m.responsibility.contains(searchQuery, ignoreCase = true)
            matchesGroup && matchesQuery
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("নাম, ফোন বা দায়িত্ব দিয়ে খুঁজুন...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "খুঁজুন") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("member_search_input")
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedGroup == null,
                    onClick = { selectedGroup = null },
                    label = { Text("সকল বর্গ (${members.size})") }
                )
            }
            items(AgeGroup.entries) { group ->
                val count = members.count { it.ageGroupEnum() == group }
                FilterChip(
                    selected = selectedGroup == group,
                    onClick = { selectedGroup = if (selectedGroup == group) null else group },
                    label = { Text("${group.labelBn} ($count)") }
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (members.isEmpty()) "এখনও কোনো স্বয়ংসেবক যোগ করা হয়নি" else "খোঁজা অনুযায়ী কোনো সদস্য পাওয়া যায়নি",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "নিচের 'নতুন সদস্য' বাটনে ট্যাপ করে স্বয়ংসেবক তথ্যভাণ্ডার তৈরি করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { member ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = member.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = member.ageGroupEnum().labelBn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (member.responsibility.isNotBlank()) {
                                        Text(
                                            text = member.responsibility,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    if (member.bloodGroup.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.errorContainer
                                        ) {
                                            Text(
                                                text = member.bloodGroup,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                if (member.phone.isNotBlank() || member.address.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = listOf(member.phone, member.address).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (member.phone.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${member.phone}"))
                                        context.startActivity(dialIntent)
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Call,
                                        contentDescription = "কল করুন",
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                            IconButton(onClick = { onEdit(member) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা")
                            }
                            IconButton(onClick = { deleteCandidate = member }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "মুছে ফেলুন",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("সদস্য মুছে ফেলুন?") },
            text = { Text("${deleteCandidate!!.name}-কে স্বয়ংসেবক তালিকা থেকে স্থায়ীভাবে মুছে ফেলতে চান?") },
            confirmButton = {
                Button(onClick = {
                    onDelete(deleteCandidate!!.id)
                    deleteCandidate = null
                }) { Text("হ্যাঁ, মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun AttendanceSubView(
    members: List<Swayamsevak>,
    attendanceRecords: List<AttendanceRecord>,
    onSaveAttendance: (String, Int, Int, List<String>, Int, String) -> Unit
) {
    var dayOffset by remember { mutableIntStateOf(0) }
    val selectedCal = remember(dayOffset) {
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
    }
    val dateKey = remember(selectedCal) {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(selectedCal.time)
    }
    val displayDate = remember(selectedCal) {
        SimpleDateFormat("dd MMM yyyy (EEE)", Locale.getDefault()).format(selectedCal.time)
    }
    val year = selectedCal.get(Calendar.YEAR)
    val month = selectedCal.get(Calendar.MONTH) + 1

    val existingRecord = remember(attendanceRecords, dateKey) {
        attendanceRecords.firstOrNull { it.dateKey == dateKey }
    }

    val presentIds = remember { mutableStateListOf<String>() }
    var notes by remember { mutableStateOf("") }

    LaunchedEffect(dateKey, existingRecord) {
        presentIds.clear()
        if (existingRecord != null) {
            presentIds.addAll(existingRecord.presentMemberIds)
            notes = existingRecord.notes
        } else {
            notes = ""
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Date selector card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { dayOffset -= 1 }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "আগের দিন")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = displayDate,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "উপস্থিত: ${presentIds.size} / ${members.size} জন",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { if (dayOffset < 0) dayOffset += 1 },
                            enabled = dayOffset < 0
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের দিন")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                presentIds.clear()
                                presentIds.addAll(members.map { it.id })
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("সকলকে উপস্থিত")
                        }
                        OutlinedButton(
                            onClick = { presentIds.clear() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("মুছে ফেলুন")
                        }
                    }
                }
            }
        }

        if (members.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "উপস্থিতি নেওয়ার আগে 'তথ্যভাণ্ডার' ট্যাবে অন্তত একজন স্বয়ংসেবক যোগ করুন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(members, key = { it.id }) { member ->
                val isPresent = presentIds.contains(member.id)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPresent)
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                        else
                            MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (isPresent) presentIds.remove(member.id) else presentIds.add(member.id)
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isPresent,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    if (!presentIds.contains(member.id)) presentIds.add(member.id)
                                } else {
                                    presentIds.remove(member.id)
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = member.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${member.ageGroupEnum().labelBn} • ${member.responsibility.ifBlank { "স্বয়ংসেবক" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isPresent) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "উপস্থিত",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = { Text("আজকের শাখা মন্তব্য (ঐচ্ছিক)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onSaveAttendance(
                            dateKey,
                            year,
                            month,
                            presentIds.toList(),
                            members.size,
                            notes
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_attendance_button")
                ) {
                    Text("উপস্থিতি সংরক্ষণ ও সিঙ্ক করুন", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Attendance History
        if (attendanceRecords.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "পূর্ববর্তী উপস্থিতির ইতিহাস (${attendanceRecords.size} দিন)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(attendanceRecords.take(15), key = { it.id }) { rec ->
                val pct = if (rec.totalMembers > 0) (rec.presentCount * 100) / rec.totalMembers else 0
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rec.dateKey,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (rec.notes.isNotBlank()) {
                                Text(
                                    text = rec.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "${rec.presentCount}/${rec.totalMembers} ($pct%)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberFormDialog(
    initial: Swayamsevak?,
    onDismiss: () -> Unit,
    onSave: (Swayamsevak) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time) }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var selectedGroup by remember { mutableStateOf(initial?.ageGroupEnum() ?: AgeGroup.TARUN) }
    var responsibility by remember { mutableStateOf(initial?.responsibility ?: "স্বয়ংসেবক") }
    var bloodGroup by remember { mutableStateOf(initial?.bloodGroup ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "নতুন স্বয়ংসেবক যোগ করুন" else "সদস্যের তথ্য সম্পাদনা") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("পূর্ণ নাম *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("member_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(25) },
                    label = { Text("মোবাইল নম্বর") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("বর্গ নির্বাচন করুন:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AgeGroup.entries) { group ->
                        FilterChip(
                            selected = selectedGroup == group,
                            onClick = { selectedGroup = group },
                            label = { Text(group.labelBn) }
                        )
                    }
                }
                OutlinedTextField(
                    value = responsibility,
                    onValueChange = { responsibility = it.take(60) },
                    label = { Text("দায়িত্ব (যেমন: গটনায়ক, মুখ্যশিক্ষক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bloodGroup,
                        onValueChange = { bloodGroup = it.take(12) },
                        label = { Text("রক্তের গ্রুপ") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it.take(200) },
                    label = { Text("ঠিকানা") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val member = (initial ?: Swayamsevak(joinedDate = today, active = true)).copy(
                        name = name.trim(),
                        phone = phone.trim(),
                        address = address.trim(),
                        ageGroup = selectedGroup.name,
                        responsibility = responsibility.trim(),
                        bloodGroup = bloodGroup.trim()
                    )
                    onSave(member)
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_member_confirm_button")
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
