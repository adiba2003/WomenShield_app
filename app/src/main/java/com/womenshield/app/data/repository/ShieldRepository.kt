package com.womenshield.app.data.repository

import android.content.Context
import com.womenshield.app.data.db.ShieldDatabase
import com.womenshield.app.data.model.EvidenceRecord
import com.womenshield.app.data.model.GeoBreadcrumb
import com.womenshield.app.data.model.IncidentReport
import com.womenshield.app.data.model.SafetyPin
import com.womenshield.app.data.model.SosSessionLog
import com.womenshield.app.data.model.TrustedContact
import com.womenshield.app.data.model.UserAccount
import com.womenshield.app.data.sync.LocalRealtimeSyncProvider
import com.womenshield.app.data.sync.RealtimeSyncProvider
import com.womenshield.app.utils.HashUtils
import kotlinx.coroutines.flow.Flow

class ShieldRepository(
    context: Context,
    private val syncProvider: RealtimeSyncProvider = LocalRealtimeSyncProvider()
) {
    private val db = ShieldDatabase.getInstance(context)

    val contactsFlow: Flow<List<TrustedContact>> = db.contactDao().observeAll()
    val evidenceFlow: Flow<List<EvidenceRecord>> = db.evidenceDao().observeAll()
    val safetyPinsFlow: Flow<List<SafetyPin>> = db.safetyPinDao().observeAll()
    val sessionsFlow: Flow<List<SosSessionLog>> = db.sosSessionDao().observeRecent()
    val incidentReportsFlow: Flow<List<IncidentReport>> = db.incidentReportDao().observeAll()

    suspend fun getAllSafetyPins(): List<SafetyPin> = db.safetyPinDao().getAll()

    suspend fun registerUser(username: String, email: String, phone: String, rawPassword: String): Result<UserAccount> {
        val cleanEmail = email.trim().lowercase()
        val existing = db.userDao().findByEmail(cleanEmail)
        if (existing != null) return Result.failure(IllegalStateException("Email already registered"))
        val user = UserAccount(
            username = username.trim(),
            email = cleanEmail,
            phone = phone.trim(),
            passwordHash = HashUtils.sha256("WS_AUTH_$rawPassword")
        )
        val id = db.userDao().register(user)
        return Result.success(user.copy(id = id))
    }

    suspend fun loginUser(identifier: String, rawPassword: String): UserAccount? {
        return db.userDao().login(identifier.trim().lowercase(), HashUtils.sha256("WS_AUTH_$rawPassword"))
    }

    suspend fun submitIncidentReport(report: IncidentReport) {
        db.incidentReportDao().insert(report)
        // Also drop onto the live Safe Map as an UNSAFE community marker!
        db.safetyPinDao().insert(
            SafetyPin(
                title = "${report.category.replace('_', ' ')} Report (${report.severity})",
                description = if (report.isAnonymous) "[Anonymous] ${report.description}" else report.description,
                category = "UNSAFE",
                latitude = report.latitude,
                longitude = report.longitude,
                reportsCount = 1
            )
        )
    }

    suspend fun getContacts(): List<TrustedContact> = db.contactDao().getAll()

    suspend fun saveContact(contact: TrustedContact) {
        if (contact.isPrimary) {
            db.contactDao().clearPrimary()
        }
        if (contact.id == 0L) {
            db.contactDao().insert(contact)
        } else {
            db.contactDao().update(contact)
        }
    }

    suspend fun deleteContact(contact: TrustedContact) = db.contactDao().delete(contact)

    suspend fun addSafetyPin(pin: SafetyPin) = db.safetyPinDao().insert(pin)

    suspend fun upvotePin(id: Long) = db.safetyPinDao().upvotePin(id)

    suspend fun saveEvidence(record: EvidenceRecord): Long {
        val id = db.evidenceDao().insert(record)
        val synced = syncProvider.pushEvidenceMetadata(record.copy(id = id))
        if (synced) db.evidenceDao().markSynced(id)
        return id
    }

    suspend fun deleteEvidence(record: EvidenceRecord) = db.evidenceDao().delete(record)

    suspend fun startSosSession(log: SosSessionLog) {
        db.sosSessionDao().upsert(log)
        syncProvider.pushSessionStart(log)
    }

    suspend fun recordBreadcrumb(sessionId: String, crumb: GeoBreadcrumb, count: Int, alertMode: String) {
        db.sosSessionDao().updateTracking(sessionId, crumb.latitude, crumb.longitude, count)
        syncProvider.pushLocationBreadcrumb(sessionId, crumb, alertMode)
    }

    suspend fun escalateToDuress(sessionId: String) {
        db.sosSessionDao().updateAlertMode(sessionId, "DURESS_SILENT")
        syncProvider.pushAlertModeEscalation(sessionId, "DURESS_SILENT")
    }

    suspend fun incrementSms(sessionId: String, count: Int) {
        db.sosSessionDao().incrementSms(sessionId, count)
    }

    suspend fun endSosSession(sessionId: String) {
        val now = System.currentTimeMillis()
        db.sosSessionDao().markEnded(sessionId, now)
        syncProvider.pushSessionEnd(sessionId, now)
    }
}
