package com.eg.loyalty

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Instant

class LoyaltyServiceTest {

    private val service = LoyaltyService()
    private val freeCheckIn = Reward(id = "r1", name = "Free Check-In", stock = 3, pointsCost = 150)

    @BeforeEach
    fun setUp() {
        service.register("m1")
        service.addReward(freeCheckIn)
    }

    @Test
    fun `earn adds points to balance`() {
        service.earn("m1", 100.0, Instant.parse("2026-01-01T10:00:00Z"))
        assertEquals(100, service.balanceOf("m1"))
    }

    @Test
    fun `earn accumulates across bookings`() {
        service.earn("m1", 300.0, Instant.parse("2026-01-01T10:00:00Z"))
        service.earn("m1", 200.0, Instant.parse("2026-02-01T10:00:00Z"))
        assertEquals(500, service.balanceOf("m1"))
    }

    @Test
    fun `redeem deducts points and stock when sufficient`() = runTest {
        service.earn("m1", 200.0, Instant.parse("2026-01-01T10:00:00Z"))
        assertTrue(service.redeem("m1", "r1"))
        assertEquals(50, service.balanceOf("m1"))
        assertEquals(2, service.stockOf("r1"))
    }

    @Test
    fun `redeem fails when balance insufficient`() = runTest {
        service.earn("m1", 50.0, Instant.parse("2026-01-01T10:00:00Z"))
        assertFalse(service.redeem("m1", "r1"))
        assertEquals(50, service.balanceOf("m1"))
        assertEquals(3, service.stockOf("r1"))
    }

    @Test
    fun `expireOldPoints removes entries past expiry`() {
        service.earn("m1", 500.0, Instant.parse("2024-01-01T10:00:00Z"))
        val removed = service.expireOldPoints(Instant.parse("2026-05-01T10:00:00Z"))
        assertEquals(500, removed)
        assertEquals(0, service.balanceOf("m1"))
    }

    @Test
    fun `tierOf returns GOLD for 50k lifetime`() {
        service.earn("m1", 50_000.0, Instant.parse("2026-01-01T10:00:00Z"))
        assertEquals(Tier.GOLD, service.tierOf("m1"))
    }
}
