package betterquesting.gui;

import betterquesting.api2.client.gui.themes.presets.PresetTexture;
import betterquesting.client.themes.ThemeRegistry;
import betterquesting.client.themes.midnight.Midnight;
import betterquesting.compat.gui.GuiScreen;
import betterquesting.compat.gui.QuestGui;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Makes default_title.png, what books without a picture of their own show on the home screen: the scenery in the upper
 * half and the name, which is laid over it, in the lower. Run with {@code gradlew :gui:homePicture}.
 */
final class HomePicture
{
    private static final int SIZE = 512;
    private static final int PIXEL = 7;
    private static final int DEPTH = 5;
    private static final String LETTERS = "BEQUSTINGR";
    /** Seven rows of five, the leftmost in the highest bit. */
    private static final int[][] SHAPES = {
            {30, 17, 17, 30, 17, 17, 30}, {31, 16, 16, 30, 16, 16, 31}, {14, 17, 17, 17, 21, 18, 13}, {17, 17, 17, 17, 17, 17, 14},
            {15, 16, 16, 14, 1, 1, 30}, {31, 4, 4, 4, 4, 4, 4}, {14, 4, 4, 4, 4, 4, 14}, {17, 25, 21, 19, 17, 17, 17},
            {14, 17, 16, 23, 17, 17, 14}, {30, 17, 17, 30, 20, 18, 17},
    };
    
    public static void main(String[] args) throws IOException
    {
        BufferedImage picture = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = picture.createGraphics();
        g.drawImage(scenery(), 0, 0, null);
        name(g, "BETTER", SIZE / 2 + 12, new Color(0xFFFFFF), new Color(0xB9CBD8));
        name(g, "QUESTING", SIZE / 2 + 12 + 8 * PIXEL + DEPTH, new Color(0xA6F7B2), new Color(0x4FAE63));
        g.dispose();
        ImageIO.write(picture, "png", new File(args[0]));
    }
    
    private static BufferedImage scenery() throws IOException
    {
        Java2DBackend screen = new Java2DBackend(SIZE / 2, SIZE / 4);
        QuestGui.install(screen, QuestBook.create());
        ThemeRegistry.INSTANCE.setTheme(Midnight.ID);
        screen.openScreen(new GuiScreen()
        {
            @Override
            public void drawScreen(int mouseX, int mouseY, float partialTick)
            {
                PresetTexture.HOME.getTexture().drawTexture(0, 0, width, height, 0F, partialTick);
            }
        });
        File file = File.createTempFile("scenery", ".png");
        try
        {
            screen.screenshot(file, 0, 0);
            return ImageIO.read(file);
        } finally
        {
            file.delete();
        }
    }
    
    /** Blocky letters with a dark edge and some depth. */
    private static void name(Graphics2D g, String text, int y, Color top, Color bottom)
    {
        int x = (SIZE - (text.length() * 6 - 1) * PIXEL) / 2;
        letters(g, text, x - 3, y - 3, PIXEL + 6, DEPTH + 6, new Color(0x0B1117), null);
        letters(g, text, x, y, PIXEL, DEPTH, bottom.darker().darker(), null);
        letters(g, text, x, y, PIXEL, 0, top, bottom);
    }
    
    private static void letters(Graphics2D g, String text, int x, int y, int size, int depth, Color top, Color bottom)
    {
        for(int i = 0; i < text.length(); i++)
        {
            int[] shape = SHAPES[LETTERS.indexOf(text.charAt(i))];
            for(int row = 0; row < 7; row++)
            {
                g.setColor(bottom == null ? top : row < 3 ? top : row == 3 ? between(top, bottom) : bottom);
                for(int column = 0; column < 5; column++)
                {
                    if((shape[row] >> 4 - column & 1) == 0) continue;
                    g.fillRect(x + (i * 6 + column) * PIXEL, y + row * PIXEL, size, PIXEL + (size - PIXEL) + depth);
                }
            }
        }
    }
    
    private static Color between(Color a, Color b)
    {
        return new Color((a.getRed() + b.getRed()) / 2, (a.getGreen() + b.getGreen()) / 2, (a.getBlue() + b.getBlue()) / 2);
    }
}
