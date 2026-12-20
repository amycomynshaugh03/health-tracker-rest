package ie.setu.domain.db

import org.jetbrains.exposed.sql.Table

/** The `users` table. The password hash is nullable because users created before login was added have no password. */
object Users : Table("users") {
    val id = integer("id").autoIncrement()
    val name = varchar("name", 100)
    val email = varchar("email", 255)
    val passwordHash = varchar("password_hash", 60).nullable()

    override val primaryKey = PrimaryKey(id, name = "PK_Users_ID")
}
