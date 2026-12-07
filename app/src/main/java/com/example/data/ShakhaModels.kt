package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AgeGroup(val labelBn: String) {
    SHISHU("শিশু"),
    BAL("বাল"),
    TARUN("তরুণ"),
    PROUDH("প্রৌঢ়");

    companion object {
        fun fromRaw(raw: String): AgeGroup =
            entries.firstOrNull { it.name == raw } ?: TARUN
    }
}

enum class CollectionCategory(val labelBn: String) {
    SAPTAHIK("সাপ্তাহিক চাঁদা"),
    GURU_DAKSHINA("গুরুদক্ষিণা"),
    SEVA("সেবা নিধি"),
    UTSAB("উৎসব নিধি");

    companion object {
        fun fromRaw(raw: String): CollectionCategory =
            entries.firstOrNull { it.name == raw } ?: SAPTAHIK
    }
}

enum class MediaType(val labelBn: String) {
    NOTE("নোট"),
    PHOTO("ছবি"),
    VIDEO("ভিডিও");

    companion object {
        fun fromRaw(raw: String): MediaType =
            entries.firstOrNull { it.name == raw } ?: NOTE
    }
}

enum class NoticePriority(val labelBn: String) {
    NORMAL("সাধারণ"),
    IMPORTANT("গুরুত্বপূর্ণ"),
    URGENT("জরুরি");

    companion object {
        fun fromRaw(raw: String): NoticePriority =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val shakhaName: String = "প্রাতঃ শাখা",
    val nagarName: String = "",
    val shakhaTime: String = "সকাল ৬:০০ - ৭:০০",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Swayamsevak(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val ageGroup: String = AgeGroup.TARUN.name,
    val responsibility: String = "স্বয়ংসেবক",
    val bloodGroup: String = "",
    val joinedDate: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun ageGroupEnum(): AgeGroup = AgeGroup.fromRaw(ageGroup)
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val dateKey: String = "",
    val year: Int = 2026,
    val month: Int = 1,
    val presentMemberIds: List<String> = emptyList(),
    val totalMembers: Int = 0,
    val presentCount: Int = 0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeeklyCollection(
    @DocumentId val id: String = "",
    val dateKey: String = "",
    val weekLabel: String = "",
    val year: Int = 2026,
    val month: Int = 1,
    val amount: Double = 0.0,
    val donorName: String = "",
    val category: String = CollectionCategory.SAPTAHIK.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): CollectionCategory = CollectionCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class MediaNoteItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val content: String = "",
    val mediaType: String = MediaType.NOTE.name,
    val mediaUri: String = "",
    val photoThumbnailBase64: String = "",
    val category: String = "শাখা",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun mediaTypeEnum(): MediaType = MediaType.fromRaw(mediaType)
}

@Keep
@IgnoreExtraProperties
data class NoticeItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val priority: String = NoticePriority.NORMAL.name,
    val eventDate: String = "",
    val notified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun priorityEnum(): NoticePriority = NoticePriority.fromRaw(priority)
}
