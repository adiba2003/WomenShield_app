package com.womenshield.app.core

import com.womenshield.app.data.model.GeoBreadcrumb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ShieldMode {
    STANDBY,
    SOS_ACTIVE,
    DURESS_SILENT // Visually appears cancelled to attacker, silently streams GPS & audio
}

data class WalkWithMeState(
    val isActive: Boolean = false,
    val destination: String = "",
    val targetEpochMs: Long = 0L,
    val remainingSec: Int = 0,
    val totalSec: Int = 0,
    val deviationWarning: Boolean = false
)

data class LiveTelemetry(
    val mode: ShieldMode = ShieldMode.STANDBY,
    val sessionId: String? = null,
    val triggerSource: String = "",
    val startedAtMs: Long = 0L,
    val latitude: Double = 23.7465,
    val longitude: Double = 90.3760,
    val speedKmh: Float = 0f,
    val accuracyMeters: Float = 8f,
    val batteryPercent: Int = 86,
    val audioChunksRecorded: Int = 0,
    val isRecordingAudio: Boolean = false,
    val smsDispatchedCount: Int = 0,
    val nearbyHelpersNotified: Int = 0,
    val lastSyncText: String = "Standby • Ready",
    val breadcrumbs: List<GeoBreadcrumb> = emptyList(),
    val walkState: WalkWithMeState = WalkWithMeState()
)

/**
 * Single source of truth for real-time telemetry shared across HomeFragment,
 * SafeMapFragment, SosActiveActivity, GuardianLiveTrackerActivity, and ShieldForegroundService.
 */
object LiveShieldState {
    private val _telemetry = MutableStateFlow(LiveTelemetry())
    val telemetry: StateFlow<LiveTelemetry> = _telemetry.asStateFlow()

    fun update(transform: (LiveTelemetry) -> LiveTelemetry) {
        _telemetry.update(transform)
    }

    fun appendBreadcrumb(crumb: GeoBreadcrumb) {
        _telemetry.update { state ->
            val next = (state.breadcrumbs + crumb).takeLast(120)
            state.copy(
                latitude = crumb.latitude,
                longitude = crumb.longitude,
                speedKmh = crumb.speedKmh,
                accuracyMeters = crumb.accuracyMeters,
                batteryPercent = crumb.batteryPercent,
                breadcrumbs = next
            )
        }
    }

    fun isEmergencyRunning(): Boolean {
        val m = _telemetry.value.mode
        return m == ShieldMode.SOS_ACTIVE || m == ShieldMode.DURESS_SILENT
    }

    fun resetToStandby() {
        _telemetry.update {
            it.copy(
                mode = ShieldMode.STANDBY,
                sessionId = null,
                triggerSource = "",
                startedAtMs = 0L,
                isRecordingAudio = false,
                lastSyncText = "Standby • Ready",
                nearbyHelpersNotified = 0
            )
        }
    }
}
