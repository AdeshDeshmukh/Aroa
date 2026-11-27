package com.aroa.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.aroa.app.MainActivity
import com.aroa.app.R
import com.aroa.app.data.local.datastore.UserPreferences
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.DatabaseUnavailableException
import com.aroa.app.domain.model.enums.TrackingMode
import com.aroa.app.domain.usecase.dashboard.GetDashboardDataUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.context.GlobalContext
import java.time.LocalDate

object AroaWidgetUpdater {

    private val refreshMutex = Mutex()

    const val EXTRA_OPEN_PERIOD_LOG = "extra_open_period_log"

    fun updateAllWidgets(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
        val componentName = ComponentName(context, AroaCycleWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
        if (appWidgetIds != null && appWidgetIds.isNotEmpty()) {
            updateWidgets(context, appWidgetManager, appWidgetIds)
        }
    }

    fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            refreshMutex.withLock {
                val koin = GlobalContext.getOrNull()
                val userPreferencesDataStore: UserPreferencesDataStore? = koin?.getOrNull()

                val initialPreferences = userPreferencesDataStore?.userPreferences?.firstOrNull()
                val dashboardData = if (!initialPreferences.canShowWidgetDetails()) {
                    null
                } else {
                    try {
                        koin?.getOrNull<GetDashboardDataUseCase>()?.invoke()?.firstOrNull()
                    } catch (_: DatabaseUnavailableException) {
                        null
                    }
                }
                val userPrefs = userPreferencesDataStore?.userPreferences?.firstOrNull()
                val trackingMode = userPrefs?.trackingMode ?: TrackingMode.MENSTRUAL
                val hasRecordedTimeline = when (trackingMode) {
                    TrackingMode.MENSTRUAL -> dashboardData?.currentCycle != null
                    TrackingMode.PREGNANCY -> dashboardData?.pregnancyStatus != null
                    TrackingMode.POSTPARTUM -> dashboardData?.postpartumStatus != null
                }
                val widgetData = if (dashboardData == null || userPrefs == null ||
                    !userPrefs.canShowWidgetDetails() || !hasRecordedTimeline
                ) {
                    AroaWidgetDataHelper.computeWidgetData(isDiscreet = true)
                } else {
                    AroaWidgetDataHelper.computeWidgetData(
                        trackingMode = trackingMode,
                        pregnancyLmpDate = userPrefs.pregnancyLmpDate.toWidgetDate(),
                        pregnancyDueDate = userPrefs.pregnancyDueDate.toWidgetDate(),
                        postpartumDeliveryDate = userPrefs.postpartumDeliveryDate.toWidgetDate(),
                        cycleDayNumber = dashboardData.cycleDayNumber,
                        currentPhase = dashboardData.currentPhase,
                        countdownDays = dashboardData.countdownDays,
                        daysLate = dashboardData.daysLate,
                        isCurrentlyBleeding = dashboardData.isCurrentlyBleeding
                    )
                }

                publishWidgets(context, appWidgetManager, appWidgetIds, widgetData, trackingMode)
            }
        }
    }

    internal suspend fun showPrivateWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, AroaCycleWidgetProvider::class.java)) ?: return
        refreshMutex.withLock {
            publishWidgets(
                context, manager, ids,
                AroaWidgetDataHelper.computeWidgetData(isDiscreet = true),
                TrackingMode.MENSTRUAL
            )
        }
    }

    private fun publishWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        widgetData: AroaWidgetData,
        trackingMode: TrackingMode
    ) {
        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_cycle_glance)
            views.setTextViewText(R.id.widget_date_text, widgetData.dateText)
            views.setTextViewText(R.id.widget_day_text, widgetData.dayHeadline)
            views.setTextViewText(R.id.widget_phase_badge, widgetData.phaseBadge)
            views.setTextViewText(R.id.widget_countdown_text, widgetData.countdownText)
            views.setTextViewText(R.id.widget_action_button, widgetData.actionText)

            // Root click intent: opens MainActivity
            val mainIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val rootPendingIntent = PendingIntent.getActivity(
                context,
                widgetId * 10,
                mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, rootPendingIntent)

            // A private widget only opens the app.
            val actionIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_PERIOD_LOG, !widgetData.isDiscreet && trackingMode == TrackingMode.MENSTRUAL)
            }
            val actionPendingIntent = PendingIntent.getActivity(
                context,
                widgetId * 10 + 1,
                actionIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_action_button, actionPendingIntent)

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    private fun UserPreferences?.canShowWidgetDetails(): Boolean =
        this != null && onboardingCompleted && !dataResetPending && !discreetNotifications && !useBiometricLock

    private fun String.toWidgetDate(): LocalDate? =
        takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
}
