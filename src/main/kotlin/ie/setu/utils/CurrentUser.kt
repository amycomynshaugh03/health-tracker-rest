package ie.setu.utils

import io.javalin.http.Context
import io.javalin.http.ForbiddenResponse
import io.javalin.http.UnauthorizedResponse

/**
 * The id of the logged-in user, set by the login check in [ie.setu.config.ServerConfig].
 *
 * @throws UnauthorizedResponse if nobody is logged in.
 */
fun Context.currentUserId(): Int =
    attribute<Int>("userId") ?: throw UnauthorizedResponse("Not logged in")

/**
 * Makes sure the logged-in user is [userId].
 *
 * @throws ForbiddenResponse if it's someone else's data.
 */
fun Context.requireOwner(userId: Int) {
    if (currentUserId() != userId) {
        throw ForbiddenResponse("You can only access your own data")
    }
}
