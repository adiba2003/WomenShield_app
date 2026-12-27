package com.womenshield.app.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "trusted_contacts")
public class TrustedContact {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String name;
    public String phone;
    public String relationship;
    public boolean isPrimary;
    public boolean smsEnabled;
    public boolean callEnabled;

    public TrustedContact(String name, String phone, String relationship,
                          boolean isPrimary, boolean smsEnabled, boolean callEnabled) {
        this.name = name;
        this.phone = phone;
        this.relationship = relationship;
        this.isPrimary = isPrimary;
        this.smsEnabled = smsEnabled;
        this.callEnabled = callEnabled;
    }
}
