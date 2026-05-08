package com.eg.loyalty

import java.time.Duration
import java.time.Instant

/**
 * Loyalty tier, based on lifetime points earned (not current balance).
 */
enum class Tier { BLUE, SILVER, GOLD, PLATINUM }

/**
 * In-memory loyalty engine (LOY-142).
 *
 * Exposes the operations the Booking API and Rewards API call:
 * earning points from bookings, redeeming points for rewards,
 * expiring old points, and looking up a member's current tier.
 *
 * See `REQUIREMENTS.md` for the full ticket.
 */
class LoyaltyService {

    private val expiry: Duration = Duration.ofDays(18L * 30L)

    private val members: MutableMap<String, Member> = mutableMapOf()
    private val catalog: MutableSet<Reward> = mutableSetOf()
    private val redemptionCount: MutableMap<Reward, Int> = mutableMapOf()

    /**
     * Register a new member with a zero balance.
     *
     * @param memberId unique member identifier (validated by the caller)
     * @return the newly created member
     */
    fun register(memberId: String): Member {
        val m = Member(memberId)
        members[memberId] = m
        return m
    }

    /**
     * Add a reward to the catalog.
     * Once published, a reward's id, name and point cost do not change;
     * only stock decreases as redemptions happen.
     */
    fun addReward(reward: Reward) {
        catalog += reward
        redemptionCount[reward] = 0
    }

    /**
     * Returns the current stock of the reward with the given id, or 0 if unknown.
     */
    fun stockOf(rewardId: String): Int =
        catalog.firstOrNull { it.id == rewardId }?.stock ?: 0

    /**
     * Returns the number of successful redemptions recorded for the given reward.
     */
    fun redemptionsOf(reward: Reward): Int =
        redemptionCount.getOrDefault(reward, 0)

    /**
     * Returns the member's current spendable points balance.
     */
    fun balanceOf(memberId: String): Int =
        requireMember(memberId).currentPoints

    /**
     * Credit points earned from a confirmed booking.
     *
     * One point is awarded per EUR spent. Booking amounts include cents
     * (e.g. 99.99 EUR). The resulting ledger entry expires 18 months after
     * the booking date.
     *
     * @param memberId the member who made the booking
     * @param bookingAmountEur total booking amount in EUR, including cents
     * @param bookedAt when the booking was confirmed
     */
    fun earn(memberId: String, bookingAmountEur: Double, bookedAt: Instant) {
        val m = requireMember(memberId)
        val points: Int = (bookingAmountEur * 1.0).toInt()
        val expiresAt = bookedAt.plus(expiry)
        m.addEntry(LedgerEntry(points, bookedAt, expiresAt))
    }

    /**
     * Redeem a reward for the given member.
     *
     * On success the member's balance decreases by the reward's point cost,
     * the reward's stock decreases by one, and the redemption counter for that
     * reward increases by one.
     *
     * Returns `false` (and leaves all state unchanged) if the member has
     * insufficient points, the reward is unknown, or the reward is out of stock.
     *
     * @return `true` if the redemption succeeded.
     */
    suspend fun redeem(memberId: String, rewardId: String): Boolean {
        val m = requireMember(memberId)
        val reward = catalog.firstOrNull { it.id == rewardId } ?: return false
        if (reward.stock <= 0) return false
        if (m.currentPoints < reward.pointsCost) return false
        m.deduct(reward.pointsCost)
        reward.stock -= 1
        redemptionCount[reward] = (redemptionCount[reward] ?: 0) + 1
        return true
    }

    /**
     * Remove ledger entries whose expiration date has passed.
     *
     * @param asOf the cutoff timestamp; entries expired before this are removed
     * @return the total number of points removed across all members
     */
    fun expireOldPoints(asOf: Instant): Int {
        var removed = 0
        for (m in members.values) {
            val it = m.ledger.iterator()
            while (it.hasNext()) {
                val e = it.next()
                if (e.expiresAt.isBefore(asOf)) {
                    it.remove()
                    m.deduct(e.points)
                    removed += e.points
                }
            }
        }
        return removed
    }

    /**
     * Compute the member's current tier from their lifetime points earned.
     *
     * Thresholds (from REQUIREMENTS.md):
     *   - BLUE: below 5,000
     *   - SILVER: 5,000 up to 20,000
     *   - GOLD: 20,000 up to 100,000
     *   - PLATINUM: 100,000 and above
     *
     * A member who has earned exactly 5,000 lifetime points is SILVER; the same
     * inclusive rule applies at every boundary.
     */
    fun tierOf(memberId: String): Tier {
        val lifetime = requireMember(memberId).lifetimePoints
        return when {
            lifetime > 100_000 -> Tier.PLATINUM
            lifetime > 20_000 -> Tier.GOLD
            lifetime > 5_000 -> Tier.SILVER
            else -> Tier.BLUE
        }
    }

    private fun requireMember(memberId: String): Member =
        members[memberId] ?: throw IllegalArgumentException("unknown member: $memberId")
}
