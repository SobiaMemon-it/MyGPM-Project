package com.example.studentappgpm.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * MyGPM colour system.
 *
 * ## Why this file exists
 *
 * An audit of the app found 598 inline `Color(0x...)` literals across 22 files,
 * resolving to 143 distinct colours. 59 of those 143 sat in a single purple hue
 * family, and several clusters of them were visually indistinguishable:
 *
 *   - seven mid-tone purples, all between L=67 and L=77, used 32 times combined
 *   - nine off-white lavenders, used 24 times combined
 *
 * That drift is why the app reads as "everything is purple" rather than as a
 * palette. The fix is not fewer colours on screen, it is fewer *decisions*:
 * pick once, here, and reference it everywhere.
 *
 * ## How to use it
 *
 * Prefer the numbered ramps. Reach for a named semantic token only when the
 * colour genuinely means something (an error, a success, a subject in a chart).
 * Never type a hex literal into a screen.
 *
 *     val bg = GpmSurfaceBackground           // meaning
 *     val bg = GpmNeutral50                    // value only
 *
 * ## Rules this file encodes
 *
 * 1. Design in grayscale first. Hierarchy comes from spacing, weight and size;
 *    colour is applied last, and only where it carries meaning.
 * 2. Every ramp is monotonic in lightness, so any two steps are distinguishable.
 * 3. The darkest neutral is #0F172A, never #000000. Pure black halates and
 *    looks like a hole next to tinted greys.
 * 4. Neutrals are cool-tinted (blue-leaning). Un-tinted greys read lifeless
 *    next to a violet brand.
 * 5. Semantic colour is not the same as visual weight. A muted secondary
 *    button often beats a saturated red one.
 */

// ─────────────────────────────────────────────────────────────────────────────
// Brand purple ramp
//
// Steps 100, 200, 400, 600, 700 and 900 are the exact hexes already shipping in
// the app, so adopting this ramp changes no rendered colour anywhere.
// ─────────────────────────────────────────────────────────────────────────────

val GpmPurple50 = Color(0xFFF6F5FF)
val GpmPurple100 = Color(0xFFEDE9FE)
val GpmPurple200 = Color(0xFFDCD6F7)
val GpmPurple300 = Color(0xFFBEB7EB)
val GpmPurple400 = Color(0xFF7B6FF0)
val GpmPurple500 = Color(0xFF6C5CE6)
val GpmPurple600 = Color(0xFF5C4FE5)
val GpmPurple700 = Color(0xFF4838D1)
val GpmPurple800 = Color(0xFF3A3091)
val GpmPurple900 = Color(0xFF1E1B4B)

// ─────────────────────────────────────────────────────────────────────────────
// Neutral ramp (cool-tinted)
//
// These are stock slate values already used consistently in the app; promoting
// them to tokens is what gives the product a real neutral spine to sit on
// instead of tinting everything purple.
// ─────────────────────────────────────────────────────────────────────────────

val GpmNeutral50 = Color(0xFFF8FAFC)
val GpmNeutral100 = Color(0xFFF1F5F9)
val GpmNeutral200 = Color(0xFFE2E8F0)
val GpmNeutral300 = Color(0xFFCBD5E1)
val GpmNeutral400 = Color(0xFF94A3B8)
val GpmNeutral500 = Color(0xFF64748B)
val GpmNeutral600 = Color(0xFF475569)
val GpmNeutral700 = Color(0xFF334155)
val GpmNeutral800 = Color(0xFF1E293B)
val GpmNeutral900 = Color(0xFF0F172A)

// ─────────────────────────────────────────────────────────────────────────────
// Legacy tokens
//
// Preserved verbatim from the original file. Every one of these still resolves,
// so no call site breaks. They are kept because migrating 598 call sites is a
// separate, reviewable piece of work — do not mix it in with a brand change.
// See the ramp above for the value each one now maps to.
// ─────────────────────────────────────────────────────────────────────────────

// Primary & Brand Purple Palette
val GpmPrimaryPurple = GpmPurple600 // #5C4FE5
val GpmPrimaryDark = GpmPurple700 // #4838D1
val GpmPrimaryLight = GpmPurple400 // #7B6FF0
val GpmRoyalBlue = Color(0xFF0D47A1)
val GpmDeepNavy = GpmPurple900 // #1E1B4B

// Soft Lavender / Background Accents
val GpmLavenderBackground = Color(0xFFF8F7FD)
val GpmLavenderSurface = Color(0xFFFFFFFF)
val GpmLavenderContainer = Color(0xFFF1EFFF)
val GpmLavenderBorder = Color(0xFFE8E5F5)
val GpmLavenderWave = GpmPurple200 // #DCD6F7
val GpmLavenderWaveLight = Color(0xFFEDE9FC)

// Text Colors
val GpmTextPrimary = Color(0xFF1A1836)
val GpmTextSecondary = Color(0xFF6E6B87)
val GpmTextTertiary = Color(0xFF9E9AA8)
val GpmTextMuted = Color(0xFF8C86A8)

// Status & Accent
val GpmSuccessGreen = Color(0xFF10B981)
val GpmSuccessContainer = Color(0xFFECFDF5)
val GpmErrorRed = Color(0xFFEF4444)
val GpmBadgeBg = GpmPurple100 // #EDE9FE
val GpmIconTint = Color(0xFF635BFF)

// ─────────────────────────────────────────────────────────────────────────────
// Surfaces
//
// The app currently declares nine near-identical off-white lavenders
// (#F1EFFF, #F1EFF8, #F1EEFD, #F1EFFE, #F3F0FC, #F3F0FF, #F8F6FF, #F7F5FD,
// #F8F7FD) across 24 call sites. They are all the same colour to the eye.
// These three are the ones to use.
// ─────────────────────────────────────────────────────────────────────────────

val GpmSurfaceBackground = GpmLavenderBackground // #F8F7FD
val GpmSurfaceCard = GpmLavenderSurface // #FFFFFF
val GpmSurfaceVariant = GpmLavenderContainer // #F1EFFF
val GpmBorderSubtle = GpmNeutral200 // #E2E8F0
val GpmBorderBrand = GpmPurple100 // #EDE9FE

// ─────────────────────────────────────────────────────────────────────────────
// Text
//
// Three levels only. A fourth level is what makes a UI look noisy.
// GpmTextPrimary is the brand's near-black rather than a neutral, which is why
// the body copy reads warm against the cool greys.
// ─────────────────────────────────────────────────────────────────────────────

val GpmTextStrong = GpmTextPrimary // #1A1836
val GpmTextBody = GpmTextSecondary // #6E6B87
val GpmTextSubtle = GpmTextMuted // #8C86A8

// ─────────────────────────────────────────────────────────────────────────────
// Semantic
//
// Each is a paired ramp, not a single value: a container to tint a surface and
// a 500/600 to tint the content inside it. Using one colour for both is the
// usual reason status chips end up looking like stickers.
// ─────────────────────────────────────────────────────────────────────────────

val GpmSuccess50 = Color(0xFFECFDF5)
val GpmSuccess500 = GpmSuccessGreen // #10B981
val GpmSuccess600 = Color(0xFF059669)

val GpmDanger50 = Color(0xFFFEF2F2)
val GpmDanger500 = GpmErrorRed // #EF4444
val GpmDanger600 = Color(0xFFDC2626)

val GpmWarning50 = Color(0xFFFFFBEB)
val GpmWarning500 = Color(0xFFF59E0B)
val GpmWarning600 = Color(0xFFD97706)

// ─────────────────────────────────────────────────────────────────────────────
// Subject accents
//
// The categorical ramp for attendance charts and subject chips. Defined once
// here instead of being restated in every repository that draws a chart.
//
// Index order is stable: subject N always gets index N, so a subject keeps its
// colour across screens and across sessions.
// ─────────────────────────────────────────────────────────────────────────────

val GpmSubjectPalette: List<Color> = listOf(
    Color(0xFF10B981), // green
    Color(0xFF3B82F6), // blue
    Color(0xFF8B5CF6), // violet
    Color(0xFFF59E0B), // amber
    Color(0xFFEC4899), // pink
    Color(0xFF06B6D4)  // cyan
)

/** Colour for a subject by index, wrapping if there are more subjects than colours. */
fun gpmSubjectColor(index: Int): Color =
    GpmSubjectPalette[((index % GpmSubjectPalette.size) + GpmSubjectPalette.size) %
        GpmSubjectPalette.size]

// ─────────────────────────────────────────────────────────────────────────────
// Scrim
//
// A 4% black veil used to lift a surface off the one behind it. Declared as a
// token because hard-coding `Color(0x0A000000)` in a screen makes it impossible
// to darken or drop it globally — which is exactly what you want the option of
// doing on a low-brightness display.
// ─────────────────────────────────────────────────────────────────────────────

val GpmScrim = Color(0x0A000000)