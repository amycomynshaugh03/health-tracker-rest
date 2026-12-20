package ie.setu.services

import ie.setu.domain.Activity
import ie.setu.domain.DailyActivity
import ie.setu.domain.Goal
import ie.setu.domain.GoalTimeline
import ie.setu.domain.TimelinePoint
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Works out the data for the dashboard charts.
 *
 * @property clock gives today's date. Pass a fixed clock in tests so results don't depend on the real date.
 */
class DashboardCalculator(private val clock: Clock = Clock.systemDefaultZone()) {

    /** Totals for each of the last [days] days, oldest first and ending today. Days with nothing logged are 0. */
    fun dailyActivity(activities: List<Activity>, days: Int): List<DailyActivity> {
        val today = LocalDate.now(clock)
        val firstDay = today.minusDays(days - 1L)
        val byDay = activities.groupBy { StreakCalculator.dayOf(it) }

        return (0 until days).map { offset ->
            val day = firstDay.plusDays(offset.toLong())
            val onDay = byDay[day].orEmpty()
            DailyActivity(
                date = day.toString(),
                minutes = roundToOneDecimal(onDay.sumOf { it.duration }),
                calories = onDay.sumOf { it.calories },
                count = onDay.size
            )
        }
    }

    /**
     * A point for each day of [goal] with:
     * - **actual**: the running total, up to today
     * - **required**: the even pace needed to hit the target by the end date
     * - **predicted**: where the user will end up at their average pace so far, from today onwards,
     *   only while the goal is running and something has been logged
     */
    fun goalTimeline(goal: Goal, activities: List<Activity>): GoalTimeline {
        val today = LocalDate.now(clock)
        val start = goal.startDate.toCalendarDate()
        val end = goal.endDate.toCalendarDate()
        val totalDays = ChronoUnit.DAYS.between(start, end) + 1
        val amountByDay = activities
            .groupBy { StreakCalculator.dayOf(it) }
            .mapValues { goal.measure.amountOf(it.value) }

        val isRunning = !today.isBefore(start) && !today.isAfter(end)
        val lastCountedDay = if (today.isAfter(end)) end else today
        val totalSoFar = amountByDay
            .filterKeys { !it.isBefore(start) && !it.isAfter(lastCountedDay) }
            .values.sum()
        val daysSoFar = if (isRunning) ChronoUnit.DAYS.between(start, today) + 1 else 0L
        val averagePerDay = if (daysSoFar > 0) totalSoFar / daysSoFar else 0.0
        val canPredict = isRunning && totalSoFar > 0

        var runningTotal = 0.0
        val points = (0 until totalDays).map { offset ->
            val day = start.plusDays(offset)
            runningTotal += amountByDay[day] ?: 0.0
            TimelinePoint(
                date = day.toString(),
                actual = if (day.isAfter(today)) null else roundToOneDecimal(runningTotal),
                required = roundToOneDecimal(goal.target * (offset + 1) / totalDays),
                predicted = if (canPredict && !day.isBefore(today)) {
                    roundToOneDecimal(totalSoFar + averagePerDay * ChronoUnit.DAYS.between(today, day))
                } else null
            )
        }

        return GoalTimeline(
            goalId = goal.id,
            title = goal.title,
            measure = goal.measure,
            target = goal.target,
            points = points
        )
    }
}
