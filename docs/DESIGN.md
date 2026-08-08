# Cadence — design direction

Derived from reference boards supplied by the owner (fitness-app mockups,
lime/charcoal gym board, two Poppins green boards, lavender health board).

> **Note on one reference:** the lime/charcoal board's hex labels do not match
> its swatches — it labels the lime as `#F1DFCF` (pale beige) and the black as
> `#854627` (brown). Values below are sampled from the swatches, not those
> labels.

---

## 1. Core idea

A **customisable dashboard home screen** (Samsung Health-style) that the user
arranges themselves, plus **dedicated function screens each with their own
colour identity** drawn from the reference palettes.

Nav becomes six destinations: **Home · Meals · Gym · Budget · History · Settings**

---

## 2. Palette system

One neutral canvas ties the app together; each section owns an accent family.
This avoids the whiplash of six unrelated full-screen colour schemes while still
making each area feel distinct.

### Canvas (all screens, light)

```
bg          #FAFBF8   paper
surface     #FFFFFF   cards
surfaceAlt  #F2F5EF   recessed / track fills
ink         #013237   primary text, deep forest
inkMuted    #6B7B72   secondary text
outline     #E3E8DF
```

### Section accents

| Section  | Accent    | Container | On-container | Source board |
|----------|-----------|-----------|--------------|--------------|
| Home     | `#4CA771` | `#EAF9E7` | `#013237`    | Poppins green |
| Meals    | `#4CA771` | `#C0E6BA` | `#013237`    | Poppins green |
| Gym      | `#C8FF4D` | `#181C1A` | `#F2F5F0`    | lime/charcoal |
| Budget   | `#958CE8` | `#DBDBE5` | `#21222D`    | lavender |
| History  | `#F08A7A` | `#FDF3EC` | `#4A2C24`    | fitness mockup |
| Settings | `#2E9E8F` | `#E4F2EF` | `#013237`    | fitness mockup |

### Gym is the exception

Gym runs **dark** — `#0E1110` background, `#181C1A` cards, `#C8FF4D` lime
accent, glowing logged-set states. It's the one screen used mid-workout, and the
intensity is the point.

**Tradeoff to be aware of:** flipping from a light Meals tab to a dark Gym tab is
jarring if done bluntly. Mitigate by keeping the bottom nav bar constant (dark
charcoal chrome on every screen), and cross-fading the content area rather than
hard-cutting. If it still feels wrong on device, fall back to a light Gym screen
with a dark hero header and lime accents.

### Dark mode

Full dark theme in the same families: `#0E1110` bg, `#181C1A` surface, each
section keeping its accent but lifted for contrast (Meals green → `#7FD99A`,
Budget lavender → `#ACD1FD`, History coral → `#FFA894`).

---

## 3. Typography

**Poppins** throughout (named in two reference boards). Bundle as a variable or
static font in `res/font/`, replacing Manrope/Quicksand.

```
displayLarge   Poppins Bold      44sp   hero numbers (kcal, ₹, weight)
headlineMedium Poppins SemiBold  26sp   screen titles
titleLarge     Poppins SemiBold  20sp   card titles
titleMedium    Poppins Medium    16sp
bodyLarge      Poppins Regular   16sp
bodyMedium     Poppins Regular   14sp
labelLarge     Poppins Medium    13sp   +0.3sp tracking
labelSmall     Poppins Medium    11sp   +0.5sp tracking, ALL CAPS for section eyebrows
```

Numbers carry the design — set metrics large and bold, labels small and muted.

---

## 4. Shape & depth

```
radius: cards 28dp · chips/buttons 999dp (pill) · inputs 16dp · sheets 32dp top
spacing scale: 4 / 8 / 12 / 16 / 24 / 32
elevation: soft diffuse shadows, y-offset 2–8dp, 8% alpha — never hard borders
```

Generous whitespace. Cards should breathe — 20–24dp internal padding.

---

## 5. Home dashboard

The main new build. A vertical list of user-arranged widget cards.

### Header (fixed, not a widget)

Greeting + name + profile photo, e.g. "Evening, Devansh 👋" with a subtitle line
("3 meals logged · Push done"). Photo taps through to Settings.

### Widget catalogue

| Widget | Span | Content |
|---|---|---|
| `CALORIE_RING` | full | Progress ring, kcal eaten vs target, macro split beneath |
| `MACRO_BARS` | full | Protein / carbs / fat horizontal bars vs target |
| `TODAY_WORKOUT` | full | Today's split + sets logged, or "Start workout" CTA |
| `MUSCLE_RECOVERY` | full | Body map shaded by days since each muscle was trained |
| `WEEKLY_ACTIVITY` | full | 7-bar chart, sessions or volume per day |
| `SUPPLEMENTS` | half | Compact checklist with tick-off |
| `BUDGET_TODAY` | half | Today's spend + month running total |
| `STREAK` | half | Consecutive days logged |
| `QUICK_ACTIONS` | full | 2×2 grid: Log meal · Start workout · Add expense · Add food |

### Customisation

Long-press any widget (or Home → edit icon) enters **edit mode**:

- drag handles appear, reorder by drag
- eye icon toggles visibility
- half-span widgets can be promoted to full span
- "Add widget" sheet lists hidden widgets
- edit mode has a subtle scale-down + jiggle on cards, like iOS home screen

### Persistence — new Room entity

```kotlin
@Entity(tableName = "home_widgets",
        indices = [Index(value = ["ownerId", "widgetType"], unique = true)])
data class HomeWidgetConfig(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String,
    val widgetType: String,   // enum name
    val orderIndex: Int,
    val isVisible: Boolean,
    val spanFull: Boolean,
)
```

Seed a sensible default layout on first run alongside the other seeds in
`CadenceRepository.seedIfNeeded()`. **Schema bump to v3** — destructive
migration is still acceptable pre-release, but see the warning in HANDOFF.md.

---

## 6. Muscle map rework

Current implementation (`ui/components/MuscleMap.kt`) draws stacked rounded
rectangles and reads as a robot. Replace with proper anatomical silhouettes.

- Front and back body outlines as real vector `Path` data — tapered torso,
  shaped deltoids, distinct pec/ab/quad shapes. Reference the look of Hevy,
  Strong, or Fitbod body maps.
- Build each muscle region as a closed `Path` in a normalised 0–1 space so it
  scales to any size.
- Intensity ramp rather than binary on/off: shade by set volume for that muscle
  (`none → light → medium → heavy`), interpolating accent alpha.
- Animate fills in on appear with a short stagger.
- Store as vector drawables (`res/drawable/body_front.xml`, `body_back.xml`)
  with per-muscle path groups, or as Compose `Path` constants — the latter is
  easier to tint dynamically per region.

This is the single most visible quality problem in the app right now.

---

## 7. Motion

Energetic but controlled. Never linear.

```kotlin
// standard card / layout
spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)
// playful — chips, toggles, tick confirmations
spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
// entrances
fadeIn(tween(220)) + slideInVertically { it / 12 }
```

Specific moments worth animating:

- **Numbers count up** when a value changes (kcal total, spend) — `animateIntAsState`
- **Progress rings sweep** from 0 on first appearance, then animate between values
- **Set logged**: row scales 1.0 → 1.04 → 1.0, lime glow pulse, haptic tick
- **Meal logged**: card collapses with a satisfying spring, macro ring updates
- **Tab switch**: content cross-fades + slides 8dp, nav icon springs
- **List entrances**: stagger children ~40ms apart
- **Pull to refresh** on Home with an elastic overscroll

Keep durations short (150–320ms). Premium reads as *responsive*, not slow.

---

## 8. Build order

1. Theme foundation — Poppins, palette, section colour scheme provider
2. Muscle map rework (highest visible impact)
3. Home dashboard — entity, seeding, widgets, edit mode
4. Apply section colours to existing screens
5. Motion pass
6. Auto-backup at midnight (WorkManager) — see HANDOFF.md

---

## 9. Section colour plumbing

Rather than one global `MaterialTheme`, wrap each screen in a section-scoped
theme so `MaterialTheme.colorScheme.primary` resolves to that section's accent:

```kotlin
@Composable
fun SectionTheme(section: Section, content: @Composable () -> Unit) {
    val scheme = if (isSystemInDarkTheme()) section.darkScheme else section.lightScheme
    MaterialTheme(colorScheme = scheme, typography = CadenceTypography, content = content)
}
```

Screens then stay palette-agnostic and just use `colorScheme.primary` —
no hardcoded colours in screen code.
