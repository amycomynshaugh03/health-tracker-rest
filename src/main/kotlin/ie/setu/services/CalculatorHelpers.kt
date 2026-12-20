package ie.setu.services

import ie.setu.domain.Activity
import ie.setu.domain.GoalMeasure
import org.joda.time.DateTime
import java.time.LocalDate
import kotlin.math.roundToLong

private const val ONE_DECIMAL_PLACE = 10.0

internal fun DateTime.toCalendarDate(): LocalDate =
    LocalDate.of(year, monthOfYear, dayOfMonth)

internal fun roundToOneDecimal(value: Double): Double =
    (value * ONE_DECIMAL_PLACE).roundToLong() / ONE_DECIMAL_PLACE

internal fun GoalMeasure.amountOf(activities: List<Activity>): Double = when (this) {
    GoalMeasure.DURATION -> activities.sumOf { it.duration }
    GoalMeasure.CALORIES -> activities.sumOf { it.calories }.toDouble()
    GoalMeasure.COUNT -> activities.size.toDouble()
}