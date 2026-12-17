package ie.setu.repository

import ie.setu.domain.User
import ie.setu.domain.db.Users
import ie.setu.domain.repository.UserDAO
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test

class UserDAOPasswordTest {

    companion object {
        @BeforeAll
        @JvmStatic
        internal fun setupInMemoryDatabaseConnection() {
            Database.connect("jdbc:h2:mem:password-test", driver = "org.h2.Driver", user = "root", password = "")
        }
    }

    @Test
    fun `saving a user with a password stores the hash`() {
        transaction {
            SchemaUtils.create(Users)
            val userDAO = UserDAO()

            val id = userDAO.saveWithPassword("Amy", "amy@test.com", "hashed-value")

            assertNotNull(id)
            assertEquals("hashed-value", userDAO.findPasswordHashByEmail("amy@test.com"))
        }
    }

    @Test
    fun `a user saved with a password can be found like any other user`() {
        transaction {
            SchemaUtils.create(Users)
            val userDAO = UserDAO()

            val id = userDAO.saveWithPassword("Amy", "amy@test.com", "hashed-value")!!

            assertEquals(User(id = id, name = "Amy", email = "amy@test.com"), userDAO.findById(id))
        }
    }

    @Test
    fun `finding a password hash for an unknown email returns null`() {
        transaction {
            SchemaUtils.create(Users)
            assertNull(UserDAO().findPasswordHashByEmail("nobody@test.com"))
        }
    }

    @Test
    fun `a user saved without a password has no hash`() {
        transaction {
            SchemaUtils.create(Users)
            val userDAO = UserDAO()

            userDAO.save(User(id = 0, name = "Old User", email = "old@test.com"))

            assertNull(userDAO.findPasswordHashByEmail("old@test.com"))
        }
    }
}
