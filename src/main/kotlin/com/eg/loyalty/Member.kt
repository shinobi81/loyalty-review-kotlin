package com.eg.loyalty

import java.time.Instant

/**
 * A single entry in a member's points ledger.
 */
data class LedgerEntry(
    val points: Int,
    val earnedAt: Instant,
    val expiresAt: Instant,
)

/**
 * A loyalty program member.
 *
 * Holds a ledger of points earned, the current spendable balance,
 * and the lifetime total used for tier calculation.
 */
class Member(val id: String) {
    val ledger: MutableList<LedgerEntry> = mutableListOf()

    /**
     * Points currently spendable (after earnings, redemptions and expirations).
     */
    @Volatile
    var currentPoints: Int = 0
        private set

    /**
     * Total points ever earned by this member — drives tier.
     */
    var lifetimePoints: Int = 0
        private set

    internal fun addEntry(entry: LedgerEntry) {
        ledger += entry
        currentPoints += entry.points
        lifetimePoints += entry.points
    }

    internal fun deduct(points: Int) {
        currentPoints -= points
    }
}
