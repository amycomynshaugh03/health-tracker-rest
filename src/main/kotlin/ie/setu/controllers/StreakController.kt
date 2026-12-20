package ie.setu.controllers

import ie.setu.domain.Badge
import ie.setu.domain.BadgeStatus
import ie.setu.domain.StreakSummary
import ie.setu.domain.repository.ActivityDAO
import ie.setu.services.BadgeCalculator
import ie.setu.services.StreakCalculator
import ie.setu.utils.currentUserId
import io.javalin.http.Context
import io.javalin.http.HttpStatus

/**
 * Handles the Streaks & Achievements endpoints (`/api/streaks` and `/api/badges`).
 *
 * Streaks and badges are worked out fresh from the logged-in user's activities on every request,
 * so they never need storing and are always up to date.
 *
 * @property activityDAO reads the logged-in user's activities.
 * @property streakCalculator works out current and best streaks.
 * @property badgeCalculator works out which badges are earned and when.
 */
class StreakController(
    private val activityDAO: ActivityDAO = ActivityDAO(),
    private val streakCalculator: StreakCalculator = StreakCalculator(),
    private val badgeCalculator: BadgeCalculator = BadgeCalculator(streakCalculator)
) {

    /**
     * Returns the logged-in user's current streak, best streak and whether they've been active today
     * (`GET /api/streaks`).
     */
    fun getMyStreak(ctx: Context) {
        val activities = activityDAO.findByUserId(ctx.currentUserId())
        val summary = StreakSummary(
            current = streakCalculator.currentStreak(activities),
            best = streakCalculator.bestStreak(activities),
            activeToday = streakCalculator.isActiveToday(activities)
        )
        ctx.status(HttpStatus.OK)
        ctx.json(summary)
    }

    /**
     * Returns all badges, with whether the logged-in user has earned each one and the date they earned it
     * (`GET /api/badges`).
     */
    fun getMyBadges(ctx: Context) {
        val activities = activityDAO.findByUserId(ctx.currentUserId())
        val earned = badgeCalculator.earnedBadges(activities).associateBy { it.badge }
        val badges = Badge.entries.map { badge ->
            val earnedBadge = earned[badge]
            BadgeStatus(
                id = badge.name,
                title = badge.title,
                description = badge.description,
                earned = earnedBadge != null,
                earnedOn = earnedBadge?.earnedOn?.toString()
            )
        }
        ctx.status(HttpStatus.OK)
        ctx.json(badges)
    }
}
