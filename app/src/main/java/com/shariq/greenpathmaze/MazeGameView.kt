package com.shariq.greenpathmaze

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.hypot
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
    // 0 = रास्ता, 1 = दीवार, 2 = शुरुआत (GO), 3 = सही EXIT, 4 = छिपा हुआ बंद रास्ता (बिना X क्रॉस के)
    private var mazeGrid: Array<IntArray> = emptyArray()

    private var cellSize = 0f
    private var offsetX = 0f
    private var offsetY = 0f

    private val drawnPath = Path()
    private val points = mutableListOf<PointF>()
    private var isDrawing = false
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

    fun loadLevel(level: Int) {
        isDrawing = false
        isCrashed = false
        isWon = false
        points.clear()
        drawnPath.reset()
        lastGridPos = null
        linePaint.color = Color.parseColor("#22C55E")

        // लेवल के हिसाब से भूलभुलैया का आकार (Size) बढ़ता जाएगा (7x7 से लेकर 19x19 तक)
        val size = when {
            level <= 2 -> 7
            level <= 5 -> 9
            level <= 10 -> 11
            level <= 20 -> 13
            level <= 35 -> 15
            level <= 60 -> 17
            else -> 19
        }
        gridRows = size
        gridCols = size
        mazeGrid = generateProceduralMaze(size, size, level)
        invalidate()
    }

    // हर लेवल के लिए अपने आप नया और अनूठा Maze बनाने वाला इंजन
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

        // (1, 1) से रास्ता बनाना शुरू करें
        carve(1, 1)
        grid[1][1] = 2 // GO (शुरुआत)

        // सही EXIT को निचले-दाएं कोने के पास खोलें
        grid[rows - 2][cols - 2] = 0
        grid[rows - 2][cols - 1] = 3 // EXIT

        // लेवल बढ़ने के साथ नकली बंद रास्ते (Hidden Dead-End Traps) जोड़ें
        val trapCount = minOf(level / 2 + 1, (rows * cols) / 14)
        var addedTraps = 0
        var attempts = 0
        while (addedTraps < trapCount && attempts < 200) {
            attempts++
            val r = rng.nextInt(1, rows - 1)
            val c = rng.nextInt(1, cols - 1)
            if (grid[r][c] == 0 && !(r == 1 && c == 1) && !(r == rows - 2 && c == cols - 2)) {
                // चेक करें कि यह सेल किसी गली का आखिरी सिरा (Dead End) हो, ताकि मुख्य रास्ता ब्लॉक न हो
                var openNeighbors = 0
                if (grid[r - 1][c] in listOf(0, 2, 3)) openNeighbors++
                if (grid[r + 1][c] in listOf(0, 2, 3)) openNeighbors++
                if (grid[r][c - 1] in listOf(0, 2, 3)) openNeighbors++
                if (grid[r][c + 1] in listOf(0, 2, 3)) openNeighbors++

                if (openNeighbors == 1) {
                    grid[r][c] = 4 // बिना X क्रॉस के छिपा हुआ बंद रास्ता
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
        val maxCellW = width.toFloat() / gridCols
        val maxCellH = height.toFloat() / gridRows
        cellSize = minOf(maxCellW, maxCellH)
        offsetX = (width - cellSize * gridCols) / 2f
        offsetY = (height - cellSize * gridRows) / 2f
        linePaint.strokeWidth = cellSize * 0.36f
        textPaint.textSize = cellSize * 0.28f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (mazeGrid.isEmpty()) return
        recalculateDimensions()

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

        if (points.isNotEmpty()) {
            canvas.drawPath(drawnPath, linePaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isCrashed || isWon) return true

        val x = event.x
        val y = event.y
        val col = ((x - offsetX) / cellSize).toInt()
        val row = ((y - offsetY) / cellSize).toInt()

        if (row !in 0 until gridRows || col !in 0 until gridCols) {
            if (isDrawing) triggerCrash()
            return true
        }

        val cellType = mazeGrid[row][col]
        val centerX = offsetX + col * cellSize + cellSize / 2f
        val centerY = offsetY + row * cellSize + cellSize / 2f

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                if (cellType == 2 && points.isEmpty()) {
                    isDrawing = true
                    points.add(PointF(centerX, centerY))
                    drawnPath.moveTo(centerX, centerY)
                    lastGridPos = Pair(row, col)
                    listener?.onStepMove()
                    invalidate()
                } else if (points.isNotEmpty()) {
                    val last = points.last()
                    if (hypot(x - last.x, y - last.y) < cellSize * 1.15f) {
                        isDrawing = true
                    }
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (!isDrawing) return true

                if (cellType == 1 || cellType == 4) {
                    points.add(PointF(x, y))
                    drawnPath.lineTo(x, y)
                    triggerCrash()
                    return true
                }

                lastGridPos?.let { (prevR, prevC) ->
                    if (abs(row - prevR) > 1 || abs(col - prevC) > 1) {
                        triggerCrash()
                        return true
                    }
                }

                if (cellType == 3) {
                    points.add(PointF(centerX, centerY))
                    drawnPath.lineTo(centerX, centerY)
                    isDrawing = false
                    isWon = true
                    invalidate()
                    listener?.onGameWin()
                    return true
                }

                val last = points.last()
                if (hypot(x - last.x, y - last.y) > cellSize * 0.14f) {
                    points.add(PointF(x, y))
                    drawnPath.lineTo(x, y)
                    if (lastGridPos != Pair(row, col)) {
                        lastGridPos = Pair(row, col)
                        listener?.onStepMove()
                    }
                    invalidate()
                }
            }

            MotionEvent.ACTION_UP -> {
                isDrawing = false
            }
        }
        return true
    }

    private fun triggerCrash() {
        isDrawing = false
        isCrashed = true
        linePaint.color = Color.parseColor("#EF4444")
        invalidate()
        listener?.onGameCrash()
    }
}
