package betterquesting.compat.gui;

public final class ChatAllowedCharacters
{
    public static boolean isAllowedCharacter(char c)
    {
        return c != '\u00a7' && c >= ' ' && c != 127;
    }
}
