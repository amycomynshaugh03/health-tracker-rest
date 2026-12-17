package ie.setu.services

import ie.setu.domain.Activity
import ie.setu.domain.DailyActivity
import ie.setu.domain.Goal
import ie.setu.domain.GoalMeasure
import ie.setu.domain.GoalTimeline
import ie.setu.domain.TimelinePoint
import org.joda.time.DateTime
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

class DashboardCalculator(private val clock: Clock = Clock.systemDefaultZone()) {

    fun dailyActivity(activities: List<Activity>, days: Int): List<DailyActivity> {
        val today = LocalDate.now(clock)
        val firstDay = today.minusDays(days - 1L)
        val byDay = activities.groupBy { StreakCalculator.dayOf(it) }

        return (0 until days).map { offset ->
            val day = firstDay.plusDays(offset.toLong())
            val onDay = byDay[day].orEmpty()
            DailyActivity(
                date = day.toString(),
                minutes = round(onDay.sumOf { it.duration }),
                calories = onDay.sumOf { it.calories },
                count = onDay.size
            )
        }
    }

    fun goalTimeline(goal: Goal, activities: List<Activity>): GoalTimeline {
        val today = LocalDate.now(clock)
        val start = dateOf(goal.startDate)
        val end = dateOf(goal.endDate)
        val totalDays = ChronoUnit.DAYS.between(start, end) + 1
        val amountByDay = activities
            .groupBy { StreakCalculator.dayOf(it) }
            .mapValues { amountOf(goal.measure, it.value) }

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
                actual = if (day.isAfter(today)) null else round(runningTotal),
                required = round(goal.target * (offset + 1) / totalDays),
                predicted = if (canPredict && !day.isBefore(today)) {
                    round(totalSoFar + averagePerDay * ChronoUnit.DAYS.between(today, day))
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

    private fun amountOf(measure: GoalMeasure, activities: List<Activity>): Double = when (measure) {
        GoalMeasure.DURATION -> activities.sumOf { it.duration }
        GoalMeasure.CALORIES -> activities.sumOf { it.calories }.toDouble()
        GoalMeasure.COUNT -> activities.size.toDouble()
    }

    private fun dateOf(dateTime: DateTime): LocalDate =
        LocalDate.of(dateTime.year, dateTime.monthOfYear, dateTime.dayOfMonth)

    private fun round(value: Double): Double = (value * 10).roundToLong() / 10.0
}
