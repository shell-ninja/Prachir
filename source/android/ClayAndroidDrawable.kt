package com.prachir

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * Zero-blur, GPU-friendly Android Canvas drawables implementing Prachir's matte-satin
 * Claymorphism over the Light & Dark Luna Clay palette.
 * Strictly zero Gaussian blurs, zero mask filters, zero render effects, and zero window blur flags.
 */
object ClayAndroidDrawable {

    const val FULL_PAGE_DIM_SCRIM: Int = 0x99010E22.toInt()
    const val LIGHT_FULL_PAGE_DIM_SCRIM: Int = 0x66011C40.toInt()
    const val DIALOG_DIM_SCRIM: Int = 0x99010E22.toInt()

    fun createClayCardDrawable(
        cornerRadiusPx: Float,
        density: Float,
        isWarningAccent: Boolean = false,
        isDark: Boolean = true
    ): Drawable = if (isDark) {
        MatteClayDrawable(
            cornerRadiusPx = cornerRadiusPx,
            topLeftColor = 0xFF042E4D.toInt(),
            bottomRightColor = 0xFF042E4D.toInt(),
            highlightColor = 0xFFA7EBF2.toInt(),
            highlightTopAlpha = 0.08f,
            highlightLeftAlpha = 0.05f,
            shadowColor = 0xFF010E22.toInt(),
            shadowBottomAlpha = 0.42f,
            shadowRightAlpha = 0.24f,
            topSpreadPx = 12f * density,
            leftSpreadPx = 10f * density,
            bottomSpreadPx = 16f * density,
            rightSpreadPx = 12f * density,
            rimStrokePx = 1f * density,
            rimColor = 0x26A7EBF2
        )
    } else {
        MatteClayDrawable(
            cornerRadiusPx = cornerRadiusPx,
            topLeftColor = 0xFFF4FBFD.toInt(),
            bottomRightColor = 0xFFF4FBFD.toInt(),
            highlightColor = 0xFFFFFFFF.toInt(),
            highlightTopAlpha = 0.85f,
            highlightLeftAlpha = 0.65f,
            shadowColor = 0xFF244B61.toInt(),
            shadowBottomAlpha = 0.10f,
            shadowRightAlpha = 0.06f,
            topSpreadPx = 12f * density,
            leftSpreadPx = 10f * density,
            bottomSpreadPx = 14f * density,
            rightSpreadPx = 10f * density,
            rimStrokePx = 1f * density,
            rimColor = 0xFFC8E1EB.toInt()
        )
    }

    fun createClayBadgeDrawable(
        cornerRadiusPx: Float,
        density: Float,
        isWarningAccent: Boolean = false,
        isDark: Boolean = true
    ): Drawable = if (isDark) {
        MatteClayDrawable(
            cornerRadiusPx = cornerRadiusPx,
            topLeftColor = 0xFF02233E.toInt(),
            bottomRightColor = 0xFF02233E.toInt(),
            highlightColor = 0xFFA7EBF2.toInt(),
            highlightTopAlpha = 0.14f,
            highlightLeftAlpha = 0.08f,
            shadowColor = 0xFF010E22.toInt(),
            shadowBottomAlpha = 0.40f,
            shadowRightAlpha = 0.22f,
            topSpreadPx = 10f * density,
            leftSpreadPx = 8f * density,
            bottomSpreadPx = 12f * density,
            rightSpreadPx = 8f * density,
            rimStrokePx = 1f * density,
            rimColor = 0x26A7EBF2
        )
    } else {
        MatteClayDrawable(
            cornerRadiusPx = cornerRadiusPx,
            topLeftColor = 0xFFE4F2F6.toInt(),
            bottomRightColor = 0xFFD4EBF2.toInt(),
            highlightColor = 0xFFFFFFFF.toInt(),
            highlightTopAlpha = 0.70f,
            highlightLeftAlpha = 0.50f,
            shadowColor = 0xFF244B61.toInt(),
            shadowBottomAlpha = 0.12f,
            shadowRightAlpha = 0.08f,
            topSpreadPx = 10f * density,
            leftSpreadPx = 8f * density,
            bottomSpreadPx = 12f * density,
            rightSpreadPx = 8f * density,
            rimStrokePx = 1f * density,
            rimColor = 0xFFC8E1EB.toInt()
        )
    }

    fun createClayPillDrawable(
        cornerRadiusPx: Float,
        density: Float,
        isWarningAccent: Boolean = false,
        isDark: Boolean = true
    ): Drawable = if (isDark) {
        MatteClayDrawable(
            cornerRadiusPx = cornerRadiusPx,
            topLeftColor = 0xFF02233E.toInt(),
            bottomRightColor = 0xFF02233E.toInt(),
            highlightColor = 0xFFA7EBF2.toInt(),
            highlightTopAlpha = 0.12f,
            highlightLeftAlpha = 0.08f,
            shadowColor = 0xFF010E22.toInt(),
            shadowBottomAlpha = 0.36f,
            shadowRightAlpha = 0.20f,
            topSpreadPx = 8f * density,
            leftSpreadPx = 8f * density,
            bottomSpreadPx = 10f * density,
            rightSpreadPx = 8f * density
        )
    } else {
        MatteClayDrawable(
            cornerRadiusPx = cornerRadiusPx,
            topLeftColor = 0xFFE4F2F6.toInt(),
            bottomRightColor = 0xFFD4EBF2.toInt(),
            highlightColor = 0xFFFFFFFF.toInt(),
            highlightTopAlpha = 0.65f,
            highlightLeftAlpha = 0.45f,
            shadowColor = 0xFF244B61.toInt(),
            shadowBottomAlpha = 0.10f,
            shadowRightAlpha = 0.06f,
            topSpreadPx = 8f * density,
            leftSpreadPx = 8f * density,
            bottomSpreadPx = 10f * density,
            rightSpreadPx = 8f * density
        )
    }

    fun createClayButtonDrawable(
        cornerRadiusPx: Float,
        density: Float,
        isWarningAccent: Boolean = false,
        isDark: Boolean = true
    ): Drawable = if (isDark) {
        MatteClayDrawable(
            cornerRadiusPx = cornerRadiusPx,
            topLeftColor = 0xFF26658C.toInt(),
            bottomRightColor = 0xFF54ACBF.toInt(),
            highlightColor = 0xFFA7EBF2.toInt(),
            highlightTopAlpha = 0.26f,
            highlightLeftAlpha = 0.14f,
            shadowColor = 0xFF010E22.toInt(),
            shadowBottomAlpha = 0.44f,
            shadowRightAlpha = 0.24f,
            topSpreadPx = 14f * density,
            leftSpreadPx = 12f * density,
            bottomSpreadPx = 16f * density,
            rightSpreadPx = 12f * density
        )
    } else {
        MatteClayDrawable(
            cornerRadiusPx = cornerRadiusPx,
            topLeftColor = 0xFF1B5478.toInt(),
            bottomRightColor = 0xFF26658C.toInt(),
            highlightColor = 0xFFFFFFFF.toInt(),
            highlightTopAlpha = 0.24f,
            highlightLeftAlpha = 0.12f,
            shadowColor = 0xFF011C40.toInt(),
            shadowBottomAlpha = 0.28f,
            shadowRightAlpha = 0.18f,
            topSpreadPx = 14f * density,
            leftSpreadPx = 12f * density,
            bottomSpreadPx = 16f * density,
            rightSpreadPx = 12f * density
        )
    }

    fun createRecessedTrackDrawable(
        cornerRadiusPx: Float,
        density: Float,
        isDark: Boolean = true
    ): Drawable = MatteRecessedWellDrawable(
        cornerRadiusPx = cornerRadiusPx,
        density = density,
        isDark = isDark
    )

    private fun withAlpha(color: Int, alphaFraction: Float): Int {
        val a = (alphaFraction.coerceIn(0f, 1f) * 255f).toInt()
        return (a shl 24) or (color and 0x00FFFFFF)
    }

    private class MatteClayDrawable(
        private val cornerRadiusPx: Float,
        private val topLeftColor: Int,
        private val bottomRightColor: Int,
        private val highlightColor: Int,
        private val highlightTopAlpha: Float,
        private val highlightLeftAlpha: Float,
        private val shadowColor: Int,
        private val shadowBottomAlpha: Float,
        private val shadowRightAlpha: Float,
        private val topSpreadPx: Float,
        private val leftSpreadPx: Float,
        private val bottomSpreadPx: Float,
        private val rightSpreadPx: Float,
        private val rimStrokePx: Float = 0f,
        private val rimColor: Int = 0x00000000
    ) : Drawable() {

        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val topCushionPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val leftCushionPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val bottomCushionPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rightCushionPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = rimStrokePx
            color = rimColor
        }
        private val bodyRect = RectF()
        private val clipPath = Path()
        private var topH = 0f
        private var leftW = 0f
        private var botH = 0f
        private var rightW = 0f

        override fun onBoundsChange(bounds: Rect) {
            super.onBoundsChange(bounds)
            val w = bounds.width().toFloat().coerceAtLeast(1f)
            val h = bounds.height().toFloat().coerceAtLeast(1f)
            bodyRect.set(bounds)
            clipPath.reset()
            clipPath.addRoundRect(bodyRect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)

            topH = topSpreadPx.coerceAtMost(h * 0.65f)
            leftW = leftSpreadPx.coerceAtMost(w * 0.55f)
            botH = bottomSpreadPx.coerceAtMost(h * 0.65f)
            rightW = rightSpreadPx.coerceAtMost(w * 0.55f)

            bodyPaint.shader = LinearGradient(
                bodyRect.left,
                bodyRect.top,
                bodyRect.right,
                bodyRect.bottom,
                intArrayOf(topLeftColor, bottomRightColor),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )

            topCushionPaint.shader = LinearGradient(
                0f,
                bodyRect.top,
                0f,
                bodyRect.top + topH,
                intArrayOf(
                    withAlpha(highlightColor, highlightTopAlpha),
                    withAlpha(highlightColor, highlightTopAlpha * 0.35f),
                    0x00000000
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )

            leftCushionPaint.shader = LinearGradient(
                bodyRect.left,
                0f,
                bodyRect.left + leftW,
                0f,
                intArrayOf(
                    withAlpha(highlightColor, highlightLeftAlpha),
                    withAlpha(highlightColor, highlightLeftAlpha * 0.35f),
                    0x00000000
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )

            bottomCushionPaint.shader = LinearGradient(
                0f,
                (bodyRect.bottom - botH).coerceAtLeast(bodyRect.top),
                0f,
                bodyRect.bottom,
                intArrayOf(
                    0x00000000,
                    withAlpha(shadowColor, shadowBottomAlpha * 0.42f),
                    withAlpha(shadowColor, shadowBottomAlpha)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )

            rightCushionPaint.shader = LinearGradient(
                (bodyRect.right - rightW).coerceAtLeast(bodyRect.left),
                0f,
                bodyRect.right,
                0f,
                intArrayOf(
                    0x00000000,
                    withAlpha(shadowColor, shadowRightAlpha * 0.42f),
                    withAlpha(shadowColor, shadowRightAlpha)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        override fun draw(canvas: Canvas) {
            val saved = canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawRoundRect(bodyRect, cornerRadiusPx, cornerRadiusPx, bodyPaint)
            if (topH > 0f) {
                canvas.drawRect(bodyRect.left, bodyRect.top, bodyRect.right, bodyRect.top + topH, topCushionPaint)
            }
            if (leftW > 0f) {
                canvas.drawRect(bodyRect.left, bodyRect.top, bodyRect.left + leftW, bodyRect.bottom, leftCushionPaint)
            }
            if (botH > 0f) {
                canvas.drawRect(
                    bodyRect.left,
                    (bodyRect.bottom - botH).coerceAtLeast(bodyRect.top),
                    bodyRect.right,
                    bodyRect.bottom,
                    bottomCushionPaint
                )
            }
            if (rightW > 0f) {
                canvas.drawRect(
                    (bodyRect.right - rightW).coerceAtLeast(bodyRect.left),
                    bodyRect.top,
                    bodyRect.right,
                    bodyRect.bottom,
                    rightCushionPaint
                )
            }
            if (rimStrokePx > 0f) {
                val half = rimStrokePx * 0.5f
                canvas.drawRoundRect(
                    bodyRect.left + half,
                    bodyRect.top + half,
                    bodyRect.right - half,
                    bodyRect.bottom - half,
                    (cornerRadiusPx - half).coerceAtLeast(0f),
                    (cornerRadiusPx - half).coerceAtLeast(0f),
                    rimPaint
                )
            }
            canvas.restoreToCount(saved)
        }

        override fun setAlpha(alpha: Int) {
            bodyPaint.alpha = alpha
            topCushionPaint.alpha = alpha
            leftCushionPaint.alpha = alpha
            bottomCushionPaint.alpha = alpha
            rightCushionPaint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            bodyPaint.colorFilter = colorFilter
            topCushionPaint.colorFilter = colorFilter
            leftCushionPaint.colorFilter = colorFilter
            bottomCushionPaint.colorFilter = colorFilter
            rightCushionPaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class MatteRecessedWellDrawable(
        private val cornerRadiusPx: Float,
        private val density: Float,
        private val isDark: Boolean = true
    ) : Drawable() {
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) 0xFF02233E.toInt() else 0xFFD4EBF2.toInt()
        }
        private val topShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val leftShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val botLightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()
        private val clipPath = Path()
        private var topH = 0f
        private var leftW = 0f
        private var botH = 0f

        override fun onBoundsChange(bounds: Rect) {
            super.onBoundsChange(bounds)
            val w = bounds.width().toFloat().coerceAtLeast(1f)
            val h = bounds.height().toFloat().coerceAtLeast(1f)
            rect.set(bounds)
            clipPath.reset()
            clipPath.addRoundRect(rect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)

            topH = (12f * density).coerceAtMost(h * 0.55f)
            leftW = (10f * density).coerceAtMost(w * 0.45f)
            botH = (8f * density).coerceAtMost(h * 0.45f)

            val topColors = if (isDark) {
                intArrayOf(0x66010E22, 0x22010E22, 0x00000000)
            } else {
                intArrayOf(0x24011C40, 0x0C011C40, 0x00000000)
            }
            val leftColors = if (isDark) {
                intArrayOf(0x4D010E22, 0x1A010E22, 0x00000000)
            } else {
                intArrayOf(0x1C011C40, 0x0A011C40, 0x00000000)
            }
            val botHighlight = if (isDark) 0x14A7EBF2 else 0x66FFFFFF

            topShadowPaint.shader = LinearGradient(
                0f,
                rect.top,
                0f,
                rect.top + topH,
                topColors,
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            leftShadowPaint.shader = LinearGradient(
                rect.left,
                0f,
                rect.left + leftW,
                0f,
                leftColors,
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            botLightPaint.shader = LinearGradient(
                0f,
                (rect.bottom - botH).coerceAtLeast(rect.top),
                0f,
                rect.bottom,
                intArrayOf(0x00000000, botHighlight),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        override fun draw(canvas: Canvas) {
            val saved = canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, fillPaint)
            if (topH > 0f) {
                canvas.drawRect(rect.left, rect.top, rect.right, rect.top + topH, topShadowPaint)
            }
            if (leftW > 0f) {
                canvas.drawRect(rect.left, rect.top, rect.left + leftW, rect.bottom, leftShadowPaint)
            }
            if (botH > 0f) {
                canvas.drawRect(
                    rect.left,
                    (rect.bottom - botH).coerceAtLeast(rect.top),
                    rect.right,
                    rect.bottom,
                    botLightPaint
                )
            }
            canvas.restoreToCount(saved)
        }

        override fun setAlpha(alpha: Int) {
            fillPaint.alpha = alpha
            topShadowPaint.alpha = alpha
            leftShadowPaint.alpha = alpha
            botLightPaint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            fillPaint.colorFilter = colorFilter
            topShadowPaint.colorFilter = colorFilter
            leftShadowPaint.colorFilter = colorFilter
            botLightPaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
