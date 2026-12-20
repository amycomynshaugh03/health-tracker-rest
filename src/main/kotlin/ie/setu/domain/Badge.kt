package ie.setu.domain

import java.time.LocalDate

enum class BadgeRule { ACTIVITY_COUNT, STREAK_DAYS, TOTAL_CALORIES }

enum class Badge(val title: String, val description: String, val rule: BadgeRule, val threshold: Int) {
    FIRST_STEP("First step", "Log your first activity", rule = BadgeRule.ACTIVITY_COUNT, threshold = 1),
    STREAK_3("On a roll", "Be active 3 days in a row", rule = BadgeRule.STREAK_DAYS, threshold = 3),
    STREAK_7("Week warrior", "Be active 7 days in a row", rule = BadgeRule.STREAK_DAYS, threshold = 7),
    STREAK_30("Unstoppable", "Be active 30 days in a row", rule = BadgeRule.STREAK_DAYS, threshold = 30),
    ACTIVITIES_10("Getting going", "Log 10 activities", rule = BadgeRule.ACTIVITY_COUNT, threshold = 10),
    ACTIVITIES_50("Dedicated", "Log 50 activities", rule = BadgeRule.ACTIVITY_COUNT, threshold = 50),
    CALORIES_1000("Calorie burner", "Burn 1000 calories in total", rule = BadgeRule.TOTAL_CALORIES, threshold = 1000)
}

data class EarnedBadge(val badge: Badge, val earnedOn: LocalDate)