package com.pictool.privacywatermark

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.random.Random

/**
 * 水印绘制。预览与导出共用本函数：
 * 预览时把画布按预览尺寸/图片尺寸缩放，导出时 1:1 绘制，构图因此完全一致。
 *
 * 所有尺寸都以图片宽度为基准（比例值），与图片实际像素无关。
 */
object WatermarkRenderer {

    /** 默认颜色：中灰 */
    const val COLOR_GRAY = 0x808080

    /** 统一的不透明度（40%），太淡会跟浅色背景糊在一起 */
    const val ALPHA = 0x66

    private const val TEXT_SIZE_RATIO = 0.032f   // 字号 ≈ 图宽的 3.2%（比 2.4% 大三分之一）
    private const val COL_GAP_RATIO = 0.13f      // 列间距
    private const val ROW_STEP_RATIO = 0.16f     // 行距（对照样图约 0.163）
    private const val BASE_ANGLE = -15f          // 倾斜角
    private const val ANGLE_JITTER = 3f          // 每枚随机 ±3°
    private const val POSITION_JITTER = 0.15f    // 每枚随机偏移 ±15% 格距

    fun draw(
        canvas: Canvas,
        imageWidth: Int,
        imageHeight: Int,
        text: String,
        colorRgb: Int = COLOR_GRAY
    ) {
        if (text.isBlank() || imageWidth <= 0 || imageHeight <= 0) return

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (ALPHA shl 24) or (colorRgb and 0xFFFFFF)
            textSize = imageWidth * TEXT_SIZE_RATIO
            typeface = Typeface.DEFAULT
        }

        val fontMetrics = paint.fontMetrics
        val textWidth = paint.measureText(text)
        val colStep = textWidth + imageWidth * COL_GAP_RATIO
        val rowStep = imageWidth * ROW_STEP_RATIO

        // 文案内容决定随机种子：同一文案、同一张图，预览与导出的排布一致。
        val random = Random(text.hashCode())

        var row = 0
        var baseY = -rowStep
        while (baseY < imageHeight + rowStep) {
            val stagger = if (row % 2 == 1) colStep / 2f else 0f
            var baseX = -colStep + stagger
            while (baseX < imageWidth + colStep) {
                val jitterX = (random.nextFloat() * 2f - 1f) * colStep * POSITION_JITTER
                val jitterY = (random.nextFloat() * 2f - 1f) * rowStep * POSITION_JITTER
                val angle = BASE_ANGLE + (random.nextFloat() * 2f - 1f) * ANGLE_JITTER

                canvas.save()
                canvas.translate(baseX + jitterX, baseY + jitterY)
                canvas.rotate(angle)
                canvas.drawText(text, 0f, -fontMetrics.ascent, paint)
                canvas.restore()

                baseX += colStep
            }
            row++
            baseY += rowStep
        }
    }
}
