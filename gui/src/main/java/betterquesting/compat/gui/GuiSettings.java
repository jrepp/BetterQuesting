package betterquesting.compat.gui;

/** The client settings of BQ_Settings that the screens read, which core's BQ_Settings does not have. */
public final class GuiSettings
{
    /** The largest size of the screens in GUI pixels, or -1 for no limit. */
    public static int guiWidth = -1;
    public static int guiHeight = -1;
    public static String curTheme = "betterquesting:midnight";
    /** Closes the GUI like the inventory key, when no panel takes it. */
    public static int closeKey = Keyboard.KEY_E;
}
