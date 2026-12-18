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

/**
 * Кнопка управления воспроизведением с двумя состояниями:
 *  - isPlaying = true  → рисуем изображение «Пауза» (трек играет);
 *  - isPlaying = false → рисуем изображение «Играть» (не начато / пауза / завершено).
 *
 * Изображения обоих состояний задаются в XML через app:playIcon / app:pauseIcon.
 */
class PlaybackButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // Текущее состояние кнопки
    private var isPlaying = false

    // Bitmap создаются ОДИН раз в init — в onDraw() аллокации запрещены
    private val playBitmap: Bitmap
    private val pauseBitmap: Bitmap

    // Всё для рисования тоже создаётся заранее
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = true // сглаживание при масштабировании
    }
    private val imageRect = RectF() // координаты посчитаем в onSizeChanged()

    init {
        // 1. Читаем атрибуты, заданные в файле вёрстки
        val typedArray = context.obtainStyledAttributes(attrs, R.styleable.PlaybackButtonView)
        try {
            val playResId = typedArray.getResourceId(R.styleable.PlaybackButtonView_playIcon, 0)
            val pauseResId = typedArray.getResourceId(R.styleable.PlaybackButtonView_pauseIcon, 0)

            require(playResId != 0) { "PlaybackButtonView: укажите app:playIcon в XML" }
            require(pauseResId != 0) { "PlaybackButtonView: укажите app:pauseIcon в XML" }

            // 2. Конвертируем drawable в Bitmap (работает и для векторов!)
            playBitmap = drawableToBitmap(playResId)
            pauseBitmap = drawableToBitmap(pauseResId)
        } finally {
            // TypedArray берётся из пула — обязательно возвращаем
            typedArray.recycle()
        }

        // View воспринимается как кнопка (в т.ч. TalkBack)
        isClickable = true
    }

    /**
     * Публичный метод для Fragment/ViewModel.
     * Позволяет задать состояние ИЗВНЕ: например, когда трек доиграл сам
     * (setOnCompletionListener → stopPlayback() → isPlaying = false в LiveData).
     */
    fun setPlaying(playing: Boolean) {
        if (isPlaying == playing) return // защита от лишней перерисовки
        isPlaying = playing
        invalidate() // запланировать новый вызов onDraw()
    }

    // Размеры View известны только здесь — считаем RectF один раз,
    // а не на каждом кадре (требование задания)
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        // Центрированный квадрат по меньшей стороне:
        // кнопка не сплющится, даже если w != h
        val size = min(w, h).toFloat()
        val left = (w - size) / 2f
        val top = (h - size) / 2f
        imageRect.set(left, top, left + size, top + size) // мутируем, не создаём новый RectF
    }

    // Только отрисовка. НИКАКИХ новых объектов здесь:
    // метод вызывается десятки раз в секунду, аллокации → GC → лаги
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bitmap = if (isPlaying) pauseBitmap else playBitmap
        // src = null → рисуем bitmap целиком, масштабируя в imageRect
        canvas.drawBitmap(bitmap, null, imageRect, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                // «Забираем» жест себе: без true здесь ACTION_UP мы не получим.
                // isPressed = true включает ripple-фон из XML (super не вызываем,
                // поэтому pressed-состояние выставляем сами)
                isPressed = true
                return true
            }
            MotionEvent.ACTION_UP -> {
                isPressed = false
                // Палец поднят — по условию это и есть «нажатие»
                isPlaying = !isPlaying // мгновенная визуальная реакция
                invalidate()
                performClick() // вызовет стандартный setOnClickListener фрагмента
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                // Жест перехватил родитель (например, скролл) — снимаем нажатие
                isPressed = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    /**
     * Конвертация ЛЮБОГО drawable (включая векторный) в Bitmap.
     * BitmapFactory.decodeResource здесь НЕ подходит — он вернёт null
     * для vector drawable, а ic_play/ic_pause у нас именно векторные.
     */
    private fun drawableToBitmap(@DrawableRes resId: Int): Bitmap {
        val drawable = ContextCompat.getDrawable(context, resId)!!.mutate()

        // Ключевой момент для соответствия макетам:
        // ic_play/ic_pause белые, в XML их красил app:tint="?attr/colorOnSurface".
        // Повторяем тот же тинт: день → тёмный круг (#1A1B22), ночь → белый.
        drawable.setTint(themeColor(com.google.android.material.R.attr.colorOnSurface))

        val bitmap = Bitmap.createBitmap(
            drawable.intrinsicWidth.coerceAtLeast(1),
            drawable.intrinsicHeight.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas) // drawable сам рисует себя на нашем canvas
        return bitmap
    }

    // Тот же приём, что уже используется в вашем PlayerFragment.themeColor()
    private fun themeColor(attr: Int): Int {
        val typedValue = TypedValue()
        context.theme.resolveAttribute(attr, typedValue, true)
        return typedValue.data
    }
}