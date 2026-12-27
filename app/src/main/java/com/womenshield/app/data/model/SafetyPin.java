package com.womenshield.app.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "safety_pins")
public class SafetyPin {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String title;
    public String description;
    public String category; // UNSAFE, SAFE, POLICE, HOSPITAL, PHARMACY
    public double latitude;
    public double longitude;
    public String phone;
    public int reportsCount;
    public long timestamp;

    public SafetyPin(String title, String description, String category,
                     double latitude, double longitude, String phone,
                     int reportsCount, long timestamp) {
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
