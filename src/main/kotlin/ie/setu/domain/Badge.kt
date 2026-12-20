package ie.setu.domain

import java.time.LocalDate

/** How a badge is earned. */
enum class BadgeRule { ACTIVITY_COUNT, STREAK_DAYS, TOTAL_CALORIES }

/**
 * Every badge a user can earn, with the rule and threshold for earning it.
 *
 * To add a badge, add a value here. [ie.setu.services.BadgeCalculator] works it out from the rule.
 *
 * @property title the badge's name.
 * @property description what it takes to earn it.
 * @property rule how it is earned.
 * @property threshold the number of activities, days in a row or calories needed.
 */
enum class Badge(val title: String, val description: String, val rule: BadgeRule, val threshold: Int) {
    FIRST_STEP("First step", "Log your first activity", rule = BadgeRule.ACTIVITY_COUNT, threshold = 1),
    STREAK_3("On a roll", "Be active 3 days in a row", rule = BadgeRule.STREAK_DAYS, threshold = 3),
    STREAK_7("Week warrior", "Be active 7 days in a row", rule = BadgeRule.STREAK_DAYS, threshold = 7),
    STREAK_30("Unstoppable", "Be active 30 days in a row", rule = BadgeRule.STREAK_DAYS, threshold = 30),
    ACTIVITIES_10("Getting going", "Log 10 activities", rule = BadgeRule.ACTIVITY_COUNT, threshold = 10),
    ACTIVITIES_50("Dedicated", "Log 50 activities", rule = BadgeRule.ACTIVITY_COUNT, threshold = 50),
    CALORIES_1000("Calorie burner", "Burn 1000 calories in total", rule = BadgeRule.TOTAL_CALORIES, threshold = 1000)
}

/**
 * A badge a user has earned.
 *
 * @property badge the badge.
 * @property earnedOn the day it was earned.
 */
data class EarnedBadge(val badge: Badge, val earnedOn: LocalDate)
