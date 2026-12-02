package com.hydrotrack.app.domain

import com.hydrotrack.app.domain.usecase.ShouldSendHydrationReminderUseCase
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class ShouldSendHydrationReminderUseCaseTest {

    private val useCase = ShouldSendHydrationReminderUseCase()
    private val zone = ZoneOffset.UTC

    private fun millisAt(hour: Int, minute: Int, day: Int = 30): Long {
        return LocalDateTime.of(2026, 11, day, hour, minute)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
    }

    @Test
    fun `returns false when notifications disabled or goal already reached`() {
        val now = millisAt(14, 0)
        val lastIntake = millisAt(11, 0)

        assertFalse(
            useCase(
                notificationsEnabled = false,
                startTimeStr = "08:30",
                endTimeStr = "22:00",
                intervalMinutes = 90,
                todayEffectiveHydrationMl = 1000,
                todayTargetMl = 2200,
                lastIntakeTimestampMillis = lastIntake,
                lastReminderSentMillis = null,
                nowMillis = now,
                zoneId = zone
            )
        )

        assertFalse(
            useCase(
                notificationsEnabled = true,
                startTimeStr = "08:30",
                endTimeStr = "22:00",
                intervalMinutes = 90,
                todayEffectiveHydrationMl = 2200,
                todayTargetMl = 2200,
                lastIntakeTimestampMillis = lastIntake,
                lastReminderSentMillis = null,
                nowMillis = now,
                zoneId = zone
            )
        )
    }

    @Test
    fun `returns false outside configured time window`() {
        val earlyMorning = millisAt(7, 45)
        assertFalse(
            useCase(
                notificationsEnabled = true,
                startTimeStr = "08:30",
                endTimeStr = "22:00",
                intervalMinutes = 60,
                todayEffectiveHydrationMl = 0,
                todayTargetMl = 2200,
                lastIntakeTimestampMillis = null,
                lastReminderSentMillis = null,
                nowMillis = earlyMorning,
                zoneId = zone
            )
        )

        val lateNight = millisAt(22, 15)
        assertFalse(
            useCase(
                notificationsEnabled = true,
                startTimeStr = "08:30",
                endTimeStr = "22:00",
                intervalMinutes = 60,
                todayEffectiveHydrationMl = 1000,
                todayTargetMl = 2200,
                lastIntakeTimestampMillis = millisAt(19, 0),
                lastReminderSentMillis = null,
                nowMillis = lateNight,
                zoneId = zone
            )
        )
    }

    @Test
    fun `uses start time when no intakes logged today and triggers after interval`() {
        val tooEarlySinceStart = millisAt(9, 45) // 75 min after 08:30
        assertFalse(
            useCase(
                notificationsEnabled = true,
                startTimeStr = "08:30",
                endTimeStr = "22:00",
                intervalMinutes = 90,
                todayEffectiveHydrationMl = 0,
                todayTargetMl = 2200,
                lastIntakeTimestampMillis = null,
                lastReminderSentMillis = null,
                nowMillis = tooEarlySinceStart,
                zoneId = zone
            )
        )

        val afterIntervalSinceStart = millisAt(10, 0) // 90 min after 08:30
        assertTrue(
            useCase(
                notificationsEnabled = true,
                startTimeStr = "08:30",
                endTimeStr = "22:00",
                intervalMinutes = 90,
                todayEffectiveHydrationMl = 0,
                todayTargetMl = 2200,
                lastIntakeTimestampMillis = null,
                lastReminderSentMillis = null,
                nowMillis = afterIntervalSinceStart,
                zoneId = zone
            )
        )
    }

    @Test
    fun `respects interval since last intake and avoids spamming before next interval`() {
        val lastIntake = millisAt(12, 0)

        assertFalse(
            useCase(
                notificationsEnabled = true,
                startTimeStr = "08:30",
                endTimeStr = "22:00",
                intervalMinutes = 90,
                todayEffectiveHydrationMl = 1200,
                todayTargetMl = 2200,
                lastIntakeTimestampMillis = lastIntake,
                lastReminderSentMillis = null,
                nowMillis = millisAt(13, 15),
                zoneId = zone
            )
        )

        assertTrue(
            useCase(
                notificationsEnabled = true,
                startTimeStr = "08:30",
                endTimeStr = "22:00",
                intervalMinutes = 90,
                todayEffectiveHydrationMl = 1200,
                todayTargetMl = 2200,
                lastIntakeTimestampMillis = lastIntake,
                lastReminderSentMillis = null,
                nowMillis = millisAt(13, 30),
                zoneId = zone
            )
        )

        // Already reminded at 13:30; should wait another 90m unless a new intake arrives
        assertFalse(
            useCase(
                notificationsEnabled = true,
                startTimeStr = "08:30",
                endTimeStr = "22:00",
                intervalMinutes = 90,
                todayEffectiveHydrationMl = 1200,
                todayTargetMl = 2200,
                lastIntakeTimestampMillis = lastIntake,
                lastReminderSentMillis = millisAt(13, 30),
                nowMillis = millisAt(14, 0),
                zoneId = zone
            )
        )
    }
}
