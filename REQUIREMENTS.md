# LOY-142 — Loyalty service: earn, redeem, expire, tier

> **Type:** Story
> **Assignee:** (previous dev)
> **Status:** In Review
> **Epic:** One Key core engine MVP

## Context

We're building the first iteration of the One Key loyalty engine. Members earn points from bookings, spend points on rewards, and sit in a tier based on their lifetime activity. This ticket covers the in-memory service that the rest of the backend will call.

No persistence yet — everything lives in memory. A follow-up ticket will wire it to Postgres. Keep the public surface small and stable so that migration is straightforward.

## Users / callers

The service is called by the Booking API (on successful bookings) and by the Rewards API (on redemption). Both are behind our standard REST front end and are serving concurrent user traffic — the service will be invoked from multiple threads at the same time.

## Acceptance criteria

### Earning points

- Given a member and a confirmed booking, when `earn(memberId, bookingAmountEur, bookedAt)` is called, the member's point balance increases by the appropriate number of points.
- **1 point is awarded per 1 EUR spent.** Booking amounts include cents (e.g. `99.99 EUR`). Partial points are not awarded to the member — we always round down — but the service must not silently lose points across many small bookings (i.e. the accounting must be consistent with the amounts received).
- Each earning creates a ledger entry with an expiration date **18 months** after the booking date.
- Earning must not block other callers for longer than necessary.

### Redeeming rewards

- Given a member with enough points and a reward in stock, when `redeem(memberId, rewardId)` is called, it returns `true`, the member's balance decreases by the reward's point cost, the reward's stock decreases by 1, and the service records one redemption against that reward.
- If the member has insufficient points, returns `false` and leaves state unchanged.
- If the reward is out of stock, returns `false` and leaves state unchanged.
- **A member can never end up with a negative balance.** A reward can never be sold beyond its stock. These invariants must hold even when the same member/reward is redeemed concurrently from multiple requests.
- The redemption counter per reward must reflect the true number of successful redemptions.

### Expiration

- A background sweep (`expireOldPoints(asOf)`) removes ledger entries whose expiration date has passed. Expired points are no longer spendable.
- The sweep returns the total number of points removed, for reporting.

### Tiering

- Each member has a tier based on **lifetime points earned** (not current balance — expired or spent points still count toward tier):
  - **BLUE**: below 5,000
  - **SILVER**: 5,000 up to 20,000
  - **GOLD**: 20,000 up to 100,000
  - **PLATINUM**: 100,000 and above
- A member who has earned exactly 5,000 lifetime points is SILVER. Same inclusive rule at every boundary.
- Tier is read frequently (every page view). It must be fast.

## Non-functional requirements

- **Thread safety:** as noted above, the service is called concurrently from multiple requests. All invariants (non-negative balance, correct stock, accurate counters) must hold.
- **Numeric correctness:** booking amounts are monetary values. Accumulated drift (e.g. from floating-point) is not acceptable — finance will reconcile.
- **Immutability of catalog entries:** once a reward is published, its identity (id, name, cost) doesn't change. Stock changes over time as redemptions happen.

## Out of scope for this ticket

- Persistence (DB, cache). Follow-up ticket LOY-150.
- Authentication / user lookup. The caller supplies a validated `memberId`.
- Tier transitions / notifications. LOY-151.
- Partial / fractional points. Always whole points.
- Bonus promotions, double-points weekends, welcome offers. Future tickets.

## Testing notes from the previous dev

> "I added a basic test suite covering the happy paths for each method. All green. Happy to add more if the team wants."
