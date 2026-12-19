package com.example.playlistmaker.presentation.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.example.playlistmaker.R
import kotlin.math.min


class PlaybackButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {


    private var isPlaying = false


    private val playBitmap: Bitmap
    private val pauseBitmap: Bitmap


    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = true
    }
    private val imageRect = RectF()

    init {

        val typedArray = context.obtainStyledAttributes(attrs, R.styleable.PlaybackButtonView)
        try {
            val playResId = typedArray.getResourceId(R.styleable.PlaybackButtonView_playIcon, 0)
            val pauseResId = typedArray.getResourceId(R.styleable.PlaybackButtonView_pauseIcon, 0)

            require(playResId != 0) { "PlaybackButtonView: укажите app:playIcon в XML" }
            require(pauseResId != 0) { "PlaybackButtonView: укажите app:pauseIcon в XML" }


            playBitmap = drawableToBitmap(playResId)
            pauseBitmap = drawableToBitmap(pauseResId)
        } finally {

            typedArray.recycle()
        }


        isClickable = true
    }


    fun setPlaying(playing: Boolean) {
        if (isPlaying == playing) return
        isPlaying = playing
        invalidate()
    }


    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        val size = min(w, h).toFloat()
        val left = (w - size) / 2f
        val top = (h - size) / 2f
        imageRect.set(left, top, left + size, top + size) // мутируем, не создаём новый RectF
    }


    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bitmap = if (isPlaying) pauseBitmap else playBitmap

        canvas.drawBitmap(bitmap, null, imageRect, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {

                isPressed = true
                return true
            }
            MotionEvent.ACTION_UP -> {
                isPressed = false

                isPlaying = !isPlaying
                invalidate()
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {

                isPressed = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }


    private fun drawableToBitmap(@DrawableRes resId: Int): Bitmap {
        val drawable = ContextCompat.getDrawable(context, resId)!!.mutate()

                drawable.setTint(themeColor(com.google.android.material.R.attr.colorOnSurface))

        val bitmap = Bitmap.createBitmap(
            drawable.intrinsicWidth.coerceAtLeast(1),
            drawable.intrinsicHeight.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }


    private fun themeColor(attr: Int): Int {
        val typedValue = TypedValue()
        context.theme.resolveAttribute(attr, typedValue, true)
        return typedValue.data
    }
}