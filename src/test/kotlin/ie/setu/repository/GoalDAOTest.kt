package ie.setu.repository

import ie.setu.domain.Goal
import ie.setu.domain.GoalMeasure
import ie.setu.domain.db.Goals
import ie.setu.domain.repository.GoalDAO
import ie.setu.helpers.populateUserTable
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.joda.time.DateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class GoalDAOTest {

    companion object {
        @BeforeAll
        @JvmStatic
        internal fun setupInMemoryDatabaseConnection() {
            Database.connect("jdbc:h2:mem:test", driver = "org.h2.Driver", user = "root", password = "")
        }
    }

    private val goal1 = Goal(
        id = 1, title = "Run 300 minutes", measure = GoalMeasure.DURATION, target = 300.0,
        startDate = DateTime.parse("2026-12-01"), endDate = DateTime.parse("2026-12-31"), userId = 1
    )
    private val goal2 = Goal(
        id = 2, title = "Burn 2000 calories", measure = GoalMeasure.CALORIES, target = 2000.0,
        startDate = DateTime.parse("2026-12-01"), endDate = DateTime.parse("2026-12-14"), userId = 1
    )
    private val goal3 = Goal(
        id = 3, title = "10 workouts", measure = GoalMeasure.COUNT, target = 10.0,
        startDate = DateTime.parse("2026-11-01"), endDate = DateTime.parse("2026-11-30"), userId = 2
    )

    private fun populateGoalTable(): GoalDAO {
        SchemaUtils.create(Goals)
        val goalDAO = GoalDAO()
        goalDAO.save(goal1)
        goalDAO.save(goal2)
        goalDAO.save(goal3)
        return goalDAO
    }

    @Nested
    inner class CreateGoals {

        @Test
        fun `multiple goals added to the table can be retrieved`() {
            transaction {
                populateUserTable()
                val goalDAO = populateGoalTable()
                assertEquals(goal1.title, goalDAO.findById(goal1.id)?.title)
                assertEquals(goal2.measure, goalDAO.findById(goal2.id)?.measure)
                assertEquals(goal3.target, goalDAO.findById(goal3.id)?.target)
            }
        }

        @Test
        fun `saved goal keeps its start and end dates`() {
            transaction {
                populateUserTable()
                val goalDAO = populateGoalTable()
                val found = goalDAO.findById(goal1.id)!!
                assertEquals(goal1.startDate.toLocalDate(), found.startDate.toLocalDate())
                assertEquals(goal1.endDate.toLocalDate(), found.endDate.toLocalDate())
            }
        }
    }

    @Nested
    inner class ReadGoals {

        @Test
        fun `getting goals by user id returns only that user's goals`() {
            transaction {
                populateUserTable()
                val goalDAO = populateGoalTable()
                val goals = goalDAO.findByUserId(1)
                assertEquals(2, goals.size)
                assertEquals(setOf(goal1.title, goal2.title), goals.map { it.title }.toSet())
            }
        }

        @Test
        fun `goals for a user are sorted by end date`() {
            transaction {
                populateUserTable()
                val goalDAO = populateGoalTable()
                assertEquals(listOf(goal2.title, goal1.title), goalDAO.findByUserId(1).map { it.title })
            }
        }

        @Test
        fun `getting goals for a user with none returns an empty list`() {
            transaction {
                populateUserTable()
                val goalDAO = populateGoalTable()
                assertEquals(0, goalDAO.findByUserId(3).size)
            }
        }

        @Test
        fun `getting a goal that does not exist returns null`() {
            transaction {
                populateUserTable()
                val goalDAO = populateGoalTable()
                assertNull(goalDAO.findById(99))
            }
        }
    }

    @Nested
    inner class UpdateGoals {

        @Test
        fun `updating an existing goal changes it`() {
            transaction {
                populateUserTable()
                val goalDAO = populateGoalTable()
                val changed = goal1.copy(title = "Run 400 minutes", target = 400.0)
                assertEquals(1, goalDAO.update(goal1.id, changed))
                assertEquals("Run 400 minutes", goalDAO.findById(goal1.id)?.title)
                assertEquals(400.0, goalDAO.findById(goal1.id)?.target)
            }
        }

        @Test
        fun `updating a goal that does not exist changes nothing`() {
            transaction {
                populateUserTable()
                val goalDAO = populateGoalTable()
                assertEquals(0, goalDAO.update(99, goal1))
            }
        }
    }

    @Nested
    inner class DeleteGoals {

        @Test
        fun `deleting an existing goal removes it`() {
            transaction {
                populateUserTable()
                val goalDAO = populateGoalTable()
                assertEquals(1, goalDAO.delete(goal2.id))
                assertNull(goalDAO.findById(goal2.id))
                assertEquals(1, goalDAO.findByUserId(1).size)
            }
        }

        @Test
        fun `deleting a goal that does not exist removes nothing`() {
            transaction {
                populateUserTable()
                val goalDAO = populateGoalTable()
                assertEquals(0, goalDAO.delete(99))
                assertEquals(2, goalDAO.findByUserId(1).size)
            }
        }

        @Test
        fun `deleting a user also deletes their goals`() {
            transaction {
                val userDAO = populateUserTable()
                val goalDAO = populateGoalTable()
                userDAO.delete(1)
                assertEquals(0, goalDAO.findByUserId(1).size)
            }
        }
    }
}
