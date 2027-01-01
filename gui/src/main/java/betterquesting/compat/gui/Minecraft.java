package betterquesting.compat.gui;

import betterquesting.api2.client.gui.SceneController;
import betterquesting.api2.client.gui.events.PEventBroadcaster;
import betterquesting.compat.mc.ResourceLocation;

import java.util.UUID;

/** The little of Minecraft's client that the screens name. */
public final class Minecraft
{
    private static Minecraft instance = new Minecraft();

    public final FontRenderer fontRenderer = new FontRenderer();
    public final TextureManager renderEngine = new TextureManager();
    public GuiScreen currentScreen;
    public final GameSettings gameSettings = new GameSettings();

    public static Minecraft getMinecraft()
    {
        return instance;
    }

    static void reset()
    {
        instance = new Minecraft();
        Mouse.clear();
    }

    public void displayGuiScreen(GuiScreen screen)
    {
        GuiBackend backend = QuestGui.backend();
        GuiScreen old = backend.currentScreen();
        if(old != null && old != screen) old.onGuiClosed();
        // As the original did on Forge's GuiOpenEvent: listeners belong to one screen
        PEventBroadcaster.INSTANCE.reset();
        currentScreen = screen;
        SceneController.onGuiOpened(screen);
        if(screen == null) Mouse.clear();
        backend.openScreen(screen);
    }

    public void setIngameFocus()
    {
    }

    public UUID playerId()
    {
        return QuestGui.client().playerId();
    }

    public static final class GameSettings
    {
        /** Item ids and quest ids in tooltips (F3+H). */
        public boolean advancedItemTooltips;
    }

    public static long getSystemTime()
    {
        return System.currentTimeMillis();
    }

    public static final class TextureManager
    {
        public void bindTexture(ResourceLocation texture)
        {
            GuiUtils.bindTexture(texture);
        }
    }
}
