package ie.setu.domain

import java.time.LocalDate

enum class Badge(val title: String, val description: String) {
    FIRST_STEP("First step", "Log your first activity"),
    STREAK_3("On a roll", "Be active 3 days in a row"),
    STREAK_7("Week warrior", "Be active 7 days in a row"),
    STREAK_30("Unstoppable", "Be active 30 days in a row"),
    ACTIVITIES_10("Getting going", "Log 10 activities"),
    ACTIVITIES_50("Dedicated", "Log 50 activities"),
    CALORIES_1000("Calorie burner", "Burn 1000 calories in total")
}

data class EarnedBadge(val badge: Badge, val earnedOn: LocalDate)
