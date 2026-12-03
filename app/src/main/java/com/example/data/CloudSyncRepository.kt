package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.core.database.HerCycleDatabase
import com.example.core.model.AppLanguage
import com.example.core.model.CycleSettings
import com.example.core.model.DailyLog
import com.example.core.model.DischargeType
import com.example.core.model.FlowIntensity
import com.example.core.model.MoodType
import com.example.core.model.PeriodRecord
import com.example.core.model.SymptomType
import com.example.core.model.SyncStatus
import com.example.core.preferences.SettingsRepository
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val averageCycleLength: Long = 28L,
  val averagePeriodDuration: Long = 5L,
  val irregularCycle: Boolean = false,
  val languageCode: String = "en",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestorePeriodRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val startDateIso: String = "",
  val endDateIso: String? = null,
  val flowIntensity: String = "MEDIUM",
  val painLevel: Long = 0L,
  val symptoms: List<String> = emptyList(),
  val mood: String = "NONE",
  val notes: String = "",
  val deleted: Boolean = false,
  val clientUpdatedAtMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FirestoreDailyLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val dateIso: String = "",
  val flowIntensity: String = "NONE",
  val symptoms: List<String> = emptyList(),
  val mood: String = "NONE",
  val painLevel: Long = 0L,
  val energyLevel: Long = 5L,
  val sleepHours: Double = 7.5,
  val waterGlasses: Long = 6L,
  val discharge: String = "NONE",
  val notes: String = "",
  val deleted: Boolean = false,
  val clientUpdatedAtMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

/**
 * Optional bidirectional Cloud Firestore sync for authenticated Google users.
 *
 * Uses Room as the offline-first primary source of truth. Never executes any query or write
 * when unauthenticated. Always obtains Firestore using R.string.firestore_database_id.
 */
class CloudSyncRepository(
  private val db: FirebaseFirestore,
  private val localDb: HerCycleDatabase,
  private val settingsRepo: SettingsRepository,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context, localDb: HerCycleDatabase, settingsRepo: SettingsRepository) : this(
    db = FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    ),
    localDb = localDb,
    settingsRepo = settingsRepo,
  )

  private fun requireUserId(): String {
    val uid = auth.currentUser?.uid
    check(!uid.isNullOrBlank()) {
      "User must be signed in with Google before syncing with Firestore."
    }
    return uid
  }

  suspend fun syncBidirectional(): Result<Long> {
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return Result.failure(e)
    }

    return try {
      val settings = settingsRepo.getCycleSettingsOnce()
      syncProfileUpOrMerge(uid, settings)
      pushLocalPeriods(uid)
      pullRemotePeriods(uid)
      pushLocalDailyLogs(uid)
      pullRemoteDailyLogs(uid)

      val nowMs = System.currentTimeMillis()
      settingsRepo.updateCycleSettings { it.copy(lastSyncEpochMs = nowMs) }
      Result.success(nowMs)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$uid")
      Result.failure(e)
    }
  }

  suspend fun deleteCloudData(): Result<Unit> {
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    return try {
      val periodsSnap = db.collection("users").document(uid).collection("periods").get().await()
      for (doc in periodsSnap.documents) {
        doc.reference.delete().await()
      }
      val logsSnap = db.collection("users").document(uid).collection("daily_logs").get().await()
      for (doc in logsSnap.documents) {
        doc.reference.delete().await()
      }
      val userDoc = db.collection("users").document(uid)
      if (userDoc.get().await().exists()) {
        userDoc.delete().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "users/$uid")
      Result.failure(e)
    }
  }

  private suspend fun syncProfileUpOrMerge(uid: String, settings: CycleSettings) {
    val profileRef = db.collection("users").document(uid)
    val snapshot = try {
      profileRef.get().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, profileRef.path)
      throw e
    }

    val safeName = settings.userName.take(60)
    val safeCycleLen = settings.averageCycleLength.coerceIn(15, 60)
    val safePeriodDur = settings.averagePeriodDuration.coerceIn(1, 15)
    val safeLang = if (settings.language == AppLanguage.BN) "bn" else "en"

    if (!snapshot.exists()) {
      val createPayload = mapOf(
        "userId" to uid,
        "displayName" to safeName,
        "averageCycleLength" to safeCycleLen,
        "averagePeriodDuration" to safePeriodDur,
        "irregularCycle" to settings.irregularCycle,
        "languageCode" to safeLang,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      profileRef.set(createPayload).await()
    } else {
      val updatePayload = mapOf(
        "displayName" to safeName,
        "averageCycleLength" to safeCycleLen,
        "averagePeriodDuration" to safePeriodDur,
        "irregularCycle" to settings.irregularCycle,
        "languageCode" to safeLang,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      profileRef.update(updatePayload).await()
    }
  }

  private suspend fun pushLocalPeriods(uid: String) {
    val pending = localDb.periodDao().getPendingSyncPeriods()
    for (entity in pending) {
      val docId = sanitizeFirestoreId(entity.id)
      val docRef = db.collection("users").document(uid).collection("periods").document(docId)
      val snap = docRef.get().await()
      val domain = entity.toDomain()

      if (!snap.exists()) {
        val createMap = mutableMapOf<String, Any>(
          "userId" to uid,
          "startDateIso" to domain.startDate.toString(),
          "flowIntensity" to domain.flowIntensity.name,
          "painLevel" to domain.painLevel.coerceIn(0, 10),
          "symptoms" to domain.symptoms.take(15).map { it.name },
          "mood" to domain.mood.name,
          "notes" to domain.notes.take(1000),
          "deleted" to domain.isDeleted,
          "clientUpdatedAtMs" to domain.updatedAtEpochMs.coerceAtLeast(0L),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        domain.endDate?.let { createMap["endDateIso"] = it.toString() }
        docRef.set(createMap).await()
      } else {
        val updateMap = mutableMapOf<String, Any>(
          "startDateIso" to domain.startDate.toString(),
          "flowIntensity" to domain.flowIntensity.name,
          "painLevel" to domain.painLevel.coerceIn(0, 10),
          "symptoms" to domain.symptoms.take(15).map { it.name },
          "mood" to domain.mood.name,
          "notes" to domain.notes.take(1000),
          "deleted" to domain.isDeleted,
          "clientUpdatedAtMs" to domain.updatedAtEpochMs.coerceAtLeast(0L),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (domain.endDate != null) {
          updateMap["endDateIso"] = domain.endDate.toString()
        } else {
          updateMap["endDateIso"] = FieldValue.delete()
        }
        docRef.update(updateMap).await()
      }
      localDb.periodDao().markSynced(entity.id, uid)
    }
  }

  private suspend fun pullRemotePeriods(uid: String) {
    val path = "users/$uid/periods"
    val snapshot = try {
      db.collection("users").document(uid).collection("periods").get().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      throw e
    }

    val remoteDtos = snapshot.toObjects(
      FirestorePeriodRecord::class.java,
      DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
    )
    val localById = localDb.periodDao().getAllPeriodsIncludingDeleted().associateBy { it.id }

    for (dto in remoteDtos) {
      if (dto.id.isBlank() || dto.startDateIso.isBlank()) continue
      val local = localById[dto.id]
      if (local != null && local.updatedAtEpochMs >= dto.clientUpdatedAtMs) {
        continue
      }
      val parsedStart = runCatching { LocalDate.parse(dto.startDateIso) }.getOrNull() ?: continue
      val parsedEnd = dto.endDateIso?.takeIf { it.isNotBlank() }?.let {
        runCatching { LocalDate.parse(it) }.getOrNull()
      }
      val domain = PeriodRecord(
        id = dto.id,
        startDate = parsedStart,
        endDate = parsedEnd,
        flowIntensity = FlowIntensity.fromName(dto.flowIntensity),
        painLevel = dto.painLevel.toInt().coerceIn(0, 10),
        symptoms = dto.symptoms.mapNotNull { SymptomType.fromName(it) },
        mood = MoodType.fromName(dto.mood),
        notes = dto.notes,
        createdAtEpochMs = dto.createdAt?.toDate()?.time ?: dto.clientUpdatedAtMs,
        updatedAtEpochMs = dto.clientUpdatedAtMs,
        deletedAtEpochMs = if (dto.deleted) dto.clientUpdatedAtMs.coerceAtLeast(1L) else null,
        syncStatus = SyncStatus.SYNCED,
        userId = uid,
      )
      localDb.periodDao().upsert(com.example.core.database.PeriodRecordEntity.fromDomain(domain))
    }
  }

  private suspend fun pushLocalDailyLogs(uid: String) {
    val pending = localDb.dailyLogDao().getPendingSyncDailyLogs()
    for (entity in pending) {
      val docId = sanitizeFirestoreId(entity.id)
      val docRef = db.collection("users").document(uid).collection("daily_logs").document(docId)
      val snap = docRef.get().await()
      val domain = entity.toDomain()

      if (!snap.exists()) {
        val createMap = mapOf<String, Any>(
          "userId" to uid,
          "dateIso" to domain.date.toString(),
          "flowIntensity" to domain.flowIntensity.name,
          "symptoms" to domain.symptoms.take(15).map { it.name },
          "mood" to domain.mood.name,
          "painLevel" to domain.painLevel.coerceIn(0, 10),
          "energyLevel" to domain.energyLevel.coerceIn(0, 10),
          "sleepHours" to domain.sleepHours.toDouble().coerceIn(0.0, 24.0),
          "waterGlasses" to domain.waterGlasses.coerceIn(0, 30),
          "discharge" to domain.discharge.name,
          "notes" to domain.notes.take(1000),
          "deleted" to domain.isDeleted,
          "clientUpdatedAtMs" to domain.updatedAtEpochMs.coerceAtLeast(0L),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(createMap).await()
      } else {
        val updateMap = mapOf<String, Any>(
          "dateIso" to domain.date.toString(),
          "flowIntensity" to domain.flowIntensity.name,
          "symptoms" to domain.symptoms.take(15).map { it.name },
          "mood" to domain.mood.name,
          "painLevel" to domain.painLevel.coerceIn(0, 10),
          "energyLevel" to domain.energyLevel.coerceIn(0, 10),
          "sleepHours" to domain.sleepHours.toDouble().coerceIn(0.0, 24.0),
          "waterGlasses" to domain.waterGlasses.coerceIn(0, 30),
          "discharge" to domain.discharge.name,
          "notes" to domain.notes.take(1000),
          "deleted" to domain.isDeleted,
          "clientUpdatedAtMs" to domain.updatedAtEpochMs.coerceAtLeast(0L),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.update(updateMap).await()
      }
      localDb.dailyLogDao().markSynced(entity.id, uid)
    }
  }

  private suspend fun pullRemoteDailyLogs(uid: String) {
    val path = "users/$uid/daily_logs"
    val snapshot = try {
      db.collection("users").document(uid).collection("daily_logs").get().await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      throw e
    }

    val remoteDtos = snapshot.toObjects(
      FirestoreDailyLog::class.java,
      DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
    )
    val localById = localDb.dailyLogDao().getAllDailyLogsIncludingDeleted().associateBy { it.id }

    for (dto in remoteDtos) {
      if (dto.id.isBlank() || dto.dateIso.isBlank()) continue
      val local = localById[dto.id]
      if (local != null && local.updatedAtEpochMs >= dto.clientUpdatedAtMs) {
        continue
      }
      val parsedDate = runCatching { LocalDate.parse(dto.dateIso) }.getOrNull() ?: continue
      val domain = DailyLog(
        id = dto.id,
        date = parsedDate,
        flowIntensity = FlowIntensity.fromName(dto.flowIntensity),
        symptoms = dto.symptoms.mapNotNull { SymptomType.fromName(it) },
        mood = MoodType.fromName(dto.mood),
        painLevel = dto.painLevel.toInt().coerceIn(0, 10),
        energyLevel = dto.energyLevel.toInt().coerceIn(0, 10),
        sleepHours = dto.sleepHours.toFloat().coerceIn(0f, 24f),
        waterGlasses = dto.waterGlasses.toInt().coerceIn(0, 30),
        discharge = DischargeType.fromName(dto.discharge),
        notes = dto.notes,
        createdAtEpochMs = dto.createdAt?.toDate()?.time ?: dto.clientUpdatedAtMs,
        updatedAtEpochMs = dto.clientUpdatedAtMs,
        deletedAtEpochMs = if (dto.deleted) dto.clientUpdatedAtMs.coerceAtLeast(1L) else null,
        syncStatus = SyncStatus.SYNCED,
        userId = uid,
      )
      localDb.dailyLogDao().upsert(com.example.core.database.DailyLogEntity.fromDomain(domain))
    }
  }

  private fun sanitizeFirestoreId(raw: String): String {
    val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    return cleaned.take(128).ifBlank { "rec_${System.currentTimeMillis()}" }
  }
}
