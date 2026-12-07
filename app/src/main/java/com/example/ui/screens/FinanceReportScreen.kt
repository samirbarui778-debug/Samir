package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AgeGroup
import com.example.data.CollectionCategory
import com.example.data.UserProfile
import com.example.data.WeeklyCollection
import com.example.viewmodel.AnnualReportSummary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private val monthShortBn = listOf("জানু", "ফেব", "মার্চ", "এপ্রি", "মে", "জুন", "জুলা", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে")

@Composable
fun FinanceReportScreen(
    profile: UserProfile?,
    collections: List<WeeklyCollection>,
    onAddCollection: (WeeklyCollection) -> Unit,
    onDeleteCollection: (String) -> Unit,
    buildReportForYear: (Int) -> AnnualReportSummary
) {
    var selectedTab by remember { mutableIntStateOf(0) }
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
                    text = { Text("সাপ্তাহিক চাঁদা") },
                    icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                    modifier = Modifier.testTag("finance_tab_collections")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("বার্ষিক প্রতিবেদন") },
                    icon = { Icon(Icons.Rounded.Assessment, contentDescription = null) },
                    modifier = Modifier.testTag("finance_tab_report")
                )
            }

            if (selectedTab == 0) {
                WeeklyCollectionSubView(
                    collections = collections,
                    onDelete = onDeleteCollection
                )
            } else {
                AnnualReportSubView(
                    profile = profile,
                    buildReportForYear = buildReportForYear
                )
            }
        }

        if (selectedTab == 0) {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("চাঁদা যোগ করুন") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_collection_fab")
            )
        }
    }

    if (showAddDialog) {
        AddCollectionDialog(
            onDismiss = { showAddDialog = false },
            onSave = {
                onAddCollection(it)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun WeeklyCollectionSubView(
    collections: List<WeeklyCollection>,
    onDelete: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<CollectionCategory?>(null) }
    var deleteCandidate by remember { mutableStateOf<WeeklyCollection?>(null) }

    val filtered = remember(collections, selectedCategory) {
        collections.filter { selectedCategory == null || it.categoryEnum() == selectedCategory }
    }
    val totalAmount = remember(filtered) { filtered.sumOf { it.amount } }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = selectedCategory?.labelBn ?: "মোট সংগৃহীত নিধি",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "₹ ${String.format(Locale.getDefault(), "%.2f", totalAmount)}",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "মোট এন্ট্রি: ${filtered.size} টি",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("সব বিভাগ") }
                    )
                }
                items(CollectionCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.labelBn) }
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
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "এখনও কোনো সাপ্তাহিক চাঁদা বা নিধি নথিভুক্ত হয়নি",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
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
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = item.categoryEnum().labelBn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = item.dateKey,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.donorName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = item.weekLabel + if (item.notes.isNotBlank()) " • ${item.notes}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "₹${item.amount.roundToInt()}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            IconButton(
                                onClick = { deleteCandidate = item },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "এন্ট্রি মুছুন",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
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
            title = { Text("হিসাব মুছে ফেলুন?") },
            text = { Text("${deleteCandidate!!.donorName} (₹${deleteCandidate!!.amount.roundToInt()}) এন্ট্রিটি মুছতে চান?") },
            confirmButton = {
                Button(onClick = {
                    onDelete(deleteCandidate!!.id)
                    deleteCandidate = null
                }) { Text("মুছুন") }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun AnnualReportSubView(
    profile: UserProfile?,
    buildReportForYear: (Int) -> AnnualReportSummary
) {
    val context = LocalContext.current
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var selectedYear by remember { mutableIntStateOf(currentYear) }
    val report = remember(selectedYear, buildReportForYear) { buildReportForYear(selectedYear) }

    fun shareAnnualReport() {
        val shakha = profile?.shakhaName?.ifBlank { "দৈনিক শাখা" } ?: "দৈনিক শাখা"
        val summaryText = buildString {
            appendLine("=== $shakha — বার্ষিক প্রতিবেদন ($selectedYear) ===")
            if (!profile?.nagarName.isNullOrBlank()) appendLine("নগর/খণ্ড: ${profile?.nagarName}")
            appendLine()
            appendLine("১. মোট সক্রিয় স্বয়ংসেবক: ${report.totalActiveMembers} জন")
            AgeGroup.entries.forEach { group ->
                appendLine("   • ${group.labelBn}: ${report.membersByAgeGroup[group] ?: 0} জন")
            }
            appendLine()
            appendLine("২. উপস্থিতি পরিসংখ্যান:")
            appendLine("   • মোট শাখা দিবস: ${report.totalShakhaDays} দিন")
            appendLine("   • গড় উপস্থিতি: ${String.format(Locale.getDefault(), "%.1f", report.averageAttendance)} জন (${report.averageAttendancePercent.roundToInt()}%)")
            appendLine()
            appendLine("৩. আর্থিক ও চাঁদা সংগ্রহ:")
            appendLine("   • বার্ষিক মোট সংগ্রহ: ₹${String.format(Locale.getDefault(), "%.2f", report.totalCollectionAmount)}")
            CollectionCategory.entries.forEach { cat ->
                appendLine("   • ${cat.labelBn}: ₹${(report.categoryTotals[cat] ?: 0.0).roundToInt()}")
            }
            appendLine()
            appendLine("— শাখা সাথী অ্যাপ থেকে তৈরি")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "$shakha বার্ষিক প্রতিবেদন $selectedYear")
            putExtra(Intent.EXTRA_TEXT, summaryText)
        }
        context.startActivity(Intent.createChooser(intent, "বার্ষিক প্রতিবেদন শেয়ার করুন"))
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Year Selector Header
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { selectedYear -= 1 }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "আগের বছর")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "বার্ষিক প্রতিবেদন — $selectedYear",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = profile?.shakhaName?.ifBlank { "দৈনিক শাখা" } ?: "দৈনিক শাখা",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { selectedYear += 1 }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "পরের বছর")
                    }
                }
            }
        }

        // KPI Grid
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ReportKpiBox(
                    label = "মোট শাখা দিবস",
                    value = "${report.totalShakhaDays}",
                    modifier = Modifier.weight(1f)
                )
                ReportKpiBox(
                    label = "গড় উপস্থিতি",
                    value = "${String.format(Locale.getDefault(), "%.1f", report.averageAttendance)} (${report.averageAttendancePercent.roundToInt()}%)",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ReportKpiBox(
                    label = "সক্রিয় সদস্য",
                    value = "${report.totalActiveMembers} জন",
                    modifier = Modifier.weight(1f)
                )
                ReportKpiBox(
                    label = "বার্ষিক মোট সংগ্রহ",
                    value = "₹${report.totalCollectionAmount.roundToInt()}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Monthly Collections Bar Chart (Compose Canvas)
        item {
            val primaryColor = MaterialTheme.colorScheme.primary
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "মাসভিত্তিক চাঁদা সংগ্রহ ($selectedYear)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val maxMonthly = (report.monthlyCollections.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val barCount = 12
                        val spacing = size.width * 0.02f
                        val barWidth = (size.width - spacing * (barCount - 1)) / barCount
                        report.monthlyCollections.forEachIndexed { idx, value ->
                            val left = idx * (barWidth + spacing)
                            // Background track
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(left, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                            val barHeight = ((value / maxMonthly).toFloat() * size.height).coerceIn(0f, size.height)
                            if (barHeight > 0f) {
                                drawRoundRect(
                                    color = primaryColor,
                                    topLeft = Offset(left, size.height - barHeight),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        monthShortBn.forEach { mLabel ->
                            Text(
                                text = mLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Age Group Distribution
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "বর্গ অনুযায়ী স্বয়ংসেবক বিন্যাস",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val total = report.totalActiveMembers.coerceAtLeast(1)
                    AgeGroup.entries.forEach { group ->
                        val count = report.membersByAgeGroup[group] ?: 0
                        val ratio = count.toFloat() / total.toFloat()
                        Column(modifier = Modifier.padding(vertical = 5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(group.labelBn, style = MaterialTheme.typography.bodyMedium)
                                Text("$count জন", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.tertiary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Category Financial Breakdown
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "বিভাগ অনুযায়ী বার্ষিক নিধি",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    CollectionCategory.entries.forEach { cat ->
                        val amt = report.categoryTotals[cat] ?: 0.0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cat.labelBn, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "₹ ${String.format(Locale.getDefault(), "%.2f", amt)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = { shareAnnualReport() },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("share_annual_report_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("বার্ষিক প্রতিবেদন শেয়ার করুন", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ReportKpiBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun AddCollectionDialog(
    onDismiss: () -> Unit,
    onSave: (WeeklyCollection) -> Unit
) {
    val cal = remember { Calendar.getInstance() }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time) }
    val weekOfMonth = cal.get(Calendar.WEEK_OF_MONTH)
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val defaultWeekLabel = "সপ্তাহ $weekOfMonth - ${monthShortBn[(month - 1).coerceIn(0, 11)]} $year"

    var donorName by remember { mutableStateOf("সম্মিলিত শাখা সংগ্রহ") }
    var amountText by remember { mutableStateOf("") }
    var weekLabel by remember { mutableStateOf(defaultWeekLabel) }
    var selectedCategory by remember { mutableStateOf(CollectionCategory.SAPTAHIK) }
    var notes by remember { mutableStateOf("") }

    val parsedAmount = amountText.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("সাপ্তাহিক চাঁদা / নিধি যোগ করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("বিভাগ নির্বাচন করুন:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CollectionCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.labelBn) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("পরিমাণ (₹ টাকা) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("collection_amount_input")
                )
                OutlinedTextField(
                    value = donorName,
                    onValueChange = { donorName = it.take(80) },
                    label = { Text("স্বয়ংসেবকের নাম / বিবরণ *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = weekLabel,
                    onValueChange = { weekLabel = it.take(60) },
                    label = { Text("সপ্তাহ / পর্ব") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = { Text("মন্তব্য (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = parsedAmount ?: return@Button
                    onSave(
                        WeeklyCollection(
                            dateKey = todayKey,
                            weekLabel = weekLabel.trim().ifBlank { defaultWeekLabel },
                            year = year,
                            month = month,
                            amount = amt,
                            donorName = donorName.trim().ifBlank { "সম্মিলিত সংগ্রহ" },
                            category = selectedCategory.name,
                            notes = notes.trim()
                        )
                    )
                },
                enabled = parsedAmount != null && parsedAmount >= 0.0 && donorName.isNotBlank(),
                modifier = Modifier.testTag("save_collection_confirm_button")
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
