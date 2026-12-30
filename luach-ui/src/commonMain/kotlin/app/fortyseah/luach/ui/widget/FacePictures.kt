package app.fortyseah.luach.ui.widget

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.drawLineIcon
import app.fortyseah.luach.ui.model.SkyOpening
import app.fortyseah.luach.ui.theme.SKY
import app.fortyseah.luach.ui.today.drawArc
import app.fortyseah.zmanim.Sky
import app.fortyseah.zmanim.Today

/** The sky of [today], or of sunset without one, with the day's arc where [arc] is a place for it, all in pixels. */
fun skyPicture(
    today: Today?,
    size: IntSize,
    arc: IntRect?,
    density: Density,
    isRtl: Boolean,
): ImageBitmap =
    picture(size, density) {
        val sky = SKY.getValue(today?.sky ?: Sky.SUNSET)
        drawRect(Brush.verticalGradient(sky.ground))
        val day = today?.arc
        if (day != null && arc != null) {
            inset(arc.left.toFloat(), arc.top.toFloat(), this.size.width - arc.right, this.size.height - arc.bottom) {
                drawArc(day, SkyOpening(SkyOpening.LASTS), ring = null, sky, isRtl)
            }
        }
    }

/** [icon] in white, [size] pixels each way, to be tinted where it is shown. */
fun iconPicture(
    icon: LineIcon,
    size: Int,
    isRtl: Boolean,
): ImageBitmap = picture(IntSize(size, size), Density(1f)) { drawLineIcon(icon, Color.White, isRtl) }

private fun picture(
    size: IntSize,
    density: Density,
    draw: DrawScope.() -> Unit,
): ImageBitmap =
    ImageBitmap(size.width, size.height).also {
        // What is drawn is told its direction, and never asks for it.
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(it), size.toSize(), draw)
    }
