package com.eg.loyalty

/**
 * A catalog entry that a member can redeem points for.
 *
 * Identity (id, name, pointsCost) is fixed at publication.
 * [stock] changes over time as redemptions happen.
 */
data class Reward(
    val id: String,
    val name: String,
    var stock: Int,
    val pointsCost: Int,
)
