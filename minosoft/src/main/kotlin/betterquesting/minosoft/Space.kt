package betterquesting.minosoft

/** Where the screens draw: moved and scaled, and cut off outside of a rectangle. */
internal data class Space(val x: Double = 0.0, val y: Double = 0.0, val scaleX: Double = 1.0, val scaleY: Double = 1.0) {
    fun translate(x: Double, y: Double) = copy(x = this.x + x * scaleX, y = this.y + y * scaleY)
    fun scale(x: Double, y: Double) = copy(scaleX = scaleX * x, scaleY = scaleY * y)
    fun toX(x: Double) = (this.x + x * scaleX).toFloat()
    fun toY(y: Double) = (this.y + y * scaleY).toFloat()

    fun area(x: Double, y: Double, width: Double, height: Double): Area {
        val fromX = toX(x)
        val fromY = toY(y)
        val toX = toX(x + width)
        val toY = toY(y + height)
        return Area(minOf(fromX, toX), minOf(fromY, toY), maxOf(fromX, toX), maxOf(fromY, toY))
    }
}

internal data class Area(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width get() = maxOf(0.0f, right - left)
    val height get() = maxOf(0.0f, bottom - top)
    val empty get() = right <= left || bottom <= top

    fun cut(other: Area) = Area(maxOf(left, other.left), maxOf(top, other.top), minOf(right, other.right), minOf(bottom, other.bottom))
}

/** Where a line shows when only some of its pixels are drawn: pairs of start and end along it. */
internal object Stipple {
    private const val BITS = 16
    private const val ALL = 0xFFFF

    fun parts(length: Float, pixel: Float, factor: Int, pattern: Short): List<ClosedFloatingPointRange<Float>> {
        val bits = pattern.toInt() and ALL
        if (length <= 0.0f || bits == 0) return emptyList()
        if (bits == ALL) return listOf(0.0f..length)
        val step = pixel * maxOf(factor, 1)
        val parts = ArrayList<ClosedFloatingPointRange<Float>>()
        var start = Float.NaN
        var index = 0
        while (index * step < length) {
            val drawn = bits ushr (index % BITS) and 1 == 1
            if (drawn && start.isNaN()) start = index * step
            if (!drawn && !start.isNaN()) {
                parts += start..index * step
                start = Float.NaN
            }
            index++
        }
        if (!start.isNaN()) parts += start..length
        return parts
    }
}
