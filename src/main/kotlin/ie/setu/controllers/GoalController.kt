package ie.setu.controllers

import ie.setu.domain.Goal
import ie.setu.domain.MAX_GOAL_TITLE_LENGTH
import ie.setu.domain.repository.ActivityDAO
import ie.setu.domain.repository.GoalDAO
import ie.setu.domain.repository.UserDAO
import ie.setu.services.DashboardCalculator
import ie.setu.services.ProgressCalculator
import ie.setu.utils.currentUserId
import ie.setu.utils.jsonToObject
import ie.setu.utils.requireOwner
import io.javalin.http.BadRequestResponse
import io.javalin.http.Context
import io.javalin.http.HttpStatus
import org.joda.time.DateTime

class GoalController(
    private val userDao: UserDAO = UserDAO(),
    private val goalDAO: GoalDAO = GoalDAO(),
    private val activityDAO: ActivityDAO = ActivityDAO(),
    private val progressCalculator: ProgressCalculator = ProgressCalculator(),
    private val dashboardCalculator: DashboardCalculator = DashboardCalculator()
) {

    fun getMyGoals(ctx: Context) {
        val today = DateTime.now().withTimeAtStartOfDay()
        val goals = goalDAO.findByUserId(ctx.currentUserId())
        val filtered = when (ctx.queryParam("status")) {
            null -> goals
            "current" -> goals.filter { !it.endDate.isBefore(today) }
            "previous" -> goals.filter { it.endDate.isBefore(today) }
            else -> throw BadRequestResponse("Status must be current or previous")
        }
        ctx.status(HttpStatus.OK)
        ctx.json(filtered)
    }

    fun getGoal(ctx: Context) {
        val goal = findOwnGoal(ctx) ?: return
        ctx.status(HttpStatus.OK)
        ctx.json(goal)
    }

    fun getGoalProgress(ctx: Context) {
        val goal = findOwnGoal(ctx) ?: return
        val activities = activityDAO.findByUserId(goal.userId)
        ctx.status(HttpStatus.OK)
        ctx.json(progressCalculator.calculate(goal, activities))
    }

    fun getGoalTimeline(ctx: Context) {
        val goal = findOwnGoal(ctx) ?: return
        val activities = activityDAO.findByUserId(goal.userId)
        ctx.status(HttpStatus.OK)
        ctx.json(dashboardCalculator.goalTimeline(goal, activities))
    }

    fun addGoal(ctx: Context) {
        val goal: Goal = jsonToObject(ctx.body())
        goal.userId = ctx.currentUserId()
        validate(goal)

        if (userDao.findById(goal.userId) == null) {
            ctx.status(HttpStatus.NOT_FOUND)
            return
        }
        goal.id = goalDAO.save(goal)
        ctx.status(HttpStatus.CREATED)
        ctx.json(goal)
    }

    fun updateGoal(ctx: Context) {
        val existing = findOwnGoal(ctx) ?: return
        val updates: Goal = jsonToObject(ctx.body())
        validate(updates)

        goalDAO.update(existing.id, updates)
        ctx.status(HttpStatus.NO_CONTENT)
    }

    fun deleteGoal(ctx: Context) {
        val goal = findOwnGoal(ctx) ?: return
        goalDAO.delete(goal.id)
        ctx.status(HttpStatus.NO_CONTENT)
    }

    private fun findOwnGoal(ctx: Context): Goal? {
        val goal = goalDAO.findById(ctx.pathParam("goal-id").toInt())
        if (goal == null) {
            ctx.status(HttpStatus.NOT_FOUND)
            return null
        }
        ctx.requireOwner(goal.userId)
        return goal
    }

    private fun validate(goal: Goal) {
        if (goal.title.isBlank()) {
            throw BadRequestResponse("Title is required")
        }
        if (goal.title.length > MAX_GOAL_TITLE_LENGTH) {
            throw BadRequestResponse("Title must be $MAX_GOAL_TITLE_LENGTH characters or less")
        }
        if (goal.target <= 0) {
            throw BadRequestResponse("Target must be more than 0")
        }
        if (goal.endDate.isBefore(goal.startDate)) {
            throw BadRequestResponse("End date can't be before the start date")
        }
    }
}