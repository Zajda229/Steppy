package cz.utb.steppy.reminders

import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime

/** Notifications the user can turn on. Names are saved in settings, so they must not be renamed. */
enum class Reminder(val time: LocalTime) {
    /** Number of steps remaining to the goal. */
    Noon(LocalTime.of(12, 0)),

    /** Summary of the day. */
    Evening(LocalTime.of(20, 0));

    /** Always more than zero, at the exact time of the reminder it returns the next day. */
    fun delayFrom(now: ZonedDateTime): Duration {
        val today = now.with(time)
        val next = if (today > now) today else now.plusDays(1).with(time)
        return Duration.between(now, next)
    }

    /** Android may run the work late, for example when the phone was off. Old news is not shown. */
    fun isCurrent(now: LocalTime): Boolean = now >= time && now < time.plusHours(MAX_DELAY_HOURS)

    private companion object {
        const val MAX_DELAY_HOURS = 3L
    }
}
