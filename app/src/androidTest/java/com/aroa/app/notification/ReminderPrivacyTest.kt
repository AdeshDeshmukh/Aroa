package com.aroa.app.notification

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aroa.app.MainActivity
import com.aroa.app.domain.model.enums.ReminderType
import com.aroa.app.domain.notification.NotificationPayloadBuilder
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReminderPrivacyTest {
    @Test
    fun privateSleepReminderShowsGenericTextAndNoLoggingActions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val openAroa = PendingIntent.getActivity(
            context,
            8_291,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        try {
            for ((discreet, appLock) in listOf(true to false, false to true)) {
                val payload = NotificationPayloadBuilder.buildPayload(
                    type = ReminderType.SLEEP_PHASE_REMINDER,
                    isDiscreet = discreet,
                    customTitle = "Personal note",
                    requireAppUnlock = appLock
                )
                val notification = buildReminderNotification(context, payload, openAroa)

                assertEquals("Aroa", notification.extras.getCharSequence(Notification.EXTRA_TITLE))
                assertEquals("You have a reminder", notification.extras.getCharSequence(Notification.EXTRA_TEXT))
                assertEquals(NotificationPayloadBuilder.CHANNEL_SLEEP, notification.channelId)
                assertEquals(0, notification.actions?.size ?: 0)
                assertEquals(openAroa, notification.contentIntent)
            }
        } finally {
            openAroa.cancel()
        }
    }
}
