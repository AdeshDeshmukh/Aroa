package com.aroa.app.ui.dashboard

import android.animation.ValueAnimator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aroa.app.R
import com.aroa.app.ui.symptom.sleepHoursLabel
import com.aroa.app.ui.symptom.SymptomSaveError
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.TrackingMode
import com.aroa.app.ui.animation.SanctuaryAnimationCard
import com.aroa.app.ui.calendar.PeriodEditFeedback
import com.aroa.app.ui.calendar.PeriodEditOutcome
import com.aroa.app.ui.calendar.PeriodLogSheet
import com.aroa.app.ui.calendar.ShortCycleWarningDialog
import com.aroa.app.ui.common.MedicalDisclaimerCard
import com.aroa.app.ui.symptom.SymptomLogSheet
import com.aroa.app.ui.symptom.SymptomViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    initialOpenPeriodLog: Boolean = false,
    onNavigateToHealthLibrary: (() -> Unit)? = null,
    viewModel: DashboardViewModel = koinViewModel(),
    symptomViewModel: SymptomViewModel = koinViewModel(),
    userPreferencesDataStore: UserPreferencesDataStore = koinInject(),
    getSleepGuidanceUseCase: com.aroa.app.domain.usecase.sleep.GetSleepGuidanceUseCase = koinInject(),
    getPhaseNutritionGuideUseCase: com.aroa.app.domain.usecase.nutrition.GetPhaseNutritionGuideUseCase = koinInject(),
    getDailyHygieneTipUseCase: com.aroa.app.domain.usecase.hygiene.GetDailyHygieneTipUseCase = koinInject(),
    getHygieneProductsUseCase: com.aroa.app.domain.usecase.hygiene.GetHygieneProductsUseCase = koinInject(),
    getSeedCyclingProtocolUseCase: com.aroa.app.domain.usecase.nutrition.GetSeedCyclingProtocolUseCase = koinInject()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val periodEdit by viewModel.periodEdits.collectAsStateWithLifecycle()
    val symptomUiState by symptomViewModel.uiState.collectAsStateWithLifecycle()
    val today by viewModel.today.collectAsStateWithLifecycle()
    val userPrefs by userPreferencesDataStore.userPreferences.collectAsStateWithLifecycle(initialValue = null)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val symptomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var symptomSheetDate by remember { mutableStateOf<LocalDate?>(null) }
    androidx.compose.runtime.LaunchedEffect(today, symptomSheetDate) {
        symptomViewModel.onDateSelected(symptomSheetDate ?: today)
    }
    var isNutritionSheetOpen by remember { mutableStateOf(false) }
    var isHygieneSheetOpen by remember { mutableStateOf(false) }
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val headerDateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMMM d") }

    androidx.compose.runtime.LaunchedEffect(initialOpenPeriodLog) {
        if (initialOpenPeriodLog) {
            viewModel.onOpenPeriodLogSheet()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        if (!uiState.isPeriodLogSheetOpen) PeriodEditFeedback(periodEdit, viewModel::onUndoPeriodEdit)

        // Elevated Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Welcome to Aroa",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = today.format(headerDateFormatter),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Hero Component: Mode-Specific Sanctuary Hero
        when {
            uiState.trackingMode == TrackingMode.PREGNANCY && uiState.pregnancyStatus != null -> {
                PregnancyDashboardCard(status = uiState.pregnancyStatus!!)
            }
            uiState.trackingMode == TrackingMode.POSTPARTUM && uiState.postpartumStatus != null -> {
                PostpartumDashboardCard(status = uiState.postpartumStatus!!)
            }
            uiState.trackingMode != TrackingMode.MENSTRUAL || !uiState.hasRecordedCycle -> {
                val message = when (uiState.trackingMode) {
                    TrackingMode.PREGNANCY -> R.string.dashboard_missing_pregnancy_date
                    TrackingMode.POSTPARTUM -> R.string.dashboard_missing_postpartum_date
                    TrackingMode.MENSTRUAL -> R.string.dashboard_missing_period_start
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(message), modifier = Modifier.padding(16.dp))
                }
            }
            uiState.periodPrediction == null -> {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.dashboard_no_period_estimate), modifier = Modifier.padding(16.dp))
                }
            }
            else -> {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AroaCycleRing(
                            cycleDay = uiState.cycleDay,
                            totalCycleDays = uiState.totalCycleDays,
                            currentPhase = uiState.currentPhase,
                            countdownDays = uiState.countdownDays,
                            daysLate = uiState.daysLate
                        )

                        uiState.periodPrediction?.let { prediction ->
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF4A261).copy(alpha = 0.12f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Expected Window: ${prediction.earliestExpectedDate.format(dateFormatter)} – ${prediction.latestExpectedDate.format(dateFormatter)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFB45309)
                                    )
                                }
                            }

                            if (prediction.isOutlierAdjusted) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Adaptive smoothing active: ${prediction.outlierCycleCount} outlier cycle(s) filtered",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Quick Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.trackingMode == TrackingMode.MENSTRUAL) {
                Button(
                    onClick = viewModel::onOpenPeriodLogSheet,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Filled.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.action_log_period),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            OutlinedButton(
                onClick = { symptomSheetDate = today },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = if (uiState.trackingMode == TrackingMode.MENSTRUAL) stringResource(R.string.action_log_symptoms) else "Log Daily Vitals",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Daily Hormonal Narrative & "Your Body Today" Guidance
        val insight = uiState.hormonalInsight
        if (insight != null) {
            DailyBodySignalCard(insight = insight)
            Spacer(modifier = Modifier.height(20.dp))
        } else if (uiState.trackingMode == TrackingMode.MENSTRUAL) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.dashboard_body_today),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.dashboard_phase_guidance_unavailable),
                        style = MaterialTheme.typography.bodySmall
                    )
                    onNavigateToHealthLibrary?.let { navigate ->
                        OutlinedButton(onClick = navigate) {
                            Text(stringResource(R.string.dashboard_browse_health_library))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // 1. Cycle-Aware Sleep Sanctuary
        val sleepGuidance = remember(uiState.currentPhase, uiState.cycleDay) {
            getSleepGuidanceUseCase(uiState.currentPhase, uiState.cycleDay)
        }
        SleepSanctuaryCard(
            guidance = sleepGuidance,
            currentSleepQuality = symptomUiState.sleepQuality.takeIf { symptomUiState.date == today },
            onLogSleepQuality = { quality ->
                if (today == LocalDate.now()) symptomViewModel.recordSleepQuality(today, quality)
            }
        )
        Spacer(modifier = Modifier.height(20.dp))

        // 2. Phase-Aware Nourishment Plate
        val nutritionGuide = remember(uiState.currentPhase) {
            getPhaseNutritionGuideUseCase(uiState.currentPhase)
        }
        NourishmentPlateCard(
            guide = nutritionGuide,
            onOpenFullGuide = { isNutritionSheetOpen = true }
        )
        Spacer(modifier = Modifier.height(20.dp))

        if (uiState.currentPhase != CyclePhase.UNKNOWN) {
            val seedProtocol = remember(uiState.currentPhase, uiState.cycleDay) {
                getSeedCyclingProtocolUseCase(uiState.currentPhase, uiState.cycleDay)
            }
            SeedCyclingCard(protocol = seedProtocol)
            Spacer(modifier = Modifier.height(20.dp))
        }

        // 3. Sanctuary Care & Hygiene
        val hygieneTip = remember(uiState.currentPhase, uiState.cycleDay) {
            getDailyHygieneTipUseCase(uiState.currentPhase, uiState.cycleDay)
        }
        SanctuaryCareCard(
            tip = hygieneTip,
            onOpenProductGuide = { isHygieneSheetOpen = true }
        )
        Spacer(modifier = Modifier.height(20.dp))

        // Today's Vitals Glance Bar
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { symptomSheetDate = today }
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Daily Vitals",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap to update ›",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    // Water
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (symptomUiState.waterIntakeMl > 0) "${symptomUiState.waterIntakeMl} ml" else "0 ml",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Water",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    // Sleep
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = symptomUiState.sleepHours.takeIf { symptomUiState.date == today }?.let { sleepHoursLabel(it) }
                                ?: stringResource(R.string.sleep_hours_unlogged),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Sleep",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    // Basal Temp
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Thermostat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (symptomUiState.bbt.isNotEmpty()) "${symptomUiState.bbt}°" else "--",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Temp",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    // Symptoms
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${symptomUiState.selectedSymptomIds.size} logged",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Symptoms",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                // Active Symptoms Quick Glance Chips
                if (symptomUiState.selectedSymptomIds.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(10.dp))

                    val activeOptions = symptomUiState.categories
                        .flatMap { it.options }
                        .filter { symptomUiState.selectedSymptomIds.contains(it.id) }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        activeOptions.take(6).forEach { option ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = option.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        if (activeOptions.size > 6) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "+${activeOptions.size - 6} more",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        androidx.compose.runtime.key(today) {
            SleepCheckInCard(
                hours = symptomUiState.sleepHours.takeIf { symptomUiState.date == today },
                onSaveHours = { hours ->
                    if (today == LocalDate.now()) symptomViewModel.recordSleepHours(today, hours)
                }
            )
        }
        if (symptomSheetDate == null && symptomUiState.saveError == SymptomSaveError.WRITE_FAILED) {
            Text(
                text = stringResource(R.string.symptom_save_failed),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Weekly Sleep & Cycle Phase Insights Chart
        uiState.sleepTrendData?.let { sleepTrends ->
            SleepCycleTrendCard(
                trendData = sleepTrends,
                selectedRange = uiState.sleepTrendRange,
                onRangeSelected = viewModel::onSelectSleepTrendRange
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Meaningful Animation Suite (Hearth, Lunar, Companion, Sleepy Cat)
        SanctuaryAnimationCard()

        Spacer(modifier = Modifier.height(20.dp))

        // Prediction Summary Card
        uiState.periodPrediction?.let { prediction ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Next Cycle Estimates",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Expected Period",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = prediction.predictedStartDate.format(dateFormatter),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "±${prediction.confidenceIntervalDays} days confidence",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        if (uiState.showFertility) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = stringResource(R.string.calendar_estimated_ovulation),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = prediction.estimatedOvulationDate.format(dateFormatter),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Fertile: ${prediction.fertileWindowStart.format(dateFormatter)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
            }
        }

        // Health Sanctuary Library Card (Paywall-free medical wisdom)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFFFF7ED)
            ),
            border = BorderStroke(1.dp, Color(0xFFF4A261).copy(alpha = 0.35f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onNavigateToHealthLibrary?.invoke() }
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF4A261).copy(alpha = 0.18f),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoStories,
                            contentDescription = null,
                            tint = Color(0xFFD96B82),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Health Sanctuary Library",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2D2522)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "PAYWALL-FREE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF047857),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Explore 7 clinically vetted, offline medical guides on hormonal phases, spotting vs period, BBT rules, PMDD & advocacy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF5D534F)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Mandatory Medical & Contraceptive Disclaimer
        MedicalDisclaimerCard()
    }

    // Period Log Sheet
    if (uiState.isPeriodLogSheetOpen) {
        PeriodLogSheet(
            date = LocalDate.now(),
            initialIntensity = uiState.loggedFlowIntensity,
            sheetState = sheetState,
            onSave = viewModel::onSavePeriodLog,
            onRemove = null,
            onDismiss = viewModel::onDismissPeriodLogSheet,
            isSaving = periodEdit.isWriting,
            saveFailed = periodEdit.outcome == PeriodEditOutcome.FAILED
        )
    }

    // Symptom Log Sheet
    symptomSheetDate?.let { date ->
        SymptomLogSheet(
            date = date,
            uiState = symptomUiState,
            sheetState = symptomSheetState,
            onToggleSymptom = symptomViewModel::onToggleSymptom,
            onNotesChanged = symptomViewModel::onNotesChanged,
            onIncrementWater = symptomViewModel::onIncrementWater,
            onDecrementWater = symptomViewModel::onDecrementWater,
            onSleepHoursChanged = symptomViewModel::onSleepHoursChanged,
            onBbtChanged = symptomViewModel::onBbtChanged,
            flowIntensity = uiState.loggedFlowIntensity.takeIf { date == today },
            onFlowIntensityChanged = if (date == today) {
                { intensity -> if (date == LocalDate.now()) viewModel.onSavePeriodLog(intensity) }
            } else null,
            isSavingFlow = periodEdit.isWriting,
            flowSaveFailed = periodEdit.outcome == PeriodEditOutcome.FAILED,
            onSave = symptomViewModel::saveVitals,
            onDismiss = { symptomSheetDate = null }
        )
    }

    // Full 4-Phase Nutrition Guide Sheet
    if (isNutritionSheetOpen) {
        val allGuides = remember { getPhaseNutritionGuideUseCase.getAll() }
        com.aroa.app.ui.nutrition.NutritionGuideSheet(
            guides = allGuides,
            initialPhase = uiState.currentPhase,
            onDismiss = { isNutritionSheetOpen = false }
        )
    }

    // Product Sanctuary Care Guide Sheet
    if (isHygieneSheetOpen) {
        val products = remember { getHygieneProductsUseCase() }
        com.aroa.app.ui.hygiene.ProductGuideSheet(
            products = products,
            onDismiss = { isHygieneSheetOpen = false }
        )
    }

    periodEdit.pending?.let { pending ->
        ShortCycleWarningDialog(
            daysElapsed = pending.daysElapsed,
            onConfirm = viewModel::onConfirmShortCycle,
            onLogSpotting = viewModel::onLogSpotting,
            isSaving = periodEdit.isWriting,
            onDismiss = viewModel::onDismissShortCycleWarning
        )
    }

    // Somatic Cycle Ceremony Overlay (Period Start / Period End)
    uiState.activeCeremony?.let { ceremony ->
        if (ValueAnimator.areAnimatorsEnabled()) {
            com.aroa.app.ui.animation.CycleCeremonyOverlay(
                ceremonyType = ceremony,
                onDismiss = viewModel::onDismissCeremony
            )
        } else {
            androidx.compose.runtime.LaunchedEffect(ceremony) { viewModel.onDismissCeremony() }
        }
    }
}
