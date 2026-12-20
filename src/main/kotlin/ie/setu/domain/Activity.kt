package ie.setu.domain

import org.joda.time.DateTime

/**
 * An activity a user has logged, such as a run or a gym session.
 *
 * @property id the activity's id.
 * @property description what the activity was.
 * @property duration how long it lasted, in minutes.
 * @property calories calories burned.
 * @property started when it started.
 * @property userId the user it belongs to.
 */
data class Activity (var id: Int,
                     var description:String,
                     var duration: Double,
                     var calories: Int,
                     var started: DateTime,
                     var userId: Int)
