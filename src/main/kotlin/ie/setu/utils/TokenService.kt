package ie.setu.utils

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.exceptions.JWTVerificationException
import java.util.Date

class TokenService(
    secret: String = System.getenv("JWT_SECRET") ?: "dev-only-secret-change-me",
    private val validForMillis: Long = 24 * 60 * 60 * 1000
) {

    private val algorithm = Algorithm.HMAC256(secret)
    private val verifier = JWT.require(algorithm).withIssuer(ISSUER).build()

    fun createToken(userId: Int): String {
        val now = Date()
        return JWT.create()
            .withIssuer(ISSUER)
            .withSubject(userId.toString())
            .withIssuedAt(now)
            .withExpiresAt(Date(now.time + validForMillis))
            .sign(algorithm)
    }

    fun userIdFrom(token: String): Int? =
        try {
            verifier.verify(token).subject?.toIntOrNull()
        } catch (e: JWTVerificationException) {
            null
        }

    companion object {
        private const val ISSUER = "health-tracker"
    }
}