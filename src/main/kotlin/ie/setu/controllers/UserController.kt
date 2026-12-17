package ie.setu.controllers

import ie.setu.domain.User
import ie.setu.domain.repository.UserDAO
import ie.setu.utils.jsonToObject
import ie.setu.utils.requireOwner
import io.javalin.http.Context
import io.javalin.http.HttpStatus

class UserController(
    private val userDao: UserDAO = UserDAO()
) {

    fun getUserByUserId(ctx: Context) {
        val userId = ctx.pathParam("user-id").toInt()
        ctx.requireOwner(userId)

        val user = userDao.findById(userId)
        if (user != null) {
            ctx.status(HttpStatus.OK)
            ctx.json(user)
        } else {
            ctx.status(HttpStatus.NOT_FOUND)
        }
    }

    fun deleteUser(ctx: Context) {
        val userId = ctx.pathParam("user-id").toInt()
        ctx.requireOwner(userId)

        if (userDao.delete(userId) != 0)
            ctx.status(HttpStatus.NO_CONTENT)
        else
            ctx.status(HttpStatus.NOT_FOUND)
    }

    fun updateUser(ctx: Context) {
        val userId = ctx.pathParam("user-id").toInt()
        ctx.requireOwner(userId)

        val userUpdates: User = jsonToObject(ctx.body())
        if (userDao.update(userId, userUpdates) != 0)
            ctx.status(HttpStatus.NO_CONTENT)
        else
            ctx.status(HttpStatus.NOT_FOUND)
    }
}
