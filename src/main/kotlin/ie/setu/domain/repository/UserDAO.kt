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

    fun getAll(): ArrayList<User> {
        val userList: ArrayList<User> = arrayListOf()
        transaction {
            Users.selectAll().map {
                userList.add(mapToUser(it)) }
        }
        return userList
    }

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

    fun delete(id: Int):Int{
        return transaction{
            Users.deleteWhere{ Users.id eq id }
        }
    }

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
