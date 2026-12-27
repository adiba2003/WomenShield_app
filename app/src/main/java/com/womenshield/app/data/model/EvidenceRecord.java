package com.womenshield.app.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "evidence_records")
public class EvidenceRecord {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long userId;
    public String sessionId;
    public String type; // AUDIO, BEACON, NOTE
    public String title;
    public String filePath;
    public long timestamp;
    public double latitude;
    public double longitude;
    public String sha256Hash;
    public int durationSec;
    public boolean synced;

    public EvidenceRecord(long userId, String sessionId, String type, String title, String filePath,
                          long timestamp, double latitude, double longitude,
                          String sha256Hash, int durationSec, boolean synced) {
        this.userId = userId;
        this.sessionId = sessionId;
        this.type = type;
        this.title = title;
        this.filePath = filePath;
        this.timestamp = timestamp;
        this.latitude = latitude;
        this.longitude = longitude;
        this.sha256Hash = sha256Hash;
        this.durationSec = durationSec;
        this.synced = synced;
    }
}
