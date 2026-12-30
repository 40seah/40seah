package app.fortyseah.zmanim.android.widget

import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.os.Build
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DimenRes
import androidx.annotation.IdRes
import androidx.annotation.LayoutRes
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.widget.RemoteViewsCompat
import androidx.core.widget.RemoteViewsCompat.setImageViewColorFilter
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.theme.SkyInk
import app.fortyseah.luach.ui.widget.Faces
import app.fortyseah.luach.ui.widget.NoPlaceFace
import app.fortyseah.luach.ui.widget.faces
import app.fortyseah.luach.ui.widget.iconPicture
import app.fortyseah.luach.ui.widget.noPlaceFace
import app.fortyseah.luach.ui.widget.skyPicture
import app.fortyseah.zmanim.AtAGlance
import app.fortyseah.zmanim.Today
import app.fortyseah.zmanim.android.MainActivity
import app.fortyseah.zmanim.android.R
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** What one redraw draws from, and the pieces every widget is built of. [faces] is null before he chose a city. */
internal class Drawing(
    private val context: Context,
    val glance: AtAGlance?,
    val faces: Faces?,
    val noPlace: NoPlaceFace,
    val isRtl: Boolean,
    /** Off where the phone may tell the next minute late, as "in 42 min" would then be wrong. */
    val showsTimeLeft: Boolean,
) {
    private val density = Density(context)

    fun pixels(dp: Float): Int = with(density) { dp.dp.roundToPx() }

    fun pixels(
        @DimenRes size: Int,
    ): Int = context.resources.getDimensionPixelSize(size)

    /** The same in dp, as a home screen gives the size of a widget. */
    fun dp(
        @DimenRes size: Int,
    ): Float = context.resources.getDimension(size) / density.density

    fun layout(
        @LayoutRes layout: Int,
    ) = RemoteViews(context.packageName, layout)

    /** Sets the edges of what [views], a widget's content, says in [size]. Gives the pixels inside them. */
    fun setInside(
        views: RemoteViews,
        size: SizeF,
        @DimenRes edge: Int = if (size.height < TALL) R.dimen.widget_edge_low else R.dimen.widget_edge,
    ): IntSize {
        val side = pixels(if (size.width < SLIM) R.dimen.widget_side_slim else R.dimen.widget_side)
        val over = pixels(edge)
        views.setViewPadding(R.id.widget_all, side, over, side, over)
        return IntSize(pixels(size.width) - 2 * side, pixels(size.height) - 2 * over)
    }

    /**
     * A widget of [size]: the sky of [today], or of sunset without one, with the day's arc in [arc], and [content] over
     * it. A tap opens Today. With a [card] [size] is only of the sky, a strip at the top of it.
     */
    fun frame(
        size: SizeF,
        content: RemoteViews,
        arc: IntRect? = null,
        card: RemoteViews? = null,
        today: Today? = glance?.today,
    ): RemoteViews {
        // A home screen may give no size before it has drawn the widget.
        val room = IntSize(pixels(size.width).coerceAtLeast(1), pixels(size.height).coerceAtLeast(1))
        val hasCorners = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
        val scale = sqrt(skyMost.toFloat() / room.width / room.height).coerceAtMost(1f)

        fun Int.scaled() = (this * scale).roundToInt().coerceAtLeast(1)
        // The view stretches it. A plain sky is the same all along each line, so one pixel of it is enough.
        val drawn = IntSize(if (arc == null && !hasCorners) 1 else room.width.scaled(), room.height.scaled())
        val place = arc?.run { IntRect(left.scaled(), top.scaled(), right.scaled(), bottom.scaled()) }
        val sky = skyPicture(today, drawn, place, Density(density.density * scale), isRtl).asAndroidBitmap()
        if (hasCorners) sky.cutCorners(pixels(R.dimen.widget_corner) * scale, isWhole = card == null)
        return (card ?: layout(R.layout.widget_frame)).apply {
            val direction = if (isRtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setInt(android.R.id.background, "setLayoutDirection", direction)
            setImageViewBitmap(R.id.widget_sky, sky)
            removeAllViews(R.id.widget_content)
            addView(R.id.widget_content, content)
            setOnClickPendingIntent(android.R.id.background, openToday)
        }
    }

    /**
     * How many pixels a sky may have. Android refuses a widget whose pictures, in up to four sizes at once, have more
     * than one and a half screens of them.
     */
    private val skyMost: Int = context.resources.displayMetrics.run { widthPixels * heightPixels / 3 }

    private val openToday: PendingIntent by lazy {
        PendingIntent.getActivity(context, ON_TODAY, MainActivity.onToday(context), PendingIntent.FLAG_IMMUTABLE)
    }

    /** Fills the list [view] of the widget [id] with [rows], each with what tells it from the others. */
    fun RemoteViews.setRows(
        @IdRes view: Int,
        id: Int,
        rows: List<Pair<String, RemoteViews>>,
    ) {
        val items = RemoteViewsCompat.RemoteCollectionItems.Builder().setHasStableIds(true)
        rows.forEach { (key, row) -> items.addItem(key.hashCode().toLong(), row) }
        // The looks of a row: plain, passed, and over by his shita.
        items.setViewTypeCount(3)
        RemoteViewsCompat.setRemoteAdapter(context, this, id, view, items.build())
        // A tap on a row never reaches what the list is in.
        setPendingIntentTemplate(view, openToday)
    }

    /** The place of the small arc [top] pixels down, at the end of a widget of [size]. */
    fun arcAtEnd(
        size: SizeF,
        top: Int,
    ): IntRect {
        val (side, width) = pixels(R.dimen.widget_side) to pixels(R.dimen.widget_arc_width)
        val left = if (isRtl) side else pixels(size.width) - side - width
        return IntRect(IntOffset(left, top), IntSize(width, pixels(R.dimen.widget_arc_height)))
    }

    /** What every widget of [size] says before he chose a city. */
    fun message(size: SizeF): RemoteViews {
        val views = layout(R.layout.widget_message)
        val (width, height) = setInside(views, size)
        val words = Words(R.id.widget_message, noPlace.text, R.dimen.widget_text_time, isBold = true, lines = 4)
        stack(views, listOf(words), noPlace.ink.text, width, height, isCentered = true)
        return frame(size, views)
    }

    /** Shows [icon] in [color], or in the layout's own, or no picture without one. */
    fun RemoteViews.setIcon(
        @IdRes view: Int,
        icon: LineIcon?,
        color: Int? = null,
        @DimenRes size: Int = R.dimen.widget_icon,
    ) {
        setViewVisibility(view, if (icon == null) View.GONE else View.VISIBLE)
        if (icon == null) return
        val picture = iconPicture(icon, pixels(size), isRtl).asAndroidBitmap()
        // Only its shape, never to change: a larger one is not kept with the rows of a list, which then fail.
        setImageViewBitmap(view, picture.copy(Bitmap.Config.ALPHA_8, false))
        color?.let { setImageViewColorFilter(view, it) }
    }

    /** A chip with [text] in up to [size] pixels, no wider than [most], with a mark if it [warns] and has room for one. */
    fun chip(
        text: String,
        most: Int,
        warns: Boolean,
        size: Int = most(R.dimen.widget_text),
    ): Chip {
        val edges = 2 * pixels(R.dimen.widget_chip_side)
        val mark = pixels(R.dimen.widget_icon) + pixels(R.dimen.widget_gap_small)
        val hasMark = warns && wide(text, pixels(R.dimen.widget_text_least)) + edges + mark <= most
        val beside = if (hasMark) edges + mark else edges
        val floor = pixels(R.dimen.widget_text_floor)
        val its = (size downTo floor).firstOrNull { wide(text, it) + beside <= most } ?: floor
        return Chip(text, its, wide(text, its) + beside, hasMark)
    }

    /** Puts [chip] into [holder]. */
    fun RemoteViews.addChip(
        @IdRes holder: Int,
        chip: Chip,
        ink: SkyInk,
    ) {
        val views = layout(R.layout.widget_chip)
        views.setImageViewColorFilter(R.id.widget_pill, ink.chip)
        views.setIcon(R.id.widget_warning, LineIcon.WARNING.takeIf { chip.hasMark }, ink.onChip)
        views.write(Words(R.id.widget_left, chip.text, exact = chip.size), ink.onChip)
        addView(holder, views)
    }

    /** What a screen reader says of [text] and what it would miss: struck through, paler, how long is [left]; or null. */
    fun said(
        text: String,
        isOver: Boolean = false,
        isPassed: Boolean = false,
        left: String? = null,
    ): String? {
        val more = listOfNotNull(faces?.over.takeIf { isOver }, faces?.passed.takeIf { isPassed }, left)
        return if (more.isEmpty()) null else (listOf(text) + more).joinToString()
    }

    companion object {
        /** In dp, how high and how wide a widget has room for wide edges. */
        const val TALL = 150f
        const val SLIM = 150f

        /** Of one row of cells it is lower than this. */
        const val ONE_ROW = 110f

        /** Of three cells, whose half is too little for a zman and its time. */
        const val NARROW = 250f

        /** Of four cells: it has room for more than one zman beside another, or for how long is left beside a time. */
        const val WIDE = 272f

        /** Below this share of the size a text would have without what is beside it, that goes on another line. */
        const val MUCH_LARGER = 0.75f

        /** The code of the pending tap, which is 0 for an alert's. */
        private const val ON_TODAY = 1
    }
}

/** What [model] says now, in the look of [context]. On the main thread, as the model is. */
internal fun drawing(
    context: Context,
    model: LuachModel,
    uses24HourClock: Boolean,
    isRtl: Boolean,
    showsTimeLeft: Boolean,
): Drawing {
    val place = model.locations.place
    val glance = place?.let { model.atAGlance(model.now(), it) }
    return composed(context, uses24HourClock) {
        Drawing(
            context,
            glance,
            faces = faces(glance, place, model.shitos.chanukah),
            noPlace = noPlaceFace(),
            isRtl,
            showsTimeLeft,
        )
    }
}

/** How long is left, in [size] pixels on a pill that is [width] pixels wide with all that is on it. */
internal class Chip(
    val text: String,
    val size: Int,
    val width: Int,
    val hasMark: Boolean,
)

/** Clears what is outside of corners of [radius] pixels, or of the upper two if it is not the [isWhole] widget. */
internal fun Bitmap.cutCorners(
    radius: Float,
    isWhole: Boolean,
) {
    val foot = if (isWhole) height.toFloat() else height + radius
    val outside =
        Path().apply {
            addRoundRect(RectF(0f, 0f, width.toFloat(), foot), radius, radius, Path.Direction.CW)
            toggleInverseFillType()
        }
    val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
    Canvas(this).drawPath(outside, clear)
}
