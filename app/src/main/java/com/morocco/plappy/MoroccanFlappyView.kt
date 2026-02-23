package com.morocco.plappy

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.random.Random

class MoroccanFlappyView(context: Context) : View(context), Runnable {

    private data class Gate(
        var x: Float,
        var gapY: Float,
        var counted: Boolean = false
    )

    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val horizonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D57A3B") }
    private val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFD166") }
    private val silhouettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#723314") }

    private val gatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B22222") }
    private val gateEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#126A37")
        style = Paint.Style.STROKE
        strokeWidth = 8f
    }
    private val gateMotifPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F4D35E")
        strokeWidth = 4f
    }

    private val birdBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0E7C3F") }
    private val birdBellyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5E6CC") }
    private val fezPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#9D1B1E") }
    private val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
    private val beakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E59B2A") }

    private val hudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 64f
    }
    private val smallHudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 44f
    }

    private val gates = mutableListOf<Gate>()

    private var worldW = 0f
    private var worldH = 0f
    private var lastTickMs = 0L

    private var birdX = 0f
    private var birdY = 0f
    private var birdVY = 0f

    private var score = 0
    private var gameOver = false

    private val gravity = 1800f
    private val flapImpulse = -620f
    private val gateSpeed = 300f
    private val gateWidth = 170f
    private val gateGap = 360f
    private var spawnTimer = 0f

    init {
        isClickable = true
        resetGame()
    }

    private fun resetGame() {
        score = 0
        gameOver = false
        gates.clear()
        birdVY = 0f
        spawnTimer = 0f
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        worldW = w.toFloat()
        worldH = h.toFloat()
        birdX = worldW * 0.25f
        birdY = worldH * 0.45f
        lastTickMs = SystemClock.elapsedRealtime()
        if (!isInEditMode) {
            removeCallbacks(this)
            post(this)
        }
    }

    override fun run() {
        val now = SystemClock.elapsedRealtime()
        val dt = ((now - lastTickMs).coerceAtMost(34L)) / 1000f
        lastTickMs = now

        if (!gameOver && worldW > 0f && worldH > 0f) {
            stepGame(dt)
        }

        invalidate()
        postOnAnimation(this)
    }

    private fun stepGame(dt: Float) {
        birdVY += gravity * dt
        birdY += birdVY * dt

        spawnTimer += dt
        if (spawnTimer > 1.65f) {
            spawnTimer = 0f
            val margin = 220f
            val minY = margin + gateGap / 2f
            val maxY = worldH - margin - gateGap / 2f
            val gapY = Random.nextFloat() * (maxY - minY) + minY
            gates += Gate(worldW + 90f, gapY)
        }

        val iterator = gates.iterator()
        while (iterator.hasNext()) {
            val gate = iterator.next()
            gate.x -= gateSpeed * dt

            if (!gate.counted && gate.x + gateWidth < birdX) {
                gate.counted = true
                score += 1
            }

            if (gate.x + gateWidth < -40f) {
                iterator.remove()
                continue
            }

            val birdR = 34f
            val overlapsX = birdX + birdR > gate.x && birdX - birdR < gate.x + gateWidth
            if (overlapsX) {
                val topLimit = gate.gapY - gateGap / 2f
                val bottomLimit = gate.gapY + gateGap / 2f
                if (birdY - birdR < topLimit || birdY + birdR > bottomLimit) {
                    gameOver = true
                }
            }
        }

        if (birdY < 0f) {
            birdY = 0f
            birdVY = 0f
        }

        if (birdY > worldH - 40f) {
            birdY = worldH - 40f
            gameOver = true
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawBackground(canvas)
        drawGates(canvas)
        drawBird(canvas)
        drawHud(canvas)
    }

    private fun drawBackground(canvas: Canvas) {
        skyPaint.shader = LinearGradient(
            0f,
            0f,
            0f,
            worldH,
            Color.parseColor("#127C8A"),
            Color.parseColor("#F4A259"),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, worldW, worldH, skyPaint)

        canvas.drawCircle(worldW * 0.78f, worldH * 0.18f, max(42f, worldW * 0.09f), sunPaint)
        canvas.drawRect(0f, worldH * 0.76f, worldW, worldH, horizonPaint)

        // Medina-like skyline silhouette.
        val ground = worldH * 0.76f
        canvas.drawRect(worldW * 0.08f, ground - 130f, worldW * 0.22f, ground, silhouettePaint)
        canvas.drawRect(worldW * 0.22f, ground - 190f, worldW * 0.29f, ground, silhouettePaint)
        canvas.drawRect(worldW * 0.34f, ground - 150f, worldW * 0.51f, ground, silhouettePaint)
        canvas.drawRect(worldW * 0.58f, ground - 230f, worldW * 0.66f, ground, silhouettePaint)
        canvas.drawRect(worldW * 0.72f, ground - 120f, worldW * 0.88f, ground, silhouettePaint)
    }

    private fun drawGates(canvas: Canvas) {
        gates.forEach { gate ->
            val top = RectF(gate.x, 0f, gate.x + gateWidth, gate.gapY - gateGap / 2f)
            val bottom = RectF(gate.x, gate.gapY + gateGap / 2f, gate.x + gateWidth, worldH)

            canvas.drawRoundRect(top, 26f, 26f, gatePaint)
            canvas.drawRoundRect(bottom, 26f, 26f, gatePaint)
            canvas.drawRoundRect(top, 26f, 26f, gateEdgePaint)
            canvas.drawRoundRect(bottom, 26f, 26f, gateEdgePaint)

            var y = 48f
            while (y < top.bottom - 30f) {
                canvas.drawLine(gate.x + 22f, y, gate.x + gateWidth - 22f, y, gateMotifPaint)
                y += 52f
            }

            y = bottom.top + 30f
            while (y < worldH - 20f) {
                canvas.drawLine(gate.x + 22f, y, gate.x + gateWidth - 22f, y, gateMotifPaint)
                y += 52f
            }
        }
    }

    private fun drawBird(canvas: Canvas) {
        val r = 34f
        canvas.drawCircle(birdX, birdY, r, birdBodyPaint)
        canvas.drawCircle(birdX + 8f, birdY + 8f, r * 0.5f, birdBellyPaint)

        val fez = RectF(birdX - 22f, birdY - 42f, birdX + 22f, birdY - 10f)
        canvas.drawRoundRect(fez, 10f, 10f, fezPaint)
        canvas.drawLine(birdX + 8f, birdY - 10f, birdX + 16f, birdY + 2f, eyePaint)

        canvas.drawCircle(birdX + 14f, birdY - 8f, 4.5f, eyePaint)

        val beakPath = Path().apply {
            moveTo(birdX + 28f, birdY + 2f)
            lineTo(birdX + 54f, birdY + 8f)
            lineTo(birdX + 28f, birdY + 14f)
            close()
        }
        canvas.drawPath(beakPath, beakPaint)
    }

    private fun drawHud(canvas: Canvas) {
        canvas.drawText("Score: $score", 36f, 78f, hudPaint)
        if (!gameOver) {
            canvas.drawText("Tap to flap", 36f, 132f, smallHudPaint)
        } else {
            canvas.drawText("Game Over", worldW * 0.5f - 140f, worldH * 0.42f, hudPaint)
            canvas.drawText("Tap to restart", worldW * 0.5f - 140f, worldH * 0.48f, smallHudPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (gameOver) {
                resetGame()
                birdX = worldW * 0.25f
                birdY = worldH * 0.45f
                birdVY = 0f
            } else {
                birdVY = flapImpulse
            }
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(this)
        super.onDetachedFromWindow()
    }
}
