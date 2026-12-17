package ie.setu.services

import ie.setu.domain.Activity
import ie.setu.domain.Goal
import ie.setu.domain.GoalMeasure
import org.joda.time.DateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class DashboardCalculatorTest {

    private val calculator = DashboardCalculator(
        Clock.fixed(Instant.parse("2026-12-10T12:00:00Z"), ZoneOffset.UTC)
    )

    private fun activityOn(date: String, duration: Double = 30.0, calories: Int = 100): Activity =
        Activity(0, "Run", duration, calories, DateTime.parse("${date}T09:00:00"), 1)

    private fun goal(
        measure: GoalMeasure = GoalMeasure.DURATION,
        target: Double = 200.0,
        start: String = "2026-12-01",
        end: String = "2026-12-20"
    ) = Goal(
        id = 1, title = "Test goal", measure = measure, target = target,
        startDate = DateTime.parse(start), endDate = DateTime.parse(end), userId = 1
    )

    @Nested
    inner class DailyActivityTotals {

        @Test
        fun `gives one entry per day ending today, oldest first`() {
            val days = calculator.dailyActivity(emptyList(), 7)
            assertEquals(7, days.size)
            assertEquals("2026-12-04", days.first().date)
            assertEquals("2026-12-10", days.last().date)
        }

        @Test
        fun `days with nothing logged are 0`() {
            val days = calculator.dailyActivity(emptyList(), 7)
            assertTrue(days.all { it.minutes == 0.0 && it.calories == 0 && it.count == 0 })
        }

        @Test
        fun `several activities on one day are added together`() {
            val activities = listOf(
                activityOn("2026-12-09", duration = 20.0, calories = 150),
                activityOn("2026-12-09", duration = 25.5, calories = 200)
            )
            val day = calculator.dailyActivity(activities, 7).first { it.date == "2026-12-09" }
            assertEquals(45.5, day.minutes)
            assertEquals(350, day.calories)
            assertEquals(2, day.count)
        }

        @Test
        fun `activities outside the period are left out`() {
            val activities = listOf(activityOn("2026-12-03"), activityOn("2026-12-11"))
            val days = calculator.dailyActivity(activities, 7)
            assertEquals(0, days.sumOf { it.count })
        }

        @Test
        fun `30 days gives 30 entries`() {
            assertEquals(30, calculator.dailyActivity(emptyList(), 30).size)
        }
    }

    @Nested
    inner class GoalTimelinePoints {

        @Test
        fun `gives one point for each day of the goal`() {
            val points = calculator.goalTimeline(goal(), emptyList()).points
            assertEquals(20, points.size)
            assertEquals("2026-12-01", points.first().date)
            assertEquals("2026-12-20", points.last().date)
        }

        @Test
        fun `required line goes up evenly to the target`() {
            val points = calculator.goalTimeline(goal(), emptyList()).points
            assertEquals(10.0, points[0].required)
            assertEquals(100.0, points[9].required)
            assertEquals(200.0, points[19].required)
        }

        @Test
        fun `actual is a running total up to today`() {
            val activities = listOf(activityOn("2026-12-02", duration = 30.0), activityOn("2026-12-05", duration = 50.0))
            val points = calculator.goalTimeline(goal(), activities).points
            assertEquals(0.0, points[0].actual)
            assertEquals(30.0, points[1].actual)
            assertEquals(80.0, points[4].actual)
            assertEquals(80.0, points[9].actual)
        }

        @Test
        fun `actual is empty after today`() {
            val points = calculator.goalTimeline(goal(), listOf(activityOn("2026-12-02"))).points
            assertNull(points[10].actual)
            assertNull(points[19].actual)
        }

        @Test
        fun `predicted starts today and carries on at the average pace`() {
            val activities = listOf(activityOn("2026-12-05", duration = 80.0))
            val points = calculator.goalTimeline(goal(), activities).points
            assertNull(points[8].predicted)
            assertEquals(80.0, points[9].predicted)
            assertEquals(160.0, points[19].predicted)
        }

        @Test
        fun `no prediction when nothing has been logged`() {
            val points = calculator.goalTimeline(goal(), emptyList()).points
            assertTrue(points.all { it.predicted == null })
        }

        @Test
        fun `a goal that has not started has no actual or predicted values`() {
            val points = calculator.goalTimeline(goal(start = "2026-12-15", end = "2026-12-31"), emptyList()).points
            assertEquals(17, points.size)
            assertTrue(points.all { it.actual == null && it.predicted == null })
            assertEquals(200.0, points.last().required)
        }

        @Test
        fun `an ended goal has actual values for every day and no prediction`() {
            val activities = listOf(activityOn("2026-11-10", duration = 30.0))
            val points = calculator.goalTimeline(goal(start = "2026-11-01", end = "2026-11-30"), activities).points
            assertTrue(points.all { it.actual != null && it.predicted == null })
            assertEquals(30.0, points.last().actual)
        }

        @Test
        fun `a calories goal adds up calories`() {
            val activities = listOf(activityOn("2026-12-03", calories = 250))
            val timeline = calculator.goalTimeline(goal(measure = GoalMeasure.CALORIES, target = 1000.0), activities)
            assertEquals(250.0, timeline.points[9].actual)
            assertEquals(GoalMeasure.CALORIES, timeline.measure)
        }
    }
}
