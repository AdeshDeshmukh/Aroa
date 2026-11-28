package com.aroa.app.domain.model

import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

internal fun observeLocalDates(clock: Clock? = null): Flow<LocalDate> = flow {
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
