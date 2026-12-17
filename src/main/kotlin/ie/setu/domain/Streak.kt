package ie.setu.domain

data class StreakSummary(
    val current: Int,
    val best: Int,
    val activeToday: Boolean
)

data class BadgeStatus(
    val id: String,
    val title: String,
    val description: String,
    val earned: Boolean,
    val earnedOn: String?
)
