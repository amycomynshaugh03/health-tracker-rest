package ie.setu.services

import ie.setu.domain.Activity
import org.joda.time.DateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class StreakCalculatorTest {

    private fun clockOn(date: String): Clock =
        Clock.fixed(Instant.parse("${date}T12:00:00Z"), ZoneOffset.UTC)

    private fun activityOn(date: String, calories: Int = 100): Activity =
        Activity(0, "Run", 30.0, calories, DateTime.parse("${date}T09:00:00"), 1)

    private val calculator = StreakCalculator(clockOn("2026-12-10"))

    @Nested
    inner class CurrentStreak {

        @Test
        fun `no activities gives a current streak of 0`() {
            assertEquals(0, calculator.currentStreak(emptyList()))
        }

        @Test
        fun `one activity today gives a current streak of 1`() {
            assertEquals(1, calculator.currentStreak(listOf(activityOn("2026-12-10"))))
        }

        @Test
        fun `three days in a row up to today gives 3`() {
            val activities = listOf(activityOn("2026-12-08"), activityOn("2026-12-09"), activityOn("2026-12-10"))
            assertEquals(3, calculator.currentStreak(activities))
        }

        @Test
        fun `a streak ending yesterday still counts`() {
            val activities = listOf(activityOn("2026-12-08"), activityOn("2026-12-09"))
            assertEquals(2, calculator.currentStreak(activities))
        }

        @Test
        fun `nothing since the day before yesterday gives 0`() {
            val activities = listOf(activityOn("2026-12-07"), activityOn("2026-12-08"))
            assertEquals(0, calculator.currentStreak(activities))
        }

        @Test
        fun `a gap of one day breaks the streak`() {
            val activities = listOf(activityOn("2026-12-06"), activityOn("2026-12-07"), activityOn("2026-12-09"), activityOn("2026-12-10"))
            assertEquals(2, calculator.currentStreak(activities))
        }

        @Test
        fun `two activities on the same day count as one day`() {
            val activities = listOf(activityOn("2026-12-10"), activityOn("2026-12-10"))
            assertEquals(1, calculator.currentStreak(activities))
            assertEquals(1, calculator.activeDays(activities).size)
        }

        @Test
        fun `a streak carries on across the end of a month`() {
            val activities = listOf(activityOn("2026-11-29"), activityOn("2026-11-30"), activityOn("2026-12-01"))
            assertEquals(3, StreakCalculator(clockOn("2026-12-01")).currentStreak(activities))
        }

        @Test
        fun `activities in any order give the same streak`() {
            val activities = listOf(activityOn("2026-12-10"), activityOn("2026-12-08"), activityOn("2026-12-09"))
            assertEquals(3, calculator.currentStreak(activities))
        }
    }

    @Nested
    inner class ActiveToday {

        @Test
        fun `an activity today means active today`() {
            assertTrue(calculator.isActiveToday(listOf(activityOn("2026-12-10"))))
        }

        @Test
        fun `an activity only yesterday means not active today`() {
            assertFalse(calculator.isActiveToday(listOf(activityOn("2026-12-09"))))
        }
    }

    @Nested
    inner class BestStreak {

        @Test
        fun `no activities gives a best streak of 0`() {
            assertEquals(0, calculator.bestStreak(emptyList()))
        }

        @Test
        fun `best streak can be longer than the current streak`() {
            val activities = listOf(
                activityOn("2026-12-01"), activityOn("2026-12-02"), activityOn("2026-12-03"), activityOn("2026-12-04"),
                activityOn("2026-12-09"), activityOn("2026-12-10")
            )
            assertEquals(2, calculator.currentStreak(activities))
            assertEquals(4, calculator.bestStreak(activities))
        }

        @Test
        fun `one activity gives a best streak of 1`() {
            assertEquals(1, calculator.bestStreak(listOf(activityOn("2026-11-01"))))
        }
    }

    @Nested
    inner class FirstDayReaching {

        @Test
        fun `returns the day a streak first reaches the length`() {
            val activities = listOf(activityOn("2026-12-01"), activityOn("2026-12-02"), activityOn("2026-12-03"), activityOn("2026-12-04"))
            assertEquals(LocalDate.of(2026, 12, 3), calculator.firstDayReaching(activities, 3))
        }

        @Test
        fun `returns null when the streak never reaches the length`() {
            val activities = listOf(activityOn("2026-12-01"), activityOn("2026-12-02"), activityOn("2026-12-04"), activityOn("2026-12-05"))
            assertNull(calculator.firstDayReaching(activities, 3))
        }
    }
}
