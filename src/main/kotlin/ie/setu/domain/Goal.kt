package ie.setu.domain

import org.joda.time.DateTime

/** The longest a goal title can be. */
const val MAX_GOAL_TITLE_LENGTH = 100

/** What a goal counts: minutes ([DURATION]), [CALORIES] or number of activities ([COUNT]). */
enum class GoalMeasure { DURATION, CALORIES, COUNT }

/**
 * A goal a user has set, such as "Run 300 minutes this month".
 *
 * @property id the goal's id.
 * @property title the goal's title.
 * @property measure what the goal counts.
 * @property target the amount to reach. Must be more than 0.
 * @property startDate the first day of the goal.
 * @property endDate the last day of the goal. Can't be before [startDate].
 * @property userId the user it belongs to.
 */
data class Goal(
    var id: Int = 0,
    var title: String,
    var measure: GoalMeasure,
    var target: Double,
    var startDate: DateTime,
    var endDate: DateTime,
    var userId: Int = 0
)
