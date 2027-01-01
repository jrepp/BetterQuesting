package betterquesting.minosoft

import betterquesting.compat.gui.GuiScreen
import betterquesting.compat.gui.Keyboard
import betterquesting.compat.gui.QuestGui
import de.bixilon.minosoft.config.key.KeyCodes
import de.bixilon.minosoft.gui.rendering.gui.input.mouse.MouseButtons
import de.bixilon.minosoft.gui.rendering.gui.input.ModifierKeys
import de.bixilon.minosoft.modding.api.ui.UiCanvas
import de.bixilon.minosoft.modding.api.ui.UiHost
import de.bixilon.minosoft.modding.api.ui.UiScreen

/** Shows the screens of the quest book, one after another, as a single screen of Minosoft. */
internal class QuestScreenHost(private val state: QuestState, private val first: () -> GuiScreen) : UiScreen {
    lateinit var backend: MinosoftBackend
    var screen: GuiScreen? = null
        private set
    private var host: UiHost? = null
    private var width = 0
    private var height = 0
    private var x = 0
    private var y = 0
    private var key = 0

    override val animated get() = true

    /** Escape belongs to the screens, which decide whether it goes back or closes. */
    override val capturesBack get() = screen != null

    override fun open(host: UiHost): Unit = synchronized(state) {
        this.host = host
        if (screen == null) show(first())
    }

    fun show(next: GuiScreen?) {
        screen = next
        if (next == null) host?.close() else next.init(width, height)
    }

    override fun resize(width: Float, height: Float): Unit = synchronized(state) {
        this.width = width.toInt()
        this.height = height.toInt()
        screen?.init(this.width, this.height)
    }

    override fun update(): Boolean = synchronized(state) {
        if (state.takeChange()) {
            backend.items.clear()
            QuestGui.refresh()
        }
        false
    }

    override fun draw(canvas: UiCanvas): Unit = synchronized(state) {
        val screen = screen ?: return
        backend.frame(canvas) { screen.draw(x, y, 0.0f) }
    }

    override fun move(x: Float, y: Float) {
        this.x = x.toInt()
        this.y = y.toInt()
    }

    override fun press(x: Float, y: Float, button: MouseButtons) = button(x, y, button) { screen, number -> screen.mouseClick(this.x, this.y, number) }
    override fun release(x: Float, y: Float, button: MouseButtons) = button(x, y, button) { screen, number -> screen.mouseRelease(this.x, this.y, number) }

    private fun button(x: Float, y: Float, button: MouseButtons, action: (GuiScreen, Int) -> Unit): Unit = synchronized(state) {
        move(x, y)
        val number = when (button) {
            MouseButtons.LEFT, MouseButtons.BUTTON_1 -> GuiScreen.LEFT_BUTTON
            MouseButtons.RIGHT, MouseButtons.BUTTON_2 -> GuiScreen.RIGHT_BUTTON
            MouseButtons.MIDDLE, MouseButtons.BUTTON_3 -> GuiScreen.MIDDLE_BUTTON
            else -> return
        }
        action(screen ?: return, number)
    }

    override fun scroll(x: Float, y: Float, amountX: Float, amountY: Float): Unit = synchronized(state) {
        move(x, y)
        if (amountY == 0.0f) return
        screen?.mouseScroll(this.x, this.y, if (amountY > 0.0f) -1 else 1)
    }

    override fun key(key: KeyCodes): Unit = synchronized(state) {
        val code = KEYS[key]
        this.key = code ?: 0
        if (code == null) return
        // A letter comes again as a character, unless it is a shortcut
        val held = host?.let { it.held(ModifierKeys.CONTROL) || it.held(ModifierKeys.SUPER) } == true
        if (key !in LETTERS || held) screen?.keyTyped(0.toChar(), code)
    }

    override fun character(codePoint: Int): Unit = synchronized(state) {
        for (char in Character.toChars(codePoint)) screen?.keyTyped(char, key)
        key = 0
    }

    override fun back(): Unit = synchronized(state) {
        screen?.keyTyped(0.toChar(), Keyboard.KEY_ESCAPE)
    }

    override fun close(): Unit = synchronized(state) {
        val open = screen
        screen = null
        open?.onGuiClosed()
    }

    private companion object {
        val LETTERS = setOf(KeyCodes.KEY_A, KeyCodes.KEY_C, KeyCodes.KEY_E, KeyCodes.KEY_V, KeyCodes.KEY_X, KeyCodes.KEY_Z)
        val KEYS = mapOf(
            KeyCodes.KEY_A to Keyboard.KEY_A, KeyCodes.KEY_C to Keyboard.KEY_C, KeyCodes.KEY_E to Keyboard.KEY_E,
            KeyCodes.KEY_V to Keyboard.KEY_V, KeyCodes.KEY_X to Keyboard.KEY_X, KeyCodes.KEY_Z to Keyboard.KEY_Z,
            KeyCodes.KEY_BACKSPACE to Keyboard.KEY_BACK, KeyCodes.KEY_DELETE to Keyboard.KEY_DELETE, KeyCodes.KEY_TAB to Keyboard.KEY_TAB,
            KeyCodes.KEY_ENTER to Keyboard.KEY_RETURN, KeyCodes.KEY_KP_ENTER to Keyboard.KEY_NUMPADENTER,
            KeyCodes.KEY_LEFT to Keyboard.KEY_LEFT, KeyCodes.KEY_RIGHT to Keyboard.KEY_RIGHT, KeyCodes.KEY_UP to Keyboard.KEY_UP, KeyCodes.KEY_DOWN to Keyboard.KEY_DOWN,
            KeyCodes.KEY_HOME to Keyboard.KEY_HOME, KeyCodes.KEY_END to Keyboard.KEY_END, KeyCodes.KEY_PAGE_UP to Keyboard.KEY_PRIOR, KeyCodes.KEY_PAGE_DOWN to Keyboard.KEY_NEXT,
        )
    }
}
