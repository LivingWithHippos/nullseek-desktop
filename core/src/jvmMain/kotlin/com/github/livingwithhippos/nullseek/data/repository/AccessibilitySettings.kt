package com.github.livingwithhippos.nullseek.data.repository

import kotlin.math.abs

/** Desktop accessibility options, applied at the root of the UI. */
data class AccessibilitySettings(
    /** multiplies the font scale only */
    val textScale: Float = 1f,
    /** multiplies the density: dp and sp, like a browser zoom */
    val uiZoom: Float = 1f,
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
)

val TEXT_SCALE_STEPS = listOf(0.9f, 1f, 1.15f, 1.3f, 1.5f, 1.75f, 2f)
val UI_ZOOM_STEPS = listOf(0.8f, 0.9f, 1f, 1.1f, 1.25f, 1.5f, 1.75f, 2f)

/** Index of the step closest to [value]. */
private fun List<Float>.closestIndex(value: Float): Int = indices.minBy { abs(this[it] - value) }

/** The step after the one closest to [current], staying on the last one. */
fun List<Float>.nextStep(current: Float): Float = this[(closestIndex(current) + 1).coerceAtMost(lastIndex)]

/** The step before the one closest to [current], staying on the first one. */
fun List<Float>.previousStep(current: Float): Float = this[(closestIndex(current) - 1).coerceAtLeast(0)]

/** [value] snapped to the closest step, used to sanitize what is read from the settings. */
fun List<Float>.snap(value: Float): Float = this[closestIndex(value)]
