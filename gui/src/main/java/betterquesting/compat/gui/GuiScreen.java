package betterquesting.compat.gui;

/** The parts of Minecraft's GuiScreen that the ported screens use. A host calls the public methods that are not "on...". */
public abstract class GuiScreen
{
    public static final int LEFT_BUTTON = 0;
    public static final int RIGHT_BUTTON = 1;
    public static final int MIDDLE_BUTTON = 2;

    public Minecraft mc = Minecraft.getMinecraft();
    public int width;
    public int height;
    protected FontRenderer fontRenderer = mc.fontRenderer;

    /** Also after every change of the GUI size. */
    public final void init(int width, int height)
    {
        this.width = width;
        this.height = height;
        initGui();
    }

    /** One frame. */
    public final void draw(int mouseX, int mouseY, float partialTick)
    {
        GlStateManager.color(1F, 1F, 1F, 1F);
        drawScreen(mouseX, mouseY, partialTick);
    }

    /** button is 0 for left, 1 for right and 2 for middle. */
    public void mouseClick(int mouseX, int mouseY, int button)
    {
        if(button >= 0 && button < 3) Mouse.set(button, true);
    }

    public void mouseRelease(int mouseX, int mouseY, int button)
    {
        if(button >= 0 && button < 3) Mouse.set(button, false);
    }

    /** direction is -1 for the wheel moving away from the user (up) and 1 for towards them (down). */
    public void mouseScroll(int mouseX, int mouseY, int direction)
    {
    }

    /** character is 0 for keys without one; keyCode is a constant of {@link Keyboard}. */
    public void keyTyped(char character, int keyCode)
    {
        if(keyCode == Keyboard.KEY_ESCAPE) close();
    }

    /** Closes the whole GUI. */
    public void close()
    {
        mc.displayGuiScreen(null);
    }

    /** Returns to the screen this one was opened from, or closes. */
    public void back()
    {
        close();
    }

    public void initGui()
    {
    }

    public void onGuiClosed()
    {
    }

    public void drawScreen(int mouseX, int mouseY, float partialTick)
    {
    }

    public boolean doesGuiPauseGame()
    {
        return true;
    }

    public static boolean isShiftKeyDown()
    {
        return QuestGui.backend().isShiftDown();
    }

    public static boolean isCtrlKeyDown()
    {
        return QuestGui.backend().isCtrlDown();
    }

    public static boolean isAltKeyDown()
    {
        return QuestGui.backend().isAltDown();
    }

    public static String getClipboardString()
    {
        return QuestGui.backend().getClipboard();
    }

    public static void setClipboardString(String text)
    {
        QuestGui.backend().setClipboard(text);
    }

    public static boolean isKeyComboCtrlX(int key)
    {
        return key == Keyboard.KEY_X && isCtrlKeyDown() && !isShiftKeyDown() && !isAltKeyDown();
    }

    public static boolean isKeyComboCtrlV(int key)
    {
        return key == Keyboard.KEY_V && isCtrlKeyDown() && !isShiftKeyDown() && !isAltKeyDown();
    }

    public static boolean isKeyComboCtrlC(int key)
    {
        return key == Keyboard.KEY_C && isCtrlKeyDown() && !isShiftKeyDown() && !isAltKeyDown();
    }

    public static boolean isKeyComboCtrlA(int key)
    {
        return key == Keyboard.KEY_A && isCtrlKeyDown() && !isShiftKeyDown() && !isAltKeyDown();
    }
}
