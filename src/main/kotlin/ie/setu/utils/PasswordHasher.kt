package ie.setu.utils

import org.mindrot.jbcrypt.BCrypt

interface PasswordHasher {
    fun hash(password: String): String
    fun matches(password: String, hash: String): Boolean
}

class BCryptPasswordHasher : PasswordHasher {

    override fun hash(password: String): String =
        BCrypt.hashpw(password, BCrypt.gensalt())

    override fun matches(password: String, hash: String): Boolean =
        try {
            BCrypt.checkpw(password, hash)
        } catch (e: IllegalArgumentException) {
            false
        }
}
