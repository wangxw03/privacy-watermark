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

    /**
     * 默认不透明度 80%。
     * 早期设为 40% 时，纯黑在白色证件上合成后只有 RGB 153，看上去像灰色；
     * 提到 80% 后黑色合成约 51（真正的黑），灰色 0x808080 合成约 153（恰好是原来黑色的观感）。
     */
    const val DEFAULT_ALPHA = 0.80f

    /** 默认字号：图宽的 3.2%（对应「中」档） */
    const val DEFAULT_TEXT_SIZE_RATIO = 0.032f

    /**
     * 行距、列距相对字号的比例。
     * 字号放大时网格必须同步放大，否则上下两行文字会叠在一起糊成一片。
     * 这两个系数由原固定值 0.16 / 0.13 除以原字号 0.032 得来，「中」档观感与之前完全一致。
     */
    private const val ROW_STEP_FACTOR = 5.0f
    private const val COL_GAP_FACTOR = 4.0625f

    private const val BASE_ANGLE = -15f          // 倾斜角
    private const val ANGLE_JITTER = 3f          // 每枚随机 ±3°
    private const val POSITION_JITTER = 0.15f    // 每枚随机偏移 ±15% 格距

    /**
     * @param textSizeRatio 字号占图片宽度的比例
     * @param alpha 不透明度，0f..1f
     */
    fun draw(
        canvas: Canvas,
        imageWidth: Int,
        imageHeight: Int,
        text: String,
        colorRgb: Int = COLOR_GRAY,
        textSizeRatio: Float = DEFAULT_TEXT_SIZE_RATIO,
        alpha: Float = DEFAULT_ALPHA
    ) {
        if (text.isBlank() || imageWidth <= 0 || imageHeight <= 0) return
        if (alpha <= 0f) return

        val alphaInt = (alpha.coerceIn(0f, 1f) * 255f).toInt()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (alphaInt shl 24) or (colorRgb and 0xFFFFFF)
            textSize = imageWidth * textSizeRatio
            typeface = Typeface.DEFAULT
        }

        val fontMetrics = paint.fontMetrics
        val textWidth = paint.measureText(text)
        val colStep = textWidth + imageWidth * textSizeRatio * COL_GAP_FACTOR
        val rowStep = imageWidth * textSizeRatio * ROW_STEP_FACTOR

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
