package ie.setu.domain

/** How a goal is going. */
enum class ProgressStatus { NOT_STARTED, ON_TRACK, BEHIND, COMPLETED, MISSED }

/**
 * How far along a goal is.
 *
 * @property goalId the goal's id.
 * @property current the total so far between the goal's dates.
 * @property target the goal's target.
 * @property percentComplete how much of the target is done. Can go over 100.
 * @property remaining how much is left, or 0 once the target is reached.
 * @property daysLeft days left including today, or 0 once the goal has ended.
 * @property requiredPerDay how much is needed each day to hit the target in time.
 * @property status how the goal is going.
 * @property predictedFinish the predicted finish date at the current pace (`yyyy-MM-dd`), or null.
 */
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
