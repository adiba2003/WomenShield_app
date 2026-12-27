package com.womenshield.app.data.model;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "safety_pins")
public class SafetyPin {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long createdByUserId; // 0 = public system landmark (police/hospital), >0 = user-submitted
    public String title;
    public String description;
    public String category; // UNSAFE, SAFE, POLICE, HOSPITAL, PHARMACY
    public double latitude;
    public double longitude;
    public String phone;
    public int reportsCount;
    public long timestamp;

    @Ignore
    public SafetyPin(String title, String description, String category,
                     double latitude, double longitude, String phone,
                     int reportsCount, long timestamp) {
        this(0L, title, description, category, latitude, longitude, phone, reportsCount, timestamp);
    }

    public SafetyPin(long createdByUserId, String title, String description, String category,
                     double latitude, double longitude, String phone,
                     int reportsCount, long timestamp) {
        this.createdByUserId = createdByUserId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.latitude = latitude;
        this.longitude = longitude;
        this.phone = phone;
        this.reportsCount = reportsCount;
        this.timestamp = timestamp;
    }
}
