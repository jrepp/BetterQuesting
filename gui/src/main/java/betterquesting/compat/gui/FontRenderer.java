package betterquesting.compat.gui;

import java.util.ArrayList;
import java.util.List;

/** Measuring and wrapping on top of the backend's font. */
public final class FontRenderer
{
    /** The line height. Minecraft's font is 9. */
    public final int FONT_HEIGHT = QuestGui.backend().lineHeight();

    public int drawString(String text, float x, float y, int color, boolean shadow)
    {
        // As Minecraft does: a color without alpha is opaque
        if((color & 0xFC000000) == 0) color |= 0xFF000000;
        QuestGui.backend().text(text, x, y, color, shadow);
        return (int)x + getStringWidth(text);
    }

    public int drawString(String text, int x, int y, int color)
    {
        return drawString(text, x, y, color, false);
    }

    public int getStringWidth(String text)
    {
        return text == null ? 0 : QuestGui.backend().textWidth(text);
    }

    public int getCharWidth(char c)
    {
        return c == '\u00a7' ? -1 : QuestGui.backend().textWidth(String.valueOf(c));
    }

    public String trimStringToWidth(String text, int width)
    {
        int end = text.length();
        while(end > 0 && getStringWidth(text.substring(0, end)) > width) end--;
        return text.substring(0, end);
    }

    public List<String> listFormattedStringToWidth(String text, int width)
    {
        List<String> lines = new ArrayList<>();
        for(String paragraph : text.split("\n", -1))
        {
            lines.addAll(betterquesting.api.utils.RenderUtils.splitString(paragraph, Math.max(width, 8), this));
        }
        return lines;
    }

    /** The color and styles in force at the end of the text. */
    public static String getFormatFromString(String text)
    {
        String format = "";
        for(int i = 0; i + 1 < text.length(); i++)
        {
            if(text.charAt(i) != '\u00a7') continue;
            char code = Character.toLowerCase(text.charAt(++i));
            if("0123456789abcdef".indexOf(code) >= 0) format = "\u00a7" + code;
            else if("klmno".indexOf(code) >= 0) format += "\u00a7" + code;
            else if(code == 'r') format = "";
        }
        return format;
    }
}
