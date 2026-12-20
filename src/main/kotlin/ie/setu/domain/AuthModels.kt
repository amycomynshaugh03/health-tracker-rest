package ie.setu.domain

/**
 * The body of a register request.
 *
 * @property name the user's name.
 * @property email the user's email (not case sensitive).
 * @property password at least 8 characters.
 */
data class RegisterRequest(
    val name: String = "",
    val email: String = "",
    val password: String = ""
)

/**
 * The body of a login request.
 *
 * @property email the user's email (not case sensitive).
 * @property password the user's password.
 */
data class LoginRequest(
    val email: String = "",
    val password: String = ""
)

/**
 * What register and login send back.
 *
 * @property token the JWT to send as `Authorization: Bearer <token>` on later requests.
 * @property user the logged-in user.
 */
data class AuthResponse(
    val token: String,
    val user: User
)
