package ie.setu.services

import ie.setu.domain.Activity
import ie.setu.domain.Goal
import ie.setu.domain.GoalMeasure
import ie.setu.domain.ProgressStatus
import org.joda.time.DateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class ProgressCalculatorTest {

    private fun clockOn(date: String): Clock =
        Clock.fixed(Instant.parse("${date}T12:00:00Z"), ZoneOffset.UTC)

    private val calculator = ProgressCalculator(clockOn("2026-12-10"))

    private fun goal(
        measure: GoalMeasure = GoalMeasure.DURATION,
        target: Double = 200.0,
        start: String = "2026-12-01",
        end: String = "2026-12-20"
    ) = Goal(
        id = 1, title = "Test goal", measure = measure, target = target,
        startDate = DateTime.parse(start), endDate = DateTime.parse(end), userId = 1
    )

    private fun activityOn(date: String, duration: Double = 30.0, calories: Int = 100): Activity =
        Activity(0, "Run", duration, calories, DateTime.parse("${date}T09:00:00"), 1)

    @Nested
    inner class CurrentValue {

        @Test
        fun `no activities gives 0 progress`() {
            val progress = calculator.calculate(goal(), emptyList())
            assertEquals(0.0, progress.current)
            assertEquals(0.0, progress.percentComplete)
            assertEquals(200.0, progress.remaining)
        }

        @Test
        fun `only activities between the start and end dates count`() {
            val activities = listOf(activityOn("2026-11-30"), activityOn("2026-12-05"), activityOn("2026-12-21"))
            assertEquals(30.0, calculator.calculate(goal(), activities).current)
        }

        @Test
        fun `activities on the start and end dates count`() {
            val activities = listOf(activityOn("2026-12-01"), activityOn("2026-12-20"))
            assertEquals(60.0, calculator.calculate(goal(), activities).current)
        }

        @Test
        fun `a calories goal adds up calories`() {
            val activities = listOf(activityOn("2026-12-02", calories = 250), activityOn("2026-12-03", calories = 300))
            assertEquals(550.0, calculator.calculate(goal(measure = GoalMeasure.CALORIES, target = 1000.0), activities).current)
        }

        @Test
        fun `a count goal counts activities`() {
            val activities = listOf(activityOn("2026-12-02"), activityOn("2026-12-02"), activityOn("2026-12-04"))
            assertEquals(3.0, calculator.calculate(goal(measure = GoalMeasure.COUNT, target = 10.0), activities).current)
        }
    }

    @Nested
    inner class PercentAndRemaining {

        @Test
        fun `half way gives 50 percent and half remaining`() {
            val progress = calculator.calculate(goal(), listOf(activityOn("2026-12-05", duration = 100.0)))
            assertEquals(50.0, progress.percentComplete)
            assertEquals(100.0, progress.remaining)
        }

        @Test
        fun `going past the target gives over 100 percent and nothing remaining`() {
            val progress = calculator.calculate(goal(), listOf(activityOn("2026-12-05", duration = 300.0)))
            assertEquals(150.0, progress.percentComplete)
            assertEquals(0.0, progress.remaining)
            assertEquals(0.0, progress.requiredPerDay)
            assertEquals(ProgressStatus.COMPLETED, progress.status)
        }
    }

    @Nested
    inner class DaysAndRate {

        @Test
        fun `days left includes today`() {
            assertEquals(11, calculator.calculate(goal(), emptyList()).daysLeft)
        }

        @Test
        fun `required per day spreads what is left over the days left`() {
            val progress = calculator.calculate(goal(), listOf(activityOn("2026-12-05", duration = 90.0)))
            assertEquals(10.0, progress.requiredPerDay)
        }

        @Test
        fun `on the last day the whole remaining amount is needed today`() {
            val progress = calculator.calculate(goal(end = "2026-12-10"), listOf(activityOn("2026-12-05", duration = 150.0)))
            assertEquals(1, progress.daysLeft)
            assertEquals(50.0, progress.requiredPerDay)
        }
    }

    @Nested
    inner class Status {

        @Test
        fun `ahead of the expected pace is on track`() {
            val progress = calculator.calculate(goal(), listOf(activityOn("2026-12-05", duration = 100.0)))
            assertEquals(ProgressStatus.ON_TRACK, progress.status)
        }

        @Test
        fun `behind the expected pace is behind`() {
            val progress = calculator.calculate(goal(), listOf(activityOn("2026-12-05", duration = 50.0)))
            assertEquals(ProgressStatus.BEHIND, progress.status)
        }

        @Test
        fun `on the first day with nothing logged is still on track`() {
            val progress = ProgressCalculator(clockOn("2026-12-01")).calculate(goal(), emptyList())
            assertEquals(ProgressStatus.ON_TRACK, progress.status)
        }

        @Test
        fun `a goal that has not started yet is not started`() {
            val progress = calculator.calculate(goal(start = "2026-12-15", end = "2026-12-31"), emptyList())
            assertEquals(ProgressStatus.NOT_STARTED, progress.status)
            assertEquals(17, progress.daysLeft)
        }

        @Test
        fun `an ended goal that was not reached is missed`() {
            val progress = calculator.calculate(goal(start = "2026-11-01", end = "2026-11-30"), listOf(activityOn("2026-11-10")))
            assertEquals(ProgressStatus.MISSED, progress.status)
            assertEquals(0, progress.daysLeft)
            assertEquals(0.0, progress.requiredPerDay)
        }

        @Test
        fun `a goal that starts and ends on the same day works`() {
            val progress = calculator.calculate(goal(target = 30.0, start = "2026-12-10", end = "2026-12-10"), listOf(activityOn("2026-12-10")))
            assertEquals(ProgressStatus.COMPLETED, progress.status)
            assertEquals(100.0, progress.percentComplete)
        }
    }

    @Nested
    inner class PredictedFinish {

        @Test
        fun `predicts the finish date from the average so far`() {
            val progress = calculator.calculate(goal(), listOf(activityOn("2026-12-05", duration = 100.0)))
            assertEquals("2026-12-20", progress.predictedFinish)
        }

        @Test
        fun `no prediction when nothing has been logged`() {
            assertNull(calculator.calculate(goal(), emptyList()).predictedFinish)
        }

        @Test
        fun `no prediction for a completed goal`() {
            assertNull(calculator.calculate(goal(), listOf(activityOn("2026-12-05", duration = 300.0))).predictedFinish)
        }
    }
}
