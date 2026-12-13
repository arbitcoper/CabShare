package com.project.cabshare.v2.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeohashUtilTest {

    @Test
    fun `encode generates deterministic valid base32 hash`() {
        val hash1 = GeohashUtil.encode(25.5941, 85.1376, precision = 5)
        val hash2 = GeohashUtil.encode(25.5941, 85.1376, precision = 5)
        assertEquals(5, hash1.length)
        assertEquals(hash1, hash2)
        assertTrue(hash1.all { it in "0123456789bcdefghjkmnpqrstuvwxyz" })
    }

    @Test
    fun `neighborGrid returns up to 9 unique cells including center`() {
        val center = GeohashUtil.encode(25.5941, 85.1376, precision = 5)
        val grid = GeohashUtil.neighborGrid(25.5941, 85.1376, precision = 5)
        assertTrue(grid.contains(center))
        assertTrue(grid.size in 1..9)
    }

    @Test
    fun `distanceKm between IIT Patna Bihta and Patna Junction is around 28-35 km`() {
        val km = GeohashUtil.distanceKm(25.5356, 84.8513, 25.6022, 85.1376)
        assertTrue("Expected ~30 km, got $km", km in 25.0..38.0)
    }
}
