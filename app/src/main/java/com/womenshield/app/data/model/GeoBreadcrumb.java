package com.womenshield.app.data.model;

public class GeoBreadcrumb {
    public final double latitude;
    public final double longitude;
    public final float speedKmh;
    public final float accuracyMeters;
    public final int batteryPercent;
    public final long timestamp;

    public GeoBreadcrumb(double latitude, double longitude, float speedKmh,
                         float accuracyMeters, int batteryPercent, long timestamp) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.speedKmh = speedKmh;
        this.accuracyMeters = accuracyMeters;
        this.batteryPercent = batteryPercent;
        this.timestamp = timestamp;
    }
}
