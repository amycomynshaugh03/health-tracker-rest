package ie.setu.controllers

import ie.setu.domain.AuthResponse
import ie.setu.domain.Goal
import ie.setu.domain.GoalMeasure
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
import org.joda.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class GoalControllerTest {

    private val app = ServerContainer.instance
    private val origin = "http://localhost:" + app.port()

    private val today = LocalDate.now()
    private val inTenDays = today.plusDays(10)
    private val monthAgo = today.minusDays(30)
    private val fiveDaysAgo = today.minusDays(5)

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

    @Nested
    inner class CreateGoals {

        @Test
        fun `adding a goal returns 201 and saves it to me`() {
            val me = newUser("goal-create")
            val other = newUser("goal-create-other")

            val response = addGoal(me.token, goalJson(userId = other.user.id))
            assertEquals(201, response.status)
            val goal = jsonToObject<Goal>(response.body)
            assertEquals(me.user.id, goal.userId)
            assertEquals(GoalMeasure.DURATION, goal.measure)
            assertTrue(goal.id > 0)

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `adding a goal with a target of 0 returns 400`() {
            val me = newUser("goal-zero")
            assertEquals(400, addGoal(me.token, goalJson(target = 0.0)).status)
            deleteUser(me)
        }

        @Test
        fun `adding a goal that ends before it starts returns 400`() {
            val me = newUser("goal-dates")
            assertEquals(400, addGoal(me.token, goalJson(start = today.toString(), end = fiveDaysAgo.toString())).status)
            deleteUser(me)
        }

        @Test
        fun `adding a goal with a blank title returns 400`() {
            val me = newUser("goal-title")
            assertEquals(400, addGoal(me.token, goalJson(title = " ")).status)
            deleteUser(me)
        }

        @Test
        fun `adding a goal with an unknown measure returns 400`() {
            val me = newUser("goal-measure")
            assertEquals(400, addGoal(me.token, goalJson(measure = "STEPS")).status)
            deleteUser(me)
        }

        @Test
        fun `adding a goal with a missing field returns 400`() {
            val me = newUser("goal-missing")
            val body = """{"title":"No target","measure":"COUNT","startDate":"$today","endDate":"$inTenDays"}"""
            assertEquals(400, addGoal(me.token, body).status)
            deleteUser(me)
        }

        @Test
        fun `adding a goal without a token returns 401`() {
            val response = Unirest.post("$origin/api/goals").body(goalJson()).asString()
            assertEquals(401, response.status)
        }

        @Test
        fun `adding a goal with a title over 100 characters returns 400`() {
            val me = newUser("goal-long-title")
            assertEquals(400, addGoal(me.token, goalJson(title = "a".repeat(101))).status)
            deleteUser(me)
        }
    }

    @Nested
    inner class ReadGoals {

        @Test
        fun `getting my goals returns only my goals`() {
            val me = newUser("goal-mine")
            val other = newUser("goal-mine-other")
            addGoal(me.token, goalJson(title = "Mine"))
            addGoal(other.token, goalJson(title = "Theirs"))

            val goals = jsonToObject<List<Goal>>(getGoals(me.token).body)
            assertEquals(listOf("Mine"), goals.map { it.title })

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `status current returns only goals that have not ended`() {
            val me = newUser("goal-current")
            addGoal(me.token, goalJson(title = "Now"))
            addGoal(me.token, goalJson(title = "Old", start = monthAgo.toString(), end = fiveDaysAgo.toString()))

            val goals = jsonToObject<List<Goal>>(getGoals(me.token, "?status=current").body)
            assertEquals(listOf("Now"), goals.map { it.title })

            deleteUser(me)
        }

        @Test
        fun `status previous returns only goals that have ended`() {
            val me = newUser("goal-previous")
            addGoal(me.token, goalJson(title = "Now"))
            addGoal(me.token, goalJson(title = "Old", start = monthAgo.toString(), end = fiveDaysAgo.toString()))

            val goals = jsonToObject<List<Goal>>(getGoals(me.token, "?status=previous").body)
            assertEquals(listOf("Old"), goals.map { it.title })

            deleteUser(me)
        }

        @Test
        fun `an unknown status returns 400`() {
            val me = newUser("goal-status")
            assertEquals(400, getGoals(me.token, "?status=someday").status)
            deleteUser(me)
        }

        @Test
        fun `getting my own goal by id returns 200`() {
            val me = newUser("goal-get")
            val goal = jsonToObject<Goal>(addGoal(me.token, goalJson()).body)

            val response = getGoal(goal.id, me.token)
            assertEquals(200, response.status)
            assertEquals(goal.title, jsonToObject<Goal>(response.body).title)

            deleteUser(me)
        }

        @Test
        fun `getting someone else's goal returns 403`() {
            val me = newUser("goal-get-me")
            val other = newUser("goal-get-other")
            val theirs = jsonToObject<Goal>(addGoal(other.token, goalJson()).body)

            assertEquals(403, getGoal(theirs.id, me.token).status)

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `getting a goal that does not exist returns 404`() {
            val me = newUser("goal-404")
            assertEquals(404, getGoal(-1, me.token).status)
            deleteUser(me)
        }

        @Test
        fun `getting a goal with a non-number id returns 400`() {
            val me = newUser("goal-abc")
            val response = Unirest.get("$origin/api/goals/abc")
                .header("Authorization", "Bearer ${me.token}")
                .asString()
            assertEquals(400, response.status)
            deleteUser(me)
        }
    }

    @Nested
    inner class UpdateGoals {

        @Test
        fun `updating my own goal returns 204 and changes it`() {
            val me = newUser("goal-update")
            val goal = jsonToObject<Goal>(addGoal(me.token, goalJson()).body)

            val response = updateGoal(goal.id, me.token, goalJson(title = "Run 400 minutes", target = 400.0))
            assertEquals(204, response.status)

            val updated = jsonToObject<Goal>(getGoal(goal.id, me.token).body)
            assertEquals("Run 400 minutes", updated.title)
            assertEquals(400.0, updated.target)
            assertEquals(me.user.id, updated.userId)

            deleteUser(me)
        }

        @Test
        fun `updating someone else's goal returns 403`() {
            val me = newUser("goal-update-me")
            val other = newUser("goal-update-other")
            val theirs = jsonToObject<Goal>(addGoal(other.token, goalJson()).body)

            assertEquals(403, updateGoal(theirs.id, me.token, goalJson(title = "Hacked")).status)

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `updating a goal with a negative target returns 400`() {
            val me = newUser("goal-update-bad")
            val goal = jsonToObject<Goal>(addGoal(me.token, goalJson()).body)

            assertEquals(400, updateGoal(goal.id, me.token, goalJson(target = -5.0)).status)

            deleteUser(me)
        }
    }

    @Nested
    inner class DeleteGoals {

        @Test
        fun `deleting my own goal returns 204 and then 404`() {
            val me = newUser("goal-delete")
            val goal = jsonToObject<Goal>(addGoal(me.token, goalJson()).body)

            assertEquals(204, deleteGoal(goal.id, me.token).status)
            assertEquals(404, getGoal(goal.id, me.token).status)

            deleteUser(me)
        }

        @Test
        fun `deleting someone else's goal returns 403`() {
            val me = newUser("goal-delete-me")
            val other = newUser("goal-delete-other")
            val theirs = jsonToObject<Goal>(addGoal(other.token, goalJson()).body)

            assertEquals(403, deleteGoal(theirs.id, me.token).status)
            assertEquals(200, getGoal(theirs.id, other.token).status)

            deleteUser(me)
            deleteUser(other)
        }
    }

    private fun newUser(tag: String): AuthResponse =
        TestAuth.register(origin, "$tag@goals.test", name = tag)

    private fun deleteUser(auth: AuthResponse) {
        Unirest.delete("$origin/api/users/${auth.user.id}")
            .header("Authorization", "Bearer ${auth.token}")
            .asString()
    }

    private fun goalJson(
        title: String = "Run 300 minutes",
        measure: String = "DURATION",
        target: Double = 300.0,
        start: String = today.toString(),
        end: String = inTenDays.toString(),
        userId: Int = 0
    ): String = """
        {
          "id":0,
          "title":"$title",
          "measure":"$measure",
          "target":$target,
          "startDate":"$start",
          "endDate":"$end",
          "userId":$userId
        }
    """.trimIndent()

    private fun addGoal(token: String, body: String): HttpResponse<String> =
        Unirest.post("$origin/api/goals")
            .header("Authorization", "Bearer $token")
            .body(body)
            .asString()

    private fun getGoals(token: String, query: String = ""): HttpResponse<String> =
        Unirest.get("$origin/api/goals$query")
            .header("Authorization", "Bearer $token")
            .asString()

    private fun getGoal(id: Int, token: String): HttpResponse<String> =
        Unirest.get("$origin/api/goals/$id")
            .header("Authorization", "Bearer $token")
            .asString()

    private fun updateGoal(id: Int, token: String, body: String): HttpResponse<String> =
        Unirest.patch("$origin/api/goals/$id")
            .header("Authorization", "Bearer $token")
            .body(body)
            .asString()

    private fun deleteGoal(id: Int, token: String): HttpResponse<String> =
        Unirest.delete("$origin/api/goals/$id")
            .header("Authorization", "Bearer $token")
            .asString()
}
