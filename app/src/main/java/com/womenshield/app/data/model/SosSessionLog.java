package com.womenshield.app.data.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "sos_session_logs")
public class SosSessionLog {
    @PrimaryKey
    @NonNull
    public String sessionId;
    public long userId;
    public long startedAt;
    public Long endedAt;
    public String triggerSource;
    public String alertMode;
    public double startLat;
    public double startLng;
    public double lastLat;
    public double lastLng;
    public int breadcrumbCount;
    public int smsDispatchedCount;
    public int batteryAtStart;

    public SosSessionLog(@NonNull String sessionId, long userId, long startedAt, Long endedAt,
                         String triggerSource, String alertMode,
                         double startLat, double startLng, double lastLat, double lastLng,
                         int breadcrumbCount, int smsDispatchedCount, int batteryAtStart) {
        this.sessionId = sessionId;
        this.userId = userId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.triggerSource = triggerSource;
        this.alertMode = alertMode;
        this.startLat = startLat;
        this.startLng = startLng;
        this.lastLat = lastLat;
        this.lastLng = lastLng;
        this.breadcrumbCount = breadcrumbCount;
        this.smsDispatchedCount = smsDispatchedCount;
        this.batteryAtStart = batteryAtStart;
    }
}
