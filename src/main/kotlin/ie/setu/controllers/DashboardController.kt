package ie.setu.controllers

import ie.setu.domain.repository.ActivityDAO
import ie.setu.services.DashboardCalculator
import ie.setu.utils.currentUserId
import io.javalin.http.BadRequestResponse
import io.javalin.http.Context
import io.javalin.http.HttpStatus

class DashboardController(
    private val activityDAO: ActivityDAO = ActivityDAO(),
    private val dashboardCalculator: DashboardCalculator = DashboardCalculator()
) {

    private val allowedDays = setOf(7, 30, 90)

    fun getActivityChart(ctx: Context) {
        val days = (ctx.queryParam("days") ?: "7").toIntOrNull()
        if (days == null || days !in allowedDays) {
            throw BadRequestResponse("Days must be 7, 30 or 90")
        }
        val activities = activityDAO.findByUserId(ctx.currentUserId())
        ctx.status(HttpStatus.OK)
        ctx.json(dashboardCalculator.dailyActivity(activities, days))
    }
}
