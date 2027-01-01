package betterquesting.minosoft

import betterquesting.api.utils.BigItemStack
import betterquesting.compat.gui.GuiBackend
import betterquesting.compat.gui.GuiScreen
import betterquesting.compat.gui.LangFile
import betterquesting.compat.mc.ItemStack
import betterquesting.compat.mc.ResourceLocation
import de.bixilon.minosoft.data.registries.identified.Namespaces.minecraft
import de.bixilon.minosoft.data.text.formatting.color.RGBAColor
import de.bixilon.minosoft.gui.rendering.gui.GUIRenderer
import de.bixilon.minosoft.gui.rendering.gui.elements.text.TextElement
import de.bixilon.minosoft.gui.rendering.gui.input.ModifierKeys
import de.bixilon.minosoft.modding.api.ui.UiCanvas
import de.bixilon.minosoft.modding.api.ui.UiSprite
import de.bixilon.minosoft.protocol.network.session.play.PlaySession
import de.bixilon.minosoft.util.system.SystemUtil
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import de.bixilon.minosoft.data.registries.identified.ResourceLocation as MinosoftLocation

/** Draws the screens with the parts Minosoft has for mods. */
internal class MinosoftBackend(
    private val session: PlaySession,
    private val gui: GUIRenderer,
    private val host: QuestScreenHost,
    private val settings: Settings,
) : GuiBackend {
    val items = Items(session)
    private val lang = LangFile.bundled("en_US")
    private val widths = HashMap<String, Int>()

    private var canvas: UiCanvas? = null
    private var space = Space()
    private val spaces = ArrayDeque<Space>()
    private val clips = ArrayDeque<Area>()

    fun frame(canvas: UiCanvas, draw: () -> Unit) {
        this.canvas = canvas
        space = Space()
        spaces.clear()
        clips.clear()
        try {
            draw()
        } finally {
            this.canvas = null
        }
    }

    /** What is drawn now, or null if nothing of this area shows. */
    private fun inside(area: Area, draw: (UiCanvas) -> Unit) {
        val canvas = canvas ?: return
        if (area.empty) return
        val clip = clips.lastOrNull() ?: return draw(canvas)
        val visible = clip.cut(area)
        if (visible.empty) return
        if (visible == area) draw(canvas) else canvas.clip(clip.left, clip.top, clip.width, clip.height, draw)
    }

    override fun pushMatrix() = spaces.addLast(space)

    override fun popMatrix() {
        space = spaces.removeLast()
    }

    override fun translate(x: Double, y: Double) {
        space = space.translate(x, y)
    }

    override fun scale(x: Double, y: Double) {
        space = space.scale(x, y)
    }

    override fun pushClip(x: Double, y: Double, width: Double, height: Double) {
        val area = space.area(x, y, maxOf(width, 0.0), maxOf(height, 0.0))
        clips.addLast(clips.lastOrNull()?.cut(area) ?: area)
    }

    override fun popClip() {
        clips.removeLast()
    }

    private fun fill(area: Area, color: RGBAColor) = inside(area) { it.fill(area.left, area.top, area.width, area.height, color) }

    override fun fillRect(x: Double, y: Double, width: Double, height: Double, argb: Int) = fill(space.area(x, y, width, height), argb.color())

    override fun gradientRect(x: Double, y: Double, width: Double, height: Double, topArgb: Int, bottomArgb: Int) {
        if (topArgb == bottomArgb) return fillRect(x, y, width, height, topArgb)
        for (step in 0 until GRADIENT_STEPS) {
            fillRect(x, y + height * step / GRADIENT_STEPS, width, height / GRADIENT_STEPS, mix(topArgb, bottomArgb, (step + 0.5f) / GRADIENT_STEPS))
        }
    }

    override fun fillPolygon(xy: DoubleArray, argb: Int) {
        val points = (0 until xy.size / 2).map { space.toX(xy[it * 2]) to space.toY(xy[it * 2 + 1]) }
        val color = argb.color()
        for (row in floor(points.minOf { it.second }).toInt() until ceil(points.maxOf { it.second }).toInt()) {
            val (from, to) = Polygon.row(points, row + 0.5f) ?: continue
            fill(Area(from, row.toFloat(), to, row + 1.0f), color)
        }
    }

    override fun line(x1: Double, y1: Double, x2: Double, y2: Double, width: Float, argb: Int, stippleFactor: Int, stipplePattern: Short) {
        val fromX = space.toX(x1)
        val fromY = space.toY(y1)
        val toX = space.toX(x2)
        val toY = space.toY(y2)
        val length = hypot(toX - fromX, toY - fromY)
        if (length <= 0.0f) return
        val thickness = width * PIXEL
        val color = argb.color()
        val area = Area(minOf(fromX, toX) - thickness, minOf(fromY, toY) - thickness, maxOf(fromX, toX) + thickness, maxOf(fromY, toY) + thickness)
        inside(area) { canvas ->
            for (part in Stipple.parts(length, PIXEL, stippleFactor, stipplePattern)) {
                val start = part.start / length
                val end = part.endInclusive / length
                canvas.line(
                    fromX + (toX - fromX) * start, fromY + (toY - fromY) * start,
                    fromX + (toX - fromX) * end, fromY + (toY - fromY) * end,
                    color, thickness,
                )
            }
        }
    }

    override fun highlightRect(x: Double, y: Double, width: Double, height: Double, argb: Int) = fillRect(x, y, width, height, HIGHLIGHT)

    override fun texturedRect(
        image: ResourceLocation, x: Double, y: Double, width: Double, height: Double,
        u: Double, v: Double, uWidth: Double, vHeight: Double, tintArgb: Int,
    ) {
        val sprite = sprite(image, u, v, uWidth, vHeight) ?: return
        val area = space.area(x, y, width, height)
        inside(area) { it.sprite(sprite, area.left, area.top, area.width, area.height, tintArgb.color()) }
    }

    private fun sprite(image: ResourceLocation, u: Double, v: Double, width: Double, height: Double): UiSprite? {
        val left = u.coerceIn(0.0, IMAGE)
        val top = v.coerceIn(0.0, IMAGE)
        val right = (u + width).coerceIn(0.0, IMAGE)
        val bottom = (v + height).coerceIn(0.0, IMAGE)
        if (right <= left || bottom <= top) return null
        return UiSprite(MinosoftLocation.of(image.toString()), left.toFloat(), top.toFloat(), (right - left).toFloat(), (bottom - top).toFloat())
    }

    override fun item(stack: ItemStack, x: Int, y: Int, tintArgb: Int) {
        val area = space.area(x.toDouble(), y.toDouble(), ITEM, ITEM)
        OwnItem[stack]?.let { own -> return inside(area) { it.sprite(own.sprite, area.left, area.top, area.width, area.height) } }
        val item = items[stack]
        if (item == null) {
            val icon = QuestMod.icons[stack] ?: return unknown(area)
            if (gui.context.textures.static[icon.image] == null) return unknown(area)
            return inside(area) {
                it.sprite(icon, area.left, area.top, area.width, area.height)
                // Retain the missing-item signal even when the original art is available.
                it.outline(area.left, area.top, area.width, area.height, UNKNOWN_EDGE)
            }
        }
        inside(area) { it.item(item, area.left, area.top, area.width) }
    }

    /** An item this server does not have. Its tooltip still tells the name. */
    private fun unknown(area: Area) = inside(area) {
        it.fill(area.left, area.top, area.width, area.height, UNKNOWN)
        it.outline(area.left, area.top, area.width, area.height, UNKNOWN_EDGE)
        val scale = area.width / ITEM.toFloat()
        it.translate(area.left, area.top) { moved ->
            moved.scale(scale) { icon -> icon.text("?", ITEM.toFloat() / 2 - textWidth("?") / 2.0f, 4.0f + TEXT_TOP, UNKNOWN_TEXT, false) }
        }
    }

    override fun fluid(fluidName: String, x: Int, y: Int, width: Int, height: Int, tintArgb: Int) {
        val still = MinosoftLocation.of("minecraft:block/${fluidName}_still")
        val color = if (fluidName == "lava") LAVA else if (tintArgb and 0xFFFFFF == 0xFFFFFF) WATER else tintArgb.color()
        val area = space.area(x.toDouble(), y.toDouble(), width.toDouble(), height.toDouble())
        if (gui.context.textures.static[still] == null) return fill(area, color)
        val sprite = UiSprite(still, 0.0f, 0.0f, 16.0f, 16.0f, 16.0f, 16.0f)
        inside(area) { it.sprite(sprite, area.left, area.top, area.width, area.height, if (fluidName == "lava") RGBAColor(255, 255, 255) else color) }
    }

    override fun playerHead(player: UUID, x: Int, y: Int, width: Int, height: Int) {
        val area = space.area(x.toDouble(), y.toDouble(), width.toDouble(), height.toDouble())
        fill(area, FACE)
        val letter = session.tabList.uuid[player]?.name?.take(1) ?: "?"
        text(letter, x + width / 2.0f - textWidth(letter) / 2.0f, y + height / 2.0f - lineHeight() / 2.0f, WHITE, true)
    }

    override fun text(text: String, x: Float, y: Float, argb: Int, shadow: Boolean) {
        if (text.isBlank()) return
        val area = space.area(x.toDouble(), y.toDouble(), textWidth(text) + 1.0, lineHeight() + 1.0)
        // The font leaves no text with an alpha this low, and the original treats it as opaque
        val color = (if (argb ushr 24 < 4) argb or (0xFF shl 24) else argb).color()
        inside(area) { canvas ->
            canvas.translate(area.left, area.top) { moved ->
                if (space.scaleX == 1.0) moved.text(text, 0.0f, TEXT_TOP, color, shadow)
                else moved.scale(space.scaleX.toFloat()) { it.text(text, 0.0f, TEXT_TOP, color, shadow) }
            }
        }
    }

    override fun textWidth(text: String): Int {
        if (text.isEmpty()) return 0
        if (widths.size > WIDTH_CACHE) widths.clear()
        // Spaces at the end count as well, so there is something behind them while it is measured
        return widths.getOrPut(text) { ceil(measure("$text|") - measure("|")).toInt() }
    }

    private fun measure(text: String) = TextElement(gui, text, background = null).size.x

    override fun lineHeight() = 9

    override fun itemName(stack: ItemStack): String = OwnItem[stack]?.let { lang.translate(it.key) } ?: items.name(stack)

    override fun itemTooltip(stack: ItemStack): List<String> {
        val lines = mutableListOf(itemName(stack))
        items[stack]?.display?.lore?.mapTo(lines) { it.legacy }
        return lines
    }

    override fun itemVariants(stack: BigItemStack): List<ItemStack> {
        return items.variants(stack.baseStack).ifEmpty { listOf(stack.baseStack) }
    }

    override fun playerPosition(): GuiBackend.PlayerPosition {
        val position = session.player.physics.position
        val dimension = when (session.world.name) {
            minecraft("the_nether") -> -1
            minecraft("the_end") -> 1
            else -> 0
        }
        return GuiBackend.PlayerPosition(position.x, position.y, position.z, dimension)
    }

    override fun playSound(sound: String) {
        session.world.audio?.play2D(MinosoftLocation.of(sound))
    }

    override fun translate(key: String, vararg args: Any?): String? {
        lang.translate(key, *args)?.let { return it }
        if (!isKey(key)) return null
        return session.language.translate(MinosoftLocation.of(key), parent = null, data = args)?.message
    }

    override fun saveTheme(themeId: String) {
        settings.theme = themeId
    }

    override fun openScreen(screen: GuiScreen?) = host.show(screen)
    override fun currentScreen(): GuiScreen? = host.screen

    override fun getClipboard(): String = SystemUtil.api?.getClipboard() ?: ""
    override fun setClipboard(text: String) {
        SystemUtil.api?.setClipboard(text)
    }

    override fun isShiftDown() = gui.isKeyDown(ModifierKeys.SHIFT)
    override fun isCtrlDown() = gui.isKeyDown(ModifierKeys.CONTROL) || gui.isKeyDown(ModifierKeys.SUPER)
    override fun isAltDown() = gui.isKeyDown(ModifierKeys.ALT)

    private companion object {
        /** Lines are measured in pixels of the screen. The window is usually two or more times larger than the GUI. */
        const val PIXEL = 0.5f
        const val GRADIENT_STEPS = 16
        const val IMAGE = 256.0
        const val ITEM = 16.0
        const val TEXT_TOP = -1.0f
        const val WIDTH_CACHE = 4096
        const val WHITE = -1
        const val HIGHLIGHT = 0x7F3060C0
        val UNKNOWN = RGBAColor(40, 52, 64)
        val UNKNOWN_EDGE = RGBAColor(74, 92, 110)
        val UNKNOWN_TEXT = RGBAColor(142, 160, 178)
        val WATER = RGBAColor(63, 118, 228)
        val LAVA = RGBAColor(216, 90, 20)
        val FACE = RGBAColor(70, 90, 120)
    }
}

/** Quest books may use keys or plain text anywhere, so the screens ask for the translation of both. */
internal fun isKey(text: String) = '.' in text && text.all { it in 'a'..'z' || it in '0'..'9' || it in "._-" }

internal fun Int.color() = RGBAColor((this shl 8) or (this ushr 24))

internal fun mix(from: Int, to: Int, amount: Float): Int {
    var mixed = 0
    for (shift in intArrayOf(0, 8, 16, 24)) {
        val a = from ushr shift and 0xFF
        val b = to ushr shift and 0xFF
        mixed = mixed or ((a + (b - a) * amount).toInt() shl shift)
    }
    return mixed
}

internal object Polygon {
    /** From where to where a convex polygon covers the line at [y]. */
    fun row(points: List<Pair<Float, Float>>, y: Float): Pair<Float, Float>? {
        var from = Float.POSITIVE_INFINITY
        var to = Float.NEGATIVE_INFINITY
        for ((index, a) in points.withIndex()) {
            val b = points[(index + 1) % points.size]
            if ((a.second <= y) == (b.second <= y)) continue
            val x = a.first + (b.first - a.first) * (y - a.second) / (b.second - a.second)
            from = minOf(from, x)
            to = maxOf(to, x)
        }
        return if (to > from) from to to else null
    }
}
