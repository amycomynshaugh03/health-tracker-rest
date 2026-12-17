package ie.setu.controllers

import ie.setu.domain.AuthResponse
import ie.setu.domain.Goal
import ie.setu.domain.GoalProgress
import ie.setu.domain.ProgressStatus
import ie.setu.domain.db.Activities
import ie.setu.domain.db.Goals
import ie.setu.domain.db.Users
import ie.setu.helpers.ServerContainer
import ie.setu.helpers.TestAuth
import ie.setu.utils.jsonToObject
import kong.unirest.core.HttpResponse
import kong.unirest.core.Unirest
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.joda.time.DateTime
import org.joda.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class GoalProgressControllerTest {

    private val app = ServerContainer.instance
    private val origin = "http://localhost:" + app.port()

    private val today = LocalDate.now()

    companion object {
        @BeforeAll
        @JvmStatic
        fun setupInMemoryDatabase() {
            Database.connect(
                url = "jdbc:h2:mem:integration;DB_CLOSE_DELAY=-1",
                driver = "org.h2.Driver",
                user = "sa",
                password = ""
            )
            transaction {
                SchemaUtils.create(Users, Activities, Goals)
            }
        }
    }

    @Test
    fun `a new goal with no activities has no progress yet`() {
        val me = newUser("progress-new")
        val goal = addGoal(me.token)

        val response = getProgress(goal.id, me.token)
        assertEquals(200, response.status)
        val progress = jsonToObject<GoalProgress>(response.body)
        assertEquals(0.0, progress.current)
        assertEquals(300.0, progress.remaining)
        assertEquals(10, progress.daysLeft)
        assertEquals(ProgressStatus.ON_TRACK, progress.status)

        deleteUser(me)
    }

    @Test
    fun `adding an activity changes the progress`() {
        val me = newUser("progress-update")
        val goal = addGoal(me.token)
        assertEquals(0.0, jsonToObject<GoalProgress>(getProgress(goal.id, me.token).body).current)

        addActivity(me.token, DateTime.now(), duration = 60.0)

        val progress = jsonToObject<GoalProgress>(getProgress(goal.id, me.token).body)
        assertEquals(60.0, progress.current)
        assertEquals(20.0, progress.percentComplete)
        assertEquals(240.0, progress.remaining)

        deleteUser(me)
    }

    @Test
    fun `activities before the goal started do not count`() {
        val me = newUser("progress-before")
        val goal = addGoal(me.token)
        addActivity(me.token, DateTime.now().minusDays(5), duration = 60.0)

        assertEquals(0.0, jsonToObject<GoalProgress>(getProgress(goal.id, me.token).body).current)

        deleteUser(me)
    }

    @Test
    fun `a calories goal counts calories`() {
        val me = newUser("progress-calories")
        val goal = addGoal(me.token, measure = "CALORIES", target = 1000.0)
        addActivity(me.token, DateTime.now(), calories = 400)

        val progress = jsonToObject<GoalProgress>(getProgress(goal.id, me.token).body)
        assertEquals(400.0, progress.current)
        assertEquals(40.0, progress.percentComplete)

        deleteUser(me)
    }

    @Test
    fun `getting the progress of someone else's goal returns 403`() {
        val me = newUser("progress-me")
        val other = newUser("progress-other")
        val theirs = addGoal(other.token)

        assertEquals(403, getProgress(theirs.id, me.token).status)

        deleteUser(me)
        deleteUser(other)
    }

    @Test
    fun `getting the progress of a goal that does not exist returns 404`() {
        val me = newUser("progress-404")
        assertEquals(404, getProgress(-1, me.token).status)
        deleteUser(me)
    }

    @Test
    fun `getting progress without a token returns 401`() {
        assertEquals(401, Unirest.get("$origin/api/goals/1/progress").asString().status)
    }

    private fun newUser(tag: String): AuthResponse =
        TestAuth.register(origin, "$tag@progress.test", name = tag)

    private fun deleteUser(auth: AuthResponse) {
        Unirest.delete("$origin/api/users/${auth.user.id}")
            .header("Authorization", "Bearer ${auth.token}")
            .asString()
    }

    private fun addGoal(token: String, measure: String = "DURATION", target: Double = 300.0): Goal {
        val response = Unirest.post("$origin/api/goals")
            .header("Authorization", "Bearer $token")
            .body("""
                {
                  "id":0,
                  "title":"Test goal",
                  "measure":"$measure",
                  "target":$target,
                  "startDate":"$today",
                  "endDate":"${today.plusDays(9)}",
                  "userId":0
                }
            """.trimIndent())
            .asString()
        return jsonToObject(response.body)
    }

    private fun addActivity(token: String, started: DateTime, duration: Double = 30.0, calories: Int = 100) {
        Unirest.post("$origin/api/activities")
            .header("Authorization", "Bearer $token")
            .body("""
                {
                   "id":0,
                   "description":"Walk",
                   "duration":$duration,
                   "calories":$calories,
                   "started":"$started",
                   "userId":0
                }
            """.trimIndent())
            .asString()
    }

    private fun getProgress(goalId: Int, token: String): HttpResponse<String> =
        Unirest.get("$origin/api/goals/$goalId/progress")
            .header("Authorization", "Bearer $token")
            .asString()
}
