package ie.setu.domain

/**
 * A user's streak.
 *
 * @property current days in a row up to today, or up to yesterday if nothing is logged yet today.
 * @property best the longest run of days in a row ever.
 * @property activeToday whether anything has been logged today.
 */
data class StreakSummary(
    val current: Int,
    val best: Int,
    val activeToday: Boolean
)

/**
 * A badge as the web app sees it.
 *
 * @property id the badge's id, such as `STREAK_7`.
 * @property title the badge's name.
 * @property description what it takes to earn it.
 * @property earned whether the user has earned it.
 * @property earnedOn the day it was earned (`yyyy-MM-dd`), or null if it's still locked.
 */
data class BadgeStatus(
    val id: String,
    val title: String,
    val description: String,
    val earned: Boolean,
    val earnedOn: String?
)
