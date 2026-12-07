package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MediaNoteItem
import com.example.data.MediaType
import com.example.data.NoticeItem
import com.example.data.NoticePriority
import com.example.util.MediaCodecHelper
import com.example.util.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NoticesMediaScreen(
    notices: List<NoticeItem>,
    mediaItems: List<MediaNoteItem>,
    onAddNotice: (NoticeItem, Boolean) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onAddMediaItem: (MediaNoteItem) -> Unit,
    onDeleteMediaItem: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNoticeDialog by remember { mutableStateOf(false) }
    var showMediaDialog by remember { mutableStateOf(false) }
    var hasNotifPermission by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("নোটিশ ও জরুরি বার্তা") },
                    icon = { Icon(Icons.Rounded.Campaign, contentDescription = null) },
                    modifier = Modifier.testTag("notices_tab_board")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("ছবি, নোট ও ভিডিও") },
                    icon = { Icon(Icons.Rounded.PermMedia, contentDescription = null) },
                    modifier = Modifier.testTag("notices_tab_media")
                )
            }

            if (selectedTab == 0) {
                NoticeBoardSubView(
                    notices = notices,
                    hasNotifPermission = hasNotifPermission,
                    onRequestNotifPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onDeleteNotice = onDeleteNotice
                )
            } else {
                MediaNotesSubView(
                    mediaItems = mediaItems,
                    onDeleteItem = onDeleteMediaItem
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                if (selectedTab == 0) showNoticeDialog = true else showMediaDialog = true
            },
            icon = {
                Icon(
                    if (selectedTab == 0) Icons.Rounded.NotificationsActive else Icons.Rounded.CloudUpload,
                    contentDescription = null
                )
            },
            text = { Text(if (selectedTab == 0) "নতুন বার্তা" else "আপলোড / নোট") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag(if (selectedTab == 0) "add_notice_fab" else "add_media_fab")
        )
    }

    if (showNoticeDialog) {
        AddNoticeDialog(
            onDismiss = { showNoticeDialog = false },
            onPublish = { notice, sendPush ->
                onAddNotice(notice, sendPush)
                showNoticeDialog = false
            }
        )
    }

    if (showMediaDialog) {
        AddMediaNoteDialog(
            onDismiss = { showMediaDialog = false },
            onUpload = { item ->
                onAddMediaItem(item)
                showMediaDialog = false
            }
        )
    }
}

@Composable
private fun NoticeBoardSubView(
    notices: List<NoticeItem>,
    hasNotifPermission: Boolean,
    onRequestNotifPermission: () -> Unit,
    onDeleteNotice: (String) -> Unit
) {
    val context = LocalContext.current

    fun shareNotice(notice: NoticeItem) {
        val prefix = if (notice.priorityEnum() == NoticePriority.URGENT) "[জরুরি শাখা বার্তা] " else "[শাখা নোটিশ] "
        val body = buildString {
            appendLine("$prefix${notice.title}")
            if (notice.eventDate.isNotBlank()) appendLine("তারিখ/সময়: ${notice.eventDate}")
            appendLine()
            appendLine(notice.message)
            appendLine()
            appendLine("— শাখা সাথী অ্যাপ")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, notice.title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, "বার্তা শেয়ার করুন"))
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (!hasNotifPermission) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "জরুরি পুশ নোটিফিকেশন চালু করুন",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "শাখার জরুরি বার্তা তাৎক্ষণিক ফোনে পেতে অনুমতি দিন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        TextButton(
                            onClick = onRequestNotifPermission,
                            modifier = Modifier.testTag("enable_notifications_button")
                        ) {
                            Text("চালু করুন")
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ব্যাকগ্রাউন্ড পুশ চ্যানেল সক্রিয় (FCM টপিক: shakha_urgent_alerts)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        if (notices.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "নোটিশ বোর্ড খালি রয়েছে",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "নিচের 'নতুন বার্তা' বাটনে ট্যাপ করে সাধারণ বা জরুরি বার্তা প্রকাশ করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(notices, key = { it.id }) { notice ->
                val priority = notice.priorityEnum()
                val cardBg = when (priority) {
                    NoticePriority.URGENT -> MaterialTheme.colorScheme.errorContainer
                    NoticePriority.IMPORTANT -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    NoticePriority.NORMAL -> MaterialTheme.colorScheme.surface
                }
                val badgeBg = when (priority) {
                    NoticePriority.URGENT -> MaterialTheme.colorScheme.error
                    NoticePriority.IMPORTANT -> MaterialTheme.colorScheme.primary
                    NoticePriority.NORMAL -> MaterialTheme.colorScheme.surfaceVariant
                }
                val badgeText = when (priority) {
                    NoticePriority.URGENT -> MaterialTheme.colorScheme.onError
                    NoticePriority.IMPORTANT -> MaterialTheme.colorScheme.onPrimary
                    NoticePriority.NORMAL -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                                    Text(
                                        text = priority.labelBn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (notice.eventDate.isNotBlank()) {
                                    Text(
                                        text = notice.eventDate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = { shareNotice(notice) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "শেয়ার করুন", modifier = Modifier.size(19.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteNotice(notice.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "মুছুন",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = notice.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = notice.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaNotesSubView(
    mediaItems: List<MediaNoteItem>,
    onDeleteItem: (String) -> Unit
) {
    val context = LocalContext.current
    var filterType by remember { mutableStateOf<MediaType?>(null) }

    val filtered = remember(mediaItems, filterType) {
        mediaItems.filter { filterType == null || it.mediaTypeEnum() == filterType }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterType == null,
                        onClick = { filterType = null },
                        label = { Text("সব (${mediaItems.size})") }
                    )
                }
                items(MediaType.entries) { type ->
                    val count = mediaItems.count { it.mediaTypeEnum() == type }
                    FilterChip(
                        selected = filterType == type,
                        onClick = { filterType = if (filterType == type) null else type },
                        label = { Text("${type.labelBn} ($count)") }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.PermMedia,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "কোনো ছবি, নোট বা ভিডিও সংরক্ষিত নেই",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "বৌদ্ধিক নোট, শাখার ছবি বা ভিডিও যোগ করতে 'আপলোড / নোট' বাটনে ট্যাপ করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val type = item.mediaTypeEnum()
                val bitmap = remember(item.photoThumbnailBase64) {
                    MediaCodecHelper.decodeBase64ToBitmap(item.photoThumbnailBase64)
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = when (type) {
                                                MediaType.NOTE -> Icons.Rounded.Description
                                                MediaType.PHOTO -> Icons.Rounded.Image
                                                MediaType.VIDEO -> Icons.Rounded.Videocam
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${type.labelBn} • ${item.category}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { onDeleteItem(item.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "মুছুন",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (type == MediaType.PHOTO) {
                            Spacer(modifier = Modifier.height(10.dp))
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            } else if (item.mediaUri.isNotBlank()) {
                                AsyncImage(
                                    model = Uri.parse(item.mediaUri),
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }

                        if (type == MediaType.VIDEO && item.mediaUri.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        try {
                                            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(item.mediaUri)).apply {
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(viewIntent)
                                        } catch (_: Exception) {
                                            // Ignore unsupported external link
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.PlayCircle,
                                        contentDescription = "ভিডিও চালান",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "ভিডিও দেখুন / খুলুন",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = item.mediaUri,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        if (item.content.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = item.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddNoticeDialog(
    onDismiss: () -> Unit,
    onPublish: (NoticeItem, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf("") }
    var selectedPriority by remember { mutableStateOf(NoticePriority.IMPORTANT) }
    var sendPushAlert by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন নোটিশ / জরুরি বার্তা") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("গুরুত্বের স্তর:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NoticePriority.entries.forEach { priority ->
                        FilterChip(
                            selected = selectedPriority == priority,
                            onClick = { selectedPriority = priority },
                            label = { Text(priority.labelBn) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text("শিরোনাম *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notice_title_input")
                )
                OutlinedTextField(
                    value = eventDate,
                    onValueChange = { eventDate = it.take(40) },
                    label = { Text("তারিখ ও সময় (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(1500) },
                    label = { Text("বিস্তারিত বার্তা *") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notice_message_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("তাৎক্ষণিক পুশ নোটিফিকেশন পাঠান", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = sendPushAlert, onCheckedChange = { sendPushAlert = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onPublish(
                        NoticeItem(
                            title = title.trim(),
                            message = message.trim(),
                            priority = selectedPriority.name,
                            eventDate = eventDate.trim(),
                            notified = sendPushAlert
                        ),
                        sendPushAlert
                    )
                },
                enabled = title.isNotBlank() && message.isNotBlank(),
                modifier = Modifier.testTag("publish_notice_confirm_button")
            ) {
                Text("প্রকাশ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}

@Composable
private fun AddMediaNoteDialog(
    onDismiss: () -> Unit,
    onUpload: (MediaNoteItem) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedType by remember { mutableStateOf(MediaType.NOTE) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("শাখা") }
    var mediaUri by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf("") }
    var isProcessingPhoto by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker for Images
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            mediaUri = uri.toString()
            isProcessingPhoto = true
            scope.launch {
                val compressed = withContext(Dispatchers.IO) {
                    MediaCodecHelper.compressUriToBase64Thumbnail(context, uri)
                }
                photoBase64 = compressed
                isProcessingPhoto = false
            }
        }
    }

    // Zero-permission Android Photo Picker for Videos
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            mediaUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ছবি, নোট বা ভিডিও আপলোড") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MediaType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = {
                                selectedType = type
                                mediaUri = ""
                                photoBase64 = ""
                            },
                            label = { Text(type.labelBn) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text("শিরোনাম *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("media_title_input")
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it.take(50) },
                    label = { Text("বিভাগ (শাখা / বৌদ্ধিক / উৎসব / সেবা)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedType == MediaType.PHOTO) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_photo_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (photoBase64.isNotBlank()) "ছবি নির্বাচিত হয়েছে (পরিবর্তন করুন)" else "গ্যালারি থেকে ছবি বাছুন")
                    }
                    if (isProcessingPhoto) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ছবি প্রস্তুত হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else if (selectedType == MediaType.VIDEO) {
                    OutlinedButton(
                        onClick = {
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_video_button")
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (mediaUri.isNotBlank()) "ভিডিও নির্বাচিত (পরিবর্তন করুন)" else "গ্যালারি থেকে ভিডিও বাছুন")
                    }
                    OutlinedTextField(
                        value = mediaUri,
                        onValueChange = { mediaUri = it.take(500) },
                        label = { Text("অথবা ভিডিও লিংক (YouTube / Drive)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it.take(3000) },
                    label = { Text(if (selectedType == MediaType.NOTE) "বিস্তারিত নোট *" else "বিবরণ / ক্যাপশন") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onUpload(
                        MediaNoteItem(
                            title = title.trim(),
                            content = content.trim(),
                            mediaType = selectedType.name,
                            mediaUri = mediaUri.trim(),
                            photoThumbnailBase64 = photoBase64,
                            category = category.trim().ifBlank { "শাখা" }
                        )
                    )
                },
                enabled = title.isNotBlank() && !isProcessingPhoto,
                modifier = Modifier.testTag("upload_media_confirm_button")
            ) {
                Text("আপলোড ও সিঙ্ক করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
