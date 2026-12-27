package com.womenshield.app.utils;

import java.util.Locale;

public class GeoUtils {
    private static final double EARTH_RADIUS_KM = 6371.0;

    public static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.pow(Math.sin(dLon / 2), 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    public static String formatDistance(double km) {
        if (km < 1.0) {
            return ((int) (km * 1000)) + " m away";
        }
        return String.format(Locale.US, "%.2f km away", km);
    }

    public static int computeSafetyScore(int safeCount, int unsafeCount) {
        int raw = 80 + (safeCount * 4) - (unsafeCount * 12);
        return Math.max(15, Math.min(99, raw));
    }
}
