package com.geng.mamba.helper

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import androidx.core.content.ContextCompat
import com.geng.mamba.R
import kotlin.math.min

/**
 * Zeichnet kleine, displayunabhaengige Skizzen fuer die einzelnen How-to-Schritte.
 */
class HowToIllustrationView(
    context: Context,
    private val mode: Mode
) : View(context) {

    enum class Mode {
        GOAL,
        DIFFICULTY,
        CONTROLS,
        DANGER,
        TRAPS,
        BONUS,
        PAUSE,
        STAGES,
        CONTINUE_GAME,
        HIGHSCORE
    }

    private val ink = color(R.color.mamba_ink)
    private val paper = color(R.color.mamba_paper)
    private val blue = color(R.color.mamba_blue)
    private val gridBlue = color(R.color.mamba_grid_blue)
    private val green = color(R.color.mamba_green)
    private val greenDark = color(R.color.mamba_green_dark)
    private val yellow = color(R.color.mamba_yellow)
    private val orange = color(R.color.mamba_orange)
    private val red = color(R.color.game_red)
    private val pink = color(R.color.mamba_pink)
    private val mambaHead = color(R.color.mamba_head)
    private val mambaHighlight = color(R.color.mamba_highlight)
    private val white = color(R.color.white)
    private val spiderBody = 0xFF303034.toInt()
    private val casualTypeface = Typeface.create("casual", Typeface.BOLD)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) {
            return
        }
        when (mode) {
            Mode.GOAL -> drawGoal(canvas)
            Mode.DIFFICULTY -> drawDifficulty(canvas)
            Mode.CONTROLS -> drawControls(canvas)
            Mode.DANGER -> drawDanger(canvas)
            Mode.TRAPS -> drawTraps(canvas)
            Mode.BONUS -> drawBonus(canvas)
            Mode.PAUSE -> drawPause(canvas)
            Mode.STAGES -> drawStages(canvas)
            Mode.CONTINUE_GAME -> drawContinue(canvas)
            Mode.HIGHSCORE -> drawHighscore(canvas)
        }
    }

    private fun drawGoal(canvas: Canvas) {
        val board = RectF(x(0.10f), y(0.06f), x(0.90f), y(0.78f))
        drawBoard(canvas, board)

        val captured = Path().apply {
            moveTo(board.left, board.bottom)
            lineTo(board.left, y(0.43f))
            lineTo(x(0.43f), y(0.43f))
            lineTo(x(0.43f), board.bottom)
            close()
        }
        canvas.drawPath(captured, fill(blue, 105))
        val trail = Path().apply {
            moveTo(x(0.43f), board.bottom)
            lineTo(x(0.43f), y(0.43f))
            lineTo(x(0.61f), y(0.43f))
            lineTo(x(0.61f), board.bottom)
        }
        canvas.drawPath(trail, stroke(greenDark, line(0.018f)))
        drawSpider(canvas, x(0.61f), board.bottom, size(0.052f))
        drawMamba(canvas, RectF(x(0.52f), y(0.14f), x(0.84f), y(0.34f)))

        val bar = RectF(x(0.15f), y(0.86f), x(0.85f), y(0.96f))
        canvas.drawRoundRect(bar, size(0.018f), size(0.018f), fill(paper))
        canvas.drawRoundRect(
            RectF(bar.left, bar.top, bar.left + bar.width() * 0.68f, bar.bottom),
            size(0.018f),
            size(0.018f),
            fill(green)
        )
        canvas.drawRoundRect(bar, size(0.018f), size(0.018f), stroke(ink, line(0.008f)))
        drawText(canvas, "68%", bar.centerX(), bar.centerY(), size(0.055f), ink)
    }

    private fun drawDifficulty(canvas: Canvas) {
        val values = listOf(0.50f, 0.60f, 0.70f)
        val colors = listOf(green, yellow, red)
        val lives = listOf(2, 1, 0)
        values.forEachIndexed { index, value ->
            val centerY = y(0.20f + index * 0.31f)
            val bar = RectF(x(0.10f), centerY - y(0.075f), x(0.70f), centerY + y(0.075f))
            canvas.drawRoundRect(bar, size(0.018f), size(0.018f), fill(paper))
            canvas.drawRoundRect(
                RectF(bar.left, bar.top, bar.left + bar.width() * value, bar.bottom),
                size(0.018f),
                size(0.018f),
                fill(colors[index])
            )
            canvas.drawRoundRect(bar, size(0.018f), size(0.018f), stroke(ink, line(0.007f)))
            drawText(canvas, "${(value * 100).toInt()}%", bar.centerX(), centerY, size(0.050f), ink)
            if (lives[index] == 0) {
                drawText(canvas, "0", x(0.84f), centerY, size(0.065f), ink)
            } else {
                repeat(lives[index]) { heartIndex ->
                    drawHeart(
                        canvas,
                        x(0.79f + heartIndex * 0.10f),
                        centerY,
                        size(0.052f),
                        pink
                    )
                }
            }
        }
    }

    private fun drawControls(canvas: Canvas) {
        val board = RectF(x(0.12f), y(0.07f), x(0.88f), y(0.93f))
        drawBoard(canvas, board)
        val centerX = board.centerX()
        val centerY = board.centerY()
        drawSpider(canvas, centerX, centerY, size(0.060f))
        drawArrow(canvas, centerX, centerY - size(0.08f), centerX, board.top + size(0.08f), greenDark)
        drawArrow(canvas, centerX, centerY + size(0.08f), centerX, board.bottom - size(0.08f), greenDark)
        drawArrow(canvas, centerX - size(0.08f), centerY, board.left + size(0.08f), centerY, greenDark)
        drawArrow(canvas, centerX + size(0.08f), centerY, board.right - size(0.08f), centerY, greenDark)
        canvas.drawCircle(x(0.73f), y(0.72f), size(0.034f), fill(orange, 175))
        drawArrow(canvas, x(0.69f), y(0.79f), x(0.82f), y(0.62f), orange)
    }

    private fun drawDanger(canvas: Canvas) {
        val board = RectF(x(0.10f), y(0.06f), x(0.90f), y(0.94f))
        drawBoard(canvas, board)
        val trail = Path().apply {
            moveTo(x(0.28f), board.bottom)
            lineTo(x(0.28f), y(0.38f))
            lineTo(x(0.66f), y(0.38f))
            lineTo(x(0.66f), y(0.20f))
        }
        canvas.drawPath(trail, stroke(greenDark, line(0.019f)))
        drawSpider(canvas, x(0.66f), y(0.20f), size(0.052f))
        drawMamba(canvas, RectF(x(0.18f), y(0.30f), x(0.82f), y(0.65f)))
        drawCross(canvas, x(0.48f), y(0.38f), size(0.065f), red)
        drawCross(canvas, x(0.69f), y(0.23f), size(0.055f), red)
    }

    private fun drawTraps(canvas: Canvas) {
        val board = RectF(x(0.10f), y(0.06f), x(0.90f), y(0.94f))
        drawBoard(canvas, board)

        canvas.drawCircle(x(0.24f), y(0.27f), size(0.080f), fill(orange, 80))
        canvas.drawCircle(x(0.24f), y(0.27f), size(0.055f), stroke(orange, line(0.014f)))
        drawText(canvas, "!", x(0.24f), y(0.27f), size(0.085f), ink)
        drawArrow(canvas, x(0.32f), y(0.27f), x(0.45f), y(0.27f), orange)

        canvas.drawCircle(x(0.55f), y(0.27f), size(0.070f), fill(yellow, 190))
        canvas.drawCircle(x(0.55f), y(0.27f), size(0.070f), stroke(ink, line(0.008f)))
        drawSnailSketch(canvas, x(0.55f), y(0.27f), size(0.055f))

        canvas.drawCircle(x(0.32f), y(0.65f), size(0.073f), fill(pink, 180))
        canvas.drawCircle(x(0.32f), y(0.65f), size(0.073f), stroke(ink, line(0.008f)))
        drawScissorsSketch(canvas, x(0.32f), y(0.65f), size(0.055f))

        canvas.drawCircle(x(0.70f), y(0.65f), size(0.073f), fill(blue, 180))
        canvas.drawCircle(x(0.70f), y(0.65f), size(0.073f), stroke(ink, line(0.008f)))
        drawText(canvas, "?", x(0.70f), y(0.65f), size(0.080f), ink)
        drawMamba(canvas, RectF(x(0.54f), y(0.39f), x(0.84f), y(0.52f)))
        drawCross(canvas, x(0.70f), y(0.52f), size(0.050f), orange)
    }

    private fun drawBonus(canvas: Canvas) {
        val board = RectF(x(0.10f), y(0.06f), x(0.90f), y(0.94f))
        drawBoard(canvas, board)

        canvas.drawCircle(x(0.24f), y(0.28f), size(0.082f), fill(yellow, 210))
        canvas.drawCircle(x(0.24f), y(0.28f), size(0.082f), stroke(ink, line(0.008f)))
        drawText(canvas, "G", x(0.24f), y(0.28f), size(0.075f), orange)
        drawSpider(canvas, x(0.43f), y(0.28f), size(0.050f))
        drawArrow(canvas, x(0.37f), y(0.28f), x(0.29f), y(0.28f), greenDark)

        val comboCard = RectF(x(0.50f), y(0.16f), x(0.84f), y(0.39f))
        canvas.drawRoundRect(comboCard, size(0.020f), size(0.020f), fill(paper))
        canvas.drawRoundRect(comboCard, size(0.020f), size(0.020f), stroke(ink, line(0.007f)))
        drawText(canvas, "COMBO", comboCard.centerX(), y(0.24f), size(0.048f), ink)
        drawText(canvas, "x3", comboCard.centerX(), y(0.33f), size(0.070f), greenDark)

        val missionCard = RectF(x(0.17f), y(0.57f), x(0.83f), y(0.86f))
        canvas.drawRoundRect(missionCard, size(0.022f), size(0.022f), fill(blue, 95))
        canvas.drawRoundRect(missionCard, size(0.022f), size(0.022f), stroke(ink, line(0.008f)))
        drawText(canvas, "MISSION", missionCard.centerX(), y(0.67f), size(0.052f), ink)
        drawText(canvas, "GOLD  +  AREA", missionCard.centerX(), y(0.78f), size(0.045f), greenDark)
    }

    private fun drawSnailSketch(canvas: Canvas, centerX: Float, centerY: Float, radius: Float) {
        canvas.drawOval(
            RectF(centerX - radius * 0.60f, centerY + radius * 0.05f, centerX + radius * 0.62f, centerY + radius * 0.45f),
            fill(white)
        )
        canvas.drawOval(
            RectF(centerX - radius * 0.60f, centerY + radius * 0.05f, centerX + radius * 0.62f, centerY + radius * 0.45f),
            stroke(ink, line(0.007f))
        )
        canvas.drawCircle(centerX - radius * 0.18f, centerY - radius * 0.10f, radius * 0.42f, fill(yellow))
        canvas.drawCircle(centerX - radius * 0.18f, centerY - radius * 0.10f, radius * 0.42f, stroke(ink, line(0.007f)))
        val spiral = Path().apply {
            for (index in 0..26) {
                val t = index / 26f
                val angle = t * 4.2f * kotlin.math.PI.toFloat()
                val r = radius * (0.06f + 0.27f * t)
                val px = centerX - radius * 0.18f + kotlin.math.cos(angle) * r
                val py = centerY - radius * 0.10f + kotlin.math.sin(angle) * r
                if (index == 0) moveTo(px, py) else lineTo(px, py)
            }
        }
        canvas.drawPath(spiral, stroke(ink, line(0.006f)))
    }

    private fun drawScissorsSketch(canvas: Canvas, centerX: Float, centerY: Float, radius: Float) {
        val paint = stroke(ink, line(0.010f))
        canvas.drawLine(centerX, centerY, centerX - radius * 0.55f, centerY - radius * 0.55f, paint)
        canvas.drawLine(centerX, centerY, centerX + radius * 0.55f, centerY - radius * 0.55f, paint)
        canvas.drawLine(centerX, centerY, centerX - radius * 0.40f, centerY + radius * 0.45f, paint)
        canvas.drawLine(centerX, centerY, centerX + radius * 0.40f, centerY + radius * 0.45f, paint)
        canvas.drawCircle(centerX - radius * 0.48f, centerY + radius * 0.55f, radius * 0.16f, fill(pink))
        canvas.drawCircle(centerX + radius * 0.48f, centerY + radius * 0.55f, radius * 0.16f, fill(pink))
        canvas.drawCircle(centerX - radius * 0.48f, centerY + radius * 0.55f, radius * 0.16f, stroke(ink, line(0.007f)))
        canvas.drawCircle(centerX + radius * 0.48f, centerY + radius * 0.55f, radius * 0.16f, stroke(ink, line(0.007f)))
    }

    private fun drawPause(canvas: Canvas) {
        val leftPanel = RectF(x(0.07f), y(0.12f), x(0.47f), y(0.88f))
        val rightPanel = RectF(x(0.53f), y(0.12f), x(0.93f), y(0.88f))
        listOf(leftPanel, rightPanel).forEach { panel ->
            canvas.drawRoundRect(panel, size(0.025f), size(0.025f), fill(paper))
            canvas.drawRoundRect(panel, size(0.025f), size(0.025f), stroke(ink, line(0.007f)))
        }

        canvas.drawCircle(x(0.20f), y(0.35f), size(0.040f), fill(blue, 170))
        canvas.drawCircle(x(0.30f), y(0.35f), size(0.040f), fill(blue, 95))
        drawText(canvas, "2x", leftPanel.centerX(), y(0.58f), size(0.065f), ink)
        drawPauseSymbol(canvas, leftPanel.centerX(), y(0.73f), size(0.08f), greenDark)

        canvas.drawCircle(x(0.65f), y(0.35f), size(0.042f), fill(yellow))
        canvas.drawCircle(x(0.81f), y(0.35f), size(0.042f), fill(yellow))
        drawPauseSymbol(canvas, rightPanel.centerX(), y(0.56f), size(0.09f), greenDark)
        drawText(canvas, "3  2  1", rightPanel.centerX(), y(0.76f), size(0.055f), ink)
    }

    private fun drawStages(canvas: Canvas) {
        val centersX = listOf(0.18f, 0.50f, 0.82f)
        val centersY = listOf(0.30f, 0.72f)
        val colors = listOf(green, blue, yellow, orange, pink, gridBlue)
        repeat(6) { index ->
            val centerX = centersX[index % centersX.size]
            val centerY = centersY[index / centersX.size]
            val rect = RectF(
                x(centerX - 0.105f),
                y(centerY - 0.16f),
                x(centerX + 0.105f),
                y(centerY + 0.16f)
            )
            val path = when (index) {
                0 -> Path().apply { addRect(rect, Path.Direction.CW) }
                1 -> uShape(rect)
                2 -> hShape(rect)
                3 -> plusShape(rect)
                4 -> eShape(rect)
                else -> zigzagShape(rect)
            }
            canvas.drawPath(path, fill(colors[index], 100))
            canvas.drawPath(path, stroke(ink, line(0.008f)))
        }
    }

    private fun drawContinue(canvas: Canvas) {
        drawArrow(canvas, x(0.18f), y(0.34f), x(0.07f), y(0.34f), ink)
        val save = RectF(x(0.25f), y(0.18f), x(0.48f), y(0.50f))
        canvas.drawRoundRect(save, size(0.018f), size(0.018f), fill(yellow))
        canvas.drawRoundRect(save, size(0.018f), size(0.018f), stroke(ink, line(0.008f)))
        canvas.drawRect(x(0.30f), y(0.22f), x(0.43f), y(0.31f), fill(ink))
        canvas.drawCircle(x(0.365f), y(0.42f), size(0.035f), stroke(ink, line(0.010f)))
        drawArrow(canvas, x(0.51f), y(0.34f), x(0.61f), y(0.34f), greenDark)

        val button = RectF(x(0.63f), y(0.19f), x(0.94f), y(0.49f))
        canvas.drawRoundRect(button, size(0.020f), size(0.020f), fill(yellow))
        canvas.drawRoundRect(button, size(0.020f), size(0.020f), stroke(ink, line(0.008f)))
        val play = Path().apply {
            moveTo(x(0.72f), y(0.25f))
            lineTo(x(0.72f), y(0.43f))
            lineTo(x(0.87f), y(0.34f))
            close()
        }
        canvas.drawPath(play, fill(greenDark))

        val oldShape = RectF(x(0.30f), y(0.62f), x(0.52f), y(0.90f))
        canvas.drawRect(oldShape, fill(blue, 90))
        canvas.drawRect(oldShape, stroke(ink, line(0.008f)))
        drawArrow(canvas, x(0.55f), y(0.76f), x(0.68f), y(0.76f), ink)
        val newShape = RectF(x(0.71f), y(0.62f), x(0.90f), y(0.90f))
        canvas.drawPath(uShape(newShape), fill(green, 100))
        canvas.drawPath(uShape(newShape), stroke(ink, line(0.008f)))
        drawCross(canvas, x(0.51f), y(0.76f), size(0.055f), red)
    }

    private fun drawHighscore(canvas: Canvas) {
        val tabs = listOf(green, yellow, red)
        tabs.forEachIndexed { index, tabColor ->
            val left = x(0.08f + index * 0.29f)
            val tab = RectF(left, y(0.09f), left + x(0.25f), y(0.25f))
            canvas.drawRoundRect(tab, size(0.018f), size(0.018f), fill(tabColor))
            canvas.drawRoundRect(tab, size(0.018f), size(0.018f), stroke(ink, line(0.006f)))
        }
        val table = RectF(x(0.10f), y(0.34f), x(0.90f), y(0.92f))
        canvas.drawRoundRect(table, size(0.018f), size(0.018f), fill(paper))
        canvas.drawRoundRect(table, size(0.018f), size(0.018f), stroke(ink, line(0.007f)))
        val rows = listOf("1", "2", "3")
        rows.forEachIndexed { index, rank ->
            val centerY = y(0.47f + index * 0.16f)
            if (index > 0) {
                canvas.drawLine(table.left, centerY - y(0.08f), table.right, centerY - y(0.08f), stroke(gridBlue, line(0.005f)))
            }
            drawText(canvas, rank, x(0.19f), centerY, size(0.048f), ink)
            drawText(canvas, "\u2211 ${listOf("12345", "9820", "7410")[index]}", x(0.63f), centerY, size(0.050f), ink)
        }
    }

    private fun drawBoard(canvas: Canvas, rect: RectF) {
        canvas.drawRoundRect(rect, size(0.018f), size(0.018f), fill(paper))
        for (column in 1 until 6) {
            val x = rect.left + rect.width() * column / 6f
            canvas.drawLine(x, rect.top, x, rect.bottom, stroke(gridBlue, line(0.003f)))
        }
        for (row in 1 until 6) {
            val y = rect.top + rect.height() * row / 6f
            canvas.drawLine(rect.left, y, rect.right, y, stroke(gridBlue, line(0.003f)))
        }
        canvas.drawRoundRect(rect, size(0.018f), size(0.018f), stroke(ink, line(0.010f)))
    }

    private fun drawMamba(canvas: Canvas, bounds: RectF) {
        val path = Path().apply {
            moveTo(bounds.left, bounds.centerY())
            cubicTo(
                bounds.left + bounds.width() * 0.18f,
                bounds.top,
                bounds.left + bounds.width() * 0.34f,
                bounds.bottom,
                bounds.left + bounds.width() * 0.52f,
                bounds.centerY()
            )
            cubicTo(
                bounds.left + bounds.width() * 0.68f,
                bounds.top,
                bounds.left + bounds.width() * 0.80f,
                bounds.bottom,
                bounds.right,
                bounds.centerY()
            )
        }
        canvas.drawPath(path, stroke(ink, line(0.050f)))
        canvas.drawPath(path, stroke(mambaHead, line(0.037f)))
        canvas.drawPath(path, stroke(mambaHighlight, line(0.013f)))

        val headX = bounds.right
        val headY = bounds.centerY()
        val headRadius = size(0.058f)
        val headLength = headRadius * 1.65f
        val headWidth = headRadius * 1.18f
        val headShape = Path().apply {
            moveTo(-headLength * 0.20f, 0f)
            cubicTo(
                -headLength * 0.10f, -headWidth * 0.24f,
                headLength * 0.05f, -headWidth * 0.47f,
                headLength * 0.28f, -headWidth * 0.56f
            )
            cubicTo(
                headLength * 0.55f, -headWidth * 0.64f,
                headLength * 0.86f, -headWidth * 0.45f,
                headLength * 0.98f, -headWidth * 0.23f
            )
            quadTo(headLength * 1.08f, 0f, headLength * 0.98f, headWidth * 0.23f)
            cubicTo(
                headLength * 0.86f, headWidth * 0.45f,
                headLength * 0.55f, headWidth * 0.64f,
                headLength * 0.28f, headWidth * 0.56f
            )
            cubicTo(
                headLength * 0.05f, headWidth * 0.47f,
                -headLength * 0.10f, headWidth * 0.24f,
                -headLength * 0.20f, 0f
            )
            close()
        }
        canvas.save()
        canvas.translate(headX, headY)
        canvas.drawPath(headShape, fill(ink))
        canvas.save()
        canvas.scale(0.91f, 0.84f, headLength * 0.34f, 0f)
        canvas.drawPath(headShape, fill(mambaHead))
        canvas.restore()

        val snout = Path().apply {
            moveTo(headLength * 0.48f, -headWidth * 0.28f)
            cubicTo(headLength * 0.70f, -headWidth * 0.31f, headLength * 0.91f, -headWidth * 0.22f, headLength * 0.98f, 0f)
            cubicTo(headLength * 0.91f, headWidth * 0.22f, headLength * 0.70f, headWidth * 0.31f, headLength * 0.48f, headWidth * 0.28f)
            quadTo(headLength * 0.56f, 0f, headLength * 0.48f, -headWidth * 0.28f)
            close()
        }
        canvas.drawPath(snout, fill(green))

        val eyeX = headLength * 0.46f
        val eyeOffset = headWidth * 0.39f
        val eyeRadiusX = headLength * 0.105f
        val eyeRadiusY = headWidth * 0.125f
        for (direction in listOf(-1f, 1f)) {
            val eyeY = direction * eyeOffset
            canvas.drawOval(
                RectF(eyeX - eyeRadiusX, eyeY - eyeRadiusY, eyeX + eyeRadiusX, eyeY + eyeRadiusY),
                fill(white)
            )
            canvas.drawCircle(eyeX + eyeRadiusX * 0.18f, eyeY, eyeRadiusY * 0.58f, fill(ink))
            canvas.drawCircle(eyeX, eyeY - eyeRadiusY * 0.20f, eyeRadiusY * 0.14f, fill(white))
        }
        val nostrilRadius = headWidth * 0.04f
        canvas.drawCircle(headLength * 0.88f, -headWidth * 0.15f, nostrilRadius, fill(ink))
        canvas.drawCircle(headLength * 0.88f, headWidth * 0.15f, nostrilRadius, fill(ink))

        val tongueStart = headLength * 0.94f
        val tongueEnd = headLength * 1.40f
        canvas.drawLine(tongueStart, 0f, tongueEnd, 0f, stroke(pink, line(0.009f)))
        canvas.drawLine(tongueEnd, 0f, tongueEnd + headRadius * 0.28f, -headRadius * 0.18f, stroke(pink, line(0.007f)))
        canvas.drawLine(tongueEnd, 0f, tongueEnd + headRadius * 0.28f, headRadius * 0.18f, stroke(pink, line(0.007f)))
        canvas.restore()
    }

    private fun drawSpider(canvas: Canvas, centerX: Float, centerY: Float, radius: Float) {
        val legPaint = stroke(ink, (radius * 0.16f).coerceAtLeast(2f))
        for (direction in listOf(-1f, 1f)) {
            for (offset in listOf(-0.66f, -0.22f, 0.22f, 0.66f)) {
                val kneeX = centerX + direction * radius * 1.08f
                val kneeY = centerY + offset * radius * 1.05f
                canvas.drawLine(
                    centerX + direction * radius * 0.68f,
                    centerY + offset * radius * 0.70f,
                    kneeX,
                    kneeY,
                    legPaint
                )
                canvas.drawLine(
                    kneeX,
                    kneeY,
                    centerX + direction * radius * 1.55f,
                    centerY + offset * radius * 1.55f,
                    legPaint
                )
            }
        }
        canvas.drawCircle(centerX, centerY, radius * 1.10f, fill(ink))
        canvas.drawCircle(centerX, centerY, radius, fill(spiderBody))
        val eyeRadius = radius * 0.30f
        for (direction in listOf(-1f, 1f)) {
            val eyeX = centerX + direction * radius * 0.31f
            val eyeY = centerY - radius * 0.12f
            canvas.drawCircle(eyeX, eyeY, eyeRadius, fill(white))
            canvas.drawCircle(eyeX, eyeY, eyeRadius * 0.48f, fill(ink))
            canvas.drawCircle(eyeX - eyeRadius * 0.15f, eyeY - eyeRadius * 0.18f, eyeRadius * 0.14f, fill(white))
        }
        canvas.drawCircle(centerX - radius * 0.57f, centerY + radius * 0.31f, radius * 0.10f, fill(pink))
        canvas.drawCircle(centerX + radius * 0.57f, centerY + radius * 0.31f, radius * 0.10f, fill(pink))
    }

    private fun drawArrow(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        color: Int
    ) {
        val paint = stroke(color, line(0.012f))
        canvas.drawLine(startX, startY, endX, endY, paint)
        val dx = endX - startX
        val dy = endY - startY
        val length = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val ux = dx / length
        val uy = dy / length
        val arrowSize = size(0.045f)
        val sideX = -uy
        val sideY = ux
        val arrow = Path().apply {
            moveTo(endX, endY)
            lineTo(endX - ux * arrowSize + sideX * arrowSize * 0.55f, endY - uy * arrowSize + sideY * arrowSize * 0.55f)
            lineTo(endX - ux * arrowSize - sideX * arrowSize * 0.55f, endY - uy * arrowSize - sideY * arrowSize * 0.55f)
            close()
        }
        canvas.drawPath(arrow, fill(color))
    }

    private fun drawHeart(canvas: Canvas, centerX: Float, centerY: Float, radius: Float, color: Int) {
        val path = Path().apply {
            moveTo(centerX, centerY + radius)
            cubicTo(centerX - radius * 1.45f, centerY, centerX - radius, centerY - radius, centerX - radius * 0.45f, centerY - radius * 0.55f)
            cubicTo(centerX, centerY - radius * 1.05f, centerX, centerY - radius * 1.05f, centerX + radius * 0.45f, centerY - radius * 0.55f)
            cubicTo(centerX + radius, centerY - radius, centerX + radius * 1.45f, centerY, centerX, centerY + radius)
            close()
        }
        canvas.drawPath(path, fill(color))
        canvas.drawPath(path, stroke(ink, (radius * 0.10f).coerceAtLeast(1.5f)))
    }

    private fun drawPauseSymbol(canvas: Canvas, centerX: Float, centerY: Float, radius: Float, color: Int) {
        canvas.drawCircle(centerX, centerY, radius, fill(yellow, 150))
        canvas.drawCircle(centerX, centerY, radius, stroke(ink, line(0.007f)))
        val barWidth = radius * 0.30f
        val gap = radius * 0.18f
        canvas.drawRoundRect(
            RectF(centerX - gap - barWidth, centerY - radius * 0.55f, centerX - gap, centerY + radius * 0.55f),
            barWidth * 0.25f,
            barWidth * 0.25f,
            fill(color)
        )
        canvas.drawRoundRect(
            RectF(centerX + gap, centerY - radius * 0.55f, centerX + gap + barWidth, centerY + radius * 0.55f),
            barWidth * 0.25f,
            barWidth * 0.25f,
            fill(color)
        )
    }

    private fun drawCross(canvas: Canvas, centerX: Float, centerY: Float, radius: Float, color: Int) {
        val paint = stroke(color, (radius * 0.28f).coerceAtLeast(3f))
        canvas.drawLine(centerX - radius, centerY - radius, centerX + radius, centerY + radius, paint)
        canvas.drawLine(centerX + radius, centerY - radius, centerX - radius, centerY + radius, paint)
    }

    private fun uShape(rect: RectF): Path {
        val insetLeft = rect.left + rect.width() * 0.40f
        val insetRight = rect.left + rect.width() * 0.60f
        val insetBottom = rect.top + rect.height() * 0.34f
        return Path().apply {
            moveTo(rect.left, rect.top)
            lineTo(insetLeft, rect.top)
            lineTo(insetLeft, insetBottom)
            lineTo(insetRight, insetBottom)
            lineTo(insetRight, rect.top)
            lineTo(rect.right, rect.top)
            lineTo(rect.right, rect.bottom)
            lineTo(rect.left, rect.bottom)
            close()
        }
    }

    private fun hShape(rect: RectF): Path {
        val insetLeft = rect.left + rect.width() * 0.40f
        val insetRight = rect.left + rect.width() * 0.60f
        val topInsetBottom = rect.top + rect.height() * 0.30f
        val bottomInsetTop = rect.bottom - rect.height() * 0.30f
        return Path().apply {
            moveTo(rect.left, rect.top)
            lineTo(insetLeft, rect.top)
            lineTo(insetLeft, topInsetBottom)
            lineTo(insetRight, topInsetBottom)
            lineTo(insetRight, rect.top)
            lineTo(rect.right, rect.top)
            lineTo(rect.right, rect.bottom)
            lineTo(insetRight, rect.bottom)
            lineTo(insetRight, bottomInsetTop)
            lineTo(insetLeft, bottomInsetTop)
            lineTo(insetLeft, rect.bottom)
            lineTo(rect.left, rect.bottom)
            close()
        }
    }

    private fun plusShape(rect: RectF): Path {
        val left = rect.left + rect.width() * 0.35f
        val right = rect.left + rect.width() * 0.65f
        val top = rect.top + rect.height() * 0.35f
        val bottom = rect.top + rect.height() * 0.65f
        return Path().apply {
            moveTo(left, rect.top)
            lineTo(right, rect.top)
            lineTo(right, top)
            lineTo(rect.right, top)
            lineTo(rect.right, bottom)
            lineTo(right, bottom)
            lineTo(right, rect.bottom)
            lineTo(left, rect.bottom)
            lineTo(left, bottom)
            lineTo(rect.left, bottom)
            lineTo(rect.left, top)
            lineTo(left, top)
            close()
        }
    }

    private fun eShape(rect: RectF): Path {
        val spineRight = rect.left + rect.width() * 0.35f
        val middleRight = rect.left + rect.width() * 0.80f
        val topBarBottom = rect.top + rect.height() * 0.20f
        val middleBarTop = rect.top + rect.height() * 0.40f
        val middleBarBottom = rect.top + rect.height() * 0.60f
        val bottomBarTop = rect.top + rect.height() * 0.80f
        return Path().apply {
            moveTo(rect.left, rect.top)
            lineTo(rect.right, rect.top)
            lineTo(rect.right, topBarBottom)
            lineTo(spineRight, topBarBottom)
            lineTo(spineRight, middleBarTop)
            lineTo(middleRight, middleBarTop)
            lineTo(middleRight, middleBarBottom)
            lineTo(spineRight, middleBarBottom)
            lineTo(spineRight, bottomBarTop)
            lineTo(rect.right, bottomBarTop)
            lineTo(rect.right, rect.bottom)
            lineTo(rect.left, rect.bottom)
            close()
        }
    }

    private fun zigzagShape(rect: RectF): Path {
        val topRight = rect.left + rect.width() * 0.75f
        val bottomLeft = rect.left + rect.width() * 0.20f
        val topBarBottom = rect.top + rect.height() * 0.35f
        val bottomBarTop = rect.top + rect.height() * 0.65f
        return Path().apply {
            moveTo(rect.left, rect.top)
            lineTo(topRight, rect.top)
            lineTo(topRight, bottomBarTop)
            lineTo(rect.right, bottomBarTop)
            lineTo(rect.right, rect.bottom)
            lineTo(bottomLeft, rect.bottom)
            lineTo(bottomLeft, topBarBottom)
            lineTo(rect.left, topBarBottom)
            close()
        }
    }

    private fun drawText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        centerY: Float,
        textSize: Float,
        color: Int
    ) {
        val paint = fill(color).apply {
            this.textSize = textSize
            typeface = casualTypeface
            textAlign = Paint.Align.CENTER
        }
        val baseline = centerY - (paint.fontMetrics.ascent + paint.fontMetrics.descent) / 2f
        canvas.drawText(text, centerX, baseline, paint)
    }

    private fun fill(color: Int, alpha: Int = 255): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
            this.alpha = alpha
        }
    }

    private fun stroke(color: Int, width: Float): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = width
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            this.color = color
        }
    }

    private fun x(ratio: Float): Float = width * ratio

    private fun y(ratio: Float): Float = height * ratio

    private fun size(ratio: Float): Float = min(width, height) * ratio

    private fun line(ratio: Float): Float = (min(width, height) * ratio).coerceAtLeast(1f)

    private fun color(resourceId: Int): Int = ContextCompat.getColor(context, resourceId)
}
