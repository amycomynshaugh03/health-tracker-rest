package ie.setu.controllers

import ie.setu.domain.repository.ActivityDAO
import ie.setu.services.DashboardCalculator
import ie.setu.utils.currentUserId
import io.javalin.http.BadRequestResponse
import io.javalin.http.Context
import io.javalin.http.HttpStatus

/**
 * Handles the dashboard's activity chart data (`/api/dashboard` endpoints).
 *
 * @property activityDAO reads the logged-in user's activities.
 * @property dashboardCalculator turns activities into daily totals.
 */
class DashboardController(
    private val activityDAO: ActivityDAO = ActivityDAO(),
    private val dashboardCalculator: DashboardCalculator = DashboardCalculator()
) {

    /**
     * Returns minutes, calories and number of activities for each of the last 7, 30 or 90 days
     * (`GET /api/dashboard/activity?days=`). Days with nothing logged are 0. Any other number of days returns 400.
     */
    fun getActivityChart(ctx: Context) {
        val days = (ctx.queryParam("days") ?: DEFAULT_DAYS.toString()).toIntOrNull()
        if (days == null || days !in ALLOWED_DAYS) {
            throw BadRequestResponse("Days must be 7, 30 or 90")
        }
        val activities = activityDAO.findByUserId(ctx.currentUserId())
        ctx.status(HttpStatus.OK)
        ctx.json(dashboardCalculator.dailyActivity(activities, days))
    }

    /** Chart periods the dashboard allows. */
    companion object {
        const val DEFAULT_DAYS = 7
        val ALLOWED_DAYS = setOf(DEFAULT_DAYS, 30, 90)
    }
}
