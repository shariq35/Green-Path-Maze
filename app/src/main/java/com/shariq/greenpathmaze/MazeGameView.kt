package com.shariq.greenpathmaze

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.hypot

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
    // 0 = रास्ता, 1 = दीवार, 2 = शुरुआत (GO), 3 = सही EXIT, 4 = बंद रास्ता (Dead End)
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

        when (level) {
            1 -> {
                gridRows = 7; gridCols = 7
                mazeGrid = arrayOf(
                    intArrayOf(1, 1, 1, 1, 1, 1, 1),
                    intArrayOf(1, 2, 0, 0, 0, 4, 1),
                    intArrayOf(1, 1, 1, 0, 1, 1, 1),
                    intArrayOf(1, 0, 0, 0, 0, 0, 1),
                    intArrayOf(1, 0, 1, 1, 1, 0, 1),
                    intArrayOf(1, 4, 1, 1, 1, 0, 3),
                    intArrayOf(1, 1, 1, 1, 1, 1, 1)
                )
            }
            2 -> {
                gridRows = 9; gridCols = 9
                mazeGrid = arrayOf(
                    intArrayOf(1, 1, 1, 1, 1, 1, 1, 1, 1),
                    intArrayOf(1, 2, 0, 0, 1, 0, 0, 4, 1),
                    intArrayOf(1, 1, 1, 0, 1, 0, 1, 1, 1),
                    intArrayOf(1, 0, 0, 0, 0, 0, 0, 0, 1),
                    intArrayOf(1, 0, 1, 1, 1, 1, 1, 0, 1),
                    intArrayOf(1, 0, 0, 0, 4, 1, 0, 0, 1),
                    intArrayOf(1, 1, 1, 0, 1, 1, 0, 1, 1),
                    intArrayOf(1, 4, 0, 0, 1, 0, 0, 0, 3),
                    intArrayOf(1, 1, 1, 1, 1, 1, 1, 1, 1)
                )
            }
            3 -> {
                gridRows = 11; gridCols = 11
                mazeGrid = arrayOf(
                    intArrayOf(1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1),
                    intArrayOf(1, 2, 0, 0, 0, 1, 0, 0, 0, 4, 1),
                    intArrayOf(1, 1, 1, 1, 0, 1, 0, 1, 1, 1, 1),
                    intArrayOf(1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1),
                    intArrayOf(1, 0, 1, 1, 1, 1, 1, 1, 1, 0, 1),
                    intArrayOf(1, 0, 0, 0, 0, 4, 1, 0, 0, 0, 1),
                    intArrayOf(1, 1, 1, 1, 1, 1, 1, 0, 1, 1, 1),
                    intArrayOf(1, 4, 0, 0, 0, 0, 0, 0, 0, 0, 1),
                    intArrayOf(1, 1, 1, 0, 1, 1, 1, 1, 1, 0, 1),
                    intArrayOf(1, 0, 0, 0, 1, 4, 0, 0, 0, 0, 3),
                    intArrayOf(1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1)
                )
            }
            4 -> {
                gridRows = 13; gridCols = 13
                mazeGrid = arrayOf(
                    intArrayOf(1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1),
                    intArrayOf(1, 2, 0, 0, 1, 0, 0, 0, 1, 0, 0, 4, 1),
                    intArrayOf(1, 1, 1, 0, 1, 0, 1, 0, 1, 0, 1, 1, 1),
                    intArrayOf(1, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1),
                    intArrayOf(1, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 1),
                    intArrayOf(1, 0, 0, 0, 0, 0, 0, 0, 0, 4, 1, 0, 1),
                    intArrayOf(1, 1, 1, 1, 1, 0, 1, 1, 1, 1, 1, 0, 1),
                    intArrayOf(1, 4, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1),
                    intArrayOf(1, 1, 1, 0, 1, 1, 1, 1, 1, 1, 1, 0, 1),
                    intArrayOf(1, 0, 0, 0, 0, 0, 0, 0, 0, 4, 1, 0, 1),
                    intArrayOf(1, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 1),
                    intArrayOf(1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 3),
                    intArrayOf(1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1)
                )
            }
            else -> {
                gridRows = 13; gridCols = 13
                mazeGrid = arrayOf(
                    intArrayOf(1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1),
                    intArrayOf(1, 2, 0, 0, 0, 0, 1, 0, 0, 0, 0, 4, 1),
                    intArrayOf(1, 0, 1, 1, 1, 0, 1, 0, 1, 1, 1, 1, 1),
                    intArrayOf(1, 0, 1, 4, 1, 0, 0, 0, 1, 0, 0, 0, 1),
                    intArrayOf(1, 0, 1, 0, 1, 1, 1, 1, 1, 0, 1, 0, 1),
                    intArrayOf(1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 1),
                    intArrayOf(1, 1, 1, 1, 1, 1, 1, 0, 1, 1, 1, 0, 1),
                    intArrayOf(1, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1),
                    intArrayOf(1, 0, 1, 1, 1, 0, 1, 1, 1, 1, 1, 1, 1),
                    intArrayOf(1, 0, 1, 4, 1, 0, 0, 0, 0, 0, 0, 4, 1),
                    intArrayOf(1, 0, 1, 0, 1, 1, 1, 1, 1, 1, 1, 0, 1),
                    intArrayOf(1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 3),
                    intArrayOf(1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1)
                )
            }
        }
        invalidate()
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
        linePaint.strokeWidth = cellSize * 0.34f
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
                    0 -> {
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
                    4 -> {
                        canvas.drawRect(left, top, right, bottom, pathBgPaint)
                        val deadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.parseColor("#F59E0B")
                            style = Paint.Style.STROKE
                            strokeWidth = 5f
                        }
                        canvas.drawLine(left + 12f, top + 12f, right - 12f, bottom - 12f, deadPaint)
                        canvas.drawLine(right - 12f, top + 12f, left + 12f, bottom - 12f, deadPaint)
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
                    if (hypot(x - last.x, y - last.y) < cellSize * 0.9f) {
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
                if (hypot(x - last.x, y - last.y) > cellSize * 0.15f) {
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
