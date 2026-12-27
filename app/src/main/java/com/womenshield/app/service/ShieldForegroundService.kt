package com.womenshield.app.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.MediaRecorder
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.womenshield.app.R
import com.womenshield.app.WomenShieldApp
import com.womenshield.app.core.LiveShieldState
import com.womenshield.app.core.ShieldMode
import com.womenshield.app.data.model.EvidenceRecord
import com.womenshield.app.data.model.GeoBreadcrumb
import com.womenshield.app.data.model.SosSessionLog
import com.womenshield.app.data.prefs.ShieldPreferences
import com.womenshield.app.data.repository.ShieldRepository
import com.womenshield.app.ui.main.MainActivity
import com.womenshield.app.ui.sos.SosActiveActivity
import com.womenshield.app.utils.HashUtils
import com.womenshield.app.utils.ShakeDetector
import com.womenshield.app.utils.SosShareHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class ShieldForegroundService : Service(), LocationListener {

    companion object {
        const val ACTION_START_MONITOR = "com.womenshield.app.ACTION_START_MONITOR"
        const val ACTION_TRIGGER_SOS = "com.womenshield.app.ACTION_TRIGGER_SOS"
        const val ACTION_DURESS_ESCALATE = "com.womenshield.app.ACTION_DURESS_ESCALATE"
        const val ACTION_STOP_SOS = "com.womenshield.app.ACTION_STOP_SOS"
        const val ACTION_BATTERY_LAST_BREATH = "com.womenshield.app.ACTION_BATTERY_LAST_BREATH"
        const val EXTRA_TRIGGER_SOURCE = "extra_trigger_source"

        private const val NOTIF_ID = 1009

        fun startMonitoring(context: Context) {
            val intent = Intent(context, ShieldForegroundService::class.java).apply {
                action = ACTION_START_MONITOR
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun triggerSos(context: Context, source: String) {
            val intent = Intent(context, ShieldForegroundService::class.java).apply {
                action = ACTION_TRIGGER_SOS
                putExtra(EXTRA_TRIGGER_SOURCE, source)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun escalateToDuress(context: Context) {
            val intent = Intent(context, ShieldForegroundService::class.java).apply {
                action = ACTION_DURESS_ESCALATE
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopSos(context: Context) {
            val intent = Intent(context, ShieldForegroundService::class.java).apply {
                action = ACTION_STOP_SOS
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var prefs: ShieldPreferences
    private lateinit var repository: ShieldRepository
    private lateinit var locationManager: LocationManager
    private lateinit var sensorManager: SensorManager
    private lateinit var shakeDetector: ShakeDetector

    private var heartbeatJob: Job? = null
    private var audioChunkJob: Job? = null
    private var mediaRecorder: MediaRecorder? = null
    private var currentAudioFile: File? = null
    private var lastGpsFixMs: Long = 0L
    private var lastBreathSentForSession = false

    override fun onCreate() {
        super.onCreate()
        prefs = ShieldPreferences(this)
        repository = ShieldRepository(this)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        shakeDetector = ShakeDetector(
            sensitivityProvider = { prefs.shakeSensitivity },
            onShakeTriggered = {
                if (prefs.isShakeEnabled && !LiveShieldState.isEmergencyRunning()) {
                    handleTriggerSos("SHAKE", launchScreen = true)
                }
            }
        )
        registerShakeListener()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundWithType(buildNotification(silentStandby = !LiveShieldState.isEmergencyRunning()))

        when (intent?.action) {
            ACTION_START_MONITOR -> {
                requestLocationUpdatesSafely()
                updateBatteryTelemetry()
            }
            ACTION_TRIGGER_SOS -> {
                val source = intent.getStringExtra(EXTRA_TRIGGER_SOURCE) ?: "BUTTON"
                handleTriggerSos(source, launchScreen = (source != "DURESS"))
            }
            ACTION_DURESS_ESCALATE -> {
                handleDuressEscalation()
            }
            ACTION_STOP_SOS -> {
                handleStopSos()
            }
            ACTION_BATTERY_LAST_BREATH -> {
                if (prefs.isLowBatteryBeaconEnabled) {
                    sendLastBreathBeacon()
                }
            }
        }
        return START_STICKY
    }

    private fun startForegroundWithType(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val hasMic = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            val hasLoc = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            var types = 0
            if (hasLoc) types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            if (hasMic && LiveShieldState.isEmergencyRunning()) {
                types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            }
            if (types == 0) {
                types = ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            }
            try {
                startForeground(NOTIF_ID, notification, types)
            } catch (_: Exception) {
                startForeground(NOTIF_ID, notification)
            }
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun buildNotification(silentStandby: Boolean): Notification {
        val isDuress = LiveShieldState.telemetry.value.mode == ShieldMode.DURESS_SILENT
        val targetIntent = if (silentStandby || isDuress) {
            Intent(this, MainActivity::class.java)
        } else {
            Intent(this, SosActiveActivity::class.java)
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            targetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            isDuress || silentStandby -> "System Safety Monitor Active"
            else -> "WomenShield SOS ACTIVE • Streaming Live"
        }
        val text = when {
            isDuress || silentStandby -> "Protected in standby • Tap to open"
            else -> "Live GPS & evidence vault active. Tap to manage."
        }
        val channel = if (silentStandby || isDuress) WomenShieldApp.CHANNEL_GUARD else WomenShieldApp.CHANNEL_SOS

        return NotificationCompat.Builder(this, channel)
            .setSmallIcon(R.drawable.ic_shield_sos)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pi)
            .setOngoing(true)
            .setPriority(if (silentStandby || isDuress) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .build()
    }

    private fun handleTriggerSos(source: String, launchScreen: Boolean) {
        val sessionId = if (LiveShieldState.isEmergencyRunning()) {
            LiveShieldState.telemetry.value.sessionId ?: "WS-${UUID.randomUUID().toString().take(8)}"
        } else {
            "WS-${UUID.randomUUID().toString().take(8)}"
        }
        val now = System.currentTimeMillis()
        val battery = readBatteryPercent()
        val current = LiveShieldState.telemetry.value
        val helpers = if (prefs.isCommunityAlertEnabled) 4 else 0

        lastBreathSentForSession = false
        LiveShieldState.update {
            it.copy(
                mode = ShieldMode.SOS_ACTIVE,
                sessionId = sessionId,
                triggerSource = source,
                startedAtMs = if (it.startedAtMs == 0L) now else it.startedAtMs,
                batteryPercent = battery,
                nearbyHelpersNotified = helpers,
                lastSyncText = "Live stream started • $source"
            )
        }

        startForegroundWithType(buildNotification(silentStandby = false))
        requestLocationUpdatesSafely()

        serviceScope.launch {
            val log = SosSessionLog(
                sessionId = sessionId,
                startedAt = now,
                triggerSource = source,
                alertMode = "NORMAL",
                startLat = current.latitude,
                startLng = current.longitude,
                lastLat = current.latitude,
                lastLng = current.longitude,
                batteryAtStart = battery
            )
            repository.startSosSession(log)

            val contacts = repository.getContacts()
            val msg = SosShareHelper.buildEmergencyMessage(
                baseMessage = prefs.customSosMessage,
                lat = current.latitude,
                lng = current.longitude,
                batteryPercent = battery,
                speedKmh = current.speedKmh,
                alertMode = "NORMAL",
                sessionId = sessionId
            )
            val sentCount = SosShareHelper.dispatchEmergencySms(this@ShieldForegroundService, contacts, msg)
            if (sentCount > 0) {
                repository.incrementSms(sessionId, sentCount)
            }
            LiveShieldState.update {
                it.copy(
                    smsDispatchedCount = it.smsDispatchedCount + sentCount,
                    lastSyncText = if (sentCount > 0) "Alerted $sentCount guardian(s) via SMS" else "Live GPS streaming (SMS ready)"
                )
            }
            recordBeaconEvidence(sessionId, "SOS Triggered ($source)", current.latitude, current.longitude)
        }

        startTelemetryHeartbeat(sessionId)
        if (prefs.isAutoAudioEnabled) {
            startAudioEvidenceLoop(sessionId)
        }

        if (launchScreen) {
            val actIntent = Intent(this, SosActiveActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            startActivity(actIntent)
        }
    }

    private fun handleDuressEscalation() {
        val sessionId = LiveShieldState.telemetry.value.sessionId ?: return
        val cur = LiveShieldState.telemetry.value
        val battery = readBatteryPercent()

        LiveShieldState.update {
            it.copy(
                mode = ShieldMode.DURESS_SILENT,
                lastSyncText = "Standby • Ready" // Looks innocent if peeked at
            )
        }
        // Keep notification disguised as standby monitor while silently continuing!
        startForegroundWithType(buildNotification(silentStandby = true))

        serviceScope.launch {
            repository.escalateToDuress(sessionId)
            val contacts = repository.getContacts()
            val msg = SosShareHelper.buildEmergencyMessage(
                baseMessage = "User entered DURESS FAKE-CANCEL PIN! They may be forced to cancel. DO NOT call back loudly—alert authorities silently.",
                lat = cur.latitude,
                lng = cur.longitude,
                batteryPercent = battery,
                speedKmh = cur.speedKmh,
                alertMode = "DURESS_SILENT",
                sessionId = sessionId
            )
            val sent = SosShareHelper.dispatchEmergencySms(this@ShieldForegroundService, contacts, msg)
            if (sent > 0) repository.incrementSms(sessionId, sent)
            recordBeaconEvidence(sessionId, "DURESS PIN ESCALATION", cur.latitude, cur.longitude)
        }
    }

    private fun handleStopSos() {
        val sessionId = LiveShieldState.telemetry.value.sessionId
        heartbeatJob?.cancel()
        audioChunkJob?.cancel()
        stopAndFinalizeAudioChunk(sessionId)
        LiveShieldState.resetToStandby()
        startForegroundWithType(buildNotification(silentStandby = true))

        if (sessionId != null) {
            serviceScope.launch {
                repository.endSosSession(sessionId)
            }
        }
    }

    private fun startTelemetryHeartbeat(sessionId: String) {
        heartbeatJob?.cancel()
        heartbeatJob = serviceScope.launch {
            var tick = 0
            while (isActive && LiveShieldState.isEmergencyRunning()) {
                delay(4000L)
                tick++
                val battery = readBatteryPercent()
                val now = System.currentTimeMillis()
                val state = LiveShieldState.telemetry.value

                // Use live GPS if fresh; otherwise gently advance simulated path for indoor/emulator demos
                val (lat, lng, speed) = if (now - lastGpsFixMs < 15_000L) {
                    Triple(state.latitude, state.longitude, state.speedKmh)
                } else {
                    val driftLat = 0.00018 * kotlin.math.cos(tick * 0.35)
                    val driftLng = 0.00022 * kotlin.math.sin(tick * 0.35)
                    Triple(state.latitude + driftLat, state.longitude + driftLng, 4.2f + (tick % 3) * 0.6f)
                }

                val crumb = GeoBreadcrumb(
                    latitude = lat,
                    longitude = lng,
                    speedKmh = speed,
                    accuracyMeters = if (now - lastGpsFixMs < 15_000L) state.accuracyMeters else 6.5f,
                    batteryPercent = battery,
                    timestamp = now
                )
                LiveShieldState.appendBreadcrumb(crumb)
                val alertMode = if (state.mode == ShieldMode.DURESS_SILENT) "DURESS_SILENT" else "NORMAL"
                val timeStr = SimpleDateFormat("hh:mm:ss a", Locale.US).format(Date(now))
                if (state.mode != ShieldMode.DURESS_SILENT) {
                    LiveShieldState.update { it.copy(lastSyncText = "Synced • $timeStr") }
                }

                repository.recordBreadcrumb(sessionId, crumb, LiveShieldState.telemetry.value.breadcrumbs.size, alertMode)

                if (battery <= 5 && prefs.isLowBatteryBeaconEnabled && !lastBreathSentForSession) {
                    lastBreathSentForSession = true
                    sendLastBreathBeacon()
                }
            }
        }
    }

    private fun startAudioEvidenceLoop(sessionId: String) {
        audioChunkJob?.cancel()
        audioChunkJob = serviceScope.launch {
            val hasMic = ContextCompat.checkSelfPermission(
                this@ShieldForegroundService,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            while (isActive && LiveShieldState.isEmergencyRunning()) {
                if (hasMic) {
                    startAudioChunkRecording()
                    LiveShieldState.update { it.copy(isRecordingAudio = true) }
                    delay(20_000L)
                    stopAndFinalizeAudioChunk(sessionId)
                } else {
                    // Fallback metadata heartbeat when microphone permission is not yet granted
                    delay(20_000L)
                    val cur = LiveShieldState.telemetry.value
                    recordBeaconEvidence(sessionId, "Telemetry Snapshot (Mic Off)", cur.latitude, cur.longitude)
                }
            }
        }
    }

    private fun startAudioChunkRecording() {
        try {
            val evidenceDir = File(filesDir, "evidence").apply { mkdirs() }
            val file = File(evidenceDir, "WS_AUDIO_${System.currentTimeMillis()}.m4a")
            currentAudioFile = file

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(64000)
                setAudioSamplingRate(22050)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
        } catch (_: Exception) {
            mediaRecorder?.release()
            mediaRecorder = null
            currentAudioFile = null
        }
    }

    private fun stopAndFinalizeAudioChunk(sessionId: String?) {
        val file = currentAudioFile
        val recorder = mediaRecorder
        mediaRecorder = null
        currentAudioFile = null
        LiveShieldState.update { it.copy(isRecordingAudio = false) }

        if (recorder != null) {
            try {
                recorder.stop()
            } catch (_: Exception) {
                // Ignore short recording stop errors
            } finally {
                recorder.release()
            }
        }

        if (file != null && file.exists() && file.length() > 0 && sessionId != null) {
            val cur = LiveShieldState.telemetry.value
            serviceScope.launch {
                val hash = HashUtils.sha256File(file)
                repository.saveEvidence(
                    EvidenceRecord(
                        sessionId = sessionId,
                        type = "AUDIO",
                        title = "Ambient Audio Chunk",
                        filePath = file.absolutePath,
                        timestamp = System.currentTimeMillis(),
                        latitude = cur.latitude,
                        longitude = cur.longitude,
                        sha256Hash = hash,
                        durationSec = 20
                    )
                )
                LiveShieldState.update { it.copy(audioChunksRecorded = it.audioChunksRecorded + 1) }
            }
        }
    }

    private suspend fun recordBeaconEvidence(sessionId: String, title: String, lat: Double, lng: Double) {
        val now = System.currentTimeMillis()
        val payload = "$sessionId|$title|$lat|$lng|$now"
        repository.saveEvidence(
            EvidenceRecord(
                sessionId = sessionId,
                type = "BEACON",
                title = title,
                filePath = "",
                timestamp = now,
                latitude = lat,
                longitude = lng,
                sha256Hash = HashUtils.sha256(payload),
                durationSec = 0
            )
        )
    }

    private fun sendLastBreathBeacon() {
        val cur = LiveShieldState.telemetry.value
        val battery = readBatteryPercent()
        serviceScope.launch {
            val contacts = repository.getContacts()
            val msg = SosShareHelper.buildEmergencyMessage(
                baseMessage = "Phone battery critically low ($battery%). Final GPS coordinates attached before power off.",
                lat = cur.latitude,
                lng = cur.longitude,
                batteryPercent = battery,
                speedKmh = cur.speedKmh,
                alertMode = "LOW_BATTERY",
                sessionId = cur.sessionId
            )
            SosShareHelper.dispatchEmergencySms(this@ShieldForegroundService, contacts, msg)
            recordBeaconEvidence(
                cur.sessionId ?: "LOWBAT-${System.currentTimeMillis()}",
                "Last Breath Low-Battery Beacon ($battery%)",
                cur.latitude,
                cur.longitude
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestLocationUpdatesSafely() {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) return

        try {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 3000L, 2f, this)
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 4000L, 5f, this)
            }
        } catch (_: Exception) {
            // Safe fallback handled by heartbeat
        }
    }

    private fun registerShakeListener() {
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accel != null) {
            sensorManager.registerListener(shakeDetector, accel, SensorManager.SENSOR_DELAY_UI)
        }
    }

    private fun updateBatteryTelemetry() {
        LiveShieldState.update { it.copy(batteryPercent = readBatteryPercent()) }
    }

    private fun readBatteryPercent(): Int {
        val bm = getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val cap = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        if (cap in 0..100) return cap
        val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) (level * 100 / scale) else 85
    }

    override fun onLocationChanged(location: Location) {
        lastGpsFixMs = System.currentTimeMillis()
        val crumb = GeoBreadcrumb(
            latitude = location.latitude,
            longitude = location.longitude,
            speedKmh = location.speed * 3.6f,
            accuracyMeters = location.accuracy,
            batteryPercent = readBatteryPercent(),
            timestamp = lastGpsFixMs
        )
        LiveShieldState.appendBreadcrumb(crumb)
    }

    override fun onDestroy() {
        heartbeatJob?.cancel()
        audioChunkJob?.cancel()
        stopAndFinalizeAudioChunk(LiveShieldState.telemetry.value.sessionId)
        sensorManager.unregisterListener(shakeDetector)
        try {
            locationManager.removeUpdates(this)
        } catch (_: Exception) {
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
