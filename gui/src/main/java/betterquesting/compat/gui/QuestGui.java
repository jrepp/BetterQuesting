package betterquesting.compat.gui;

import betterquesting.api.client.gui.misc.INeedsRefresh;
import betterquesting.client.themes.ThemeRegistry;

import java.util.Objects;

/** The entry point: install the backend and the client once, then open {@code new GuiHome(null)}. */
public final class QuestGui
{
    private static GuiBackend backend;
    private static QuestClient client;

    public static void install(GuiBackend newBackend, QuestClient newClient)
    {
        backend = Objects.requireNonNull(newBackend);
        client = Objects.requireNonNull(newClient);
        Minecraft.reset();
        ThemeRegistry.INSTANCE.reloadThemes();
    }

    public static GuiBackend backend()
    {
        return Objects.requireNonNull(backend, "QuestGui.install was not called");
    }

    public static QuestClient client()
    {
        return Objects.requireNonNull(client, "QuestGui.install was not called");
    }

    /** Call after the databases changed: the open screen rebuilds what it shows. */
    public static void refresh()
    {
        GuiScreen screen = backend().currentScreen();
        if(screen instanceof INeedsRefresh) ((INeedsRefresh)screen).refreshGui();
    }
}
