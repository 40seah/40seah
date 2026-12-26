package app.fortyseah.design.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Whether the user turned animations off on the phone; every motion then jumps to its end. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** [spec], or a jump straight to the end when the phone asks for less motion. */
@Composable
fun <T> motion(spec: AnimationSpec<T>): AnimationSpec<T> = if (LocalReduceMotion.current) snap() else spec

/** What a held gesture moves, step for step with the finger; the theme's springs would run ahead of it. */
fun <T> underFinger(): FiniteAnimationSpec<T> = tween(easing = LinearEasing)

/** Moves to [target] as a status changes, at Material's slow effects pace; at once when motion is reduced. */
@Composable
fun fadingColor(target: Color): Color =
    animateColorAsState(target, motion(MaterialTheme.motionScheme.slowEffectsSpec())).value
