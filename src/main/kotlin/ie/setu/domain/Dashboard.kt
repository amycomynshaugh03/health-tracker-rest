package ie.setu.domain

data class DailyActivity(
    val date: String,
    val minutes: Double,
    val calories: Int,
    val count: Int
)

data class TimelinePoint(
    val date: String,
    val actual: Double?,
    val required: Double,
    val predicted: Double?
)

data class GoalTimeline(
    val goalId: Int,
    val title: String,
    val measure: GoalMeasure,
    val target: Double,
    val points: List<TimelinePoint>
)
