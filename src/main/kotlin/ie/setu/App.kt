package ie.setu

import ie.setu.config.DbConfig
import ie.setu.config.ServerConfig

/** Starts HealthTracker: connects to the database, then starts the Javalin REST server. */
fun main() {
    DbConfig().getDbConnection()
    ServerConfig().startJavalinService()
}
