package com.womenshield.app.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class UserAccount {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String username;
    public String email;
    public String phone;
    public String passwordHash;
    public long createdAt;

    public UserAccount(String username, String email, String phone, String passwordHash, long createdAt) {
        this.username = username;
        this.email = email;
        this.phone = phone;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }
}
