package ie.setu.controllers

import ie.setu.domain.Activity
import ie.setu.domain.AuthResponse
import ie.setu.domain.db.Activities
import ie.setu.domain.db.Users
import ie.setu.helpers.ServerContainer
import ie.setu.helpers.TestAuth
import ie.setu.helpers.activities
import ie.setu.helpers.updatedCalories
import ie.setu.helpers.updatedDescription
import ie.setu.helpers.updatedDuration
import ie.setu.helpers.updatedStarted
import ie.setu.utils.jsonToObject
import kong.unirest.core.HttpResponse
import kong.unirest.core.Unirest
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ActivityControllerTest {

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
                SchemaUtils.create(Users, Activities)
            }
        }
    }

    @Nested
    inner class CreateActivities {

        @Test
        fun `adding an activity returns 201 and saves it to me`() {
            val me = newUser("create-own")

            val response = addActivity(me.token, 0)
            assertEquals(201, response.status)
            assertEquals(me.user.id, jsonToObject<Activity>(response.body).userId)

            deleteUser(me)
        }

        @Test
        fun `adding an activity for someone else still saves it to me`() {
            val me = newUser("create-me")
            val other = newUser("create-other")

            val response = addActivity(me.token, 0, userId = other.user.id)
            assertEquals(201, response.status)
            assertEquals(me.user.id, jsonToObject<Activity>(response.body).userId)

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `adding an activity with missing fields returns 400`() {
            val me = newUser("create-missing")

            val response = Unirest.post("$origin/api/activities")
                .header("Authorization", "Bearer ${me.token}")
                .body("{}")
                .asString()
            assertEquals(400, response.status)

            deleteUser(me)
        }
    }

    @Nested
    inner class ReadActivities {

        @Test
        fun `getting all activities only returns mine`() {
            val me = newUser("read-all-me")
            val other = newUser("read-all-other")
            addActivity(me.token, 0)
            addActivity(me.token, 1)
            addActivity(other.token, 2)

            val mine: Array<Activity> = jsonToObject(getAllActivities(me.token).body)
            assertEquals(2, mine.size)
            assertTrue(mine.all { it.userId == me.user.id })

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `getting my activities by user id returns 200`() {
            val me = newUser("read-by-user")
            addActivity(me.token, 0)
            addActivity(me.token, 1)
            addActivity(me.token, 2)

            val response = getActivitiesByUser(me.user.id, me.token)
            assertEquals(200, response.status)
            assertEquals(3, jsonToObject<Array<Activity>>(response.body).size)

            deleteUser(me)
        }

        @Test
        fun `getting my activities when I have none returns 200 and an empty list`() {
            val me = newUser("read-empty")

            val response = getActivitiesByUser(me.user.id, me.token)
            assertEquals(200, response.status)
            assertEquals(0, jsonToObject<Array<Activity>>(response.body).size)

            deleteUser(me)
        }

        @Test
        fun `getting another user's activities returns 403`() {
            val me = newUser("read-user-me")
            val other = newUser("read-user-other")

            assertEquals(403, getActivitiesByUser(other.user.id, me.token).status)

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `getting my activity by id returns 200`() {
            val me = newUser("read-one")
            val activity: Activity = jsonToObject(addActivity(me.token, 0).body)

            assertEquals(200, getActivity(activity.id, me.token).status)

            deleteUser(me)
        }

        @Test
        fun `getting another user's activity by id returns 403`() {
            val me = newUser("read-one-me")
            val other = newUser("read-one-other")
            val theirActivity: Activity = jsonToObject(addActivity(other.token, 0).body)

            assertEquals(403, getActivity(theirActivity.id, me.token).status)

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `getting an activity that does not exist returns 404`() {
            val me = newUser("read-missing")

            assertEquals(404, getActivity(-1, me.token).status)

            deleteUser(me)
        }

        @Test
        fun `getting an activity with a non-numeric id returns 400`() {
            val me = newUser("read-abc")

            val response = Unirest.get("$origin/api/activities/abc")
                .header("Authorization", "Bearer ${me.token}")
                .asString()
            assertEquals(400, response.status)

            deleteUser(me)
        }
    }

    @Nested
    inner class UpdateActivities {

        @Test
        fun `updating my activity returns 204 and saves it`() {
            val me = newUser("update-own")
            val activity: Activity = jsonToObject(addActivity(me.token, 0).body)

            assertEquals(204, updateActivity(activity.id, me.token).status)

            val updated: Activity = jsonToObject(getActivity(activity.id, me.token).body)
            assertEquals(updatedDescription, updated.description)
            assertEquals(updatedDuration, updated.duration, 0.1)
            assertEquals(updatedCalories, updated.calories)
            assertEquals(updatedStarted, updated.started)

            deleteUser(me)
        }

        @Test
        fun `updating another user's activity returns 403`() {
            val me = newUser("update-me")
            val other = newUser("update-other")
            val theirActivity: Activity = jsonToObject(addActivity(other.token, 0).body)

            assertEquals(403, updateActivity(theirActivity.id, me.token).status)

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `updating an activity that does not exist returns 404`() {
            val me = newUser("update-missing")

            assertEquals(404, updateActivity(-1, me.token).status)

            deleteUser(me)
        }
    }

    @Nested
    inner class DeleteActivities {

        @Test
        fun `deleting my activity returns 204`() {
            val me = newUser("delete-own")
            val activity: Activity = jsonToObject(addActivity(me.token, 0).body)

            assertEquals(204, deleteActivity(activity.id, me.token).status)
            assertEquals(404, getActivity(activity.id, me.token).status)

            deleteUser(me)
        }

        @Test
        fun `deleting another user's activity returns 403`() {
            val me = newUser("delete-me")
            val other = newUser("delete-other")
            val theirActivity: Activity = jsonToObject(addActivity(other.token, 0).body)

            assertEquals(403, deleteActivity(theirActivity.id, me.token).status)

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `deleting an activity that does not exist returns 404`() {
            val me = newUser("delete-missing")

            assertEquals(404, deleteActivity(-1, me.token).status)

            deleteUser(me)
        }

        @Test
        fun `deleting all my activities returns 204`() {
            val me = newUser("delete-all")
            addActivity(me.token, 0)
            addActivity(me.token, 1)

            assertEquals(204, deleteActivitiesByUser(me.user.id, me.token).status)
            assertEquals(0, jsonToObject<Array<Activity>>(getAllActivities(me.token).body).size)

            deleteUser(me)
        }

        @Test
        fun `deleting another user's activities returns 403`() {
            val me = newUser("delete-all-me")
            val other = newUser("delete-all-other")
            addActivity(other.token, 0)

            assertEquals(403, deleteActivitiesByUser(other.user.id, me.token).status)

            deleteUser(me)
            deleteUser(other)
        }
    }

    private fun newUser(tag: String): AuthResponse =
        TestAuth.register(origin, "$tag@activities.test", name = tag)

    private fun deleteUser(auth: AuthResponse) {
        Unirest.delete("$origin/api/users/${auth.user.id}")
            .header("Authorization", "Bearer ${auth.token}")
            .asString()
    }

    private fun addActivity(token: String, fixture: Int, userId: Int = 0): HttpResponse<String> {
        val activity = activities[fixture]
        return Unirest.post("$origin/api/activities")
            .header("Authorization", "Bearer $token")
            .body("""
                {
                   "id":0,
                   "description":"${activity.description}",
                   "duration":${activity.duration},
                   "calories":${activity.calories},
                   "started":"${activity.started}",
                   "userId":$userId
                }
            """.trimIndent())
            .asString()
    }

    private fun updateActivity(id: Int, token: String): HttpResponse<String> =
        Unirest.patch("$origin/api/activities/$id")
            .header("Authorization", "Bearer $token")
            .body("""
                {
                  "id":$id,
                  "description":"$updatedDescription",
                  "duration":$updatedDuration,
                  "calories":$updatedCalories,
                  "started":"$updatedStarted",
                  "userId":0
                }
            """.trimIndent())
            .asString()

    private fun getAllActivities(token: String): HttpResponse<String> =
        Unirest.get("$origin/api/activities")
            .header("Authorization", "Bearer $token")
            .asString()

    private fun getActivitiesByUser(userId: Int, token: String): HttpResponse<String> =
        Unirest.get("$origin/api/users/$userId/activities")
            .header("Authorization", "Bearer $token")
            .asString()

    private fun getActivity(id: Int, token: String): HttpResponse<String> =
        Unirest.get("$origin/api/activities/$id")
            .header("Authorization", "Bearer $token")
            .asString()

    private fun deleteActivity(id: Int, token: String): HttpResponse<String> =
        Unirest.delete("$origin/api/activities/$id")
            .header("Authorization", "Bearer $token")
            .asString()

    private fun deleteActivitiesByUser(userId: Int, token: String): HttpResponse<String> =
        Unirest.delete("$origin/api/users/$userId/activities")
            .header("Authorization", "Bearer $token")
            .asString()
}
