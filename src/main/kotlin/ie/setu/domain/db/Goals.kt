package ie.setu.domain.db

import ie.setu.domain.GoalMeasure
import ie.setu.domain.MAX_GOAL_TITLE_LENGTH
import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.jodatime.date

/** The `goals` table. Deleting a user deletes their goals too. */
object Goals : Table("goals") {
    val id = integer("id").autoIncrement()
    val title = varchar("title", MAX_GOAL_TITLE_LENGTH)
    val measure = enumerationByName("measure", 20, GoalMeasure::class)
    val target = double("target")
    val startDate = date("start_date")
    val endDate = date("end_date")
    val userId = integer("user_id").references(Users.id, onDelete = ReferenceOption.CASCADE)

    override val primaryKey = PrimaryKey(Goals.id, name = "PK_Goals_ID")
}
