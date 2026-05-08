# Loyalty Service Code Review (Kotlin)

## Context

A small loyalty engine, roughly modeled on One Key: members earn points from bookings, points expire after ~18 months, members redeem points for rewards, and there are 4 tiers (BLUE, SILVER, GOLD, PLATINUM) based on lifetime points earned.

The code was written by a colleague (or an AI agent) against the requirements in [`REQUIREMENTS.md`](REQUIREMENTS.md). It compiles. Tests are green.

**Read `REQUIREMENTS.md` first** — it's the ticket the dev worked from.

## Your task (20 minutes)

Review the code **as if on a pull request**, using `REQUIREMENTS.md` as the spec. Produce a list of issues. For each issue provide:

- **Severity**: blocker / major / minor
- **Location**: file and line
- **Rationale**: why it's a problem and how you'd reproduce it

Fixes are optional. Focus on finding and clearly explaining issues.

## Run tests

Both Gradle and Maven are wired up. Pick whichever you prefer — **wrappers are included**, so you don't need anything installed beyond the JDK:

```
# Gradle (via wrapper)
./gradlew test

# Maven (via wrapper)
./mvnw test
```

Windows equivalents: `gradlew.bat test` / `mvnw.cmd test`.

## Requirements

- JDK 17 or later (Temurin/OpenJDK/Oracle all fine)
- Kotlin 2.1.x (supplied by the build — no separate install needed)
- No separate Gradle or Maven installation needed — the wrappers download the correct versions on first run.
