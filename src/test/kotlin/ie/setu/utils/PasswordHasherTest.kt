package ie.setu.utils

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PasswordHasherTest {

    private val hasher = BCryptPasswordHasher()

    @Test
    fun `hashed password is not the plain text password`() {
        assertNotEquals("secret123", hasher.hash("secret123"))
    }

    @Test
    fun `correct password matches its hash`() {
        val hash = hasher.hash("secret123")
        assertTrue(hasher.matches("secret123", hash))
    }

    @Test
    fun `wrong password does not match the hash`() {
        val hash = hasher.hash("secret123")
        assertFalse(hasher.matches("wrongpass", hash))
    }

    @Test
    fun `hashing the same password twice gives different hashes`() {
        assertNotEquals(hasher.hash("secret123"), hasher.hash("secret123"))
    }

    @Test
    fun `an invalid stored hash never matches`() {
        assertFalse(hasher.matches("secret123", "not-a-real-hash"))
    }
}
