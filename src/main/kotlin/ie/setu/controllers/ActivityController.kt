package ie.setu.controllers

import ie.setu.domain.Activity
import ie.setu.domain.repository.ActivityDAO
import ie.setu.domain.repository.UserDAO
import ie.setu.utils.currentUserId
import ie.setu.utils.jsonToObject
import ie.setu.utils.requireOwner
import io.javalin.http.Context
import io.javalin.http.HttpStatus


class ActivityController(
    private val userDao: UserDAO = UserDAO(),
    private val activityDAO: ActivityDAO = ActivityDAO()
) {

    fun getAllActivities(ctx: Context) {
        val activities = activityDAO.findByUserId(ctx.currentUserId())
        ctx.status(HttpStatus.OK)
        ctx.json(activities)
    }

    fun getActivitiesByUserId(ctx: Context) {
        val userId = ctx.pathParam("user-id").toInt()
        ctx.requireOwner(userId)

        if (userDao.findById(userId) == null) {
            ctx.status(HttpStatus.NOT_FOUND)
            return
        }
        val activities = activityDAO.findByUserId(userId)
        ctx.status(HttpStatus.OK)
        ctx.json(activities)
    }

    fun getActivityByActivityId(ctx: Context) {
        val activity = findOwnActivity(ctx) ?: return
        ctx.status(HttpStatus.OK)
        ctx.json(activity)
    }

    fun addActivity(ctx: Context) {
        val activity: Activity = jsonToObject(ctx.body())
        activity.userId = ctx.currentUserId()

        if (userDao.findById(activity.userId) == null) {
            ctx.status(HttpStatus.NOT_FOUND)
            return
        }
        activity.id = activityDAO.save(activity)
        ctx.status(HttpStatus.CREATED)
        ctx.json(activity)
    }

    fun deleteActivityByUserId(ctx: Context) {
        val userId = ctx.pathParam("user-id").toInt()
        ctx.requireOwner(userId)

        if (activityDAO.deleteByUserId(userId) != 0)
            ctx.status(HttpStatus.NO_CONTENT)
        else
            ctx.status(HttpStatus.NOT_FOUND)
    }

    fun deleteActivityByActivityId(ctx: Context) {
        val activity = findOwnActivity(ctx) ?: return
        activityDAO.deleteByActivityId(activity.id)
        ctx.status(HttpStatus.NO_CONTENT)
    }

    fun updateActivity(ctx: Context) {
        val existing = findOwnActivity(ctx) ?: return
        val updates: Activity = jsonToObject(ctx.body())
        updates.userId = existing.userId

        activityDAO.updateByActivityId(activityId = existing.id, activityToUpdate = updates)
        ctx.status(HttpStatus.NO_CONTENT)
    }

    private fun findOwnActivity(ctx: Context): Activity? {
        val activity = activityDAO.findByActivityId(ctx.pathParam("activity-id").toInt())
        if (activity == null) {
            ctx.status(HttpStatus.NOT_FOUND)
            return null
        }
        ctx.requireOwner(activity.userId)
        return activity
    }
}
