package ie.setu.services

import ie.setu.domain.Activity
import ie.setu.domain.Badge
import ie.setu.domain.BadgeRule
import ie.setu.domain.EarnedBadge
import java.time.LocalDate

/**
 * Works out which badges a user has earned from their activities, and the day each was earned.
 *
 * Badges are never stored. They're worked out from the activities each time, so editing or deleting
 * an activity is always reflected.
 *
 * @property streakCalculator used for the streak badges.
 */
class BadgeCalculator(private val streakCalculator: StreakCalculator = StreakCalculator()) {

    /** @return every badge earned from these [activities], with the day each was earned. */
    fun earnedBadges(activities: List<Activity>): List<EarnedBadge> {
        val sorted = activities.sortedBy { it.started.millis }
        return Badge.entries.mapNotNull { badge ->
            earnedOn(badge, sorted)?.let { EarnedBadge(badge, it) }
        }
    }

    /** @return every badge not yet earned from these [activities]. */
    fun lockedBadges(activities: List<Activity>): List<Badge> {
        val earned = earnedBadges(activities).map { it.badge }
        return Badge.entries.filter { it !in earned }
    }

    private fun earnedOn(badge: Badge, sorted: List<Activity>): LocalDate? = when (badge.rule) {
        BadgeRule.ACTIVITY_COUNT -> dayOfNthActivity(sorted, badge.threshold)
        BadgeRule.STREAK_DAYS -> streakCalculator.firstDayReaching(sorted, badge.threshold)
        BadgeRule.TOTAL_CALORIES -> dayCaloriesReached(sorted, badge.threshold)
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
