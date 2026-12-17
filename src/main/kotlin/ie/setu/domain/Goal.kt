package ie.setu.domain

import org.joda.time.DateTime


enum class GoalMeasure {DURATION, CALORIES, COUNT}

data class Goal(
    var id: Int = 0,
    var title: String,
    var measure: GoalMeasure,
    var target: Double,
    var startDate: DateTime,
    var endDate: DateTime,
    var userId: Int = 0
)
