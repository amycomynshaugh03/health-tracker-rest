package ie.setu.controllers

import ie.setu.domain.db.Activities
import ie.setu.domain.db.Users
import ie.setu.helpers.ServerContainer
import ie.setu.helpers.TestAuth
import kong.unirest.core.Unirest
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AuthGuardTest {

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

    @Test
    fun `a protected route without a token returns 401`() {
        assertEquals(401, Unirest.get("$origin/api/activities").asString().status)
    }

    @Test
    fun `a protected route with an invalid token returns 401`() {
        val response = Unirest.get("$origin/api/activities")
            .header("Authorization", "Bearer not-a-real-token")
            .asString()
        assertEquals(401, response.status)
    }

    @Test
    fun `a 401 response explains that you need to log in`() {
        val response = Unirest.get("$origin/api/activities").asString()
        assertTrue(response.body.contains("Not logged in"))
    }

    @Test
    fun `a protected route with a valid token is allowed`() {
        val token = TestAuth.register(origin, "guard-ok@test.com").token
        val response = Unirest.get("$origin/api/activities")
            .header("Authorization", "Bearer $token")
            .asString()
        assertEquals(200, response.status)
    }

    @Test
    fun `register and login do not need a token`() {
        val response = Unirest.post("$origin/api/auth/register").body("{}").asString()
        assertEquals(400, response.status)
    }
}
