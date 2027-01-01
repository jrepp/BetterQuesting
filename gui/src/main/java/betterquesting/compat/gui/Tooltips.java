package betterquesting.compat.gui;

import betterquesting.api2.client.gui.themes.presets.PresetTexture;
import java.util.ArrayList;
import java.util.List;

/** The tooltip box of Minecraft 1.12 (Forge's GuiUtils.drawHoveringText), drawn with the backend's own calls. */
public final class Tooltips
{
    public static void draw(GuiBackend g, List<String> lines, int mouseX, int mouseY, int screenWidth, int screenHeight)
    {
        if(lines == null || lines.isEmpty()) return;
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;

        int widest = 0;
        for(String line : lines) widest = Math.max(widest, g.textWidth(line));

        int max = Math.max(screenWidth - mouseX - 16, mouseX - 16);
        List<String> wrapped = new ArrayList<>();
        int titleLines = 1;
        if(widest > max)
        {
            widest = 0;
            for(int i = 0; i < lines.size(); i++)
            {
                List<String> part = font.listFormattedStringToWidth(lines.get(i), max);
                if(i == 0) titleLines = part.size();
                for(String line : part) widest = Math.max(widest, g.textWidth(line));
                wrapped.addAll(part);
            }
        } else
        {
            wrapped.addAll(lines);
        }

        int x = mouseX + 12;
        if(x + widest + 4 > screenWidth) x = mouseX - 16 - widest;
        int height = 8;
        if(wrapped.size() > 1) height += (wrapped.size() - 1) * 10 + (wrapped.size() > titleLines ? 2 : 0);
        int y = mouseY - 12;
        if(y < 4) y = 4;
        if(y + height + 6 > screenHeight) y = screenHeight - height - 6;

        if(PresetTexture.TOOLTIP.isShown())
        {
            PresetTexture.TOOLTIP.getTexture().drawTexture(x - 5, y - 5, widest + 10, height + 10, 0F, 0F);
        } else
        {
            originalBox(g, x, y, widest, height);
        }
        
        for(int i = 0; i < wrapped.size(); i++)
        {
            g.text(wrapped.get(i), x, y, 0xFFFFFFFF, true);
            if(i + 1 == titleLines) y += 2;
            y += 10;
        }
    }
    
    private static void originalBox(GuiBackend g, int x, int y, int widest, int height)
    {
        final int bg = 0xF0100010;
        final int top = 0x505000FF;
        final int bottom = (top & 0xFEFEFE) >> 1 | top & 0xFF000000;
        g.fillRect(x - 3, y - 4, widest + 6, 1, bg);
        g.fillRect(x - 3, y + height + 3, widest + 6, 1, bg);
        g.fillRect(x - 3, y - 3, widest + 6, height + 6, bg);
        g.fillRect(x - 4, y - 3, 1, height + 6, bg);
        g.fillRect(x + widest + 3, y - 3, 1, height + 6, bg);
        g.gradientRect(x - 3, y - 2, 1, height + 4, top, bottom);
        g.gradientRect(x + widest + 2, y - 2, 1, height + 4, top, bottom);
        g.fillRect(x - 3, y - 3, widest + 6, 1, top);
        g.fillRect(x - 3, y + height + 2, widest + 6, 1, bottom);
    }
}
