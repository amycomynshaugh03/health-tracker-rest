package ie.setu.services

import ie.setu.domain.Activity
import ie.setu.domain.GoalMeasure
import org.joda.time.DateTime
import java.time.LocalDate
import kotlin.math.roundToLong

private const val ONE_DECIMAL_PLACE = 10.0

/** The calendar day this date-time falls on. */
internal fun DateTime.toCalendarDate(): LocalDate =
    LocalDate.of(year, monthOfYear, dayOfMonth)

/** Rounds [value] to 1 decimal place. */
internal fun roundToOneDecimal(value: Double): Double =
    (value * ONE_DECIMAL_PLACE).roundToLong() / ONE_DECIMAL_PLACE

/** Adds up [activities] in this measure: total minutes, total calories or the number of activities. */
internal fun GoalMeasure.amountOf(activities: List<Activity>): Double = when (this) {
    GoalMeasure.DURATION -> activities.sumOf { it.duration }
    GoalMeasure.CALORIES -> activities.sumOf { it.calories }.toDouble()
    GoalMeasure.COUNT -> activities.size.toDouble()
}
