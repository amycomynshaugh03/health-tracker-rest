package ie.setu.config

import com.fasterxml.jackson.core.JsonProcessingException
import ie.setu.controllers.ActivityController
import ie.setu.controllers.AuthController
import ie.setu.controllers.DashboardController
import ie.setu.controllers.GoalController
import ie.setu.controllers.StreakController
import ie.setu.controllers.UserController
import ie.setu.utils.TokenService
import ie.setu.utils.jsonObjectMapper
import io.javalin.Javalin
import io.javalin.config.JavalinConfig
import io.javalin.http.HandlerType
import io.javalin.http.HttpResponseException
import io.javalin.http.HttpStatus
import io.javalin.http.UnauthorizedResponse
import io.javalin.json.JavalinJackson
import io.javalin.plugin.bundled.CorsPlugin

/**
 * Configures and starts the Javalin REST server.
 *
 * Sets up JSON handling, CORS for the web app, the login check on every `/api` route
 * (except register, login and logout), JSON error responses and all the routes.
 */
class ServerConfig {

    private val tokenService = TokenService()

    private val publicPaths = setOf(
        "/api/auth/register",
        "/api/auth/login",
        "/api/auth/logout"
    )

    /**
     * Creates the Javalin app, registers everything and starts it.
     *
     * @param port the port to listen on. Defaults to the `PORT` environment variable, or 8080.
     * @return the running [Javalin] app.
     */
    fun startJavalinService(port: Int = getRemoteAssignedPort()): Javalin {

        val app = Javalin.create { config ->
            config.jsonMapper(
                JavalinJackson(jsonObjectMapper())
            )
            config.registerPlugin(
                CorsPlugin { cors ->
                    cors.addRule {
                        it.allowHost(
                            "http://localhost:5173",
                            "https://health-tracker-web-0euw.netlify.app"
                        )
                    }
                }
            )

            config.routes.before("/api/*") { ctx ->
                if (ctx.method() == HandlerType.OPTIONS || ctx.path() in publicPaths) {
                    return@before
                }
                val token = ctx.header("Authorization")?.removePrefix("Bearer ")?.trim()
                val userId = token?.let { tokenService.userIdFrom(it) }
                    ?: throw UnauthorizedResponse("Not logged in")
                ctx.attribute("userId", userId)
            }

            config.routes.exception(HttpResponseException::class.java) { e, ctx ->
                ctx.status(e.status)
                ctx.json(mapOf("error" to e.message))
            }
            config.routes.exception(NumberFormatException::class.java) { _, ctx ->
                ctx.status(HttpStatus.BAD_REQUEST)
                ctx.json(mapOf("error" to "Id must be a number"))
            }
            config.routes.exception(JsonProcessingException::class.java) { _, ctx ->
                ctx.status(HttpStatus.BAD_REQUEST)
                ctx.json(mapOf("error" to "Invalid or incomplete JSON body"))
            }
            config.routes.exception(Exception::class.java) { e, ctx ->
                e.printStackTrace()
                ctx.status(HttpStatus.INTERNAL_SERVER_ERROR)
                ctx.json(mapOf("error" to "Something went wrong on the server"))
            }
            config.routes.error(404) { ctx ->
                ctx.json("404 - Not Found")
            }
            registerRoutes(config)
        }.start(port)

        return app
    }

    private fun registerRoutes(config: JavalinConfig) {
        val userController = UserController()
        val activityController = ActivityController()
        val authController = AuthController()
        val goalController = GoalController()
        val streakController = StreakController()
        val dashboardController =  DashboardController()

        config.routes.post("/api/auth/register", authController::register)
        config.routes.post("/api/auth/login", authController::login)
        config.routes.get("/api/auth/me", authController::me)
        config.routes.post("/api/auth/logout", authController::logout)

        config.routes.get("/api/users/{user-id}", userController::getUserByUserId)
        config.routes.delete("/api/users/{user-id}", userController::deleteUser)
        config.routes.patch("/api/users/{user-id}", userController::updateUser)

        config.routes.get("/api/activities", activityController::getAllActivities)
        config.routes.post("/api/activities", activityController::addActivity)
        config.routes.get("/api/activities/{activity-id}", activityController::getActivityByActivityId)
        config.routes.patch("/api/activities/{activity-id}", activityController::updateActivity)
        config.routes.delete("/api/activities/{activity-id}", activityController::deleteActivityByActivityId)
        config.routes.get("/api/users/{user-id}/activities", activityController::getActivitiesByUserId)
        config.routes.delete("/api/users/{user-id}/activities", activityController::deleteActivityByUserId)

        config.routes.get("/api/goals", goalController::getMyGoals)
        config.routes.post("/api/goals", goalController::addGoal)
        config.routes.get("/api/goals/{goal-id}", goalController::getGoal)
        config.routes.get("/api/goals/{goal-id}/progress", goalController::getGoalProgress)
        config.routes.get("/api/goals/{goal-id}/timeline", goalController::getGoalTimeline)
        config.routes.patch("/api/goals/{goal-id}", goalController::updateGoal)
        config.routes.delete("/api/goals/{goal-id}", goalController::deleteGoal)

        config.routes.get("/api/streaks", streakController::getMyStreak)
        config.routes.get("/api/badges", streakController::getMyBadges)

        config.routes.get("/api/dashboard/activity", dashboardController::getActivityChart)
    }

    private fun getRemoteAssignedPort(): Int {
        val remotePort = System.getenv("PORT")
        return if (remotePort != null) {
            Integer.parseInt(remotePort)
        } else 8080
    }
}
