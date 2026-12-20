package ie.setu.domain

/**
 * A HealthTracker user. The password hash is never part of this class, so it can't be sent back by the API.
 *
 * @property id the user's id.
 * @property name the user's name.
 * @property email the user's email.
 */
data class User (var id: Int,
                 var name:String,
                 var email:String)
