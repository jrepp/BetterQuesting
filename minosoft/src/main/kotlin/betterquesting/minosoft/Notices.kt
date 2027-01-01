package betterquesting.minosoft

import betterquesting.compat.gui.LangFile
import betterquesting.compat.mc.ItemStack
import betterquesting.compat.nbt.NBTTagCompound
import de.bixilon.kmath.vec.vec2.f.Vec2f
import de.bixilon.minosoft.data.registries.identified.ResourceLocation
import de.bixilon.minosoft.data.text.formatting.color.RGBAColor
import de.bixilon.minosoft.gui.rendering.gui.elements.HorizontalAlignments
import de.bixilon.minosoft.gui.rendering.gui.elements.VerticalAlignments
import de.bixilon.minosoft.modding.api.ui.UiCanvas
import de.bixilon.minosoft.modding.api.ui.UiPlacement
import de.bixilon.minosoft.modding.api.ui.UiView
import de.bixilon.minosoft.protocol.network.session.play.PlaySession

internal class Notice(val title: String, val text: String, val icon: ItemStack, val sound: String) {
    constructor(nbt: NBTTagCompound) : this(nbt.getString("mainText"), nbt.getString("subText"), ItemStack(nbt.getCompoundTag("icon")), nbt.getString("sound"))
}

/** What the server announces, such as a finished quest. One is shown after another. */
internal class Notices(private val time: () -> Long = System::currentTimeMillis) {
    private val waiting = ArrayDeque<Notice>()
    private var start = 0L
    var current: Notice? = null
        private set

    @Synchronized
    fun add(nbt: NBTTagCompound) {
        // As in the original: after that many at once nobody wants to read them
        if (waiting.size >= LIMIT) waiting.clear()
        waiting += Notice(nbt)
    }

    @Synchronized
    fun clear() {
        waiting.clear()
        current = null
    }

    /** Returns the notice if it just started. */
    @Synchronized
    fun next(): Notice? {
        if (current != null && time() - start < DURATION) return null
        current = waiting.removeFirstOrNull() ?: return null
        start = time()
        return current
    }

    val opacity: Float
        get() {
            val seconds = (time() - start) / 1000.0f
            return (if (seconds <= 4.0f) seconds else 5.0f - seconds).coerceIn(0.0f, 1.0f)
        }

    companion object {
        const val LIMIT = 20
        const val DURATION = 6000L
    }
}

internal class NoticeView(private val session: PlaySession, private val state: QuestState, private val notices: Notices) : UiView {
    private val items = Items(session)
    private val lang by lazy { LangFile.bundled("en_US") }
    private var shown = 0.0f

    override val size = Vec2f(300.0f, 44.0f)

    override fun update(): Boolean {
        if (state.session !== session) return false
        notices.next()?.let { started ->
            items.clear()
            if (started.sound.isNotEmpty()) session.world.audio?.play2D(ResourceLocation.of(started.sound))
        }
        val opacity = if (notices.current == null) 0.0f else notices.opacity
        if (opacity == shown) return false
        shown = opacity
        return true
    }

    override fun draw(canvas: UiCanvas) {
        val notice = notices.current ?: return
        if (shown <= 0.0f) return
        val color = RGBAColor(1.0f, 1.0f, 1.0f, shown)
        if (shown > 0.5f) items[notice.icon]?.let { canvas.item(it, size.x / 2 - 8.0f, 0.0f) }
        line(canvas, "\u00a7n\u00a7l" + translate(notice.title), 20.0f, color)
        line(canvas, translate(notice.text), 32.0f, color)
    }

    private fun translate(key: String) = lang.translate(key) ?: key

    private fun line(canvas: UiCanvas, text: String, y: Float, color: RGBAColor) {
        if (text.isBlank()) return
        canvas.text(text, (size.x - canvas.textSize(text).x) / 2, y, color)
    }

    companion object {
        val PLACEMENT = UiPlacement(HorizontalAlignments.CENTER, VerticalAlignments.TOP, Vec2f(0.0f, 45.0f))
    }
}
