package com.cube4d.android

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.min
import kotlin.random.Random

private const val BG = 0xFF101318.toInt()
private const val PANEL_HI = 0xFF222831.toInt()
private const val LINE = 0xFF303844.toInt()
private const val TEXT = 0xFFF1F3F5.toInt()
private const val MUTED = 0xFF9AA5B3.toInt()
private const val ACCENT = 0xFFB6F36A.toInt()
private const val EMPTY = 0xFF292F38.toInt()

private val axes = listOf("x", "y", "z", "w")
private val faceColors = mapOf(
    "x-" to ("X−" to 0xFFFA665E.toInt()), "x+" to ("X+" to 0xFFFF9D45.toInt()),
    "y-" to ("Y−" to 0xFFE7C84C.toInt()), "y+" to ("Y+" to 0xFFB8EC58.toInt()),
    "z-" to ("Z−" to 0xFF4ED8A0.toInt()), "z+" to ("Z+" to 0xFF4BAFFF.toInt()),
    "w-" to ("W−" to 0xFFA58BFF.toInt()), "w+" to ("W+" to 0xFFF16ED0.toInt())
)

private data class Cubie(val coord: IntArray, val stickers: MutableMap<String, String>)
private data class Move(val plane: String, val fixedAxis: String, val layer: Int, val direction: Int)
private data class Hyperface(val axis: String, val sign: Int)

class MainActivity : Activity() {
    private val moveHistory = mutableListOf<Move>()
    private var cubies = makeSolved()
    private var selectedFace = Hyperface("z", 1)
    private var selectedPlane = "xy"
    private lateinit var countLabel: TextView
    private lateinit var faceView: FaceView
    private lateinit var planePicker: LinearLayout
    private lateinit var facePicker: LinearLayout
    private lateinit var undoButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildInterface()
        refresh()
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setBackgroundColor(BG)
        }

        val heading = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
        }
        heading.addView(TextView(this).apply {
            text = "Hypercube"
            textSize = 25f
            setTextColor(TEXT)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, dp(36), 1f))
        countLabel = TextView(this).apply {
            textSize = 12f
            setTextColor(ACCENT)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER_VERTICAL
        }
        heading.addView(countLabel)
        root.addView(heading)

        root.addView(TextView(this).apply {
            text = "4 dimensions  ·  81 cubies"
            textSize = 12f
            setTextColor(MUTED)
        }, spacedParams(top = 1, bottom = 10))

        facePicker = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(facePicker, spacedParams(bottom = 10))

        root.addView(TextView(this).apply {
            text = "SELECTED HYPERFACE  ·  3 DEPTH LAYERS"
            textSize = 10f
            letterSpacing = 0.08f
            setTextColor(MUTED)
        }, spacedParams(bottom = 4))

        faceView = FaceView()
        root.addView(faceView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        root.addView(TextView(this).apply {
            text = "ROTATION PLANE"
            textSize = 10f
            letterSpacing = 0.08f
            setTextColor(MUTED)
        }, spacedParams(top = 7, bottom = 4))

        planePicker = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        root.addView(planePicker, spacedParams(bottom = 8))

        val turns = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        turns.addView(makeButton("↶  Turn", primary = false) { makeOuterMove(-1) },
            LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(5) })
        turns.addView(makeButton("Turn  ↻", primary = true) { makeOuterMove(1) },
            LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginStart = dp(5) })
        root.addView(turns, spacedParams(bottom = 7))

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        undoButton = makeButton("Undo") { undo() }
        actions.addView(undoButton, LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(5) })
        actions.addView(makeButton("Scramble") { scramble() },
            LinearLayout.LayoutParams(0, dp(40), 1f).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            })
        actions.addView(makeButton("Reset") { reset() },
            LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginStart = dp(5) })
        root.addView(actions)
        setContentView(root)
    }

    private fun refresh() {
        countLabel.text = if (moveHistory.isEmpty()) "SOLVED" else "${moveHistory.size} MOVES"
        undoButton.isEnabled = moveHistory.isNotEmpty()
        undoButton.alpha = if (undoButton.isEnabled) 1f else 0.45f
        faceView.contentDescription =
            "${faceColors.getValue(normalKey(selectedFace.axis, selectedFace.sign)).first} hyperface, three depth layers"
        updateFacePicker()
        updatePlanePicker()
        faceView.invalidate()
    }

    private fun updateFacePicker() {
        facePicker.removeAllViews()
        for (row in 0..1) {
            val rowLayout = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (column in 0..3) {
                val index = row * 4 + column
                val face = Hyperface(axes[index / 2], if (index % 2 == 0) -1 else 1)
                val key = normalKey(face.axis, face.sign)
                val selected = face == selectedFace
                val button = makeButton(faceColors.getValue(key).first, selected) {
                    selectedFace = face
                    if (selectedPlane !in outerPlanes(face.axis)) selectedPlane = outerPlanes(face.axis).first()
                    refresh()
                }
                button.isSelected = selected
                button.contentDescription = "Show ${face.axis.uppercase()} ${if (face.sign < 0) "minus" else "plus"} hyperface"
                rowLayout.addView(button, LinearLayout.LayoutParams(0, dp(36), 1f).apply {
                    if (column > 0) marginStart = dp(5)
                })
            }
            facePicker.addView(rowLayout)
            if (row == 0) facePicker.addView(View(this), LinearLayout.LayoutParams(1, dp(5)))
        }
    }

    private fun updatePlanePicker() {
        planePicker.removeAllViews()
        for (plane in outerPlanes(selectedFace.axis)) {
            val button = makeButton(plane.uppercase(), plane == selectedPlane) {
                selectedPlane = plane
                updatePlanePicker()
            }
            button.isSelected = plane == selectedPlane
            button.contentDescription = "Choose ${plane.uppercase()} rotation plane"
            planePicker.addView(button, LinearLayout.LayoutParams(0, dp(36), 1f).apply {
                marginStart = dp(4)
                marginEnd = dp(4)
            })
        }
    }

    private fun makeButton(
        label: String,
        selected: Boolean = false,
        primary: Boolean = false,
        onClick: () -> Unit
    ): Button =
        Button(this).apply {
            text = label
            textSize = 13f
            isAllCaps = false
            setTextColor(if (primary) 0xFF14190E.toInt() else if (selected) ACCENT else TEXT)
            background = roundedBackground(if (primary) ACCENT else if (selected) 0xFF35402E.toInt() else PANEL_HI)
            minHeight = 0
            minimumHeight = 0
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(4), 0, dp(4), 0)
            setOnClickListener { onClick() }
        }

    private fun makeButton(label: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 12f
            isAllCaps = false
            setTextColor(TEXT)
            background = roundedBackground(PANEL_HI)
            minHeight = 0
            minimumHeight = 0
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(4), 0, dp(4), 0)
            setOnClickListener { onClick() }
        }

    private fun roundedBackground(color: Int) = android.graphics.drawable.GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(9).toFloat()
        setStroke(dp(1), LINE)
    }

    private fun spacedParams(top: Int = 0, bottom: Int = 0) =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            .apply {
                if (top > 0) topMargin = dp(top)
                if (bottom > 0) bottomMargin = dp(bottom)
            }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun makeOuterMove(direction: Int) {
        performMove(
            selectedPlane,
            selectedFace.axis,
            if (selectedFace.sign < 0) 0 else 2,
            direction
        )
    }

    private fun performMove(
        plane: String,
        fixedAxis: String,
        layer: Int,
        direction: Int,
        record: Boolean = true,
        refreshAfter: Boolean = true
    ) {
        val a = plane[0].toString()
        val b = plane[1].toString()
        val fixedIndex = axes.indexOf(fixedAxis)
        val ai = axes.indexOf(a)
        val bi = axes.indexOf(b)
        val next = ArrayList<Cubie>(cubies.size)
        for (cubie in cubies) {
            if (cubie.coord[fixedIndex] != layer) {
                next.add(cubie)
                continue
            }
            val coord = cubie.coord.copyOf()
            val av = coord[ai] - 1
            val bv = coord[bi] - 1
            if (direction > 0) {
                coord[ai] = 1 - bv
                coord[bi] = 1 + av
            } else {
                coord[ai] = 1 + bv
                coord[bi] = 1 - av
            }
            val stickers = mutableMapOf<String, String>()
            cubie.stickers.forEach { (key, color) ->
                val sign = if (key.endsWith("+")) 1 else -1
                val stickerAxis = key.substring(0, 1)
                var newAxis = stickerAxis
                var newSign = sign
                when (stickerAxis) {
                    a -> {
                        newAxis = b
                        newSign = if (direction > 0) sign else -sign
                    }
                    b -> {
                        newAxis = a
                        newSign = if (direction > 0) -sign else sign
                    }
                }
                stickers[normalKey(newAxis, newSign)] = color
            }
            next.add(Cubie(coord, stickers))
        }
        cubies = next
        if (record) moveHistory.add(Move(plane, fixedAxis, layer, direction))
        if (refreshAfter) refresh()
    }

    private fun undo() {
        val last = moveHistory.removeLastOrNull() ?: return
        if (last.layer != 1) {
            selectedFace = Hyperface(last.fixedAxis, if (last.layer == 0) -1 else 1)
            selectedPlane = last.plane
        }
        performMove(last.plane, last.fixedAxis, last.layer, -last.direction, record = false)
    }

    private fun reset() {
        cubies = makeSolved()
        moveHistory.clear()
        refresh()
    }

    private fun scramble() {
        val planes = listOf("xy", "xz", "xw", "yz", "yw", "zw")
        repeat(20) {
            val plane = planes.random()
            val fixedAxis = axes.filterNot { it in plane }.random()
            performMove(plane, fixedAxis, Random.nextInt(3), if (Random.nextBoolean()) 1 else -1, refreshAfter = false)
        }
        refresh()
    }

    private fun outerPlanes(axis: String): List<String> {
        val remaining = axes.filterNot { it == axis }
        return listOf(
            "${remaining[0]}${remaining[1]}",
            "${remaining[0]}${remaining[2]}",
            "${remaining[1]}${remaining[2]}"
        )
    }

    private fun normalKey(axis: String, sign: Int) = "$axis${if (sign > 0) "+" else "-"}"

    private fun makeSolved(): MutableList<Cubie> {
        val result = mutableListOf<Cubie>()
        for (x in 0..2) for (y in 0..2) for (z in 0..2) for (w in 0..2) {
            val coord = intArrayOf(x, y, z, w)
            val stickers = mutableMapOf<String, String>()
            axes.forEachIndexed { index, axis ->
                if (coord[index] == 0) stickers[normalKey(axis, -1)] = normalKey(axis, -1)
                if (coord[index] == 2) stickers[normalKey(axis, 1)] = normalKey(axis, 1)
            }
            result.add(Cubie(coord, stickers))
        }
        return result
    }

    private inner class FaceView : View(this@MainActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val measuredWidth = MeasureSpec.getSize(widthMeasureSpec)
            val boardWidth = (measuredWidth - dp(20) - dp(16)).coerceAtLeast(0) / 3f
            val labelHeight = dp(24).toFloat()
            val availableBoardHeight = (MeasureSpec.getSize(heightMeasureSpec) - dp(38)).coerceAtLeast(0)
            val boardSize = min(boardWidth, availableBoardHeight.toFloat())
            val desiredHeight = (boardSize + labelHeight + dp(14)).toInt()
            setMeasuredDimension(
                resolveSize(measuredWidth, widthMeasureSpec),
                resolveSize(desiredHeight, heightMeasureSpec)
            )
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cubieByPosition = cubies.associateBy { it.coord.joinToString(",") }
            val key = normalKey(selectedFace.axis, selectedFace.sign)
            val color = faceColors.getValue(key).second
            val margin = dp(10).toFloat()
            val gap = dp(8).toFloat()
            val labelHeight = dp(24).toFloat()
            val boardWidth = (width - margin * 2 - gap * 2) / 3f
            val boardSize = min(boardWidth, (height - labelHeight - dp(6)).coerceAtLeast(0f))
            val totalWidth = boardSize * 3 + gap * 2
            val startX = (width - totalWidth) / 2f
            val startY = (height - (boardSize + labelHeight)) / 2f + labelHeight

            paint.color = color
            paint.textSize = dp(15).toFloat()
            paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(faceColors.getValue(key).first, width / 2f, dp(17).toFloat(), paint)

            val boundaryIndex = axes.indexOf(selectedFace.axis)
            val boundary = if (selectedFace.sign < 0) 0 else 2
            val dimensions = axes.filterNot { it == selectedFace.axis }
            for (depth in 0..2) {
                val left = startX + depth * (boardSize + gap)
                paint.color = MUTED
                paint.textSize = dp(9).toFloat()
                paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                canvas.drawText(listOf("−1", "0", "+1")[depth], left + boardSize / 2, startY - dp(5), paint)

                val tileGap = dp(3).toFloat()
                val tileSize = (boardSize - tileGap * 2) / 3f
                for (row in 0..2) for (column in 0..2) {
                    val coord = IntArray(4)
                    coord[boundaryIndex] = boundary
                    coord[axes.indexOf(dimensions[0])] = column
                    coord[axes.indexOf(dimensions[1])] = 2 - row
                    coord[axes.indexOf(dimensions[2])] = depth
                    val cubie = cubieByPosition[coord.joinToString(",")]
                    val sticker = cubie?.stickers?.get(key)
                    val x = left + column * (tileSize + tileGap)
                    val y = startY + row * (tileSize + tileGap)
                    paint.color = if (sticker == null) EMPTY else faceColors.getValue(sticker).second
                    canvas.drawRoundRect(
                        RectF(x, y, x + tileSize, y + tileSize),
                        dp(4).toFloat(), dp(4).toFloat(), paint
                    )
                    if (sticker != null) {
                        paint.style = Paint.Style.STROKE
                        paint.strokeWidth = dp(1).toFloat()
                        paint.color = 0x66FFFFFF
                        canvas.drawRoundRect(
                            RectF(x, y, x + tileSize, y + tileSize),
                            dp(4).toFloat(), dp(4).toFloat(), paint
                        )
                        paint.style = Paint.Style.FILL
                    }
                }
            }
        }
    }
}
