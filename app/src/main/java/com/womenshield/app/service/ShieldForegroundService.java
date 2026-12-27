package com.womenshield.app.service;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.MediaRecorder;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.womenshield.app.R;
import com.womenshield.app.WomenShieldApp;
import com.womenshield.app.core.LiveShieldState;
import com.womenshield.app.data.db.ShieldDatabase;
import com.womenshield.app.data.model.EvidenceRecord;
import com.womenshield.app.data.model.GeoBreadcrumb;
import com.womenshield.app.data.model.SosSessionLog;
import com.womenshield.app.data.model.TrustedContact;
import com.womenshield.app.data.prefs.ShieldPreferences;
import com.womenshield.app.data.repository.ShieldRepository;
import com.womenshield.app.ui.main.MainActivity;
import com.womenshield.app.ui.sos.SosActiveActivity;
import com.womenshield.app.utils.HashUtils;
import com.womenshield.app.utils.ShakeDetector;
import com.womenshield.app.utils.SosShareHelper;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ShieldForegroundService extends Service implements LocationListener {
    public static final String ACTION_START_MONITOR = "com.womenshield.app.ACTION_START_MONITOR";
    public static final String ACTION_TRIGGER_SOS = "com.womenshield.app.ACTION_TRIGGER_SOS";
    public static final String ACTION_DURESS_ESCALATE = "com.womenshield.app.ACTION_DURESS_ESCALATE";
    public static final String ACTION_STOP_SOS = "com.womenshield.app.ACTION_STOP_SOS";
    public static final String ACTION_BATTERY_LAST_BREATH = "com.womenshield.app.ACTION_BATTERY_LAST_BREATH";
    public static final String EXTRA_TRIGGER_SOURCE = "extra_trigger_source";
    private static final int NOTIF_ID = 1009;

    public static void startMonitoring(Context context) {
        Intent intent = new Intent(context, ShieldForegroundService.class);
        intent.setAction(ACTION_START_MONITOR);
        ContextCompat.startForegroundService(context, intent);
    }

    public static void triggerSos(Context context, String source) {
        Intent intent = new Intent(context, ShieldForegroundService.class);
        intent.setAction(ACTION_TRIGGER_SOS);
        intent.putExtra(EXTRA_TRIGGER_SOURCE, source);
        ContextCompat.startForegroundService(context, intent);
    }

    public static void escalateToDuress(Context context) {
        Intent intent = new Intent(context, ShieldForegroundService.class);
        intent.setAction(ACTION_DURESS_ESCALATE);
        ContextCompat.startForegroundService(context, intent);
    }

    public static void stopSos(Context context) {
        Intent intent = new Intent(context, ShieldForegroundService.class);
        intent.setAction(ACTION_STOP_SOS);
        context.startService(intent);
    }

    private ShieldPreferences prefs;
    private ShieldRepository repository;
    private LocationManager locationManager;
    private SensorManager sensorManager;
    private ShakeDetector shakeDetector;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private int tickCount = 0;
    private long lastGpsFixMs = 0L;
    private boolean lastBreathSent = false;
    private MediaRecorder mediaRecorder;
    private File currentAudioFile;

    private final Runnable heartbeatRunnable = new Runnable() {
        @Override
        public void run() {
            if (!LiveShieldState.isEmergencyRunning()) return;
            long now = System.currentTimeMillis();
            int battery = readBatteryPercent();
            // Always read real GPS telemetry (no simulated drift!)
            updateWithLastKnownLocationIfAvailable();
            LiveShieldState.LiveTelemetry st = LiveShieldState.getSnapshot();

            GeoBreadcrumb crumb = new GeoBreadcrumb(
                    st.latitude, st.longitude, st.speedKmh, st.accuracyMeters, battery, now);
            LiveShieldState.appendBreadcrumb(crumb);

            if (st.mode != LiveShieldState.ShieldMode.DURESS_SILENT) {
                String t = new SimpleDateFormat("hh:mm:ss a", Locale.US).format(new Date(now));
                boolean hasFix = (now - lastGpsFixMs < 30000L) && lastGpsFixMs > 0L;
                LiveShieldState.update(s -> s.lastSyncText = hasFix
                        ? "Live GPS synced • " + t
                        : "Waiting for GPS signal • " + t);
            }

            final String sessionId = st.sessionId;
            final String mode = (st.mode == LiveShieldState.ShieldMode.DURESS_SILENT) ? "DURESS_SILENT" : "NORMAL";
            if (sessionId != null) {
                int count = LiveShieldState.getSnapshot().breadcrumbs.size();
                ShieldDatabase.DB_EXECUTOR.execute(() ->
                        repository.recordBreadcrumbSync(sessionId, crumb, count, mode));
            }

            if (battery <= 5 && prefs.isLowBatteryBeaconEnabled() && !lastBreathSent) {
                lastBreathSent = true;
                sendLastBreathBeacon();
            }
            handler.postDelayed(this, 4000L);
        }
    };

    private final Runnable audioCycleRunnable = new Runnable() {
        @Override
        public void run() {
            if (!LiveShieldState.isEmergencyRunning()) return;
            String sessionId = LiveShieldState.getSnapshot().sessionId;
            stopAndFinalizeAudioChunk(sessionId);
            boolean hasMic = ContextCompat.checkSelfPermission(ShieldForegroundService.this,
                    Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
            if (hasMic) {
                startAudioChunkRecording();
                LiveShieldState.update(s -> s.isRecordingAudio = true);
            } else if (sessionId != null) {
                LiveShieldState.LiveTelemetry cur = LiveShieldState.getSnapshot();
                ShieldDatabase.DB_EXECUTOR.execute(() ->
                        recordBeaconEvidence(sessionId, "Telemetry Snapshot (Mic Off)", cur.latitude, cur.longitude));
            }
            handler.postDelayed(this, 20000L);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = new ShieldPreferences(this);
        repository = new ShieldRepository(this);
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        shakeDetector = new ShakeDetector(
                () -> prefs.getShakeSensitivity(),
                () -> {
                    if (prefs.isShakeEnabled() && !LiveShieldState.isEmergencyRunning()) {
                        handleTriggerSos("SHAKE", true);
                    }
                }
        );
        if (sensorManager != null) {
            Sensor accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (accel != null) {
                sensorManager.registerListener(shakeDetector, accel, SensorManager.SENSOR_DELAY_UI);
            }
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForegroundWithType(buildNotification(!LiveShieldState.isEmergencyRunning()));
        if (intent != null && intent.getAction() != null) {
            switch (intent.getAction()) {
                case ACTION_START_MONITOR:
                    requestLocationUpdatesSafely();
                    LiveShieldState.update(s -> s.batteryPercent = readBatteryPercent());
                    break;
                case ACTION_TRIGGER_SOS:
                    String source = intent.getStringExtra(EXTRA_TRIGGER_SOURCE);
                    if (source == null) source = "BUTTON";
                    handleTriggerSos(source, !"DURESS".equals(source));
                    break;
                case ACTION_DURESS_ESCALATE:
                    handleDuressEscalation();
                    break;
                case ACTION_STOP_SOS:
                    handleStopSos();
                    break;
                case ACTION_BATTERY_LAST_BREATH:
                    if (prefs.isLowBatteryBeaconEnabled()) {
                        sendLastBreathBeacon();
                    }
                    break;
            }
        }
        return START_STICKY;
    }

    private void startForegroundWithType(Notification notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            int types = ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION;
            boolean hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED;
            if (hasMic && LiveShieldState.isEmergencyRunning()) {
                types |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
            }
            try {
                startForeground(NOTIF_ID, notification, types);
            } catch (Exception e) {
                startForeground(NOTIF_ID, notification);
            }
        } else {
            startForeground(NOTIF_ID, notification);
        }
    }

    private Notification buildNotification(boolean silentStandby) {
        boolean isDuress = LiveShieldState.getSnapshot().mode == LiveShieldState.ShieldMode.DURESS_SILENT;
        Intent target = (silentStandby || isDuress)
                ? new Intent(this, MainActivity.class)
                : new Intent(this, SosActiveActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, target,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String title = (silentStandby || isDuress)
                ? "System Safety Monitor Active"
                : "WomenShield SOS ACTIVE • Streaming Live";
        String text = (silentStandby || isDuress)
                ? "Protected in standby • Tap to open"
                : "Live GPS & evidence vault active. Tap to manage.";
        String channel = (silentStandby || isDuress) ? WomenShieldApp.CHANNEL_GUARD : WomenShieldApp.CHANNEL_SOS;

        return new NotificationCompat.Builder(this, channel)
                .setSmallIcon(R.drawable.ic_shield_sos)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(pi)
                .setOngoing(true)
                .setPriority((silentStandby || isDuress)
                        ? NotificationCompat.PRIORITY_LOW : NotificationCompat.PRIORITY_HIGH)
                .build();
    }

    private void handleTriggerSos(String source, boolean launchScreen) {
        LiveShieldState.LiveTelemetry cur = LiveShieldState.getSnapshot();
        String sessionId = LiveShieldState.isEmergencyRunning() && cur.sessionId != null
                ? cur.sessionId
                : "WS-" + UUID.randomUUID().toString().substring(0, 8);
        long now = System.currentTimeMillis();
        int battery = readBatteryPercent();
        int helpers = 0; // Real nearby helper count comes from cloud backend when Firebase is linked

        lastBreathSent = false;
        LiveShieldState.update(s -> {
            s.mode = LiveShieldState.ShieldMode.SOS_ACTIVE;
            s.sessionId = sessionId;
            s.triggerSource = source;
            if (s.startedAtMs == 0L) s.startedAtMs = now;
            s.batteryPercent = battery;
            s.nearbyHelpersNotified = helpers;
            s.lastSyncText = "Live stream started • " + source;
        });

        startForegroundWithType(buildNotification(false));
        requestLocationUpdatesSafely();

        ShieldDatabase.DB_EXECUTOR.execute(() -> {
            SosSessionLog log = new SosSessionLog(sessionId, prefs.getCurrentUserId(), now, null, source, "NORMAL",
                    cur.latitude, cur.longitude, cur.latitude, cur.longitude, 0, 0, battery);
            repository.startSosSessionSync(log);

            List<TrustedContact> contacts = repository.getContactsSync();
            String msg = SosShareHelper.buildEmergencyMessage(prefs.getCustomSosMessage(),
                    cur.latitude, cur.longitude, battery, cur.speedKmh, "NORMAL", sessionId);
            int sent = SosShareHelper.dispatchEmergencySms(ShieldForegroundService.this, contacts, msg);
            if (sent > 0) repository.incrementSmsSync(sessionId, sent);

            LiveShieldState.update(s -> {
                s.smsDispatchedCount += sent;
                s.lastSyncText = sent > 0
                        ? "Alerted " + sent + " guardian(s) via SMS"
                        : "Live GPS streaming (SMS ready)";
            });
            recordBeaconEvidence(sessionId, "SOS Triggered (" + source + ")", cur.latitude, cur.longitude);
        });

        handler.removeCallbacks(heartbeatRunnable);
        handler.postDelayed(heartbeatRunnable, 4000L);

        if (prefs.isAutoAudioEnabled()) {
            handler.removeCallbacks(audioCycleRunnable);
            handler.post(audioCycleRunnable);
        }

        if (launchScreen) {
            Intent act = new Intent(this, SosActiveActivity.class);
            act.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(act);
        }
    }

    private void handleDuressEscalation() {
        LiveShieldState.LiveTelemetry cur = LiveShieldState.getSnapshot();
        if (cur.sessionId == null) return;
        int battery = readBatteryPercent();

        LiveShieldState.update(s -> {
            s.mode = LiveShieldState.ShieldMode.DURESS_SILENT;
            s.lastSyncText = "Standby • Ready";
        });
        startForegroundWithType(buildNotification(true));

        ShieldDatabase.DB_EXECUTOR.execute(() -> {
            repository.escalateToDuressSync(cur.sessionId);
            List<TrustedContact> contacts = repository.getContactsSync();
            String msg = SosShareHelper.buildEmergencyMessage(
                    "User entered DURESS FAKE-CANCEL PIN! DO NOT call back loudly—alert authorities silently.",
                    cur.latitude, cur.longitude, battery, cur.speedKmh, "DURESS_SILENT", cur.sessionId);
            int sent = SosShareHelper.dispatchEmergencySms(ShieldForegroundService.this, contacts, msg);
            if (sent > 0) repository.incrementSmsSync(cur.sessionId, sent);
            recordBeaconEvidence(cur.sessionId, "DURESS PIN ESCALATION", cur.latitude, cur.longitude);
        });
    }

    private void handleStopSos() {
        String sessionId = LiveShieldState.getSnapshot().sessionId;
        handler.removeCallbacks(heartbeatRunnable);
        handler.removeCallbacks(audioCycleRunnable);
        stopAndFinalizeAudioChunk(sessionId);
        LiveShieldState.resetToStandby();
        startForegroundWithType(buildNotification(true));
        if (sessionId != null) {
            ShieldDatabase.DB_EXECUTOR.execute(() -> repository.endSosSessionSync(sessionId));
        }
    }

    private void startAudioChunkRecording() {
        try {
            File dir = new File(getFilesDir(), "evidence");
            if (!dir.exists()) dir.mkdirs();
            currentAudioFile = new File(dir, "WS_AUDIO_" + System.currentTimeMillis() + ".m4a");

            mediaRecorder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    ? new MediaRecorder(this)
                    : new MediaRecorder();
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            mediaRecorder.setAudioEncodingBitRate(64000);
            mediaRecorder.setAudioSamplingRate(22050);
            mediaRecorder.setOutputFile(currentAudioFile.getAbsolutePath());
            mediaRecorder.prepare();
            mediaRecorder.start();
        } catch (Exception e) {
            if (mediaRecorder != null) {
                mediaRecorder.release();
                mediaRecorder = null;
            }
            currentAudioFile = null;
        }
    }

    private void stopAndFinalizeAudioChunk(@Nullable String sessionId) {
        File file = currentAudioFile;
        MediaRecorder rec = mediaRecorder;
        currentAudioFile = null;
        mediaRecorder = null;
        LiveShieldState.update(s -> s.isRecordingAudio = false);

        if (rec != null) {
            try { rec.stop(); } catch (Exception ignored) {}
            try { rec.release(); } catch (Exception ignored) {}
        }

        if (file != null && file.exists() && file.length() > 0 && sessionId != null) {
            LiveShieldState.LiveTelemetry cur = LiveShieldState.getSnapshot();
            ShieldDatabase.DB_EXECUTOR.execute(() -> {
                String hash = HashUtils.sha256File(file);
                repository.saveEvidenceSync(new EvidenceRecord(
                        prefs.getCurrentUserId(), sessionId, "AUDIO", "Ambient Audio Chunk", file.getAbsolutePath(),
                        System.currentTimeMillis(), cur.latitude, cur.longitude, hash, 20, false));
                LiveShieldState.update(s -> s.audioChunksRecorded += 1);
            });
        }
    }

    private void recordBeaconEvidence(String sessionId, String title, double lat, double lng) {
        long now = System.currentTimeMillis();
        String hash = HashUtils.sha256(sessionId + "|" + title + "|" + lat + "|" + lng + "|" + now);
        repository.saveEvidenceSync(new EvidenceRecord(
                prefs.getCurrentUserId(), sessionId, "BEACON", title, "", now, lat, lng, hash, 0, false));
    }

    private void sendLastBreathBeacon() {
        LiveShieldState.LiveTelemetry cur = LiveShieldState.getSnapshot();
        int battery = readBatteryPercent();
        ShieldDatabase.DB_EXECUTOR.execute(() -> {
            List<TrustedContact> contacts = repository.getContactsSync();
            String msg = SosShareHelper.buildEmergencyMessage(
                    "Phone battery critically low (" + battery + "%). Final GPS coordinates attached.",
                    cur.latitude, cur.longitude, battery, cur.speedKmh, "LOW_BATTERY", cur.sessionId);
            SosShareHelper.dispatchEmergencySms(ShieldForegroundService.this, contacts, msg);
            recordBeaconEvidence(
                    cur.sessionId != null ? cur.sessionId : "LOWBAT-" + System.currentTimeMillis(),
                    "Last Breath Low-Battery Beacon (" + battery + "%)",
                    cur.latitude, cur.longitude);
        });
    }

    @SuppressLint("MissingPermission")
    private void requestLocationUpdatesSafely() {
        boolean fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (!fine && !coarse || locationManager == null) return;
        try {
            updateWithLastKnownLocationIfAvailable();
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 3000L, 2f, this);
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 4000L, 5f, this);
            }
        } catch (Exception ignored) {}
    }

    @SuppressLint("MissingPermission")
    private void updateWithLastKnownLocationIfAvailable() {
        if (locationManager == null) return;
        boolean fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (!fine && !coarse) return;
        try {
            Location gps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            Location net = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            Location best = gps;
            if (best == null || (net != null && net.getTime() > best.getTime())) best = net;
            if (best != null && best.getTime() > lastGpsFixMs) {
                lastGpsFixMs = best.getTime();
                final Location chosen = best;
                LiveShieldState.update(s -> {
                    s.latitude = chosen.getLatitude();
                    s.longitude = chosen.getLongitude();
                    s.accuracyMeters = chosen.getAccuracy();
                    s.speedKmh = chosen.getSpeed() * 3.6f;
                    s.batteryPercent = readBatteryPercent();
                });
            }
        } catch (Exception ignored) {}
    }

    private int readBatteryPercent() {
        BatteryManager bm = (BatteryManager) getSystemService(Context.BATTERY_SERVICE);
        if (bm != null) {
            int cap = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
            if (cap >= 0 && cap <= 100) return cap;
        }
        Intent intent = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (intent != null) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            if (level >= 0 && scale > 0) return (level * 100) / scale;
        }
        return 85;
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        lastGpsFixMs = System.currentTimeMillis();
        LiveShieldState.appendBreadcrumb(new GeoBreadcrumb(
                location.getLatitude(), location.getLongitude(),
                location.getSpeed() * 3.6f, location.getAccuracy(),
                readBatteryPercent(), lastGpsFixMs));
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(heartbeatRunnable);
        handler.removeCallbacks(audioCycleRunnable);
        stopAndFinalizeAudioChunk(LiveShieldState.getSnapshot().sessionId);
        if (sensorManager != null) sensorManager.unregisterListener(shakeDetector);
        if (locationManager != null) {
            try { locationManager.removeUpdates(this); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
