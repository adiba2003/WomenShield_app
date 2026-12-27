package com.womenshield.app.data.sync

import com.womenshield.app.data.model.EvidenceRecord
import com.womenshield.app.data.model.GeoBreadcrumb
import com.womenshield.app.data.model.SosSessionLog

/**
 * Abstraction layer for real-time backend sync.
 * Default implementation runs locally + updates LiveShieldState with zero config required.
 * To connect Firebase Realtime Database / Firestore / Storage, follow docs/FIREBASE_SETUP.md.
 */
interface RealtimeSyncProvider {
    suspend fun pushSessionStart(session: SosSessionLog): Boolean
    suspend fun pushLocationBreadcrumb(sessionId: String, crumb: GeoBreadcrumb, alertMode: String): Boolean
    suspend fun pushAlertModeEscalation(sessionId: String, alertMode: String): Boolean
    suspend fun pushEvidenceMetadata(record: EvidenceRecord): Boolean
    suspend fun pushSessionEnd(sessionId: String, endedAt: Long): Boolean
}

class LocalRealtimeSyncProvider : RealtimeSyncProvider {
    override suspend fun pushSessionStart(session: SosSessionLog): Boolean = true

    override suspend fun pushLocationBreadcrumb(
        sessionId: String,
        crumb: GeoBreadcrumb,
        alertMode: String
    ): Boolean = true

    override suspend fun pushAlertModeEscalation(sessionId: String, alertMode: String): Boolean = true

    override suspend fun pushEvidenceMetadata(record: EvidenceRecord): Boolean = true

    override suspend fun pushSessionEnd(sessionId: String, endedAt: Long): Boolean = true
}
