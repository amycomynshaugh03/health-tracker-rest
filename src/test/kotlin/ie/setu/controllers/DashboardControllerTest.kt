package ie.setu.controllers

import ie.setu.domain.AuthResponse
import ie.setu.domain.DailyActivity
import ie.setu.domain.Goal
import ie.setu.domain.GoalTimeline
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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DashboardControllerTest {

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

    @Nested
    inner class ActivityChart {

        @Test
        fun `the default is the last 7 days ending today`() {
            val me = newUser("dash-default")

            val response = getActivityChart(me.token)
            assertEquals(200, response.status)
            val days = jsonToObject<List<DailyActivity>>(response.body)
            assertEquals(7, days.size)
            assertEquals(today.toString(), days.last().date)
            assertTrue(days.all { it.count == 0 })

            deleteUser(me)
        }

        @Test
        fun `30 days gives 30 entries`() {
            val me = newUser("dash-thirty")
            assertEquals(30, jsonToObject<List<DailyActivity>>(getActivityChart(me.token, "?days=30").body).size)
            deleteUser(me)
        }

        @Test
        fun `an activity today shows up in today's entry`() {
            val me = newUser("dash-today")
            addActivity(me.token, DateTime.now(), duration = 45.0, calories = 300)

            val todayEntry = jsonToObject<List<DailyActivity>>(getActivityChart(me.token).body).last()
            assertEquals(45.0, todayEntry.minutes)
            assertEquals(300, todayEntry.calories)
            assertEquals(1, todayEntry.count)

            deleteUser(me)
        }

        @Test
        fun `other users' activities are not counted`() {
            val me = newUser("dash-me")
            val other = newUser("dash-other")
            addActivity(other.token, DateTime.now())

            val days = jsonToObject<List<DailyActivity>>(getActivityChart(me.token).body)
            assertEquals(0, days.sumOf { it.count })

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `a number of days other than 7, 30 or 90 returns 400`() {
            val me = newUser("dash-ten")
            assertEquals(400, getActivityChart(me.token, "?days=10").status)
            deleteUser(me)
        }

        @Test
        fun `days that is not a number returns 400`() {
            val me = newUser("dash-abc")
            assertEquals(400, getActivityChart(me.token, "?days=abc").status)
            deleteUser(me)
        }

        @Test
        fun `getting the activity chart without a token returns 401`() {
            assertEquals(401, Unirest.get("$origin/api/dashboard/activity").asString().status)
        }
    }

    @Nested
    inner class GoalTimelineChart {

        @Test
        fun `the timeline has a point for each day with today's activity in the actual line`() {
            val me = newUser("timeline-own")
            val goal = addGoal(me.token)
            addActivity(me.token, DateTime.now(), duration = 60.0)

            val response = getTimeline(goal.id, me.token)
            assertEquals(200, response.status)
            val timeline = jsonToObject<GoalTimeline>(response.body)
            assertEquals(10, timeline.points.size)
            assertEquals(60.0, timeline.points.first().actual)
            assertEquals(300.0, timeline.points.last().required)
            assertNull(timeline.points.last().actual)

            deleteUser(me)
        }

        @Test
        fun `getting someone else's goal timeline returns 403`() {
            val me = newUser("timeline-me")
            val other = newUser("timeline-other")
            val theirs = addGoal(other.token)

            assertEquals(403, getTimeline(theirs.id, me.token).status)

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `getting the timeline of a goal that does not exist returns 404`() {
            val me = newUser("timeline-404")
            assertEquals(404, getTimeline(-1, me.token).status)
            deleteUser(me)
        }

        @Test
        fun `getting a goal timeline without a token returns 401`() {
            assertEquals(401, Unirest.get("$origin/api/goals/1/timeline").asString().status)
        }
    }

    private fun newUser(tag: String): AuthResponse =
        TestAuth.register(origin, "$tag@dashboard.test", name = tag)

    private fun deleteUser(auth: AuthResponse) {
        Unirest.delete("$origin/api/users/${auth.user.id}")
            .header("Authorization", "Bearer ${auth.token}")
            .asString()
    }

    private fun addGoal(token: String): Goal {
        val response = Unirest.post("$origin/api/goals")
            .header("Authorization", "Bearer $token")
            .body("""
                {
                  "id":0,
                  "title":"Test goal",
                  "measure":"DURATION",
                  "target":300.0,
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

    private fun getActivityChart(token: String, query: String = ""): HttpResponse<String> =
        Unirest.get("$origin/api/dashboard/activity$query")
            .header("Authorization", "Bearer $token")
            .asString()

    private fun getTimeline(goalId: Int, token: String): HttpResponse<String> =
        Unirest.get("$origin/api/goals/$goalId/timeline")
            .header("Authorization", "Bearer $token")
            .asString()
}
