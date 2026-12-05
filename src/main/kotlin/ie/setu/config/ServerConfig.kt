package ie.setu.config

import com.fasterxml.jackson.core.JsonProcessingException
import ie.setu.controllers.ActivityController
import ie.setu.controllers.UserController
import ie.setu.utils.jsonObjectMapper
import io.javalin.Javalin
import io.javalin.config.JavalinConfig
import io.javalin.json.JavalinJackson
import io.javalin.plugin.bundled.CorsPlugin
import io.javalin.plugin.bundled.JavalinVuePlugin
import io.javalin.vue.VueComponent

class ServerConfig {

    fun startJavalinService(port: Int = getRemoteAssignedPort()): Javalin {

        val app = Javalin.create { config ->
            config.jsonMapper(
                JavalinJackson(jsonObjectMapper())
            )
            config.registerPlugin(
                JavalinVuePlugin { vue ->
                    vue.vueInstanceNameInJs = "app"
                }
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
            config.staticFiles.add("/META-INF/resources")

            config.routes.exception(NumberFormatException::class.java) { _, ctx ->
                ctx.status(400)
                ctx.json(mapOf("error" to "Id must be a number"))
            }
            config.routes.exception(JsonProcessingException::class.java) { _, ctx ->
                ctx.status(400)
                ctx.json(mapOf("error" to "Invalid or incomplete JSON body"))
            }
            config.routes.exception(Exception::class.java) { e, ctx ->
                e.printStackTrace()
                ctx.status(500)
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

        config.routes.get("/api/users", userController::getAllUsers)
        config.routes.get("/api/users/{user-id}", userController::getUserByUserId)
        config.routes.post("/api/users", userController::addUser)
        config.routes.get("/api/users/email/{email}", userController::getUserByEmail)
        config.routes.delete("/api/users/{user-id}", userController::deleteUser)
        config.routes.patch("/api/users/{user-id}", userController::updateUser)

        config.routes.get("/api/activities", activityController::getAllActivities)
        config.routes.post("/api/activities", activityController::addActivity)
        config.routes.get("/api/activities/{activity-id}", activityController::getActivityByActivityId)
        config.routes.patch("/api/activities/{activity-id}", activityController::updateActivity)
        config.routes.delete("/api/activities/{activity-id}", activityController::deleteActivityByActivityId)
        config.routes.get("/api/users/{user-id}/activities", activityController::getActivitiesByUserId)
        config.routes.delete("/api/users/{user-id}/activities", activityController::deleteActivityByUserId)

        config.routes.get("/", VueComponent("<home-page></home-page>"))
        config.routes.get("/users", VueComponent("<user-overview></user-overview>"))
        config.routes.get("/users/{user-id}", VueComponent("<user-profile></user-profile>"))
        config.routes.get("/users/{user-id}/activities", VueComponent("<user-activity-overview></user-activity-overview>"))
        config.routes.get("/activities", VueComponent("<activity-overview></activity-overview>"))
        config.routes.get("/activities/{activity-id}", VueComponent("<activity-profile></activity-profile>"))
        config.routes.get("/search", VueComponent("<user-search></user-search>"))
    }

    private fun getRemoteAssignedPort(): Int {
        val remotePort = System.getenv("PORT")
        return if (remotePort != null) {
            Integer.parseInt(remotePort)
        } else 8080
    }
}