package ie.setu.utils

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.exceptions.JWTVerificationException
import java.util.Date

/**
 * Creates and reads JWT login tokens. A token holds the user's id and lasts 24 hours.
 *
 * @param secret the key tokens are signed with. Comes from the `JWT_SECRET` environment variable.
 * @property validForMillis how long a token lasts.
 */
class TokenService(
    secret: String = resolveSecret(),
    private val validForMillis: Long = ONE_DAY_MILLIS
) {

    private val algorithm = Algorithm.HMAC256(secret)
    private val verifier = JWT.require(algorithm).withIssuer(ISSUER).build()

    /** @return a signed token for the user with this [userId]. */
    fun createToken(userId: Int): String {
        val now = Date()
        return JWT.create()
            .withIssuer(ISSUER)
            .withSubject(userId.toString())
            .withIssuedAt(now)
            .withExpiresAt(Date(now.time + validForMillis))
            .sign(algorithm)
    }

    /** @return the user id in [token], or null if the token is invalid, tampered with or expired. */
    fun userIdFrom(token: String): Int? =
        try {
            verifier.verify(token).subject?.toIntOrNull()
        } catch (e: JWTVerificationException) {
            null
        }

    companion object {
        private const val ISSUER = "health-tracker"
        private const val DEV_SECRET = "dev-only-secret-change-me"
        private const val ONE_DAY_MILLIS = 24L * 60 * 60 * 1000

        /**
         * Picks the signing key: `JWT_SECRET` if it's set. Locally it falls back to a development key.
         *
         * @throws IllegalStateException if `JWT_SECRET` is missing when running against the live database.
         */
        fun resolveSecret(): String {
            val secret = System.getenv("JWT_SECRET")
            if (!secret.isNullOrBlank()) return secret
            check(System.getenv("POSTGRESQL_HOST") == null) {
                "JWT_SECRET must be set when running against the live database"
            }
            return DEV_SECRET
        }
    }
}
