package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.AttendanceRecord
import com.example.data.NoticeItem
import com.example.data.NoticePriority
import com.example.data.RitualSection
import com.example.data.ShakhaContentLibrary
import com.example.data.Swayamsevak
import com.example.data.UserProfile
import com.example.data.WeeklyCollection
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    profile: UserProfile?,
    members: List<Swayamsevak>,
    attendance: List<AttendanceRecord>,
    collections: List<WeeklyCollection>,
    notices: List<NoticeItem>,
    isSyncing: Boolean,
    lastSyncLabel: String,
    onSyncNow: () -> Unit,
    onSaveProfile: (shakhaName: String, nagarName: String, shakhaTime: String) -> Unit,
    onOpenRitual: (RitualSection) -> Unit,
    onOpenNotices: () -> Unit,
    onOpenMembers: () -> Unit,
    onOpenFinance: () -> Unit,
    onSignOut: () -> Unit
) {
    var showEditProfileDialog by remember { mutableStateOf(false) }

    val calendar = remember { Calendar.getInstance() }
    val currentMonth = calendar.get(Calendar.MONTH) + 1
    val currentYear = calendar.get(Calendar.YEAR)
    val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
    val dailySubhashitam = remember(dayOfYear) {
        val list = ShakhaContentLibrary.subhashitamList
        list[dayOfYear % list.size]
    }

    val activeMemberCount = members.count { it.active }
    val latestAttendance = attendance.firstOrNull()
    val thisMonthCollection = collections
        .filter { it.year == currentYear && it.month == currentMonth }
        .sumOf { it.amount }
    val urgentNotice = notices.firstOrNull { it.priorityEnum() == NoticePriority.URGENT }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Hero Sunrise Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(206.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_shakha_hero_1796625572903),
                    contentDescription = "শাখা প্রাঙ্গণ সূর্যোদয়",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                )

                // Top Row: Cloud Sync Pill + Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = !isSyncing) { onSyncNow() }
                            .testTag("home_sync_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    color = Color(0xFFFFD599),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.CloudDone,
                                    contentDescription = "ক্লাউড সিঙ্ক",
                                    tint = Color(0xFFA7F5CB),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSyncing) "সিঙ্ক হচ্ছে..." else lastSyncLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.5f)
                        ) {
                            IconButton(
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("edit_shakha_profile_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "শাখার তথ্য সম্পাদনা",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.5f)
                        ) {
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "সাইন আউট",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Shakha Info
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = profile?.shakhaName?.ifBlank { "আমার দৈনিক শাখা" } ?: "আমার দৈনিক শাখা",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val subLine = buildString {
                        if (!profile?.nagarName.isNullOrBlank()) {
                            append(profile?.nagarName)
                            append(" • ")
                        }
                        append(profile?.shakhaTime?.ifBlank { "সকাল ৬:০০ - ৭:০০" } ?: "সকাল ৬:০০ - ৭:০০")
                    }
                    Text(
                        text = subLine,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFFFDFC0)
                    )
                }
            }
        }

        // Urgent Notice Alert Banner
        if (urgentNotice != null) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenNotices() }
                        .testTag("home_urgent_notice_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Campaign,
                                contentDescription = "জরুরি বার্তা",
                                tint = MaterialTheme.colorScheme.onError
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "জরুরি বার্তা • ${urgentNotice.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = urgentNotice.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Quick Stats Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatCard(
                    title = "স্বয়ংসেবক",
                    value = "$activeMemberCount",
                    icon = Icons.Rounded.Groups,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onOpenMembers,
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    title = "শেষ উপস্থিতি",
                    value = if (latestAttendance != null) "${latestAttendance.presentCount}/${latestAttendance.totalMembers}" else "০",
                    icon = Icons.Rounded.HowToReg,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = onOpenMembers,
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    title = "মাসিক চাঁদা",
                    value = "₹${thisMonthCollection.roundToInt()}",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onOpenFinance,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Daily Subhashitam Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenRitual(RitualSection.SUBHASHITAM) }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "আজকের সুভাষিতম • ${dailySubhashitam.theme}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = dailySubhashitam.shloka,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = dailySubhashitam.meaningBn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 8 Quick Ritual Tiles (4 rows x 2 columns)
        item {
            Text(
                text = "শাখা বিধি ও সংস্কার ভাণ্ডার",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))

            val quickTiles = listOf(
                Triple(RitualSection.SHAKHA_METHOD, Icons.Rounded.Flag, "শাখা পদ্ধতি"),
                Triple(RitualSection.DHWAJ_GEET, Icons.Rounded.MusicNote, "ধ্বজ বন্দনা"),
                Triple(RitualSection.PRARTHANA, Icons.Rounded.AutoAwesome, "সংঘ প্রার্থনা"),
                Triple(RitualSection.BHOJAN_MANTRA, Icons.Rounded.Restaurant, "ভোজন মন্ত্র"),
                Triple(RitualSection.SUBHASHITAM, Icons.Rounded.FormatQuote, "সুভাষিতম"),
                Triple(RitualSection.BAUDDHIK, Icons.Rounded.MenuBook, "বৌদ্ধিক"),
                Triple(RitualSection.SURYA_NAMASKAR, Icons.Rounded.WbSunny, "সূর্য প্রণাম"),
                Triple(RitualSection.YOGASANA, Icons.Rounded.SelfImprovement, "যোগাসন")
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                quickTiles.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (section, icon, label) ->
                            QuickRitualTile(
                                title = label,
                                subtitle = section.subtitleBn,
                                icon = icon,
                                onClick = { onOpenRitual(section) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_tile_${section.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Manual Cloud Sync Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Rounded.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "ডেটা ক্লাউড সিঙ্ক",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "সমস্ত সদস্য, হাজিরা, চাঁদা ও নোট সুরক্ষিতভাবে সিঙ্ক থাকে",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(
                        onClick = onSyncNow,
                        enabled = !isSyncing,
                        modifier = Modifier.testTag("sync_now_button")
                    ) {
                        Text(if (isSyncing) "..." else "সিঙ্ক")
                    }
                }
            }
        }
    }

    if (showEditProfileDialog) {
        EditShakhaProfileDialog(
            initialName = profile?.shakhaName ?: "প্রাতঃ শাখা",
            initialNagar = profile?.nagarName ?: "",
            initialTime = profile?.shakhaTime ?: "সকাল ৬:০০ - ৭:০০",
            onDismiss = { showEditProfileDialog = false },
            onConfirm = { name, nagar, time ->
                onSaveProfile(name, nagar, time)
                showEditProfileDialog = false
            }
        )
    }
}

@Composable
private fun MetricStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = title, tint = contentColor, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickRitualTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EditShakhaProfileDialog(
    initialName: String,
    initialNagar: String,
    initialTime: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var shakhaName by remember { mutableStateOf(initialName) }
    var nagarName by remember { mutableStateOf(initialNagar) }
    var shakhaTime by remember { mutableStateOf(initialTime) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("শাখার পরিচিতি হালনাগাদ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = shakhaName,
                    onValueChange = { shakhaName = it.take(100) },
                    label = { Text("শাখার নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nagarName,
                    onValueChange = { nagarName = it.take(100) },
                    label = { Text("নগর / খণ্ড / মহল্লা") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = shakhaTime,
                    onValueChange = { shakhaTime = it.take(40) },
                    label = { Text("শাখার সময়সূচি") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(shakhaName, nagarName, shakhaTime) },
                enabled = shakhaName.isNotBlank()
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
