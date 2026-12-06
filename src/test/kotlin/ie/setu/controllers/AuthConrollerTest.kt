package ie.setu.controllers

import ie.setu.domain.AuthResponse
import ie.setu.domain.User
import ie.setu.domain.db.Users
import ie.setu.helpers.ServerContainer
import ie.setu.utils.jsonToObject
import kong.unirest.core.HttpResponse
import kong.unirest.core.Unirest
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AuthControllerTest {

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
                SchemaUtils.create(Users)
            }
        }
    }

    @Nested
    inner class Register {

        @Test
        fun `registering with valid details returns 201 with a token and no password`() {
            val response = register("Amy", "register-ok@test.com", "password123")
            assertEquals(201, response.status)

            val auth: AuthResponse = jsonToObject(response.body)
            assertTrue(auth.token.isNotBlank())
            assertEquals("register-ok@test.com", auth.user.email)
            assertFalse(response.body.contains("password"))

            deleteUser(auth.user.id)
        }

        @Test
        fun `registering with an email that already exists returns 409`() {
            val first = register("Amy", "register-dup@test.com", "password123")
            val auth: AuthResponse = jsonToObject(first.body)

            val second = register("Amy Again", "register-dup@test.com", "password123")
            assertEquals(409, second.status)

            deleteUser(auth.user.id)
        }

        @Test
        fun `registering the same email with different casing returns 409`() {
            val auth: AuthResponse = jsonToObject(register("Amy", "register-case@test.com", "password123").body)

            assertEquals(409, register("Amy", "Register-Case@Test.com", "password123").status)

            deleteUser(auth.user.id)
        }

        @Test
        fun `registering with a short password returns 400`() {
            assertEquals(400, register("Amy", "register-short@test.com", "short").status)
        }

        @Test
        fun `registering with an invalid email returns 400`() {
            assertEquals(400, register("Amy", "not-an-email", "password123").status)
        }

        @Test
        fun `registering with missing fields returns 400`() {
            val response = Unirest.post("$origin/api/auth/register").body("{}").asString()
            assertEquals(400, response.status)
        }
    }

    @Nested
    inner class Login {

        @Test
        fun `logging in with the correct password returns 200 with a token`() {
            val auth: AuthResponse = jsonToObject(register("Amy", "login-ok@test.com", "password123").body)

            val response = login("login-ok@test.com", "password123")
            assertEquals(200, response.status)
            assertTrue(jsonToObject<AuthResponse>(response.body).token.isNotBlank())

            deleteUser(auth.user.id)
        }

        @Test
        fun `logging in with different email casing still works`() {
            val auth: AuthResponse = jsonToObject(register("Amy", "Login-Case@Test.com", "password123").body)

            assertEquals(200, login("login-case@test.com", "password123").status)

            deleteUser(auth.user.id)
        }

        @Test
        fun `logging in with the wrong password returns 401`() {
            val auth: AuthResponse = jsonToObject(register("Amy", "login-wrong@test.com", "password123").body)

            assertEquals(401, login("login-wrong@test.com", "wrongpassword").status)

            deleteUser(auth.user.id)
        }

        @Test
        fun `logging in with an unknown email returns 401`() {
            assertEquals(401, login("nobody-here@test.com", "password123").status)
        }

        @Test
        fun `logging in as a user with no password returns 401`() {
            val created = Unirest.post("$origin/api/users")
                .body("""{"id":0, "name":"No Password", "email":"login-nopass@test.com"}""")
                .asString()
            val user: User = jsonToObject(created.body)

            assertEquals(401, login("login-nopass@test.com", "password123").status)

            deleteUser(user.id)
        }
    }

    @Nested
    inner class Me {

        @Test
        fun `me with a valid token returns the logged in user`() {
            val auth: AuthResponse = jsonToObject(register("Amy", "me-ok@test.com", "password123").body)

            val response = Unirest.get("$origin/api/auth/me")
                .header("Authorization", "Bearer ${auth.token}")
                .asString()
            assertEquals(200, response.status)
            assertEquals("me-ok@test.com", jsonToObject<User>(response.body).email)

            deleteUser(auth.user.id)
        }

        @Test
        fun `me without a token returns 401`() {
            assertEquals(401, Unirest.get("$origin/api/auth/me").asString().status)
        }

        @Test
        fun `me with an invalid token returns 401`() {
            val response = Unirest.get("$origin/api/auth/me")
                .header("Authorization", "Bearer not-a-real-token")
                .asString()
            assertEquals(401, response.status)
        }
    }

    @Nested
    inner class Logout {

        @Test
        fun `logging out returns 204`() {
            assertEquals(204, Unirest.post("$origin/api/auth/logout").asString().status)
        }
    }

    private fun register(name: String, email: String, password: String): HttpResponse<String> =
        Unirest.post("$origin/api/auth/register")
            .body("""{"name":"$name","email":"$email","password":"$password"}""")
            .asString()

    private fun login(email: String, password: String): HttpResponse<String> =
        Unirest.post("$origin/api/auth/login")
            .body("""{"email":"$email","password":"$password"}""")
            .asString()

    private fun deleteUser(id: Int) {
        Unirest.delete("$origin/api/users/$id").asString()
    }
}