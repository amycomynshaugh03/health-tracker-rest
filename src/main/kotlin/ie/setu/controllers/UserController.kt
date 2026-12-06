package ie.setu.controllers

import ie.setu.domain.User
import ie.setu.domain.repository.UserDAO
import ie.setu.utils.jsonToObject
import ie.setu.utils.requireOwner
import io.javalin.http.Context

class UserController(
    private val userDao: UserDAO = UserDAO()
) {

    fun getUserByUserId(ctx: Context) {
        val userId = ctx.pathParam("user-id").toInt()
        ctx.requireOwner(userId)

        val user = userDao.findById(userId)
        if (user != null) {
            ctx.status(200)
            ctx.json(user)
        } else {
            ctx.status(404)
        }
    }

    fun deleteUser(ctx: Context) {
        val userId = ctx.pathParam("user-id").toInt()
        ctx.requireOwner(userId)

        if (userDao.delete(userId) != 0)
            ctx.status(204)
        else
            ctx.status(404)
    }

    fun updateUser(ctx: Context) {
        val userId = ctx.pathParam("user-id").toInt()
        ctx.requireOwner(userId)

        val userUpdates: User = jsonToObject(ctx.body())
        if (userDao.update(userId, userUpdates) != 0)
            ctx.status(204)
        else
            ctx.status(404)
    }
}