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

class StreakController(
    private val activityDAO: ActivityDAO = ActivityDAO(),
    private val streakCalculator: StreakCalculator = StreakCalculator(),
    private val badgeCalculator: BadgeCalculator = BadgeCalculator(streakCalculator)
) {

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
