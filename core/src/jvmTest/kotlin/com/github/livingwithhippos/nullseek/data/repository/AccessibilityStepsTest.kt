package com.github.livingwithhippos.nullseek.data.repository

import kotlin.test.Test
import kotlin.test.assertEquals

class AccessibilityStepsTest {
    @Test
    fun nextAndPreviousMoveOneStep() {
        assertEquals(1.1f, UI_ZOOM_STEPS.nextStep(1f))
        assertEquals(0.9f, UI_ZOOM_STEPS.previousStep(1f))
    }

    @Test
    fun stepsAreClampedAtTheEnds() {
        assertEquals(2f, UI_ZOOM_STEPS.nextStep(2f))
        assertEquals(0.8f, UI_ZOOM_STEPS.previousStep(0.8f))
    }

    @Test
    fun valuesBetweenStepsSnapToTheClosest() {
        assertEquals(1.25f, UI_ZOOM_STEPS.snap(1.3f))
        assertEquals(1.15f, TEXT_SCALE_STEPS.snap(1.2f))
        assertEquals(2f, TEXT_SCALE_STEPS.snap(5f))
        // from an off-step value, next goes past the closest step
        assertEquals(1.5f, UI_ZOOM_STEPS.nextStep(1.3f))
    }
}
