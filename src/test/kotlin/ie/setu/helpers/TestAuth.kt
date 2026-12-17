package ie.setu.helpers

import ie.setu.domain.AuthResponse
import ie.setu.utils.jsonToObject
import kong.unirest.core.Unirest

object TestAuth {

    fun register(
        origin: String,
        email: String,
        name: String = "Test Runner",
        password: String = "password123"
    ): AuthResponse {
        val registered = Unirest.post("$origin/api/auth/register")
            .body("""{"name":"$name","email":"$email","password":"$password"}""")
            .asString()
        if (registered.status == 201) {
            return jsonToObject(registered.body)
        }
        val loggedIn = Unirest.post("$origin/api/auth/login")
            .body("""{"email":"$email","password":"$password"}""")
            .asString()
        return jsonToObject(loggedIn.body)
    }
}
