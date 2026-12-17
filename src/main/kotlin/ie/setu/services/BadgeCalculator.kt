package ie.setu.services

import ie.setu.domain.Activity
import ie.setu.domain.Badge
import ie.setu.domain.EarnedBadge
import java.time.LocalDate

class BadgeCalculator(private val streakCalculator: StreakCalculator = StreakCalculator()) {

    fun earnedBadges(activities: List<Activity>): List<EarnedBadge> {
        val sorted = activities.sortedBy { it.started.millis }
        return Badge.entries.mapNotNull { badge ->
            earnedOn(badge, sorted)?.let { EarnedBadge(badge, it) }
        }
    }

    fun lockedBadges(activities: List<Activity>): List<Badge> {
        val earned = earnedBadges(activities).map { it.badge }
        return Badge.entries.filter { it !in earned }
    }

    private fun earnedOn(badge: Badge, sorted: List<Activity>): LocalDate? = when (badge) {
        Badge.FIRST_STEP -> dayOfNthActivity(sorted, 1)
        Badge.STREAK_3 -> streakCalculator.firstDayReaching(sorted, 3)
        Badge.STREAK_7 -> streakCalculator.firstDayReaching(sorted, 7)
        Badge.STREAK_30 -> streakCalculator.firstDayReaching(sorted, 30)
        Badge.ACTIVITIES_10 -> dayOfNthActivity(sorted, 10)
        Badge.ACTIVITIES_50 -> dayOfNthActivity(sorted, 50)
        Badge.CALORIES_1000 -> dayCaloriesReached(sorted, 1000)
    }

    private fun dayOfNthActivity(sorted: List<Activity>, n: Int): LocalDate? =
        sorted.getOrNull(n - 1)?.let { StreakCalculator.dayOf(it) }

    private fun dayCaloriesReached(sorted: List<Activity>, target: Int): LocalDate? {
        var total = 0
        for (activity in sorted) {
            total += activity.calories
            if (total >= target) {
                return StreakCalculator.dayOf(activity)
            }
        }
        return null
    }
}
