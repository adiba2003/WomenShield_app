package com.womenshield.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trusted_contacts")
data class TrustedContact(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val phone: String,
    val relationship: String,
    val isPrimary: Boolean = false,
    val smsEnabled: Boolean = true,
    val callEnabled: Boolean = true
)

@Entity(tableName = "evidence_records")
data class EvidenceRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: String,
    val type: String, // AUDIO, BEACON, NOTE
    val title: String,
    val filePath: String,
    val timestamp: Long,
    val latitude: Double,
    val longitude: Double,
    val sha256Hash: String,
    val durationSec: Int = 0,
    val synced: Boolean = false
)

@Entity(tableName = "safety_pins")
data class SafetyPin(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String,
    val category: String, // UNSAFE, SAFE, POLICE, HOSPITAL, PHARMACY
    val latitude: Double,
    val longitude: Double,
    val phone: String = "999",
    val reportsCount: Int = 1,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "sos_session_logs")
data class SosSessionLog(
    @PrimaryKey val sessionId: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val triggerSource: String, // BUTTON, SHAKE, VOLUME, TILE, WIDGET, WALK_TIMEOUT, BATTERY_LOW
    val alertMode: String, // NORMAL, DURESS_SILENT, LOW_BATTERY
    val startLat: Double,
    val startLng: Double,
    val lastLat: Double,
    val lastLng: Double,
    val breadcrumbCount: Int = 0,
    val smsDispatchedCount: Int = 0,
    val batteryAtStart: Int = 100
)

@Entity(tableName = "users")
data class UserAccount(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val username: String,
    val email: String,
    val phone: String = "",
    val passwordHash: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "incident_reports")
data class IncidentReport(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String, // HARASSMENT, POOR_LIGHTING, STALKING, UNSAFE_TRANSPORT, OTHER
    val severity: String, // LOW, MEDIUM, HIGH
    val description: String,
    val isAnonymous: Boolean = false,
    val latitude: Double,
    val longitude: Double,
    val evidenceNote: String = "",
    val status: String = "SUBMITTED",
    val timestamp: Long = System.currentTimeMillis()
)

data class GeoBreadcrumb(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Float,
    val accuracyMeters: Float,
    val batteryPercent: Int,
    val timestamp: Long
)
