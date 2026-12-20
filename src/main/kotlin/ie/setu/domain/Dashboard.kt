package ie.setu.domain

/**
 * One day's totals for the activity chart.
 *
 * @property date the day, as `yyyy-MM-dd`.
 * @property minutes total minutes.
 * @property calories total calories.
 * @property count number of activities.
 */
data class DailyActivity(
    val date: String,
    val minutes: Double,
    val calories: Int,
    val count: Int
)

/**
 * One day of a goal's chart.
 *
 * @property date the day, as `yyyy-MM-dd`.
 * @property actual the running total up to this day, or null for days after today.
 * @property required where the user needs to be on this day to hit the target evenly.
 * @property predicted where the user will be at their current pace, from today onwards, otherwise null.
 */
data class TimelinePoint(
    val date: String,
    val actual: Double?,
    val required: Double,
    val predicted: Double?
)

/**
 * A goal's chart data.
 *
 * @property goalId the goal's id.
 * @property title the goal's title.
 * @property measure what the goal counts.
 * @property target the goal's target.
 * @property points one point for each day of the goal.
 */
data class GoalTimeline(
    val goalId: Int,
    val title: String,
    val measure: GoalMeasure,
    val target: Double,
    val points: List<TimelinePoint>
)
