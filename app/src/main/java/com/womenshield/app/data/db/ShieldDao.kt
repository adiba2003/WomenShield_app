package com.womenshield.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.womenshield.app.data.model.EvidenceRecord
import com.womenshield.app.data.model.IncidentReport
import com.womenshield.app.data.model.SafetyPin
import com.womenshield.app.data.model.SosSessionLog
import com.womenshield.app.data.model.TrustedContact
import com.womenshield.app.data.model.UserAccount
import kotlinx.coroutines.flow.Flow

@Dao
interface TrustedContactDao {
    @Query("SELECT * FROM trusted_contacts ORDER BY isPrimary DESC, name ASC")
    fun observeAll(): Flow<List<TrustedContact>>

    @Query("SELECT * FROM trusted_contacts ORDER BY isPrimary DESC, name ASC")
    suspend fun getAll(): List<TrustedContact>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contact: TrustedContact): Long

    @Update
    suspend fun update(contact: TrustedContact)

    @Delete
    suspend fun delete(contact: TrustedContact)

    @Query("UPDATE trusted_contacts SET isPrimary = 0")
    suspend fun clearPrimary()

    @Query("SELECT COUNT(*) FROM trusted_contacts")
    suspend fun count(): Int
}

@Dao
interface EvidenceDao {
    @Query("SELECT * FROM evidence_records ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<EvidenceRecord>>

    @Query("SELECT * FROM evidence_records ORDER BY timestamp DESC")
    suspend fun getAll(): List<EvidenceRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: EvidenceRecord): Long

    @Delete
    suspend fun delete(record: EvidenceRecord)

    @Query("UPDATE evidence_records SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: Long)

    @Query("SELECT COUNT(*) FROM evidence_records WHERE synced = 0")
    suspend fun countUnsynced(): Int
}

@Dao
interface SafetyPinDao {
    @Query("SELECT * FROM safety_pins ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<SafetyPin>>

    @Query("SELECT * FROM safety_pins ORDER BY timestamp DESC")
    suspend fun getAll(): List<SafetyPin>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pin: SafetyPin): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(pins: List<SafetyPin>)

    @Query("UPDATE safety_pins SET reportsCount = reportsCount + 1 WHERE id = :id")
    suspend fun upvotePin(id: Long)

    @Query("SELECT COUNT(*) FROM safety_pins")
    suspend fun count(): Int
}

@Dao
interface SosSessionDao {
    @Query("SELECT * FROM sos_session_logs ORDER BY startedAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<SosSessionLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: SosSessionLog)

    @Query("UPDATE sos_session_logs SET lastLat = :lat, lastLng = :lng, breadcrumbCount = :count WHERE sessionId = :sessionId")
    suspend fun updateTracking(sessionId: String, lat: Double, lng: Double, count: Int)

    @Query("UPDATE sos_session_logs SET alertMode = :mode WHERE sessionId = :sessionId")
    suspend fun updateAlertMode(sessionId: String, mode: String)

    @Query("UPDATE sos_session_logs SET endedAt = :endedAt WHERE sessionId = :sessionId")
    suspend fun markEnded(sessionId: String, endedAt: Long)

    @Query("UPDATE sos_session_logs SET smsDispatchedCount = smsDispatchedCount + :delta WHERE sessionId = :sessionId")
    suspend fun incrementSms(sessionId: String, delta: Int)
}

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun register(user: UserAccount): Long

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): UserAccount?

    @Query("SELECT * FROM users WHERE (email = :identifier OR username = :identifier) AND passwordHash = :passwordHash LIMIT 1")
    suspend fun login(identifier: String, passwordHash: String): UserAccount?
}

@Dao
interface IncidentReportDao {
    @Query("SELECT * FROM incident_reports ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<IncidentReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: IncidentReport): Long
}
