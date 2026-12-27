package com.womenshield.app.utils

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Haversine formula to compute great-circle distance (in km) between two GPS points.
 * Directly implements the geolocation math specified in the WomenShield design report.
 */
object GeoUtils {
    private const val EARTH_RADIUS_KM = 6371.0

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }

    fun formatDistance(km: Double): String {
        return if (km < 1.0) "${(km * 1000).toInt()} m away" else String.format("%.2f km away", km)
    }

    /**
     * Computes a dynamic Area Safety Score (0..100) based on nearby safe vs unsafe pins.
     */
    fun computeSafetyScore(safeCount: Int, unsafeCount: Int): Int {
        val raw = 80 + (safeCount * 4) - (unsafeCount * 12)
        return raw.coerceIn(15, 99)
    }
}
