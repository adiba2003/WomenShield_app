package com.womenshield.app.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "incident_reports")
public class IncidentReport {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long userId;
    public String category;
    public String severity;
    public String description;
    public boolean isAnonymous;
    public double latitude;
    public double longitude;
    public String evidenceNote;
    public String status;
    public long timestamp;

    public IncidentReport(long userId, String category, String severity, String description,
                          boolean isAnonymous, double latitude, double longitude,
                          String evidenceNote, String status, long timestamp) {
        this.userId = userId;
        this.category = category;
        this.severity = severity;
        this.description = description;
        this.isAnonymous = isAnonymous;
        this.latitude = latitude;
        this.longitude = longitude;
        this.evidenceNote = evidenceNote;
        this.status = status;
        this.timestamp = timestamp;
    }
}
