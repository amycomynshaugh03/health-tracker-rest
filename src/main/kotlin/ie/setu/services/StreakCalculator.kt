package ie.setu.services

import ie.setu.domain.Activity
import java.time.Clock
import java.time.LocalDate

/**
 * Works out a user's streaks from their activities.
 *
 * A day counts as active if it has at least one activity. Several activities on one day still
 * count as one day.
 *
 * @property clock gives today's date. Pass a fixed clock in tests so results don't depend on the real date.
 */
class StreakCalculator(private val clock: Clock = Clock.systemDefaultZone()) {

    /** @return every day with at least one activity, oldest first, with no repeats. */
    fun activeDays(activities: List<Activity>): List<LocalDate> =
        activities.map { dayOf(it) }.distinct().sorted()

    /** @return true if anything has been logged today. */
    fun isActiveToday(activities: List<Activity>): Boolean =
        LocalDate.now(clock) in activeDays(activities)

    /**
     * Days in a row up to today. If nothing is logged yet today, it counts up to yesterday instead,
     * so a streak isn't lost until a whole day is missed.
     */
    fun currentStreak(activities: List<Activity>): Int {
        val days = activeDays(activities).toSet()
        val today = LocalDate.now(clock)
        var day = if (today in days) today else today.minusDays(1)
        var streak = 0
        while (day in days) {
            streak++
            day = day.minusDays(1)
        }
        return streak
    }

    /** @return the longest run of days in a row ever. */
    fun bestStreak(activities: List<Activity>): Int {
        var best = 0
        var run = 0
        var previous: LocalDate? = null
        for (day in activeDays(activities)) {
            run = if (previous != null && day == previous.plusDays(1)) run + 1 else 1
            best = maxOf(best, run)
            previous = day
        }
        return best
    }

    /** @return the first day a run of days in a row reached [length], or null if it never has. */
    fun firstDayReaching(activities: List<Activity>, length: Int): LocalDate? {
        var run = 0
        var previous: LocalDate? = null
        for (day in activeDays(activities)) {
            run = if (previous != null && day == previous.plusDays(1)) run + 1 else 1
            if (run == length) {
                return day
            }
            previous = day
        }
        return null
    }

    companion object {
        /** @return the calendar day an [activity] started on. */
        fun dayOf(activity: Activity): LocalDate = activity.started.toCalendarDate()
    }
}
