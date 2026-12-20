package ie.setu.utils

import org.mindrot.jbcrypt.BCrypt

/** Hashes and checks passwords. An interface so it can be swapped out or mocked in tests. */
interface PasswordHasher {
    /** @return a salted hash of [password]. Hashing the same password twice gives different hashes. */
    fun hash(password: String): String
    /** @return true if [password] matches [hash]. */
    fun matches(password: String, hash: String): Boolean
}

/** A [PasswordHasher] that uses BCrypt. */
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
