package ie.setu.config

import ie.setu.domain.GoalMeasure
import ie.setu.domain.db.Activities
import ie.setu.domain.db.Goals
import ie.setu.domain.db.Users
import ie.setu.utils.BCryptPasswordHasher
import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.transactions.transaction
import org.joda.time.DateTime
import org.postgresql.util.PSQLException

/**
 * Connects to the database the app should use.
 *
 * Uses an in-memory H2 database with demo data when running locally, and PostgreSQL
 * when the `POSTGRESQL_*` environment variables are set (for example on OpenShift).
 */
class DbConfig {

    private val logger = KotlinLogging.logger {}
    private lateinit var dbConfig: Database
    private val passwordHasher = BCryptPasswordHasher()

    /**
     * Opens the database connection and makes sure every table exists.
     *
     * Locally the tables are created and filled with demo users, activities and goals
     * (the demo password is `password123`). On PostgreSQL any missing tables or columns are added.
     *
     * @return the connected [Database].
     */
    fun getDbConnection(): Database {

        val rawHost = System.getenv("POSTGRESQL_HOST") ?: "localhost"
        val pgHost = rawHost.substringAfterLast("://")
        val pgPort = System.getenv("POSTGRESQL_SERVICE_PORT") ?: "5432"
        val pgDatabase = System.getenv("POSTGRESQL_DATABASE") ?: ""
        val pgUser = System.getenv("POSTGRESQL_USER") ?: "sa"
        val pgPassword = System.getenv("POSTGRESQL_PASSWORD") ?: ""

        try {
            logger.info { "Starting DB Connection...pgHost: $pgHost" }

            if (pgHost == "localhost") {
                logger.info { "Using local h2 instance for development." }
                dbConfig = Database.connect(
                    url = "jdbc:h2:mem:test;DB_CLOSE_DELAY=-1",
                    driver = "org.h2.Driver",
                    user = pgUser,
                    password = pgPassword
                )
                transaction {
                    SchemaUtils.create(Users)
                    SchemaUtils.create(Activities)
                    SchemaUtils.create(Goals)
                }
                populateLocalTestData()
            } else {
                logger.info { "Using remote PostgreSQL instance." }
                val dbUrl = "jdbc:postgresql://$rawHost:$pgPort/$pgDatabase"

                dbConfig = Database.connect(
                    url = dbUrl,
                    driver = "org.postgresql.Driver",
                    user = pgUser,
                    password = pgPassword
                )
                transaction {
                    SchemaUtils.createMissingTablesAndColumns(Users, Activities, Goals)
                }
            }

            transaction {
                exec("SELECT 1;")
            }
            logger.info { "DB Connected Successfully to $pgDatabase at $rawHost:$pgPort" }

        } catch (e: PSQLException) {
            logger.error(e) { "Error in DB Connection: ${e.message}" }
            logger.info { "Env vars used: host=$pgHost, port=$pgPort, user=$pgUser, db=$pgDatabase" }
        }

        return dbConfig
    }

    private fun populateLocalTestData() {
        transaction {
            addUser("Minnie", "Minnie@mouse.com")
            addUser("Mickey", "Mickey@mouse.com")
            addUser("Homer Simpson", "Homer@simpson.com")
            addUser("Marge Simpson", "Marge@simpson.com")
            addUser("Bart Simpson", "Bart@simpson.com")

            addActivity("Morning walk", 30.0, 150, 1)
            addActivity("Yoga", 45.0, 200, 1)
            addActivity("Cycling", 60.0, 500, 2)
            addActivity("Morning run", 45.5, 400, 3)
            addActivity("Weights", 40.0, 300, 3)
            addActivity("Afternoon swim", 25.6, 280, 4)

            addGoal("Exercise 300 minutes this month", GoalMeasure.DURATION, 300.0, 6, 24, 3)
            addGoal("Burn 1500 calories", GoalMeasure.CALORIES, 1500.0, 3, 4, 3)
            addGoal("Log 5 workouts", GoalMeasure.COUNT, 5.0, 40, -10, 3)
            addGoal("Yoga twice a week", GoalMeasure.COUNT, 2.0, 2, 5, 1)
        }
        logger.info { "Local test data added: 5 users, 6 activities, 4 goals (demo password: password123)" }
    }

    private fun addUser(userName: String, userEmail: String) {
        Users.insert {
            it[name] = userName
            it[email] = userEmail
            it[passwordHash] = passwordHasher.hash("password123")
        }
    }

    private fun addActivity(activityDescription: String, activityDuration: Double,
                            activityCalories: Int, activityUserId: Int) {
        Activities.insert {
            it[description] = activityDescription
            it[duration] = activityDuration
            it[calories] = activityCalories
            it[started] = DateTime.now()
            it[userId] = activityUserId
        }
    }

    private fun addGoal(goalTitle: String, goalMeasure: GoalMeasure, goalTarget: Double,
                        startDaysAgo: Int, endInDays: Int, goalUserId: Int) {
        val today = DateTime.now().withTimeAtStartOfDay()
        Goals.insert {
            it[title] = goalTitle
            it[measure] = goalMeasure
            it[target] = goalTarget
            it[startDate] = today.minusDays(startDaysAgo)
            it[endDate] = today.plusDays(endInDays)
            it[userId] = goalUserId
        }
    }
}
