package ie.setu.services

import ie.setu.domain.Activity
import java.time.Clock
import java.time.LocalDate

class StreakCalculator(private val clock: Clock = Clock.systemDefaultZone()) {

    fun activeDays(activities: List<Activity>): List<LocalDate> =
        activities.map { dayOf(it) }.distinct().sorted()

    fun isActiveToday(activities: List<Activity>): Boolean =
        LocalDate.now(clock) in activeDays(activities)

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
        fun dayOf(activity: Activity): LocalDate =
            LocalDate.of(activity.started.year, activity.started.monthOfYear, activity.started.dayOfMonth)
    }
}
