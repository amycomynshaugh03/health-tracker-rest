package ie.setu.services

import ie.setu.domain.Activity
import ie.setu.domain.Badge
import org.joda.time.DateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class BadgeCalculatorTest {

    private val calculator = BadgeCalculator()

    private fun activityOn(date: String, calories: Int = 100): Activity =
        Activity(0, "Run", 30.0, calories, DateTime.parse("${date}T09:00:00"), 1)

    private fun daysInARow(count: Int): List<Activity> =
        (1..count).map { activityOn(LocalDate.of(2026, 11, 1).plusDays(it - 1L).toString()) }

    private fun earned(activities: List<Activity>) = calculator.earnedBadges(activities).map { it.badge }

    @Test
    fun `no activities earns no badges and every badge is locked`() {
        assertTrue(calculator.earnedBadges(emptyList()).isEmpty())
        assertEquals(Badge.entries.size, calculator.lockedBadges(emptyList()).size)
    }

    @Test
    fun `first activity earns First step on that day`() {
        val badges = calculator.earnedBadges(listOf(activityOn("2026-12-05")))
        assertEquals(listOf(Badge.FIRST_STEP), badges.map { it.badge })
        assertEquals(LocalDate.of(2026, 12, 5), badges[0].earnedOn)
    }

    @Test
    fun `three days in a row earns the 3 day badge on the third day`() {
        val badges = calculator.earnedBadges(daysInARow(3))
        val streak3 = badges.first { it.badge == Badge.STREAK_3 }
        assertEquals(LocalDate.of(2026, 11, 3), streak3.earnedOn)
        assertFalse(Badge.STREAK_7 in badges.map { it.badge })
    }

    @Test
    fun `seven days in a row earns both the 3 and 7 day badges`() {
        val badges = earned(daysInARow(7))
        assertTrue(Badge.STREAK_3 in badges)
        assertTrue(Badge.STREAK_7 in badges)
        assertFalse(Badge.STREAK_30 in badges)
    }

    @Test
    fun `two short streaks do not add up to a 3 day badge`() {
        val activities = listOf(activityOn("2026-12-01"), activityOn("2026-12-02"), activityOn("2026-12-04"), activityOn("2026-12-05"))
        assertFalse(Badge.STREAK_3 in earned(activities))
    }

    @Test
    fun `ten activities earns Getting going on the day of the tenth`() {
        val badges = calculator.earnedBadges(daysInARow(10))
        assertEquals(LocalDate.of(2026, 11, 10), badges.first { it.badge == Badge.ACTIVITIES_10 }.earnedOn)
    }

    @Test
    fun `nine activities does not earn Getting going`() {
        assertFalse(Badge.ACTIVITIES_10 in earned(daysInARow(9)))
    }

    @Test
    fun `1000 calories earns Calorie burner on the day the total passes 1000`() {
        val activities = listOf(activityOn("2026-12-01", 600), activityOn("2026-12-03", 500))
        val badges = calculator.earnedBadges(activities)
        assertEquals(LocalDate.of(2026, 12, 3), badges.first { it.badge == Badge.CALORIES_1000 }.earnedOn)
    }

    @Test
    fun `999 calories does not earn Calorie burner`() {
        val activities = listOf(activityOn("2026-12-01", 500), activityOn("2026-12-02", 499))
        assertFalse(Badge.CALORIES_1000 in earned(activities))
    }

    @Test
    fun `earned and locked badges together make up every badge`() {
        val activities = daysInARow(3)
        val total = calculator.earnedBadges(activities).size + calculator.lockedBadges(activities).size
        assertEquals(Badge.entries.size, total)
    }
}
