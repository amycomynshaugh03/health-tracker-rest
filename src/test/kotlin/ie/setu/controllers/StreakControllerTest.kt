package ie.setu.controllers

import ie.setu.domain.AuthResponse
import ie.setu.domain.BadgeStatus
import ie.setu.domain.StreakSummary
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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.time.LocalDate

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class StreakControllerTest {

    private val app = ServerContainer.instance
    private val origin = "http://localhost:" + app.port()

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
    inner class Streaks {

        @Test
        fun `a new user has no streak`() {
            val me = newUser("streak-new")

            val response = getStreak(me.token)
            assertEquals(200, response.status)
            assertEquals(StreakSummary(current = 0, best = 0, activeToday = false), jsonToObject<StreakSummary>(response.body))

            deleteUser(me)
        }

        @Test
        fun `three days in a row up to today gives a streak of 3`() {
            val me = newUser("streak-three")
            addActivity(me.token, DateTime.now().minusDays(2))
            addActivity(me.token, DateTime.now().minusDays(1))
            addActivity(me.token, DateTime.now())

            val streak = jsonToObject<StreakSummary>(getStreak(me.token).body)
            assertEquals(3, streak.current)
            assertEquals(3, streak.best)
            assertTrue(streak.activeToday)

            deleteUser(me)
        }

        @Test
        fun `a streak ending yesterday still counts but is not active today`() {
            val me = newUser("streak-yesterday")
            addActivity(me.token, DateTime.now().minusDays(2))
            addActivity(me.token, DateTime.now().minusDays(1))

            val streak = jsonToObject<StreakSummary>(getStreak(me.token).body)
            assertEquals(2, streak.current)
            assertFalse(streak.activeToday)

            deleteUser(me)
        }

        @Test
        fun `other users' activities do not count towards my streak`() {
            val me = newUser("streak-me")
            val other = newUser("streak-other")
            addActivity(other.token, DateTime.now())

            assertEquals(0, jsonToObject<StreakSummary>(getStreak(me.token).body).current)

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `getting a streak without a token returns 401`() {
            assertEquals(401, Unirest.get("$origin/api/streaks").asString().status)
        }
    }

    @Nested
    inner class Badges {

        @Test
        fun `a new user sees every badge as locked`() {
            val me = newUser("badges-new")

            val response = getBadges(me.token)
            assertEquals(200, response.status)
            val badges = jsonToObject<List<BadgeStatus>>(response.body)
            assertEquals(7, badges.size)
            assertTrue(badges.none { it.earned })
            assertTrue(badges.all { it.earnedOn == null })

            deleteUser(me)
        }

        @Test
        fun `logging an activity earns First step today`() {
            val me = newUser("badges-first")
            addActivity(me.token, DateTime.now())

            val badges = jsonToObject<List<BadgeStatus>>(getBadges(me.token).body)
            val firstStep = badges.first { it.id == "FIRST_STEP" }
            assertTrue(firstStep.earned)
            assertEquals(LocalDate.now().toString(), firstStep.earnedOn)
            assertEquals(1, badges.count { it.earned })

            deleteUser(me)
        }

        @Test
        fun `three days in a row earns On a roll`() {
            val me = newUser("badges-streak")
            addActivity(me.token, DateTime.now().minusDays(2))
            addActivity(me.token, DateTime.now().minusDays(1))
            addActivity(me.token, DateTime.now())

            val badges = jsonToObject<List<BadgeStatus>>(getBadges(me.token).body)
            assertTrue(badges.first { it.id == "STREAK_3" }.earned)
            assertFalse(badges.first { it.id == "STREAK_7" }.earned)

            deleteUser(me)
        }

        @Test
        fun `burning 1000 calories earns Calorie burner`() {
            val me = newUser("badges-calories")
            addActivity(me.token, DateTime.now(), calories = 1000)

            val badges = jsonToObject<List<BadgeStatus>>(getBadges(me.token).body)
            assertTrue(badges.first { it.id == "CALORIES_1000" }.earned)

            deleteUser(me)
        }

        @Test
        fun `getting badges without a token returns 401`() {
            assertEquals(401, Unirest.get("$origin/api/badges").asString().status)
        }
    }

    private fun newUser(tag: String): AuthResponse =
        TestAuth.register(origin, "$tag@streaks.test", name = tag)

    private fun deleteUser(auth: AuthResponse) {
        Unirest.delete("$origin/api/users/${auth.user.id}")
            .header("Authorization", "Bearer ${auth.token}")
            .asString()
    }

    private fun addActivity(token: String, started: DateTime, calories: Int = 100): HttpResponse<String> =
        Unirest.post("$origin/api/activities")
            .header("Authorization", "Bearer $token")
            .body("""
                {
                   "id":0,
                   "description":"Walk",
                   "duration":30.0,
                   "calories":$calories,
                   "started":"$started",
                   "userId":0
                }
            """.trimIndent())
            .asString()

    private fun getStreak(token: String): HttpResponse<String> =
        Unirest.get("$origin/api/streaks")
            .header("Authorization", "Bearer $token")
            .asString()

    private fun getBadges(token: String): HttpResponse<String> =
        Unirest.get("$origin/api/badges")
            .header("Authorization", "Bearer $token")
            .asString()
}
