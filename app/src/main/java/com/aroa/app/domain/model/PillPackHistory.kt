package com.aroa.app.domain.model

import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

internal const val PILL_PACK_DAYS = 28

internal data class PillPackHistory(
    val anchor: LocalDate?,
    val anchorDay: Int,
    val takenDates: Set<LocalDate>
) {
    fun packDay(date: LocalDate): Int {
        val start = anchorDay.coerceIn(1, PILL_PACK_DAYS) - 1
        val elapsed = anchor?.let { ChronoUnit.DAYS.between(it, date) } ?: 0L
        return Math.floorMod(start.toLong() + elapsed, PILL_PACK_DAYS.toLong()).toInt() + 1
    }

    fun isTakenOn(date: LocalDate): Boolean = date in takenDates

    fun record(date: LocalDate, taken: Boolean): PillPackHistory {
        val dated = if (anchor == null) copy(anchor = date, anchorDay = packDay(date)) else this
        return dated.copy(takenDates = if (taken) dated.takenDates + date else dated.takenDates - date)
    }

    fun adjustPackDay(date: LocalDate, day: Int): PillPackHistory =
        copy(anchor = date, anchorDay = day.coerceIn(1, PILL_PACK_DAYS))

    fun encodedDoses(): String = takenDates.sorted().joinToString(",")

    companion object {
        fun fromStored(anchor: String?, day: Int?, doses: String?): PillPackHistory = PillPackHistory(
            anchor = anchor.asPillDate(),
            anchorDay = day ?: 1,
            takenDates = doses.orEmpty().split(',').mapNotNull { it.asPillDate() }.toSet()
        )
    }
}

private fun String?.asPillDate(): LocalDate? = try {
    if (this.isNullOrBlank()) null else LocalDate.parse(this)
} catch (_: DateTimeParseException) {
    null
}

internal fun observeLocalPillDates(clock: Clock? = null): Flow<LocalDate> = flow {
    while (true) {
        val todayClock = clock ?: Clock.systemDefaultZone()
        val now = ZonedDateTime.now(todayClock)
        val date = now.toLocalDate()
        emit(date)
        val next = date.plusDays(1).atStartOfDay(now.zone)
        val millis = Duration.between(now.toInstant(), next.toInstant()).toMillis()
        // A periodic clock check also handles system time and time zone changes.
        delay(millis.coerceIn(1, 60_000))
    }
}.distinctUntilChanged()
