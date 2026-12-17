package ie.setu.utils

import io.javalin.http.Context
import io.javalin.http.ForbiddenResponse
import io.javalin.http.UnauthorizedResponse

fun Context.currentUserId(): Int =
    attribute<Int>("userId") ?: throw UnauthorizedResponse("Not logged in")

fun Context.requireOwner(userId: Int) {
    if (currentUserId() != userId) {
        throw ForbiddenResponse("You can only access your own data")
    }
}
