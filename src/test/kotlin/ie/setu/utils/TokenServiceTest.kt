package ie.setu.utils

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TokenServiceTest {

    private val tokenService = TokenService(secret = "test-secret")

    @Test
    fun `a valid token gives back the user id`() {
        val token = tokenService.createToken(42)
        assertEquals(42, tokenService.userIdFrom(token))
    }

    @Test
    fun `a tampered token is rejected`() {
        val token = tokenService.createToken(42)
        assertNull(tokenService.userIdFrom(token + "x"))
    }

    @Test
    fun `a token signed with a different secret is rejected`() {
        val otherService = TokenService(secret = "another-secret")
        val token = otherService.createToken(42)
        assertNull(tokenService.userIdFrom(token))
    }

    @Test
    fun `an expired token is rejected`() {
        val expiredService = TokenService(secret = "test-secret", validForMillis = -60_000)
        val token = expiredService.createToken(42)
        assertNull(tokenService.userIdFrom(token))
    }

    @Test
    fun `random text is rejected`() {
        assertNull(tokenService.userIdFrom("not-a-token"))
    }
}
