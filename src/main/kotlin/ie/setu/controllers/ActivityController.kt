package ie.setu.controllers

import ie.setu.domain.Activity
import ie.setu.domain.repository.ActivityDAO
import ie.setu.domain.repository.UserDAO
import ie.setu.utils.currentUserId
import ie.setu.utils.jsonToObject
import ie.setu.utils.requireOwner
import io.javalin.http.Context
import io.javalin.http.HttpStatus


/**
 * Handles the `/api/activities` endpoints.
 *
 * Every request is for the logged-in user's own activities. Trying to read or change someone
 * else's activity returns 403.
 *
 * @property userDao used to check the user still exists.
 * @property activityDAO reads and writes activities.
 */
class ActivityController(
    private val userDao: UserDAO = UserDAO(),
    private val activityDAO: ActivityDAO = ActivityDAO()
) {

    /** Returns all of the logged-in user's activities (`GET /api/activities`). */
    fun getAllActivities(ctx: Context) {
        val activities = activityDAO.findByUserId(ctx.currentUserId())
        ctx.status(HttpStatus.OK)
        ctx.json(activities)
    }

    /** Returns a user's activities (`GET /api/users/{user-id}/activities`). Only the owner may call it. */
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

    /** Returns one of the logged-in user's activities (`GET /api/activities/{activity-id}`). */
    fun getActivityByActivityId(ctx: Context) {
        val activity = findOwnActivity(ctx) ?: return
        ctx.status(HttpStatus.OK)
        ctx.json(activity)
    }

    /**
     * Adds an activity for the logged-in user (`POST /api/activities`).
     *
     * Any `userId` in the body is ignored, so an activity can only ever be added to your own account.
     */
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

    /** Deletes all of a user's activities (`DELETE /api/users/{user-id}/activities`). Only the owner may call it. */
    fun deleteActivityByUserId(ctx: Context) {
        val userId = ctx.pathParam("user-id").toInt()
        ctx.requireOwner(userId)

        if (activityDAO.deleteByUserId(userId) != 0)
            ctx.status(HttpStatus.NO_CONTENT)
        else
            ctx.status(HttpStatus.NOT_FOUND)
    }

    /** Deletes one of the logged-in user's activities (`DELETE /api/activities/{activity-id}`). */
    fun deleteActivityByActivityId(ctx: Context) {
        val activity = findOwnActivity(ctx) ?: return
        activityDAO.deleteByActivityId(activity.id)
        ctx.status(HttpStatus.NO_CONTENT)
    }

    /**
     * Updates one of the logged-in user's activities (`PATCH /api/activities/{activity-id}`).
     * The owner can't be changed.
     */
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
