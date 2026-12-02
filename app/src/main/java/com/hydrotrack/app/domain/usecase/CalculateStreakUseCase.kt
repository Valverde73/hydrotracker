package com.hydrotrack.app.domain.usecase

import java.time.LocalDate

class CalculateStreakUseCase {

    operator fun invoke(
        today: LocalDate,
        goalsByDate: Map<LocalDate, Int>,
        effectiveByDate: Map<LocalDate, Int>
    ): Int {
        var streak = 0
        var cursor = today.minusDays(1)
        while (true) {
            val target = goalsByDate[cursor] ?: break
            val effective = effectiveByDate[cursor] ?: 0
            if (target > 0 && effective >= target) {
                streak++
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }

        val todayTarget = goalsByDate[today] ?: 0
        val todayEffective = effectiveByDate[today] ?: 0
        if (todayTarget > 0 && todayEffective >= todayTarget) {
            streak++
        }
        return streak
    }
}
