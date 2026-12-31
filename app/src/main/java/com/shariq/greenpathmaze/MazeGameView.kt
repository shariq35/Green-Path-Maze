package com.shariq.greenpathmaze

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class MazeGameView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    interface GameListener {
        fun onGameCrash()
        fun onGameWin()
        fun onStepMove()
    }

    var listener: GameListener? = null

    private var gridRows = 7
    private var gridCols = 7
    private var mazeGrid: Array<IntArray> = emptyArray()

    private var cellSize = 0f
    private var offsetX = 0f
    private var offsetY = 0f

    // जॉयस्टिक (नीचे वाला गोल कंट्रोल पैड)
    private var joyCenterX = 0f
    private var joyCenterY = 0f
    private var joyOuterRadius = 0f
    private var joyKnobX = 0f
    private var joyKnobY = 0f
    private var joyKnobRadius = 0f
    private var isJoystickActive = false

    // हरी लाइन के सिर की वर्तमान पोजीशन (Head Position)
    private var headX = 0f
    private var headY = 0f
    private var dirX = 0f
    private var dirY = 0f
    private var speedMultiplier = 0f

    private val drawnPath = Path()
    private val points = mutableListOf<PointF>()
    private var isCrashed = false
    private var isWon = false
    private var lastGridPos: Pair<Int, Int>? = null

    private val wallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#334155")
        style = Paint.Style.FILL
    }
    private val wallBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val pathBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1E293B")
        style = Paint.Style.FILL
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#22C55E")
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val headDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4ADE80")
        style = Paint.Style.FILL
    }
    private val startPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#22C55E")
        style = Paint.Style.FILL
    }
    private val exitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38BDF8")
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val joyBasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1E293B")
        style = Paint.Style.FILL
    }
    private val joyRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38BDF8")
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    private val joyKnobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#22C55E")
        style = Paint.Style.FILL
    }

    private val gameLoop = object : Runnable {
        override fun run() {
            if (!isCrashed && !isWon && isJoystickActive && speedMultiplier > 0.12f) {
                moveHeadStep()
            }
            postDelayed(this, 16)
        }
    }

    init {
        post(gameLoop)
    }

    fun loadLevel(level: Int) {
        isJoystickActive = false
        isCrashed = false
        isWon = false
        dirX = 0f
        dirY = 0f
        speedMultiplier = 0f
        points.clear()
        drawnPath.reset()
        lastGridPos = null
        linePaint.color = Color.parseColor("#22C55E")
        headDotPaint.color = Color.parseColor("#4ADE80")

        val size = when {
            level <= 2 -> 7
            level <= 5 -> 9
            level <= 10 -> 11
            level <= 20 -> 13
            else -> 15
        }
        gridRows = size
        gridCols = size
        mazeGrid = generateProceduralMaze(size, size, level)
        recalculateDimensions()
        invalidate()
    }

    private fun generateProceduralMaze(rows: Int, cols: Int, level: Int): Array<IntArray> {
        val grid = Array(rows) { IntArray(cols) { 1 } }
        val rng = Random(level * 9973 + 12345)

        fun carve(r: Int, c: Int) {
            grid[r][c] = 0
            val dirs = listOf(Pair(-2, 0), Pair(2, 0), Pair(0, -2), Pair(0, 2)).shuffled(rng)
            for ((dr, dc) in dirs) {
                val nr = r + dr
                val nc = c + dc
                if (nr in 1 until rows - 1 && nc in 1 until cols - 1 && grid[nr][nc] == 1) {
                    grid[r + dr / 2][c + dc / 2] = 0
                    carve(nr, nc)
                }
            }
        }

        carve(1, 1)
        grid[1][1] = 2
        grid[rows - 2][cols - 2] = 0
        grid[rows - 2][cols - 1] = 3

        val trapCount = minOf(level / 2 + 1, (rows * cols) / 14)
        var addedTraps = 0
        var attempts = 0
        while (addedTraps < trapCount && attempts < 200) {
            attempts++
            val r = rng.nextInt(1, rows - 1)
            val c = rng.nextInt(1, cols - 1)
            if (grid[r][c] == 0 && !(r == 1 && c == 1) && !(r == rows - 2 && c == cols - 2)) {
                var openNeighbors = 0
                if (grid[r - 1][c] in listOf(0, 2, 3)) openNeighbors++
                if (grid[r + 1][c] in listOf(0, 2, 3)) openNeighbors++
                if (grid[r][c - 1] in listOf(0, 2, 3)) openNeighbors++
                if (grid[r][c + 1] in listOf(0, 2, 3)) openNeighbors++
                if (openNeighbors == 1) {
                    grid[r][c] = 4
                    addedTraps++
                }
            }
        }
        return grid
    }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        recalculateDimensions()
    }

    private fun recalculateDimensions() {
        if (width == 0 || height == 0 || gridCols == 0 || gridRows == 0) return

        // ऊपर 66% हिस्से में Maze और नीचे 34% हिस्से में गोल कंट्रोल सर्कल
        val mazeAreaHeight = height * 0.65f
        val maxCellW = width.toFloat() / gridCols
        val maxCellH = mazeAreaHeight / gridRows
        cellSize = minOf(maxCellW, maxCellH)
        offsetX = (width - cellSize * gridCols) / 2f
        offsetY = (mazeAreaHeight - cellSize * gridRows) / 2f

        linePaint.strokeWidth = cellSize * 0.34f
        textPaint.textSize = cellSize * 0.28f

        // जॉयस्टिक की पोजीशन (नीचे बीच में)
        joyCenterX = width / 2f
        joyCenterY = mazeAreaHeight + (height - mazeAreaHeight) * 0.50f
        joyOuterRadius = minOf(width * 0.24f, (height - mazeAreaHeight) * 0.42f)
        joyKnobRadius = joyOuterRadius * 0.42f
        if (!isJoystickActive) {
            joyKnobX = joyCenterX
            joyKnobY = joyCenterY
        }

        // अगर लाइन अभी शुरू नहीं हुई है तो GO गोले के केंद्र से सेट करें
        if (points.isEmpty()) {
            headX = offsetX + 1 * cellSize + cellSize / 2f
            headY = offsetY + 1 * cellSize + cellSize / 2f
            points.add(PointF(headX, headY))
            drawnPath.reset()
            drawnPath.moveTo(headX, headY)
            lastGridPos = Pair(1, 1)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (mazeGrid.isEmpty()) return

        for (r in 0 until gridRows) {
            for (c in 0 until gridCols) {
                val left = offsetX + c * cellSize
                val top = offsetY + r * cellSize
                val right = left + cellSize
                val bottom = top + cellSize
                val cx = (left + right) / 2f
                val cy = (top + bottom) / 2f

                when (mazeGrid[r][c]) {
                    1 -> {
                        canvas.drawRect(left, top, right, bottom, wallPaint)
                        canvas.drawRect(left, top, right, bottom, wallBorderPaint)
                    }
                    0, 4 -> {
                        canvas.drawRect(left, top, right, bottom, pathBgPaint)
                    }
                    2 -> {
                        canvas.drawRect(left, top, right, bottom, pathBgPaint)
                        canvas.drawCircle(cx, cy, cellSize * 0.36f, startPaint)
                        canvas.drawText("GO", cx, cy + (textPaint.textSize / 3f), textPaint)
                    }
                    3 -> {
                        canvas.drawRect(left, top, right, bottom, exitPaint)
                        canvas.drawText("EXIT", cx, cy + (textPaint.textSize / 3f), textPaint)
                    }
                }
            }
        }

        // खींची गई हरी/लाल लाइन और आगे बढ़ने वाला चमकदार बिंदु
        if (points.isNotEmpty()) {
            canvas.drawPath(drawnPath, linePaint)
            canvas.drawCircle(headX, headY, cellSize * 0.22f, headDotPaint)
        }

        // नीचे वाला गोल कंट्रोल सर्कल (Joystick)
        canvas.drawCircle(joyCenterX, joyCenterY, joyOuterRadius, joyBasePaint)
        canvas.drawCircle(joyCenterX, joyCenterY, joyOuterRadius, joyRingPaint)
        canvas.drawCircle(joyKnobX, joyKnobY, joyKnobRadius, joyKnobPaint)

        val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 30f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("यहाँ उंगली घुमाकर लाइन चलाएं", joyCenterX, joyCenterY + joyOuterRadius + 38f, hintPaint)
    }

    private fun moveHeadStep() {
        val stepPx = (cellSize * 0.085f) * speedMultiplier
        val nextX = headX + dirX * stepPx
        val nextY = headY + dirY * stepPx

        val col = ((nextX - offsetX) / cellSize).toInt()
        val row = ((nextY - offsetY) / cellSize).toInt()

        if (row !in 0 until gridRows || col !in 0 until gridCols) {
            triggerCrash()
            return
        }

        val cellType = mazeGrid[row][col]
        if (cellType == 1 || cellType == 4) {
            headX = nextX
            headY = nextY
            points.add(PointF(headX, headY))
            drawnPath.lineTo(headX, headY)
            triggerCrash()
            return
        }

        headX = nextX
        headY = nextY
        points.add(PointF(headX, headY))
        drawnPath.lineTo(headX, headY)

        if (lastGridPos != Pair(row, col)) {
            lastGridPos = Pair(row, col)
            listener?.onStepMove()
        }

        if (cellType == 3) {
            isJoystickActive = false
            isWon = true
            invalidate()
            listener?.onGameWin()
            return
        }

        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isCrashed || isWon) return true

        val x = event.x
        val y = event.y
        val dx = x - joyCenterX
        val dy = y - joyCenterY
        val dist = hypot(dx, dy)

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                if (dist <= joyOuterRadius * 1.4f) {
                    isJoystickActive = true
                    updateJoystick(dx, dy, dist)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (isJoystickActive) {
                    updateJoystick(dx, dy, dist)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isJoystickActive = false
                joyKnobX = joyCenterX
                joyKnobY = joyCenterY
                speedMultiplier = 0f
                invalidate()
            }
        }
        return true
    }

    private fun updateJoystick(dx: Float, dy: Float, dist: Float) {
        val maxDist = joyOuterRadius * 0.85f
        val clampedDist = minOf(dist, maxDist)
        val angle = atan2(dy, dx)

        joyKnobX = joyCenterX + cos(angle) * clampedDist
        joyKnobY = joyCenterY + sin(angle) * clampedDist

        dirX = cos(angle)
        dirY = sin(angle)
        speedMultiplier = (clampedDist / maxDist).coerceIn(0f, 1f)
        invalidate()
    }

    private fun triggerCrash() {
        isJoystickActive = false
        isCrashed = true
        joyKnobX = joyCenterX
        joyKnobY = joyCenterY
        linePaint.color = Color.parseColor("#EF4444")
        headDotPaint.color = Color.parseColor("#EF4444")
        invalidate()
        listener?.onGameCrash()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(gameLoop)
        super.onDetachedFromWindow()
    }
}
