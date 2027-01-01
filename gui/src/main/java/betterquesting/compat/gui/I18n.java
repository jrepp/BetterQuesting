package betterquesting.compat.gui;

public final class I18n
{
    public static boolean hasKey(String key)
    {
        return QuestGui.backend().translate(key) != null;
    }

    public static String format(String key, Object... args)
    {
        String text = QuestGui.backend().translate(key, args);
        return text == null ? key : text;
    }
}
