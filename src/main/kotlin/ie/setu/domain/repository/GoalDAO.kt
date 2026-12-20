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

class GoalDAO {

    fun findById(id: Int): Goal? {
        return transaction {
            Goals
                .selectAll().where { Goals.id eq id }
                .map { toGoal(it) }
                .firstOrNull()
        }
    }

    fun findByUserId(userId: Int): List<Goal> {
        return transaction {
            Goals
                .selectAll().where { Goals.userId eq userId }
                .orderBy(Goals.endDate)
                .map { toGoal(it) }
        }
    }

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