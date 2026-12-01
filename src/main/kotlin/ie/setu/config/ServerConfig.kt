package ie.setu.config

import ie.setu.controllers.ActivityController
import ie.setu.controllers.UserController
import ie.setu.utils.jsonObjectMapper
import io.javalin.Javalin
import io.javalin.config.JavalinConfig
import io.javalin.json.JavalinJackson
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
            config.staticFiles.add("/META-INF/resources")

            config.routes.exception(Exception::class.java) { e, ctx ->
                e.printStackTrace()
            }
            config.routes.error(404) { ctx ->
                ctx.json("404 - Not Found")
            }
            registerRoutes(config)
        }.start(port)

        return app
    }

    private fun registerRoutes(config: JavalinConfig) {
        // User routes
        config.routes.get("/api/users", UserController::getAllUsers)
        config.routes.get("/api/users/{user-id}", UserController::getUserByUserId)
        config.routes.post("/api/users", UserController::addUser)
        config.routes.get("/api/users/email/{email}", UserController::getUserByEmail)
        config.routes.delete("/api/users/{user-id}", UserController::deleteUser)
        config.routes.patch("/api/users/{user-id}", UserController::updateUser)

        // Activity routes
        config.routes.get("/api/activities", ActivityController::getAllActivities)
        config.routes.post("/api/activities", ActivityController::addActivity)
        config.routes.get("/api/activities/{activity-id}", ActivityController::getActivityByActivityId)
        config.routes.patch("/api/activities/{activity-id}", ActivityController::updateActivity)
        config.routes.delete("/api/activities/{activity-id}", ActivityController::deleteActivityByActivityId)
        config.routes.get("/api/users/{user-id}/activities", ActivityController::getActivitiesByUserId)
        config.routes.delete("/api/users/{user-id}/activities", ActivityController::deleteActivityByUserId)

        // Vue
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

