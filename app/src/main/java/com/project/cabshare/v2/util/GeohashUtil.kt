package com.project.cabshare.v2.util

import kotlin.math.*

/**
 * Lightweight zero-dependency Geohash + Haversine helper for Spark-friendly geo queries.
 */
object GeohashUtil {
    private const val BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz"
    private const val EARTH_RADIUS_KM = 6371.0

    fun encode(lat: Double, lng: Double, precision: Int = 5): String {
        require(precision in 1..12) { "Precision must be between 1 and 12" }
        var latMin = -90.0
        var latMax = 90.0
        var lngMin = -180.0
        var lngMax = 180.0
        var isEven = true
        var bit = 0
        var ch = 0
        val result = StringBuilder(precision)

        while (result.length < precision) {
            if (isEven) {
                val mid = (lngMin + lngMax) / 2.0
                if (lng >= mid) {
                    ch = ch or (1 shl (4 - bit))
                    lngMin = mid
                } else {
                    lngMax = mid
                }
            } else {
                val mid = (latMin + latMax) / 2.0
                if (lat >= mid) {
                    ch = ch or (1 shl (4 - bit))
                    latMin = mid
                } else {
                    latMax = mid
                }
            }
            isEven = !isEven
            if (bit < 4) {
                bit++
            } else {
                result.append(BASE32[ch])
                bit = 0
                ch = 0
            }
        }
        return result.toString()
    }

    /**
     * Returns the center geohash plus its 8 surrounding cells (~5x5 km at precision 5)
     * for single `whereIn` Firestore queries.
     */
    fun neighborGrid(lat: Double, lng: Double, precision: Int = 5): List<String> {
        val latStep = when (precision) {
            4 -> 0.175
            5 -> 0.044
            else -> 0.011
        }
        val lngStep = when (precision) {
            4 -> 0.35
            5 -> 0.044
            else -> 0.011
        }
        val hashes = linkedSetOf<String>()
        for (dLat in -1..1) {
            for (dLng in -1..1) {
                val sampleLat = (lat + dLat * latStep).coerceIn(-89.9, 89.9)
                val sampleLng = ((lng + dLng * lngStep + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
                hashes.add(encode(sampleLat, sampleLng, precision))
            }
        }
        return hashes.toList()
    }

    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return 2 * EARTH_RADIUS_KM * asin(min(1.0, sqrt(a)))
    }
}
