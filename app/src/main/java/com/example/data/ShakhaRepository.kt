package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ShakhaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- Profile ---
    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun upsertProfile(
        userId: String,
        displayName: String,
        shakhaName: String,
        nagarName: String,
        shakhaTime: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanShakha = shakhaName.trim().ifBlank { "প্রাতঃ শাখা" }.take(100)
            val cleanDisplay = displayName.trim().take(100)
            val cleanNagar = nagarName.trim().take(100)
            val cleanTime = shakhaTime.trim().take(40)

            val docRef = userDoc(uid)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanDisplay,
                        "shakhaName" to cleanShakha,
                        "nagarName" to cleanNagar,
                        "shakhaTime" to cleanTime,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanDisplay,
                        "shakhaName" to cleanShakha,
                        "nagarName" to cleanNagar,
                        "shakhaTime" to cleanTime,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Swayamsevak Directory ---
    fun observeMembers(userId: String): Flow<List<Swayamsevak>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/members"
        emitAll(
            userDoc(uid).collection("members").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Swayamsevak::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addMember(userId: String, member: Swayamsevak): Result<Unit> {
        var docPath = "users/$userId/members"
        return try {
            val uid = requireUserId(userId)
            val cleanName = member.name.trim().take(80)
            require(cleanName.isNotEmpty()) { "সদস্যের নাম আবশ্যক" }
            val docRef = userDoc(uid).collection("members").document()
            docPath = docRef.path
            val payload = mapOf(
                "name" to cleanName,
                "phone" to member.phone.trim().take(25),
                "address" to member.address.trim().take(200),
                "ageGroup" to AgeGroup.fromRaw(member.ageGroup).name,
                "responsibility" to member.responsibility.trim().take(60),
                "bloodGroup" to member.bloodGroup.trim().take(12),
                "joinedDate" to member.joinedDate.trim().take(20),
                "active" to member.active,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMember(userId: String, member: Swayamsevak): Result<Unit> {
        val docPath = "users/$userId/members/${member.id}"
        return try {
            val uid = requireUserId(userId)
            require(member.id.isNotBlank()) { "Member ID missing" }
            val cleanName = member.name.trim().take(80)
            require(cleanName.isNotEmpty()) { "সদস্যের নাম আবশ্যক" }
            userDoc(uid).collection("members").document(member.id).update(
                mapOf(
                    "name" to cleanName,
                    "phone" to member.phone.trim().take(25),
                    "address" to member.address.trim().take(200),
                    "ageGroup" to AgeGroup.fromRaw(member.ageGroup).name,
                    "responsibility" to member.responsibility.trim().take(60),
                    "bloodGroup" to member.bloodGroup.trim().take(12),
                    "joinedDate" to member.joinedDate.trim().take(20),
                    "active" to member.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(userId: String, memberId: String): Result<Unit> {
        val docPath = "users/$userId/members/$memberId"
        return try {
            val uid = requireUserId(userId)
            require(memberId.isNotBlank()) { "Member ID missing" }
            userDoc(uid).collection("members").document(memberId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Attendance ---
    fun observeAttendance(userId: String): Flow<List<AttendanceRecord>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/attendance"
        emitAll(
            userDoc(uid).collection("attendance").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveAttendance(
        userId: String,
        dateKey: String,
        year: Int,
        month: Int,
        presentMemberIds: List<String>,
        totalMembers: Int,
        notes: String
    ): Result<Unit> {
        val safeDocId = "att_${dateKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")}"
        val docPath = "users/$userId/attendance/$safeDocId"
        return try {
            val uid = requireUserId(userId)
            val cleanIds = presentMemberIds.distinct().take(500)
            val safeYear = year.coerceIn(2000, 2100)
            val safeMonth = month.coerceIn(1, 12)
            val safeTotal = totalMembers.coerceIn(0, 1000)
            val safePresent = cleanIds.size.coerceIn(0, 1000)
            val cleanNotes = notes.trim().take(300)

            val docRef = userDoc(uid).collection("attendance").document(safeDocId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "dateKey" to dateKey.take(20),
                        "year" to safeYear,
                        "month" to safeMonth,
                        "presentMemberIds" to cleanIds,
                        "totalMembers" to safeTotal,
                        "presentCount" to safePresent,
                        "notes" to cleanNotes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "dateKey" to dateKey.take(20),
                        "year" to safeYear,
                        "month" to safeMonth,
                        "presentMemberIds" to cleanIds,
                        "totalMembers" to safeTotal,
                        "presentCount" to safePresent,
                        "notes" to cleanNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Weekly Collections ---
    fun observeCollections(userId: String): Flow<List<WeeklyCollection>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/collections"
        emitAll(
            userDoc(uid).collection("collections").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WeeklyCollection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addCollection(userId: String, entry: WeeklyCollection): Result<Unit> {
        var docPath = "users/$userId/collections"
        return try {
            val uid = requireUserId(userId)
            require(entry.amount >= 0.0 && entry.amount <= 10_000_000.0) { "বৈধ টাকার পরিমাণ লিখুন" }
            val cleanDonor = entry.donorName.trim().ifBlank { "সম্মিলিত সংগ্রহ" }.take(80)
            val cleanWeek = entry.weekLabel.trim().ifBlank { entry.dateKey }.take(60)
            val docRef = userDoc(uid).collection("collections").document()
            docPath = docRef.path
            val payload = mapOf(
                "dateKey" to entry.dateKey.trim().ifBlank { "2026-12-06" }.take(20),
                "weekLabel" to cleanWeek,
                "year" to entry.year.coerceIn(2000, 2100),
                "month" to entry.month.coerceIn(1, 12),
                "amount" to entry.amount,
                "donorName" to cleanDonor,
                "category" to CollectionCategory.fromRaw(entry.category).name,
                "notes" to entry.notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCollection(userId: String, collectionId: String): Result<Unit> {
        val docPath = "users/$userId/collections/$collectionId"
        return try {
            val uid = requireUserId(userId)
            require(collectionId.isNotBlank()) { "Collection ID missing" }
            userDoc(uid).collection("collections").document(collectionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Media, Notes & Videos ---
    fun observeMediaItems(userId: String): Flow<List<MediaNoteItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/mediaItems"
        emitAll(
            userDoc(uid).collection("mediaItems").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MediaNoteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addMediaItem(userId: String, item: MediaNoteItem): Result<Unit> {
        var docPath = "users/$userId/mediaItems"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = item.title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "শিরোনাম আবশ্যক" }
            val docRef = userDoc(uid).collection("mediaItems").document()
            docPath = docRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "content" to item.content.trim().take(3000),
                "mediaType" to MediaType.fromRaw(item.mediaType).name,
                "mediaUri" to item.mediaUri.trim().take(500),
                "photoThumbnailBase64" to item.photoThumbnailBase64.take(240000),
                "category" to item.category.trim().ifBlank { "শাখা" }.take(50),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMediaItem(userId: String, itemId: String): Result<Unit> {
        val docPath = "users/$userId/mediaItems/$itemId"
        return try {
            val uid = requireUserId(userId)
            require(itemId.isNotBlank()) { "Media item ID missing" }
            userDoc(uid).collection("mediaItems").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Notices & Urgent Alerts ---
    fun observeNotices(userId: String): Flow<List<NoticeItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/notices"
        emitAll(
            userDoc(uid).collection("notices").snapshots()
                .map { snapshot ->
                    snapshot.toObjects(NoticeItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addNotice(userId: String, notice: NoticeItem): Result<String> {
        var docPath = "users/$userId/notices"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = notice.title.trim().take(120)
            val cleanMsg = notice.message.trim().take(1500)
            require(cleanTitle.isNotEmpty() && cleanMsg.isNotEmpty()) { "শিরোনাম ও বার্তা আবশ্যক" }
            val docRef = userDoc(uid).collection("notices").document()
            docPath = docRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "message" to cleanMsg,
                "priority" to NoticePriority.fromRaw(notice.priority).name,
                "eventDate" to notice.eventDate.trim().take(40),
                "notified" to notice.notified,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(userId: String, noticeId: String): Result<Unit> {
        val docPath = "users/$userId/notices/$noticeId"
        return try {
            val uid = requireUserId(userId)
            require(noticeId.isNotBlank()) { "Notice ID missing" }
            userDoc(uid).collection("notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Cloud Sync Verification ---
    suspend fun syncPendingWrites(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireUserId(userId)
            db.waitForPendingWrites().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
