package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgeGroup
import com.example.data.AttendanceRecord
import com.example.data.CollectionCategory
import com.example.data.MediaNoteItem
import com.example.data.NoticeItem
import com.example.data.NoticePriority
import com.example.data.ShakhaRepository
import com.example.data.Swayamsevak
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WeeklyCollection
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AnnualReportSummary(
    val year: Int,
    val totalShakhaDays: Int,
    val averageAttendance: Double,
    val averageAttendancePercent: Double,
    val totalActiveMembers: Int,
    val membersByAgeGroup: Map<AgeGroup, Int>,
    val totalCollectionAmount: Double,
    val monthlyCollections: List<Double>, // 12 items (Jan..Dec)
    val categoryTotals: Map<CollectionCategory, Double>
)

class ShakhaViewModel(
    private val repository: ShakhaRepository,
    private val currentUserId: String,
    private val userDisplayName: String
) : ViewModel() {

    private val _statusMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val statusMessage: SharedFlow<String> = _statusMessage.asSharedFlow()

    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    private val _lastSyncLabel = MutableStateFlow("স্বয়ংক্রিয় সিঙ্ক সক্রিয়")
    val lastSyncLabel: StateFlow<String> = _lastSyncLabel.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiState("প্রোফাইল লোড করা যায়নি")

    val membersState: StateFlow<UiState<List<Swayamsevak>>> =
        repository.observeMembers(currentUserId).toUiState("স্বয়ংসেবক তালিকা লোড করা যায়নি")

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        repository.observeAttendance(currentUserId).toUiState("উপস্থিতির তথ্য লোড করা যায়নি")

    val collectionsState: StateFlow<UiState<List<WeeklyCollection>>> =
        repository.observeCollections(currentUserId).toUiState("চাঁদার হিসাব লোড করা যায়নি")

    val mediaItemsState: StateFlow<UiState<List<MediaNoteItem>>> =
        repository.observeMediaItems(currentUserId).toUiState("মিডিয়া ও নোট লোড করা যায়নি")

    val noticesState: StateFlow<UiState<List<NoticeItem>>> =
        repository.observeNotices(currentUserId).toUiState("নোটিশ বোর্ড লোড করা যায়নি")

    init {
        ensureDefaultProfileIfNeeded()
    }

    private fun ensureDefaultProfileIfNeeded() {
        viewModelScope.launch {
            val current = profileState.value
            if (current is UiState.Success && current.data != null) return@launch
            // Lightweight check via repository upsert only if profile missing will wait until user edits or initialize safely
        }
    }

    fun saveShakhaProfile(shakhaName: String, nagarName: String, shakhaTime: String) {
        viewModelScope.launch {
            val result = repository.upsertProfile(
                userId = currentUserId,
                displayName = userDisplayName,
                shakhaName = shakhaName,
                nagarName = nagarName,
                shakhaTime = shakhaTime
            )
            result.onSuccess {
                _statusMessage.tryEmit("শাখার তথ্য সংরক্ষিত ও সিঙ্ক হয়েছে")
            }.onFailure {
                _statusMessage.tryEmit("সংরক্ষণ ব্যর্থ: ${it.localizedMessage ?: "ত্রুটি"}")
            }
        }
    }

    fun addMember(member: Swayamsevak) {
        viewModelScope.launch {
            repository.addMember(currentUserId, member)
                .onSuccess { _statusMessage.tryEmit("নতুন স্বয়ংসেবক যোগ করা হয়েছে") }
                .onFailure { _statusMessage.tryEmit("সদস্য যোগ ব্যর্থ: ${it.localizedMessage ?: "ত্রুটি"}") }
        }
    }

    fun updateMember(member: Swayamsevak) {
        viewModelScope.launch {
            repository.updateMember(currentUserId, member)
                .onSuccess { _statusMessage.tryEmit("সদস্যের তথ্য আপডেট হয়েছে") }
                .onFailure { _statusMessage.tryEmit("আপডেট ব্যর্থ: ${it.localizedMessage ?: "ত্রুটি"}") }
        }
    }

    fun deleteMember(memberId: String) {
        viewModelScope.launch {
            repository.deleteMember(currentUserId, memberId)
                .onSuccess { _statusMessage.tryEmit("সদস্য তালিকা থেকে মুছে ফেলা হয়েছে") }
                .onFailure { _statusMessage.tryEmit("মুছে ফেলা ব্যর্থ: ${it.localizedMessage ?: "ত্রুটি"}") }
        }
    }

    fun saveAttendance(
        dateKey: String,
        year: Int,
        month: Int,
        presentMemberIds: List<String>,
        totalMembers: Int,
        notes: String
    ) {
        viewModelScope.launch {
            repository.saveAttendance(
                userId = currentUserId,
                dateKey = dateKey,
                year = year,
                month = month,
                presentMemberIds = presentMemberIds,
                totalMembers = totalMembers,
                notes = notes
            ).onSuccess {
                _statusMessage.tryEmit("উপস্থিতি সংরক্ষিত হয়েছে (${presentMemberIds.size}/$totalMembers)")
            }.onFailure {
                _statusMessage.tryEmit("উপস্থিতি সংরক্ষণ ব্যর্থ: ${it.localizedMessage ?: "ত্রুটি"}")
            }
        }
    }

    fun addCollection(entry: WeeklyCollection) {
        viewModelScope.launch {
            repository.addCollection(currentUserId, entry)
                .onSuccess { _statusMessage.tryEmit("চাঁদার হিসাব সংরক্ষিত হয়েছে") }
                .onFailure { _statusMessage.tryEmit("হিসাব সংরক্ষণ ব্যর্থ: ${it.localizedMessage ?: "ত্রুটি"}") }
        }
    }

    fun deleteCollection(collectionId: String) {
        viewModelScope.launch {
            repository.deleteCollection(currentUserId, collectionId)
                .onSuccess { _statusMessage.tryEmit("হিসাবের এন্ট্রি মুছে ফেলা হয়েছে") }
                .onFailure { _statusMessage.tryEmit("মুছে ফেলা ব্যর্থ: ${it.localizedMessage ?: "ত্রুটি"}") }
        }
    }

    fun addMediaItem(item: MediaNoteItem) {
        viewModelScope.launch {
            repository.addMediaItem(currentUserId, item)
                .onSuccess { _statusMessage.tryEmit("সফলভাবে আপলোড ও সিঙ্ক হয়েছে") }
                .onFailure { _statusMessage.tryEmit("আপলোড ব্যর্থ: ${it.localizedMessage ?: "ত্রুটি"}") }
        }
    }

    fun deleteMediaItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteMediaItem(currentUserId, itemId)
                .onSuccess { _statusMessage.tryEmit("আইটেম মুছে ফেলা হয়েছে") }
                .onFailure { _statusMessage.tryEmit("মুছে ফেলা ব্যর্থ: ${it.localizedMessage ?: "ত্রুটি"}") }
        }
    }

    fun addNotice(notice: NoticeItem, onCreated: (NoticeItem) -> Unit = {}) {
        viewModelScope.launch {
            repository.addNotice(currentUserId, notice)
                .onSuccess { id ->
                    _statusMessage.tryEmit(
                        if (notice.priorityEnum() == NoticePriority.URGENT)
                            "জরুরি বার্তা প্রকাশিত ও পুশ নোটিফিকেশন পাঠানো হয়েছে"
                        else
                            "নোটিশ প্রকাশিত হয়েছে"
                    )
                    onCreated(notice.copy(id = id))
                }
                .onFailure {
                    _statusMessage.tryEmit("নোটিশ প্রকাশ ব্যর্থ: ${it.localizedMessage ?: "ত্রুটি"}")
                }
        }
    }

    fun deleteNotice(noticeId: String) {
        viewModelScope.launch {
            repository.deleteNotice(currentUserId, noticeId)
                .onSuccess { _statusMessage.tryEmit("নোটিশ মুছে ফেলা হয়েছে") }
                .onFailure { _statusMessage.tryEmit("মুছে ফেলা ব্যর্থ: ${it.localizedMessage ?: "ত্রুটি"}") }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _syncing.value = true
            val result = repository.syncPendingWrites(currentUserId)
            _syncing.value = false
            result.onSuccess {
                val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                _lastSyncLabel.value = "সর্বশেষ সিঙ্ক: $timeStr"
                _statusMessage.tryEmit("সমস্ত ডেটা ক্লাউডের সাথে সফলভাবে সিঙ্ক হয়েছে")
            }.onFailure {
                _statusMessage.tryEmit("অফলাইন মোড — সংযোগ পেলে স্বয়ংক্রিয় সিঙ্ক হবে")
            }
        }
    }

    fun buildAnnualReport(
        year: Int,
        members: List<Swayamsevak>,
        attendance: List<AttendanceRecord>,
        collections: List<WeeklyCollection>
    ): AnnualReportSummary {
        val activeMembers = members.filter { it.active }
        val yearAttendance = attendance.filter { it.year == year }
        val yearCollections = collections.filter { it.year == year }

        val totalDays = yearAttendance.size
        val avgAttendance = if (totalDays > 0) {
            yearAttendance.map { it.presentCount }.average()
        } else 0.0

        val avgPercent = if (totalDays > 0) {
            yearAttendance.map { rec ->
                if (rec.totalMembers > 0) (rec.presentCount * 100.0) / rec.totalMembers else 0.0
            }.average()
        } else 0.0

        val ageBreakdown = AgeGroup.entries.associateWith { group ->
            activeMembers.count { it.ageGroupEnum() == group }
        }

        val monthlyTotals = (1..12).map { m ->
            yearCollections.filter { it.month == m }.sumOf { it.amount }
        }

        val catTotals = CollectionCategory.entries.associateWith { cat ->
            yearCollections.filter { it.categoryEnum() == cat }.sumOf { it.amount }
        }

        return AnnualReportSummary(
            year = year,
            totalShakhaDays = totalDays,
            averageAttendance = avgAttendance,
            averageAttendancePercent = avgPercent,
            totalActiveMembers = activeMembers.size,
            membersByAgeGroup = ageBreakdown,
            totalCollectionAmount = yearCollections.sumOf { it.amount },
            monthlyCollections = monthlyTotals,
            categoryTotals = catTotals
        )
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error: $fallbackError", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    companion object {
        private const val TAG = "ShakhaVM"
    }
}
