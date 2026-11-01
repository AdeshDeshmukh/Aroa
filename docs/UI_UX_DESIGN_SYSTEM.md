# Aroa — UI/UX Design System

> **Framework:** Jetpack Compose + Material 3 (Material You)  
> **Design Philosophy:** Calm, elegant, personal, accessible, and customizable  
> **Identity:** "Aroa" — meaning tenderness and time of peace in various cultures  
> **Anti-pattern:** No promotional banners, no aggressive CTAs, no visual noise

---

## 1. Design Principles

### 1. Calm Over Busy
Every UI decision defaults to restraint. White space is intentional. Animations are subtle. The user's data is the hero, not the interface chrome.

### 2. Utility First
Every element earns its place by serving the user's immediate need. No promotional cards, no recommended articles, no upsell modals — ever.

### 3. Accessible by Default
WCAG 2.1 AA compliance as a minimum, not an afterthought. Large touch targets (48dp minimum), readable contrast ratios (4.5:1+), full TalkBack support, and respect for system accessibility settings.

### 4. Customizable Identity
The app feels personal because users make it theirs — through themes, accent colors, and layout choices. Not one-size-fits-all pink.

### 5. Privacy Visible in Design
Privacy is a product feature. "Network calls: 0", visual confirmation of local-only storage, and honest empty states reinforce that Aroa respects the user.

---

## 2. Color System (Material 3 Tokens)

### Light Theme (Default)

```kotlin
// Color.kt
val AroaPrimary = Color(0xFFB4637A)          // Muted Rose — warm, calming, not clinical pink
val AroaOnPrimary = Color(0xFFFFFFFF)
val AroaPrimaryContainer = Color(0xFFFFD9E2) // Soft rose container
val AroaOnPrimaryContainer = Color(0xFF3E001F)

val AroaSecondary = Color(0xFF6E5868)        // Dusty Mauve
val AroaOnSecondary = Color(0xFFFFFFFF)
val AroaSecondaryContainer = Color(0xFFF8DAEC)

val AroaTertiary = Color(0xFF7B5E57)         // Warm Taupe — for fertile window indicators
val AroaOnTertiary = Color(0xFFFFFFFF)
val AroaTertiaryContainer = Color(0xFFFFDBD4)

val AroaSurface = Color(0xFFFFF8F8)          // Warm off-white (not harsh white)
val AroaOnSurface = Color(0xFF201A1B)
val AroaSurfaceVariant = Color(0xFFF3DEE1)
val AroaOutline = Color(0xFF847374)
val AroaError = Color(0xFFBA1A1A)
```

### Dark Theme

```kotlin
val AroaPrimaryDark = Color(0xFFFFB1C8)      // Soft Pink
val AroaOnPrimaryDark = Color(0xFF5E1133)
val AroaPrimaryContainerDark = Color(0xFF7B2949)
val AroaSurfaceDark = Color(0xFF1A1112)      // Deep charcoal, warm undertone (not cold grey)
val AroaOnSurfaceDark = Color(0xFFECE0E0)
val AroaSurfaceVariantDark = Color(0xFF514347)
val AroaOutlineDark = Color(0xFF9E8C8E)
```

### AMOLED Black Theme

```kotlin
val AroaSurfaceAmoled = Color(0xFF000000)   // True black
val AroaOnSurfaceAmoled = Color(0xFFE6D5D5)
val AroaPrimaryContainerAmoled = Color(0xFF4D1429)
```

### Semantic Calendar Colors

| Day State | Light Theme | Dark Theme | Meaning |
|---|---|---|---|
| Period (logged) | `AroaPrimary` fill | `AroaPrimaryDark` fill | Confirmed bleeding day |
| Period (predicted) | `AroaPrimary` 30% opacity + dashed border | Same | Algorithm estimate |
| Fertile window | `AroaTertiary` 25% tint | `AroaTertiaryContainer` | Fertile window day |
| Ovulation day | `AroaTertiary` filled + ring | Same | Estimated ovulation |
| Today | `AroaPrimary` outline ring, 2dp | `AroaPrimaryDark` outline | Current date |
| Selected | Surface elevated + accent border | Same | User-selected date |
| Out of month | 35% opacity text | Same | Adjacent month days |

---

## 3. Typography

```kotlin
// Typography.kt — using Material 3 TypeScale
val AroaTypography = Typography(
    // Screen-level headings
    headlineLarge = TextStyle(
        fontWeight = FontWeight.W400,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.W400,
        fontSize = 28.sp,
        lineHeight = 36.sp
    ),
    // Card and section titles
    titleLarge = TextStyle(
        fontWeight = FontWeight.W500,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.W500,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    // Body content
    bodyLarge = TextStyle(
        fontWeight = FontWeight.W400,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.W400,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.W400,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    // Labels and chips
    labelLarge = TextStyle(
        fontWeight = FontWeight.W500,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.W500,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
)
```

**Font family:** System default (Roboto on Android / Google Sans on Pixel). No custom font bundling — keeps APK lean and respects user's system font preferences.

---

## 4. Spacing & Layout System

```kotlin
object AroaSpacing {
    val XS = 4.dp
    val SM = 8.dp
    val MD = 12.dp
    val LG = 16.dp     // Standard content padding
    val XL = 24.dp
    val XXL = 32.dp
    val XXXL = 48.dp

    // Screen-level
    val ScreenHorizontalPadding = 16.dp
    val ScreenTopPadding = 16.dp
    val BottomNavHeight = 80.dp

    // Card internals
    val CardPadding = 16.dp
    val CardCornerRadius = 16.dp

    // Between related items
    val ItemSpacing = 8.dp
    // Between sections
    val SectionSpacing = 24.dp

    // Touch target minimum
    val MinTouchTarget = 48.dp
}
```

---

## 5. Component Library

### AroaCycleRing (Dashboard Hero)

```kotlin
@Composable
fun AroaCycleRing(
    cycleDay: Int,
    cycleLength: Int,
    phase: CyclePhase,
    modifier: Modifier = Modifier
) {
    // 200dp circular canvas
    // Outer ring: Full circle in SurfaceVariant color
    // Progress arc: Sweeps from top, covers (cycleDay/cycleLength) fraction
    //   Color changes by phase: Menstrual=Primary, Follicular=Secondary, Ovulatory=Tertiary, Luteal=SecondaryVariant
    // Center: Large "Day X" in titleLarge, phase name in bodyMedium below
    // Animated with spring physics when cycleDay changes
    Canvas(modifier = modifier.size(200.dp)) {
        val sweepAngle = (cycleDay.toFloat() / cycleLength.toFloat()) * 360f
        // Draw background ring
        drawArc(color = surfaceVariant, startAngle = -90f, sweepAngle = 360f, useCenter = false,
            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round))
        // Draw progress arc
        drawArc(color = phase.color, startAngle = -90f, sweepAngle = sweepAngle, useCenter = false,
            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round))
    }
}
```

### AroaCalendarDay

```kotlin
@Composable
fun AroaCalendarDay(
    date: LocalDate,
    state: CalendarDayState,   // Sealed class: Today, PeriodLogged, PeriodPredicted, FertileWindow, Ovulation, Empty, OutOfMonth
    symptomDots: List<Color>,  // Up to 3 symptom indicator colors
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(state.backgroundColor())
            .border(state.borderStyle())
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = state.textColor(),
                fontWeight = if (state is CalendarDayState.Today) FontWeight.Bold else FontWeight.Normal
            )
            // Symptom indicator dots
            if (symptomDots.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    symptomDots.take(3).forEach { color ->
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(color))
                    }
                }
            }
        }
    }
}
```

### AroaFlowSelector

```kotlin
@Composable
fun AroaFlowSelector(
    selectedFlow: FlowIntensity?,
    onFlowSelected: (FlowIntensity) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowIntensity.values().forEach { flow ->
            val isSelected = flow == selectedFlow
            FilterChip(
                selected = isSelected,
                onClick = { onFlowSelected(flow) },
                label = { Text(flow.displayName) },
                leadingIcon = {
                    Box(Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(
                            color = MaterialTheme.colorScheme.primary.copy(
                                alpha = flow.visualAlpha  // Spotting=0.25, Light=0.5, Medium=0.75, Heavy=1.0
                            )
                        )
                    )
                }
            )
        }
    }
}
```

### AroaSymptomChip

```kotlin
@Composable
fun AroaSymptomChip(
    symptom: SymptomOption,
    isSelected: Boolean,
    categoryColor: Color,
    onToggle: () -> Unit
) {
    FilterChip(
        selected = isSelected,
        onClick = onToggle,
        label = { Text(symptom.name, style = MaterialTheme.typography.labelLarge) },
        leadingIcon = {
            if (symptom.emoji.isNotEmpty()) Text(symptom.emoji, fontSize = 16.sp)
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = categoryColor.copy(alpha = 0.2f),
            selectedLabelColor = categoryColor,
            selectedLeadingIconColor = categoryColor
        ),
        border = FilterChipDefaults.filterChipBorder(
            selectedBorderColor = categoryColor,
            borderColor = MaterialTheme.colorScheme.outline
        )
    )
}
```

---

## 6. Calendar Screen Design

The calendar is Aroa's most important and most polished screen.

### Layout
- **Header (sticky):** Month name + year ("November 2026"), left/right month navigation arrows, optional year-view toggle
- **Day-of-week row (sticky):** "M T W T F S S" (configurable first day in settings)
- **Calendar grid (scrollable):** Infinite vertical scroll. Each month = full 6-row grid. Smooth snapping between months.
- **Legend (bottom):** Color key for Period / Predicted / Fertile Window / Ovulation

### Month Header Composable

```kotlin
@Composable
fun CalendarMonthHeader(
    month: YearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPreviousMonth) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
        }
        Text(
            text = month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
            style = MaterialTheme.typography.titleMedium
        )
        IconButton(onClick = onNextMonth) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
        }
    }
}
```

### Performance Notes
- Use `LazyVerticalGrid` (7 columns) inside a `LazyColumn` of months
- Pre-compute `CalendarDayState` for all visible months in ViewModel using `Flow<Map<LocalDate, CalendarDayState>>`
- Avoid computing calendar state in Composition — do it in ViewModel coroutine scope

---

## 7. Dashboard Design

### Card Hierarchy (Default Order)

```
┌──────────────────────────────┐
│         Aroa         [⚙ ⋮]  │  ← TopAppBar
├──────────────────────────────┤
│                              │
│       ╭──────────╮           │
│       │  Day 12  │           │  ← AroaCycleRing (hero card, 200dp)
│       │ Follicular│          │
│       │  Phase   │           │
│       ╰──────────╯           │
│       Period in 16 days      │
│                              │
├──────────────────────────────┤
│  [ Log Period ] [+ Symptoms] │  ← Quick Actions Row
├──────────────────────────────┤
│ ┌────────────────────────┐   │
│ │ Today — Nov 1          │   │  ← Today Summary Card
│ │ Mood swings · Cramps   │   │
│ │ "Follicular phase..."  │   │
│ └────────────────────────┘   │
├──────────────────────────────┤
│ ┌────────────────────────┐   │
│ │ Upcoming               │   │  ← Upcoming Events Card
│ │ 📅 Period Nov 17 (est) │   │
│ │ 🌿 Fertile: Nov 10–15  │   │
│ └────────────────────────┘   │
└──────────────────────────────┘
│ [Today] [Calendar] [Stats] [Settings] │  ← Bottom Nav
```

---

## 8. Onboarding Design

### Visual Style
- Full-screen white/surface background — no gradients
- Large centered illustration area (300dp × 300dp placeholder, will need original SVG artwork)
- Single question per screen, large readable text
- Selection options as large touchable cards (not tiny radio buttons)
- Animated linear progress bar (3 steps)
- Skip button top-right (applies defaults)

### Step Wireframes

**Step 1:** "What brings you to Aroa?"
- [Track my cycle] card — most common selection (pre-selected)
- [I'm trying to conceive] card
- [I'm pregnant] card

**Step 2:** "When did your last period start?"
- Large date picker (calendar-style, not text field)
- Below: "Cycle usually lasts X days" — horizontal slider 21–45, default 28
- Below: "Period usually lasts X days" — horizontal slider 2–10, default 5

**Step 3:** "Protect your data"
- Biometric lock toggle (default ON)
- Privacy summary: "✓ No account required", "✓ Your data never leaves this device", "✓ Encrypted storage"
- [Start Aroa] button

---

## 9. Navigation Design

```kotlin
// Bottom navigation items
val bottomNavItems = listOf(
    AroaNavItem(
        destination = AroaDestination.Dashboard,
        icon = Icons.Outlined.Home,
        selectedIcon = Icons.Filled.Home,
        label = "Today"
    ),
    AroaNavItem(
        destination = AroaDestination.Calendar,
        icon = Icons.Outlined.CalendarMonth,
        selectedIcon = Icons.Filled.CalendarMonth,
        label = "Calendar"
    ),
    AroaNavItem(
        destination = AroaDestination.Statistics,
        icon = Icons.Outlined.BarChart,
        selectedIcon = Icons.Filled.BarChart,
        label = "Statistics"
    ),
    AroaNavItem(
        destination = AroaDestination.Settings,
        icon = Icons.Outlined.Settings,
        selectedIcon = Icons.Filled.Settings,
        label = "Settings"
    )
)
```

**Bottom bar behavior:**
- Always visible (no auto-hide)
- Selected indicator: Pill/container shape behind selected icon (Material 3 NavigationBar default)
- Label always shown (no hide-on-scroll)

---

## 10. Dark Mode & Theme System

```kotlin
// AroaTheme.kt
@Composable
fun AroaTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemInDarkTheme = isSystemInDarkTheme()
    val useDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AMOLED -> true
        ThemeMode.SYSTEM -> systemInDarkTheme
    }
    val colors = when {
        themeMode == ThemeMode.AMOLED -> AmoledDarkColorScheme
        useDarkTheme -> AroaDarkColorScheme
        else -> AroaLightColorScheme
    }
    MaterialTheme(colorScheme = colors, typography = AroaTypography) {
        // Apply extra AMOLED-specific overrides if needed
        content()
    }
}
```

### V2: Custom Accent Color (Material 3 Dynamic Color)

```kotlin
// V2 only — Material 3 dynamic color from user-selected seed
val customColorScheme = if (Build.VERSION.SDK_INT >= 31 && usesDynamicColor) {
    if (useDarkTheme) dynamicDarkColorScheme(context)
    else dynamicLightColorScheme(context)
} else {
    // Fall back to Aroa default palette
    if (useDarkTheme) AroaDarkColorScheme else AroaLightColorScheme
}
```

---

## 11. Accessibility Requirements

| Requirement | Target | Implementation |
|---|---|---|
| Touch target size | ≥ 48dp | All interactive elements wrapped in 48dp minimum |
| Color contrast | ≥ 4.5:1 | Verified against WCAG 2.1 AA calculator |
| TalkBack | Full navigation support | `contentDescription` on all icons; semantic roles on composables |
| Font scaling | Up to 200% | `sp` units throughout; flexible layouts (no fixed heights) |
| Reduce motion | Respected | Check `LocalDensity` → `animationDurationScale`; skip animations if 0 |
| Screen reader order | Logical top-to-bottom | `Modifier.semantics { traversalIndex }` where needed |

```kotlin
// Example: Cycle ring with accessibility
AroaCycleRing(
    modifier = Modifier.semantics {
        contentDescription = "Day $cycleDay of your cycle. Currently in $phase phase. Period expected in $daysUntilPeriod days."
    }
)
```

---

## 12. Motion & Animation Guidelines

| Animation Type | Duration | Easing | Usage |
|---|---|---|---|
| Micro (feedback) | 100ms | FastOutLinearIn | Button press scale, chip selection toggle |
| Small (transition) | 200ms | FastOutSlowIn | Bottom sheet peek animation, icon state change |
| Medium (navigation) | 300ms | StandardDecelerate | Screen enter/exit, card expand |
| Large (hero) | 500ms | Spring (stiffness=medium) | Cycle ring progress update, onboarding transitions |

```kotlin
// Cycle ring animation
val progressAnimation by animateFloatAsState(
    targetValue = cycleProgress,
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
)

// Respect system reduce-motion setting
val reducedMotion = LocalDensity.current.run {
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
}
val animDuration = if (reducedMotion) 0 else 300
```

---

## 13. Empty States

Each screen has a purposeful, non-patronizing empty state.

| Screen | Empty State Message | Action |
|---|---|---|
| Dashboard (no data) | "Welcome to Aroa. Log your first period to get started." | [Log Period] button |
| Calendar (no cycles) | "Tap any date to log a period." | — |
| Statistics (<2 cycles) | "Log at least 2 full cycles to see trends." | — |
| Cycle History (0 cycles) | "Your cycle history will appear here." | — |
| Symptom Log (none today) | "Nothing logged for today. Tap + to add." | — |

Empty states use:
- Simple centered illustration (placeholder SVG — original artwork needed)
- Single-line description in `bodyMedium`
- Optional CTA button if actionable
- No guilt-tripping or app-engagement language

---

## 14. Brand Identity Notes

### Name: Aroa
- Pronunciation: "Ah-ROH-ah"
- Meaning: Various interpretations across Basque, Māori, and other cultures — generally associated with calm, tenderness, and time
- Tone: Quiet confidence. Warm but not cutesy. Clinical but not cold.

### Logo (to be designed — not yet created)
- Style direction: Minimal. A simple abstract mark related to cycles, time, or the moon phase concept
- Explicitly NOT: Pink flowers, hearts, overly gendered imagery, uterus graphics

### App Icon
- Material 3 adaptive icon (foreground + background layers)
- Foreground: Simple abstract Aroa mark in white
- Background: `AroaPrimary` (#B4637A) gradient
- Monochrome version for themed icons (Android 13+)

### Voice & Copy Tone
- **Calm:** "Your period may start on November 17. This is an estimate."
- **Non-alarmist:** "Your period is 5 days late. This is usually normal."
- **Direct:** "Delete All Data" — not "Reset" or "Clear" (be precise about destructive actions)
- **Never:** Shaming, urgency, FOMO, subscription guilt

