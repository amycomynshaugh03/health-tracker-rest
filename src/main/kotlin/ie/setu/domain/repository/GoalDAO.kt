package ie.setu.domain.repository

import ie.setu.domain.Goal
import ie.setu.domain.db.Goals
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.transaction

/** Reads and writes goals in the database. */
class GoalDAO {

    /** @return the goal with this [id], or null if there isn't one. */
    fun findById(id: Int): Goal? {
        return transaction {
            Goals
                .selectAll().where { Goals.id eq id }
                .map { toGoal(it) }
                .firstOrNull()
        }
    }

    /** @return all of a user's goals, sorted by end date. */
    fun findByUserId(userId: Int): List<Goal> {
        return transaction {
            Goals
                .selectAll().where { Goals.userId eq userId }
                .orderBy(Goals.endDate)
                .map { toGoal(it) }
        }
    }

    /**
     * Saves a new [goal].
     *
     * @return the new goal's id.
     */
    fun save(goal: Goal): Int {
        return transaction {
            Goals.insert {
                it[title] = goal.title
                it[measure] = goal.measure
                it[target] = goal.target
                it[startDate] = goal.startDate
                it[endDate] = goal.endDate
                it[userId] = goal.userId
            } get Goals.id
        }
    }

    /**
     * Updates the goal with this [id]. The owner is never changed.
     *
     * @return the number of goals updated (0 if it doesn't exist).
     */
    fun update(id: Int, goal: Goal): Int {
        return transaction {
            Goals.update({ Goals.id eq id }) {
                it[title] = goal.title
                it[measure] = goal.measure
                it[target] = goal.target
                it[startDate] = goal.startDate
                it[endDate] = goal.endDate
            }
        }
    }

    /**
     * Deletes the goal with this [id].
     *
     * @return the number of goals deleted (0 if it doesn't exist).
     */
    fun delete(id: Int): Int {
        return transaction {
            Goals.deleteWhere { Goals.id eq id }
        }
    }

    private fun toGoal(row: ResultRow) = Goal(
        id = row[Goals.id],
        title = row[Goals.title],
        measure = row[Goals.measure],
        target = row[Goals.target],
        startDate = row[Goals.startDate],
        endDate = row[Goals.endDate],
        userId = row[Goals.userId]
    )
}
