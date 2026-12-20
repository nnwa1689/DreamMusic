package tw.teddream.dreammusic

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

/**
 * Native Android cursor overlay that renders above the WebView.
 * Because clicks are dispatched as real Android [android.view.MotionEvent]s into
 * the WebView, this pierces cross-origin iframes (such as Apple ID sign-in & 2FA modals).
 */
class NativeCursorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var cursorX: Float = -1f
        private set
    var cursorY: Float = -1f
        private set

    private var isClicking = false

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E6FA243C")
        style = Paint.Style.FILL
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#66000000")
        style = Paint.Style.FILL
    }

    init {
        isClickable = false
        isFocusable = false
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (cursorX < 0f || cursorY < 0f) {
            cursorX = w / 2f
            cursorY = h / 2f
        } else {
            clampPosition()
        }
    }

    fun resetToCenter() {
        if (width > 0 && height > 0) {
            cursorX = width / 2f
            cursorY = height / 2f
            invalidate()
        }
    }

    fun moveBy(dx: Float, dy: Float): EdgeHit {
        if (cursorX < 0f || cursorY < 0f) {
            cursorX = width / 2f
            cursorY = height / 2f
        }
        cursorX += dx
        cursorY += dy
        val hit = clampPosition()
        invalidate()
        return hit
    }

    fun triggerClickFeedback() {
        isClicking = true
        invalidate()
        postDelayed({
            isClicking = false
            invalidate()
        }, 140)
    }

    private fun clampPosition(): EdgeHit {
        val margin = 12f
        val maxX = (width - margin).coerceAtLeast(margin)
        val maxY = (height - margin).coerceAtLeast(margin)
        var edge = EdgeHit.NONE
        if (cursorY <= margin + 24f) edge = EdgeHit.TOP
        else if (cursorY >= maxY - 24f) edge = EdgeHit.BOTTOM

        cursorX = cursorX.coerceIn(margin, maxX)
        cursorY = cursorY.coerceIn(margin, maxY)
        return edge
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (visibility != VISIBLE || width == 0 || height == 0) return

        val radius = if (isClicking) 14f else 18f
        canvas.drawCircle(cursorX + 2f, cursorY + 3f, radius + 3f, shadowPaint)
        canvas.drawCircle(cursorX, cursorY, radius, fillPaint)
        canvas.drawCircle(cursorX, cursorY, radius, borderPaint)
    }

    enum class EdgeHit {
        NONE, TOP, BOTTOM
    }
}
