package com.github.livingwithhippos.nullseek.platform

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.animation.AnimatedVisibility as ComposeAnimatedVisibility

/** True when the user asked to reduce motion in the accessibility settings. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** AnimatedVisibility that shows and hides instantly when motion is reduced. */
@Composable
fun AnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn() + expandVertically(),
    exit: ExitTransition = fadeOut() + shrinkVertically(),
    label: String = "AnimatedVisibility",
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    val reduce = LocalReduceMotion.current
    ComposeAnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reduce) EnterTransition.None else enter,
        exit = if (reduce) ExitTransition.None else exit,
        label = label,
        content = content,
    )
}
