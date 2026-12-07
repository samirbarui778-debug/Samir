package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.NoticePriority
import com.example.data.RitualSection
import com.example.data.ShakhaRepository
import com.example.data.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.FinanceReportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.NoticesMediaScreen
import com.example.ui.screens.RitualsScreen
import com.example.ui.theme.ShakhaSathiTheme
import com.example.util.NotificationHelper
import com.example.util.ShakhaMessagingService
import com.example.viewmodel.ShakhaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainTab(
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("হোম", Icons.Rounded.Home, Icons.Outlined.Home),
    RITUALS("শাখা বিধি", Icons.Rounded.SelfImprovement, Icons.Outlined.SelfImprovement),
    MEMBERS("স্বয়ংসেবক", Icons.Rounded.Groups, Icons.Outlined.Groups),
    FINANCE("হিসাব", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NOTICES("সংবাদ", Icons.Rounded.Campaign, Icons.Outlined.Campaign)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannels(this)
        ShakhaMessagingService.subscribeToUrgentTopic()
        setContent {
            ShakhaSathiTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: user.email ?: "কার্যবাহ"
        key(uid) {
            ShakhaMainScaffold(
                currentUserId = uid,
                userDisplayName = displayName,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun ShakhaMainScaffold(
    currentUserId: String,
    userDisplayName: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ShakhaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ShakhaViewModel(
                    repository = ShakhaRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val membersState by viewModel.membersState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val collectionsState by viewModel.collectionsState.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaItemsState.collectAsStateWithLifecycle()
    val noticesState by viewModel.noticesState.collectAsStateWithLifecycle()
    val isSyncing by viewModel.syncing.collectAsStateWithLifecycle()
    val lastSyncLabel by viewModel.lastSyncLabel.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
    val collections = (collectionsState as? UiState.Success)?.data.orEmpty()
    val mediaItems = (mediaState as? UiState.Success)?.data.orEmpty()
    val notices = (noticesState as? UiState.Success)?.data.orEmpty()

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var selectedRitualSection by rememberSaveable { mutableStateOf(RitualSection.SHAKHA_METHOD) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Surface ViewModel feedback messages
    LaunchedEffect(viewModel) {
        viewModel.statusMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Surface Firestore stream errors gracefully without crashing
    val activeError = listOf(profileState, membersState, attendanceState, collectionsState, mediaState, noticesState)
        .filterIsInstance<UiState.Error>()
        .firstOrNull()?.message
    LaunchedEffect(activeError) {
        if (!activeError.isNullOrBlank()) {
            snackbarHostState.showSnackbar("সিঙ্ক ত্রুটি: $activeError")
        }
    }

    // Real-time cloud sync urgent notification watcher (avoids alerting on initial load)
    var knownNoticeIds by remember { mutableStateOf<Set<String>?>(null) }
    LaunchedEffect(noticesState) {
        if (noticesState is UiState.Success) {
            val currentList = (noticesState as UiState.Success).data
            val previousIds = knownNoticeIds
            if (previousIds == null) {
                knownNoticeIds = currentList.map { it.id }.toSet()
            } else {
                val newlyArrived = currentList.filter { it.id !in previousIds }
                newlyArrived.forEach { notice ->
                    if (notice.priorityEnum() == NoticePriority.URGENT && notice.notified) {
                        NotificationHelper.showNoticeNotification(
                            context = context,
                            title = notice.title,
                            message = notice.message,
                            urgent = true,
                            notificationId = notice.id.hashCode()
                        )
                    }
                }
                knownNoticeIds = currentList.map { it.id }.toSet()
            }
        }
    }

    // Back handler returns to Home from secondary tabs
    BackHandler(enabled = selectedTab != MainTab.HOME) {
        selectedTab = MainTab.HOME
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        MainTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelBn
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.labelBn,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelBn
                                    )
                                },
                                label = { Text(tab.labelBn, maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        MainTab.HOME -> HomeScreen(
                            profile = profile,
                            members = members,
                            attendance = attendance,
                            collections = collections,
                            notices = notices,
                            isSyncing = isSyncing,
                            lastSyncLabel = lastSyncLabel,
                            onSyncNow = { viewModel.syncNow() },
                            onSaveProfile = { name, nagar, time ->
                                viewModel.saveShakhaProfile(name, nagar, time)
                            },
                            onOpenRitual = { section ->
                                selectedRitualSection = section
                                selectedTab = MainTab.RITUALS
                            },
                            onOpenNotices = { selectedTab = MainTab.NOTICES },
                            onOpenMembers = { selectedTab = MainTab.MEMBERS },
                            onOpenFinance = { selectedTab = MainTab.FINANCE },
                            onSignOut = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = onSignedOut
                                )
                            }
                        )

                        MainTab.RITUALS -> RitualsScreen(
                            selectedSection = selectedRitualSection,
                            onSelectSection = { selectedRitualSection = it }
                        )

                        MainTab.MEMBERS -> MembersScreen(
                            members = members,
                            attendanceRecords = attendance,
                            onAddMember = { viewModel.addMember(it) },
                            onUpdateMember = { viewModel.updateMember(it) },
                            onDeleteMember = { viewModel.deleteMember(it) },
                            onSaveAttendance = { dateKey, year, month, ids, total, notes ->
                                viewModel.saveAttendance(dateKey, year, month, ids, total, notes)
                            }
                        )

                        MainTab.FINANCE -> FinanceReportScreen(
                            profile = profile,
                            collections = collections,
                            onAddCollection = { viewModel.addCollection(it) },
                            onDeleteCollection = { viewModel.deleteCollection(it) },
                            buildReportForYear = { yr ->
                                viewModel.buildAnnualReport(yr, members, attendance, collections)
                            }
                        )

                        MainTab.NOTICES -> NoticesMediaScreen(
                            notices = notices,
                            mediaItems = mediaItems,
                            onAddNotice = { notice, sendPush ->
                                viewModel.addNotice(notice) { created ->
                                    if (sendPush) {
                                        NotificationHelper.showNoticeNotification(
                                            context = context,
                                            title = created.title,
                                            message = created.message,
                                            urgent = created.priorityEnum() == NoticePriority.URGENT,
                                            notificationId = created.id.hashCode()
                                        )
                                    }
                                }
                            },
                            onDeleteNotice = { viewModel.deleteNotice(it) },
                            onAddMediaItem = { viewModel.addMediaItem(it) },
                            onDeleteMediaItem = { viewModel.deleteMediaItem(it) }
                        )
                    }
                }
            }
        }
    }
}
