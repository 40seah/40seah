package app.fortyseah.ui.theme

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** Whether the user turned animations off on the phone; every motion then jumps to its end. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** [spec], or a jump straight to the end when the phone asks for less motion. */
@Composable
fun <T> motion(spec: AnimationSpec<T>): AnimationSpec<T> = if (LocalReduceMotion.current) snap() else spec
