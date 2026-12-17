package ie.setu.controllers

import ie.setu.domain.AuthResponse
import ie.setu.domain.User
import ie.setu.domain.db.Activities
import ie.setu.domain.db.Users
import ie.setu.helpers.ServerContainer
import ie.setu.helpers.TestAuth
import ie.setu.utils.jsonToObject
import kong.unirest.core.HttpResponse
import kong.unirest.core.Unirest
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UserControllerTest {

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
    inner class ReadUsers {

        @Test
        fun `getting my own details returns 200`() {
            val me = newUser("read-own")

            val response = getUser(me.user.id, me.token)
            assertEquals(200, response.status)
            assertEquals(me.user.email, jsonToObject<User>(response.body).email)

            deleteUser(me)
        }

        @Test
        fun `getting another user's details returns 403`() {
            val me = newUser("read-me")
            val other = newUser("read-other")

            assertEquals(403, getUser(other.user.id, me.token).status)

            deleteUser(me)
            deleteUser(other)
        }

        @Test
        fun `getting a user with a non-numeric id returns 400`() {
            val me = newUser("read-abc")

            val response = Unirest.get("$origin/api/users/abc")
                .header("Authorization", "Bearer ${me.token}")
                .asString()
            assertEquals(400, response.status)

            deleteUser(me)
        }
    }

    @Nested
    inner class UpdateUsers {

        @Test
        fun `updating my own details returns 204 and saves them`() {
            val me = newUser("update-own")

            assertEquals(204, updateUser(me.user.id, "New Name", "update-own-new@users.test", me.token).status)

            val updated: User = jsonToObject(getUser(me.user.id, me.token).body)
            assertEquals("New Name", updated.name)
            assertEquals("update-own-new@users.test", updated.email)

            deleteUser(me)
        }

        @Test
        fun `updating another user's details returns 403`() {
            val me = newUser("update-me")
            val other = newUser("update-other")

            assertEquals(403, updateUser(other.user.id, "Hacked", "hacked@users.test", me.token).status)

            deleteUser(me)
            deleteUser(other)
        }
    }

    @Nested
    inner class DeleteUsers {

        @Test
        fun `deleting my own account returns 204`() {
            val me = newUser("delete-own")

            assertEquals(204, deleteUser(me).status)
            assertEquals(404, getUser(me.user.id, me.token).status)
        }

        @Test
        fun `deleting another user's account returns 403`() {
            val me = newUser("delete-me")
            val other = newUser("delete-other")

            val response = Unirest.delete("$origin/api/users/${other.user.id}")
                .header("Authorization", "Bearer ${me.token}")
                .asString()
            assertEquals(403, response.status)

            deleteUser(me)
            deleteUser(other)
        }
    }

    @Nested
    inner class RemovedEndpoints {

        @Test
        fun `listing all users is no longer available`() {
            val me = newUser("removed-list")

            val response = Unirest.get("$origin/api/users")
                .header("Authorization", "Bearer ${me.token}")
                .asString()
            assertEquals(404, response.status)

            deleteUser(me)
        }

        @Test
        fun `searching users by email is no longer available`() {
            val me = newUser("removed-search")

            val response = Unirest.get("$origin/api/users/email/${me.user.email}")
                .header("Authorization", "Bearer ${me.token}")
                .asString()
            assertEquals(404, response.status)

            deleteUser(me)
        }
    }

    private fun newUser(tag: String): AuthResponse =
        TestAuth.register(origin, "$tag@users.test", name = tag)

    private fun getUser(id: Int, token: String): HttpResponse<String> =
        Unirest.get("$origin/api/users/$id")
            .header("Authorization", "Bearer $token")
            .asString()

    private fun updateUser(id: Int, name: String, email: String, token: String): HttpResponse<String> =
        Unirest.patch("$origin/api/users/$id")
            .header("Authorization", "Bearer $token")
            .body("""{"id":$id,"name":"$name","email":"$email"}""")
            .asString()

    private fun deleteUser(auth: AuthResponse): HttpResponse<String> =
        Unirest.delete("$origin/api/users/${auth.user.id}")
            .header("Authorization", "Bearer ${auth.token}")
            .asString()
}
