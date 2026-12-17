package ie.setu.domain

enum class ProgressStatus { NOT_STARTED, ON_TRACK, BEHIND, COMPLETED, MISSED }

data class GoalProgress(
    val goalId: Int,
    val current: Double,
    val target: Double,
    val percentComplete: Double,
    val remaining: Double,
    val daysLeft: Int,
    val requiredPerDay: Double,
    val status: ProgressStatus,
    val predictedFinish: String?
)
