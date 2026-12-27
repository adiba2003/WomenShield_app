package com.womenshield.app.core;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.womenshield.app.data.model.GeoBreadcrumb;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LiveShieldState {
    public enum ShieldMode {
        STANDBY,
        SOS_ACTIVE,
        DURESS_SILENT
    }

    public static class WalkWithMeState {
        public boolean isActive = false;
        public String destination = "";
        public long targetEpochMs = 0L;
        public int remainingSec = 0;
        public int totalSec = 0;

        public WalkWithMeState() {}

        public WalkWithMeState(boolean isActive, String destination, long targetEpochMs,
                               int remainingSec, int totalSec) {
            this.isActive = isActive;
            this.destination = destination;
            this.targetEpochMs = targetEpochMs;
            this.remainingSec = remainingSec;
            this.totalSec = totalSec;
        }
    }

    public static class LiveTelemetry {
        public ShieldMode mode = ShieldMode.STANDBY;
        public String sessionId = null;
        public String triggerSource = "";
        public long startedAtMs = 0L;
        public double latitude = 23.7465;
        public double longitude = 90.3760;
        public float speedKmh = 0f;
        public float accuracyMeters = 8f;
        public int batteryPercent = 86;
        public int audioChunksRecorded = 0;
        public boolean isRecordingAudio = false;
        public int smsDispatchedCount = 0;
        public int nearbyHelpersNotified = 0;
        public String lastSyncText = "Standby • Ready";
        public List<GeoBreadcrumb> breadcrumbs = new ArrayList<>();
        public WalkWithMeState walkState = new WalkWithMeState();

        public LiveTelemetry copy() {
            LiveTelemetry c = new LiveTelemetry();
            c.mode = this.mode;
            c.sessionId = this.sessionId;
            c.triggerSource = this.triggerSource;
            c.startedAtMs = this.startedAtMs;
            c.latitude = this.latitude;
            c.longitude = this.longitude;
            c.speedKmh = this.speedKmh;
            c.accuracyMeters = this.accuracyMeters;
            c.batteryPercent = this.batteryPercent;
            c.audioChunksRecorded = this.audioChunksRecorded;
            c.isRecordingAudio = this.isRecordingAudio;
            c.smsDispatchedCount = this.smsDispatchedCount;
            c.nearbyHelpersNotified = this.nearbyHelpersNotified;
            c.lastSyncText = this.lastSyncText;
            c.breadcrumbs = new ArrayList<>(this.breadcrumbs);
            c.walkState = new WalkWithMeState(
                    this.walkState.isActive,
                    this.walkState.destination,
                    this.walkState.targetEpochMs,
                    this.walkState.remainingSec,
                    this.walkState.totalSec
            );
            return c;
        }
    }

    private static LiveTelemetry current = new LiveTelemetry();
    private static final MutableLiveData<LiveTelemetry> liveData = new MutableLiveData<>(current.copy());

    public static LiveData<LiveTelemetry> observe() {
        return liveData;
    }

    public static synchronized LiveTelemetry getSnapshot() {
        return current.copy();
    }

    public interface Updater {
        void apply(LiveTelemetry t);
    }

    public static synchronized void update(Updater updater) {
        LiveTelemetry next = current.copy();
        updater.apply(next);
        current = next;
        liveData.postValue(next.copy());
    }

    public static synchronized void appendBreadcrumb(GeoBreadcrumb crumb) {
        LiveTelemetry next = current.copy();
        next.latitude = crumb.latitude;
        next.longitude = crumb.longitude;
        next.speedKmh = crumb.speedKmh;
        next.accuracyMeters = crumb.accuracyMeters;
        next.batteryPercent = crumb.batteryPercent;
        List<GeoBreadcrumb> list = new ArrayList<>(next.breadcrumbs);
        list.add(crumb);
        if (list.size() > 120) {
            list = new ArrayList<>(list.subList(list.size() - 120, list.size()));
        }
        next.breadcrumbs = Collections.unmodifiableList(list);
        current = next;
        liveData.postValue(next.copy());
    }

    public static synchronized boolean isEmergencyRunning() {
        return current.mode == ShieldMode.SOS_ACTIVE || current.mode == ShieldMode.DURESS_SILENT;
    }

    public static synchronized void resetToStandby() {
        LiveTelemetry next = current.copy();
        next.mode = ShieldMode.STANDBY;
        next.sessionId = null;
        next.triggerSource = "";
        next.startedAtMs = 0L;
        next.isRecordingAudio = false;
        next.nearbyHelpersNotified = 0;
        next.lastSyncText = "Standby • Ready";
        current = next;
        liveData.postValue(next.copy());
    }

    /** Completely clears all in-memory telemetry when switching accounts or signing out. */
    public static synchronized void resetForUserSwitch() {
        current = new LiveTelemetry();
        liveData.postValue(current.copy());
    }
}
