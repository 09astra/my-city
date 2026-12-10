package com.example.offlinecity

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View

class GameView(context: Context) : View(context) {

    private val game = Game(context)
    private var tool = Tile.HOUSE

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        typeface = Typeface.DEFAULT_BOLD
    }
    private val path = Path()

    private val tools = arrayOf(
        Tile.ROAD, Tile.HOUSE, Tile.FARM, Tile.FACTORY, Tile.PARK, Tile.EMPTY
    )

    // layout
    private var hudH = 0f
    private var toolbarH = 0f
    private var cell = 0f
    private var gridX = 0f
    private var gridY = 0f
    private var toolbarTop = 0f

    private val ticker = object : Runnable {
        override fun run() {
            game.tick()
            game.save()
            invalidate()
            postDelayed(this, Game.TICK_MS)
        }
    }

    fun saveGame() = game.save()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        postDelayed(ticker, Game.TICK_MS)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(ticker)
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        hudH = h * 0.17f
        toolbarH = h * 0.14f
        toolbarTop = h - toolbarH
        val availH = h - hudH - toolbarH
        cell = minOf(w.toFloat() / Game.COLS, availH / Game.ROWS)
        gridX = (w - cell * Game.COLS) / 2f
        gridY = hudH + (availH - cell * Game.ROWS) / 2f
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(0xFF263238.toInt())
        drawHud(canvas)
        drawGrid(canvas)
        drawToolbar(canvas)
    }

    private fun drawHud(canvas: Canvas) {
        val w = width.toFloat()
        text.textAlign = Paint.Align.LEFT
        text.textSize = w * 0.05f
        text.color = 0xFFFFFFFF.toInt()
        val pad = w * 0.04f
        canvas.drawText("Coins: ${game.money}", pad, hudH * 0.28f, text)
        canvas.drawText("Pop: ${game.population}/${game.housingCapacity()}", pad, hudH * 0.52f, text)
        text.textAlign = Paint.Align.RIGHT
        canvas.drawText("Day ${game.day}", w - pad, hudH * 0.28f, text)
        canvas.drawText("Mood: ${game.happiness}%", w - pad, hudH * 0.52f, text)

        text.textAlign = Paint.Align.LEFT
        text.textSize = w * 0.038f
        text.color = 0xFFFFEB3B.toInt()
        canvas.drawText("Goal: reach ${game.nextGoal()} population", pad, hudH * 0.72f, text)

        text.textSize = w * 0.034f
        text.color = 0xFFB0BEC5.toInt()
        canvas.drawText(game.message.take(60), pad, hudH * 0.92f, text)
    }

    private fun drawGrid(canvas: Canvas) {
        for (r in 0 until Game.ROWS) for (c in 0 until Game.COLS) {
            val x = gridX + c * cell
            val y = gridY + r * cell
            fill.color = if ((r + c) % 2 == 0) 0xFF9CCC65.toInt() else 0xFF8BC34A.toInt()
            canvas.drawRect(x, y, x + cell, y + cell, fill)
            val t = game.grid[r][c]
            drawTile(canvas, t, x, y, cell)
            val needsRoad = t == Tile.HOUSE || t == Tile.FARM || t == Tile.FACTORY
            if (needsRoad && !game.isConnected(r, c)) {
                text.textAlign = Paint.Align.CENTER
                text.textSize = cell * 0.4f
                text.color = 0xFFE53935.toInt()
                canvas.drawText("!", x + cell * 0.85f, y + cell * 0.35f, text)
            }
        }
    }

    private fun drawToolbar(canvas: Canvas) {
        val w = width.toFloat()
        val bw = w / tools.size
        for ((i, t) in tools.withIndex()) {
            val x = i * bw
            fill.color = if (t == tool) 0xFF455A64.toInt() else 0xFF37474F.toInt()
            canvas.drawRect(x + 2f, toolbarTop, x + bw - 2f, height.toFloat(), fill)
            val icon = minOf(bw * 0.7f, toolbarH * 0.55f)
            val ix = x + (bw - icon) / 2f
            val iy = toolbarTop + toolbarH * 0.06f
            fill.color = 0xFF9CCC65.toInt()
            canvas.drawRect(ix, iy, ix + icon, iy + icon, fill)
            if (t == Tile.EMPTY) {
                stroke.color = 0xFFE53935.toInt()
                stroke.strokeWidth = icon * 0.12f
                canvas.drawLine(ix + icon * 0.2f, iy + icon * 0.2f, ix + icon * 0.8f, iy + icon * 0.8f, stroke)
                canvas.drawLine(ix + icon * 0.8f, iy + icon * 0.2f, ix + icon * 0.2f, iy + icon * 0.8f, stroke)
            } else {
                drawTile(canvas, t, ix, iy, icon)
            }
            text.textAlign = Paint.Align.CENTER
            text.textSize = bw * 0.2f
            text.color = if (game.money >= t.cost) 0xFFFFFFFF.toInt() else 0xFFEF9A9A.toInt()
            val label = if (t == Tile.EMPTY) "Remove" else "${t.cost}"
            canvas.drawText(label, x + bw / 2f, toolbarTop + toolbarH * 0.92f, text)
            if (t == tool) {
                stroke.color = 0xFFFFEB3B.toInt()
                stroke.strokeWidth = 4f
                canvas.drawRect(x + 3f, toolbarTop + 2f, x + bw - 3f, height.toFloat() - 2f, stroke)
            }
        }
    }

    private fun drawTile(canvas: Canvas, tile: Tile, x: Float, y: Float, s: Float) {
        when (tile) {
            Tile.EMPTY -> {}
            Tile.ROAD -> {
                fill.color = 0xFF455A64.toInt()
                canvas.drawRect(x, y, x + s, y + s, fill)
                fill.color = 0xFFFFEB3B.toInt()
                canvas.drawRect(x + s * 0.46f, y + s * 0.1f, x + s * 0.54f, y + s * 0.9f, fill)
            }
            Tile.HOUSE -> {
                fill.color = 0xFFFFCC80.toInt()
                canvas.drawRect(x + s * 0.2f, y + s * 0.45f, x + s * 0.8f, y + s * 0.85f, fill)
                fill.color = 0xFFD84315.toInt()
                path.reset()
                path.moveTo(x + s * 0.12f, y + s * 0.47f)
                path.lineTo(x + s * 0.5f, y + s * 0.12f)
                path.lineTo(x + s * 0.88f, y + s * 0.47f)
                path.close()
                canvas.drawPath(path, fill)
                fill.color = 0xFF5D4037.toInt()
                canvas.drawRect(x + s * 0.44f, y + s * 0.62f, x + s * 0.58f, y + s * 0.85f, fill)
            }
            Tile.FARM -> {
                fill.color = 0xFF8D6E63.toInt()
                canvas.drawRect(x + s * 0.08f, y + s * 0.12f, x + s * 0.92f, y + s * 0.88f, fill)
                fill.color = 0xFFFDD835.toInt()
                for (i in 0..2) {
                    val sy = y + s * (0.22f + i * 0.22f)
                    canvas.drawRect(x + s * 0.14f, sy, x + s * 0.86f, sy + s * 0.09f, fill)
                }
            }
            Tile.FACTORY -> {
                fill.color = 0xFF546E7A.toInt()
                canvas.drawRect(x + s * 0.65f, y + s * 0.12f, x + s * 0.8f, y + s * 0.45f, fill)
                fill.color = 0xFF90A4AE.toInt()
                canvas.drawRect(x + s * 0.1f, y + s * 0.4f, x + s * 0.9f, y + s * 0.88f, fill)
                fill.color = 0xFFFFF59D.toInt()
                canvas.drawRect(x + s * 0.2f, y + s * 0.55f, x + s * 0.34f, y + s * 0.68f, fill)
                canvas.drawRect(x + s * 0.42f, y + s * 0.55f, x + s * 0.56f, y + s * 0.68f, fill)
            }
            Tile.PARK -> {
                fill.color = 0xFF6D4C41.toInt()
                canvas.drawRect(x + s * 0.46f, y + s * 0.55f, x + s * 0.54f, y + s * 0.85f, fill)
                fill.color = 0xFF2E7D32.toInt()
                canvas.drawCircle(x + s * 0.5f, y + s * 0.4f, s * 0.3f, fill)
                fill.color = 0xFF43A047.toInt()
                canvas.drawCircle(x + s * 0.42f, y + s * 0.34f, s * 0.14f, fill)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_DOWN) return true
        val x = event.x
        val y = event.y
        if (y >= toolbarTop) {
            val idx = (x / (width.toFloat() / tools.size)).toInt().coerceIn(0, tools.size - 1)
            tool = tools[idx]
            game.message = if (tool == Tile.EMPTY) "Bulldoze selected." else "${tool.label} selected (${tool.cost} coins)."
        } else if (y >= gridY && x >= gridX) {
            val c = ((x - gridX) / cell).toInt()
            val r = ((y - gridY) / cell).toInt()
            if (game.inBounds(r, c)) game.place(r, c, tool)
        }
        invalidate()
        performClick()
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
