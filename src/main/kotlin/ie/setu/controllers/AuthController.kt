package ie.setu.controllers

import ie.setu.domain.AuthResponse
import ie.setu.domain.LoginRequest
import ie.setu.domain.RegisterRequest
import ie.setu.domain.repository.UserDAO
import ie.setu.utils.BCryptPasswordHasher
import ie.setu.utils.PasswordHasher
import ie.setu.utils.TokenService
import ie.setu.utils.jsonToObject
import io.javalin.http.Context
import io.javalin.http.HttpStatus

class AuthController(
    private val userDao: UserDAO = UserDAO(),
    private val passwordHasher: PasswordHasher = BCryptPasswordHasher(),
    private val tokenService: TokenService = TokenService()
) {

    fun register(ctx: Context) {
        val request: RegisterRequest = jsonToObject(ctx.body())

        val error = validate(request)
        if (error != null) {
            ctx.status(HttpStatus.BAD_REQUEST)
            ctx.json(mapOf("error" to error))
            return
        }

        val email = request.email.trim().lowercase()
        if (userDao.findByEmail(email) != null) {
            ctx.status(HttpStatus.CONFLICT)
            ctx.json(mapOf("error" to "Email is already registered"))
            return
        }

        val userId = userDao.saveWithPassword(request.name.trim(), email, passwordHasher.hash(request.password))
        val user = userId?.let { userDao.findById(it) }
        if (user == null) {
            ctx.status(HttpStatus.INTERNAL_SERVER_ERROR)
            ctx.json(mapOf("error" to "Could not create user"))
            return
        }

        ctx.status(HttpStatus.CREATED)
        ctx.json(AuthResponse(tokenService.createToken(user.id), user))
    }

    fun login(ctx: Context) {
        val request: LoginRequest = jsonToObject(ctx.body())
        val email = request.email.trim().lowercase()

        val hash = userDao.findPasswordHashByEmail(email)
        val user = userDao.findByEmail(email)

        if (hash == null || user == null || !passwordHasher.matches(request.password, hash)) {
            ctx.status(HttpStatus.UNAUTHORIZED)
            ctx.json(mapOf("error" to "Invalid email or password"))
            return
        }

        ctx.status(HttpStatus.OK)
        ctx.json(AuthResponse(tokenService.createToken(user.id), user))
    }

    fun me(ctx: Context) {
        val token = ctx.header("Authorization")?.removePrefix("Bearer ")?.trim()
        val userId = token?.let { tokenService.userIdFrom(it) }
        val user = userId?.let { userDao.findById(it) }

        if (user == null) {
            ctx.status(HttpStatus.UNAUTHORIZED)
            ctx.json(mapOf("error" to "Not logged in"))
            return
        }

        ctx.status(HttpStatus.OK)
        ctx.json(user)
    }

    fun logout(ctx: Context) {
        ctx.status(HttpStatus.NO_CONTENT)
    }

    private fun validate(request: RegisterRequest): String? =
        when {
            request.name.isBlank() -> "Name is required"
            request.email.isBlank() -> "Email is required"
            !request.email.contains("@") -> "Email is not valid"
            request.password.length < 8 -> "Password must be at least 8 characters"
            else -> null
        }
}
