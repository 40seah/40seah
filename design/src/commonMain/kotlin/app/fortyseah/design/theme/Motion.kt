package app.fortyseah.design.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlin.time.Duration

/** Whether the user turned animations off on the phone; every motion then jumps to its end. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** [spec], or a jump straight to the end when the phone asks for less motion. */
@Composable
fun <T> motion(spec: FiniteAnimationSpec<T>): FiniteAnimationSpec<T> = if (LocalReduceMotion.current) snap() else spec

/** What a held gesture moves, step for step with the finger; the theme's springs would run ahead of it. */
fun <T> underFinger(): FiniteAnimationSpec<T> = tween(easing = LinearEasing)

/** The even clock of a drawing that plays through once, as long as it [lasts], and times its own parts by it. */
fun playing(lasts: Duration): FiniteAnimationSpec<Float> =
    tween(lasts.inWholeMilliseconds.toInt(), easing = LinearEasing)

/** Moves to [target] as a status changes, at Material's slow effects pace; at once when motion is reduced. */
@Composable
fun fadingColor(target: Color): Color =
    animateColorAsState(target, motion(MaterialTheme.motionScheme.slowEffectsSpec())).value
