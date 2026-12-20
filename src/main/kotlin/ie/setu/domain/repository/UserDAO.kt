package ie.setu.domain.repository

import ie.setu.domain.User
import ie.setu.domain.db.Users
import ie.setu.utils.mapToUser
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.lowerCase
import org.jetbrains.exposed.sql.update

/**
 * Manages the database transactions and returns the results of the transactions
 */
class UserDAO {

    /** @return every user. */
    fun getAll(): ArrayList<User> {
        val userList: ArrayList<User> = arrayListOf()
        transaction {
            Users.selectAll().map {
                userList.add(mapToUser(it)) }
        }
        return userList
    }

    /** @return the user with this [id], or null if there isn't one. */
    fun findById(id: Int): User?{
        return transaction {
            Users.selectAll().where { Users.id eq id }
                .map{mapToUser(it)}
                .firstOrNull()
        }
    }

    /**
     * Adds a [user] to the Users table.
     * @return the id of the user following the add.
     */
    fun save(user: User) : Int?{
        return transaction {
            Users.insert {
                it[name] = user.name
                it[email] = user.email
            } get Users.id
        }
    }

    /**
     * Adds a user with a hashed password, used when someone registers.
     * @return the id of the new user.
     */
    fun saveWithPassword(name: String, email: String, passwordHash: String): Int? {
        return transaction {
            Users.insert {
                it[Users.name] = name
                it[Users.email] = email
                it[Users.passwordHash] = passwordHash
            } get Users.id
        }
    }

    /** @return the user with this [email] (not case sensitive), or null if there isn't one. */
    fun findByEmail(email: String) :User?{
        return transaction {
            Users.selectAll().where { Users.email.lowerCase() eq email.lowercase() }
                .map{mapToUser(it)}
                .firstOrNull()
        }
    }

    /**
     * Finds the stored password hash for an email, used when someone logs in.
     * @return the hash, or null if there is no user or they have no password.
     */
    fun findPasswordHashByEmail(email: String): String? {
        return transaction {
            Users.selectAll().where { Users.email.lowerCase() eq email.lowercase() }
                .map { it[Users.passwordHash] }
                .firstOrNull()
        }
    }

    /**
     * Deletes the user with this [id], along with their activities and goals.
     *
     * @return the number of users deleted (0 if it doesn't exist).
     */
    fun delete(id: Int):Int{
        return transaction{
            Users.deleteWhere{ Users.id eq id }
        }
    }

    /**
     * Updates the name and email of the user with this [id].
     *
     * @return the number of users updated (0 if it doesn't exist).
     */
    fun update(id: Int, user: User): Int{
        return transaction {
            Users.update ({
                Users.id eq id}) {
                it[name] = user.name
                it[email] = user.email
            }
        }
    }
}
