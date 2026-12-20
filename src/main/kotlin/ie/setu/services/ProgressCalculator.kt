package ie.setu.services

import ie.setu.domain.Activity
import ie.setu.domain.Goal
import ie.setu.domain.GoalProgress
import ie.setu.domain.ProgressStatus
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.max

/**
 * Works out how far along a goal is.
 *
 * Only activities between the goal's start and end dates (inclusive) count.
 *
 * @property clock gives today's date. Pass a fixed clock in tests so results don't depend on the real date.
 */
class ProgressCalculator(private val clock: Clock = Clock.systemDefaultZone()) {

    /**
     * Works out [goal]'s progress from [activities].
     *
     * The status is:
     * - [ProgressStatus.COMPLETED] once the target is reached
     * - [ProgressStatus.MISSED] if the goal ended first
     * - [ProgressStatus.NOT_STARTED] before the start date
     * - [ProgressStatus.ON_TRACK] if at least the target's share for the days already passed is done
     * - [ProgressStatus.BEHIND] otherwise
     *
     * The predicted finish carries the average per day so far forward. It's only given while the goal
     * is running and something has been logged.
     */
    fun calculate(goal: Goal, activities: List<Activity>): GoalProgress {
        val today = LocalDate.now(clock)
        val start = goal.startDate.toCalendarDate()
        val end = goal.endDate.toCalendarDate()

        val counted = activities.filter {
            val day = StreakCalculator.dayOf(it)
            !day.isBefore(start) && !day.isAfter(end)
        }
        val current = goal.measure.amountOf(counted)

        val remaining = max(0.0, goal.target - current)
        val totalDays = ChronoUnit.DAYS.between(start, end) + 1
        val daysLeft = when {
            today.isAfter(end) -> 0L
            today.isBefore(start) -> totalDays
            else -> ChronoUnit.DAYS.between(today, end) + 1
        }
        val requiredPerDay = if (remaining == 0.0 || daysLeft == 0L) 0.0 else remaining / daysLeft

        val status = when {
            current >= goal.target -> ProgressStatus.COMPLETED
            today.isAfter(end) -> ProgressStatus.MISSED
            today.isBefore(start) -> ProgressStatus.NOT_STARTED
            else -> {
                val expectedSoFar = goal.target * ChronoUnit.DAYS.between(start, today) / totalDays
                if (current >= expectedSoFar) ProgressStatus.ON_TRACK else ProgressStatus.BEHIND
            }
        }

        return GoalProgress(
            goalId = goal.id,
            current = roundToOneDecimal(current),
            target = goal.target,
            percentComplete = roundToOneDecimal(current / goal.target * PERCENT),
            remaining = roundToOneDecimal(remaining),
            daysLeft = daysLeft.toInt(),
            requiredPerDay = roundToOneDecimal(requiredPerDay),
            status = status,
            predictedFinish = predictFinish(status, current, remaining, start, today)?.toString()
        )
    }

    private fun predictFinish(
        status: ProgressStatus,
        current: Double,
        remaining: Double,
        start: LocalDate,
        today: LocalDate
    ): LocalDate? {
        if (status != ProgressStatus.ON_TRACK && status != ProgressStatus.BEHIND) {
            return null
        }
        if (current == 0.0) {
            return null
        }
        val daysSoFar = ChronoUnit.DAYS.between(start, today) + 1
        val averagePerDay = current / daysSoFar
        val daysNeeded = ceil(remaining / averagePerDay).toLong()
        return today.plusDays(daysNeeded)
    }

    private companion object {
        const val PERCENT = 100
    }
}
