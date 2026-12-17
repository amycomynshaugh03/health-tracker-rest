package ie.setu.services

import ie.setu.domain.Activity
import ie.setu.domain.Goal
import ie.setu.domain.GoalMeasure
import ie.setu.domain.GoalProgress
import ie.setu.domain.ProgressStatus
import org.joda.time.DateTime
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

class ProgressCalculator(private val clock: Clock = Clock.systemDefaultZone()) {

    fun calculate(goal: Goal, activities: List<Activity>): GoalProgress {
        val today = LocalDate.now(clock)
        val start = dateOf(goal.startDate)
        val end = dateOf(goal.endDate)

        val counted = activities.filter {
            val day = StreakCalculator.dayOf(it)
            !day.isBefore(start) && !day.isAfter(end)
        }
        val current = when (goal.measure) {
            GoalMeasure.DURATION -> counted.sumOf { it.duration }
            GoalMeasure.CALORIES -> counted.sumOf { it.calories }.toDouble()
            GoalMeasure.COUNT -> counted.size.toDouble()
        }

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
            current = round(current),
            target = goal.target,
            percentComplete = round(current / goal.target * 100),
            remaining = round(remaining),
            daysLeft = daysLeft.toInt(),
            requiredPerDay = round(requiredPerDay),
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

    private fun dateOf(dateTime: DateTime): LocalDate =
        LocalDate.of(dateTime.year, dateTime.monthOfYear, dateTime.dayOfMonth)

    private fun round(value: Double): Double = (value * 10).roundToLong() / 10.0
}
