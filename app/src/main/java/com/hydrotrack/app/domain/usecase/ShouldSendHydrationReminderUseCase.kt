package com.hydrotrack.app.domain.usecase

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class ShouldSendHydrationReminderUseCase {

    operator fun invoke(
        notificationsEnabled: Boolean,
        startTimeStr: String,
        endTimeStr: String,
        intervalMinutes: Int,
        todayEffectiveHydrationMl: Int,
        todayTargetMl: Int,
        lastIntakeTimestampMillis: Long?,
        lastReminderSentMillis: Long?,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (!notificationsEnabled) return false
        if (todayTargetMl <= 0 || todayEffectiveHydrationMl >= todayTargetMl) return false

        val startTime = parseTimeOrDefault(startTimeStr, LocalTime.of(8, 30))
        val endTime = parseTimeOrDefault(endTimeStr, LocalTime.of(22, 0))
        val nowZoned = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMillis), zoneId)
        val nowLocalTime = nowZoned.toLocalTime()

        if (!isWithinWindow(nowLocalTime, startTime, endTime)) return false

        val intervalMillis = intervalMinutes.coerceAtLeast(15) * 60_000L
        val referenceIntakeMillis = lastIntakeTimestampMillis ?: startTimestampForWindow(
            today = nowZoned.toLocalDate(),
            nowLocalTime = nowLocalTime,
            startTime = startTime,
            endTime = endTime,
            zoneId = zoneId
        )

        if (nowMillis - referenceIntakeMillis < intervalMillis) return false

        if (lastReminderSentMillis != null &&
            (lastIntakeTimestampMillis == null || lastReminderSentMillis >= lastIntakeTimestampMillis) &&
            nowMillis - lastReminderSentMillis < intervalMillis
        ) {
            return false
        }

        return true
    }

    private fun isWithinWindow(
        now: LocalTime,
        start: LocalTime,
        end: LocalTime
    ): Boolean {
        return if (!end.isBefore(start)) {
            !now.isBefore(start) && !now.isAfter(end)
        } else {
            !now.isBefore(start) || !now.isAfter(end)
        }
    }

    private fun startTimestampForWindow(
        today: LocalDate,
        nowLocalTime: LocalTime,
        startTime: LocalTime,
        endTime: LocalTime,
        zoneId: ZoneId
    ): Long {
        val startDate = if (endTime.isBefore(startTime) && nowLocalTime.isBefore(startTime)) {
            today.minusDays(1)
        } else {
            today
        }
        return ZonedDateTime.of(startDate, startTime, zoneId).toInstant().toEpochMilli()
    }

    private fun parseTimeOrDefault(raw: String, fallback: LocalTime): LocalTime {
        return runCatching {
            LocalTime.parse(raw.trim(), TIME_FORMATTER)
        }.getOrDefault(fallback)
    }

    companion object {
        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm")
    }
}
