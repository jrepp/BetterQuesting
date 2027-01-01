package betterquesting.api.utils;

import betterquesting.api2.client.gui.misc.GuiRectangle;
import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.resources.colors.GuiColorStatic;
import betterquesting.api2.client.gui.resources.colors.IGuiColor;
import betterquesting.api2.client.gui.themes.presets.PresetTexture;
import betterquesting.core.BetterQuesting;
import betterquesting.compat.gui.*;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.gui.MathHelper;
import betterquesting.compat.gui.Minecraft;
import betterquesting.compat.gui.FontRenderer;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.gui.MathHelper;

import betterquesting.compat.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// TODO: Move text related stuff to its own utility class
public class RenderUtils
{
	public static final String REGEX_NUMBER = "[^\\.0123456789-]"; // I keep screwing this up so now it's reusable
	
	public static void RenderItemStack(Minecraft mc, ItemStack stack, int x, int y, String text)
	{
		RenderItemStack(mc, stack, x, y, text, 0xFFFFFFFF);
	}
	
public static void RenderItemStack(Minecraft mc, ItemStack stack, int x, int y, String text, int color)
	{
		RenderItemStack(mc, stack, x, y, 16F, text, color);
	}
	
	public static void RenderItemStack(Minecraft mc, ItemStack stack, int x, int y, float z, String text, int color)
	{
		if(stack == null || stack.getCount() <= 0)
		{
			return;
		}
		
		GlStateManager.pushMatrix();
		
		try
		{
		    QuestGui.backend().item(stack, x, y, 0xFF000000 | color);
		    
		    if(text != null ? !text.isEmpty() : stack.getCount() != 1)
			{
				if(text == null) text = String.valueOf(stack.getCount());
				FontRenderer font = mc.fontRenderer;
				GlStateManager.pushMatrix();
				
				int w = getStringWidth(text, font);
				float tx;
				float ty;
				float s = 1F;
				
				if(w > 17)
				{
					s = 17F / w;
					tx = 0;
					ty = 17 - font.FONT_HEIGHT * s;
				} else
				{
					tx = 17 - w;
					ty = 18 - font.FONT_HEIGHT;
				}
				
				GlStateManager.translate(x + tx, y + ty, 0);
				GlStateManager.scale(s, s, 1F);
				font.drawString(text, 0, 0, 0xFFFFFFFF, true);
				GlStateManager.popMatrix();
			}
		} catch(Exception e)
		{
			BetterQuesting.logger.error("Unable to render item", e);
		}
		
        GlStateManager.popMatrix();
	}
	

	

	
	public static void DrawLine(int x1, int y1, int x2, int y2, float width, int color)
	{
		QuestGui.backend().line(x1, y1, x2, y2, width, 0xFF000000 | color, 1, (short)0xFFFF);
	}
	
	public static void drawSplitString(FontRenderer renderer, String string, int x, int y, int width, int color, boolean shadow)
	{
		drawSplitString(renderer, string, x, y, width, color, shadow, 0, splitString(string, width, renderer).size() - 1);
	}
	
	public static void drawSplitString(FontRenderer renderer, String string, int x, int y, int width, int color, boolean shadow, int start, int end)
	{
		drawHighlightedSplitString(renderer, string, x, y, width, color, shadow, start, end, 0, 0, 0);
	}
	
	// TODO: Clean this up. The list of parameters is getting a bit excessive
	
	public static void drawHighlightedSplitString(FontRenderer renderer, String string, int x, int y, int width, int color, boolean shadow, int highlightColor, int highlightStart, int highlightEnd)
	{
		drawHighlightedSplitString(renderer, string, x, y, width, color, shadow, 0, splitString(string, width, renderer).size() - 1, highlightColor, highlightStart, highlightEnd);
	}
	
	public static void drawHighlightedSplitString(FontRenderer renderer, String string, int x, int y, int width, int color, boolean shadow, int start, int end, int highlightColor, int highlightStart, int highlightEnd)
	{
		if(renderer == null || string == null || string.length() <= 0 || start > end)
		{
			return;
		}
		
		string = string.replaceAll("\r", ""); //Line endings from localizations break things so we remove them
		
		List<String> list = splitString(string, width, renderer);
		List<String> noFormat = splitStringWithoutFormat(string, width, renderer); // Needed for accurate highlight index positions
		
		if(list.size() != noFormat.size())
		{
			//BetterQuesting.logger.error("Line count mismatch (" + list.size() + " != " + noFormat.size() + ") while drawing formatted text!");
			return;
		}
		
		int hlStart = Math.min(highlightStart, highlightEnd);
		int hlEnd = Math.max(highlightStart, highlightEnd);
		int idxStart = 0;
		
		for(int i = 0; i < start; i++)
		{
			if(i >= noFormat.size())
			{
				break;
			}
			
			idxStart += noFormat.get(i).length();
		}
		
		// Text rendering is very vulnerable to colour leaking
        GlStateManager.color(1F, 1F, 1F, 1F);
		
		for(int i = start; i <= end; i++)
		{
			if(i < 0 || i >= list.size())
			{
				continue;
			}
			
			renderer.drawString(list.get(i), x, y + (renderer.FONT_HEIGHT * (i - start)), color, shadow);
			
			// DEBUG
			/*boolean b = (System.currentTimeMillis()/1000)%2 == 0;
			
			if(b)
			{
				renderer.drawString(i + ": " + list.get(i), x, y + (renderer.FONT_HEIGHT * (i - start)), color, shadow);
			}
			
			if(i >= noFormat.size())
			{
				continue;
			}
			
			if(!b)
			{
				renderer.drawString(i + ": " + noFormat.get(i), x, y + (renderer.FONT_HEIGHT * (i - start)), color, shadow);
			}*/
			
			int lineSize = noFormat.get(i).length();
			int idxEnd = idxStart + lineSize;
			
			int i1 = Math.max(idxStart, hlStart) - idxStart;
			int i2 = Math.min(idxEnd, hlEnd) - idxStart;
			
			if(!(i1 == i2 || i1 < 0 || i2 < 0 || i1 > lineSize || i2 > lineSize))
			{
				String lastFormat = FontRenderer.getFormatFromString(list.get(i));
				int x1 = getStringWidth(lastFormat + noFormat.get(i).substring(0, i1), renderer);
				int x2 = getStringWidth(lastFormat + noFormat.get(i).substring(0, i2), renderer);
				
				drawHighlightBox(x + x1, y + (renderer.FONT_HEIGHT * (i - start)), x + x2, y + (renderer.FONT_HEIGHT * (i - start)) + renderer.FONT_HEIGHT, highlightColor);
			}
			
			idxStart = idxEnd;
		}
	}
	
	public static void drawHighlightedString(FontRenderer renderer, String string, int x, int y, int color, boolean shadow, int highlightColor, int highlightStart, int highlightEnd)
	{
		if(renderer == null || string == null || string.length() <= 0)
		{
			return;
		}
		
		renderer.drawString(string, x, y, color, shadow);
		
		int hlStart = Math.min(highlightStart, highlightEnd);
		int hlEnd = Math.max(highlightStart, highlightEnd);
		int size = string.length();
		
		int i1 = MathHelper.clamp(hlStart, 0, size);
		int i2 = MathHelper.clamp(hlEnd, 0, size);
		
		if(i1 != i2)
		{
			int x1 = getStringWidth(string.substring(0, i1), renderer);
			int x2 = getStringWidth(string.substring(0, i2), renderer);
			
			drawHighlightBox(x + x1, y, x + x2, y + renderer.FONT_HEIGHT, highlightColor);
		}
	}
	
	public static void drawHighlightBox(IGuiRect rect, IGuiColor color)
	{
		drawHighlightBox(rect.getX(), rect.getY(), rect.getX() + rect.getWidth(), rect.getY() + rect.getHeight(), color.getRGB());
	}
	
	public static void drawHighlightBox(int left, int top, int right, int bottom, int color)
	{
		QuestGui.backend().highlightRect(Math.min(left, right), Math.min(top, bottom), Math.abs(right - left), Math.abs(bottom - top), color);
	}
    
    public static void drawColoredRect(IGuiRect rect, IGuiColor color)
    {
        QuestGui.backend().fillRect(rect.getX(), rect.getY(), rect.getWidth(), rect.getHeight(), color.getRGB());
    }
	
	public static void startScissor(IGuiRect rect)
	{
		QuestGui.backend().pushClip(rect.getX(), rect.getY(), rect.getWidth(), rect.getHeight());
	}
	
	/**
	 * Pops the last scissor off the stack and returns to the last parent scissor or disables it if there are none
	 */
	public static void endScissor()
	{
		QuestGui.backend().popClip();
	}
	
	/**
	 * Similar to normally splitting a string with the fontRenderer however this variant does
	 * not attempt to preserve the formatting between lines. This is particularly important when the
	 * index positions in the text are required to match the original unwrapped text.
	 */
	public static List<String> splitStringWithoutFormat(String str, int wrapWidth, FontRenderer font)
	{
		List<String> list = new ArrayList<>();
		
		String lastFormat = ""; // Formatting like bold can affect the wrapping width
		String temp = str;
		
		while(true)
		{
			int i = sizeStringToWidth(lastFormat + temp, wrapWidth, font); // Cut to size WITH formatting
			i -= lastFormat.length(); // Remove formatting characters from count
			
			if(temp.length() <= i)
			{
				list.add(temp);
				break;
			} else
			{
				String s = temp.substring(0, i);
				char c0 = temp.charAt(i);
				boolean flag = c0 == ' ' || c0 == '\n';
				lastFormat = FontRenderer.getFormatFromString(lastFormat + s);
				temp = temp.substring(i + (flag ? 1 : 0));
				// NOTE: The index actually stops just before the space/nl so we don't need to remove it from THIS line. This is why the previous line moves forward by one for the NEXT line
				list.add(s + (flag ? "\n" : "")); // Although we need to remove the spaces between each line we have to replace them with invisible new line characters to preserve the index count
				
				if(temp.length() <= 0 && !flag)
				{
					break;
				}
			}
		}
        
        return list;
	}
	
	public static List<String> splitString(String str, int wrapWidth, FontRenderer font)
	{
		List<String> list = new ArrayList<>();
		
		String temp = str;
		
		while(true)
		{
			int i = sizeStringToWidth(temp, wrapWidth, font); // Cut to size WITH formatting
			
			if(temp.length() <= i)
			{
				list.add(temp);
				break;
			} else
			{
				String s = temp.substring(0, i);
				char c0 = temp.charAt(i);
				boolean flag = c0 == ' ' || c0 == '\n';
				temp = FontRenderer.getFormatFromString(s) + temp.substring(i + (flag ? 1 : 0));
				list.add(s);
				
				if(temp.length() <= 0 && !flag)
				{
					break;
				}
			}
		}
        
        return list;
	}
	
	/**
	 * Returns the index position under a given set of coordinates in a piece of text
	 */
	public static int getCursorPos(String text, int x, FontRenderer font)
	{
	    if(text.length() <= 0)
        {
            return 0;
        }
        
		int i = 0;
		
		for(; i < text.length(); i++)
		{
			if(getStringWidth(text.substring(0, i + 1), font) > x)
			{
				break;
			}
		}
		
		if(i - 1 >= 0 && text.charAt(i - 1) == '\n')
        {
            return i - 1;
        }
		
		return i;
	}
	
	/**
	 * Returns the index position under a given set of coordinates in a wrapped piece of text
	 */
	public static int getCursorPos(String text, int x, int y, int width, FontRenderer font)
	{
		List<String> tLines = RenderUtils.splitStringWithoutFormat(text, width, font);
		
		if(tLines.size() <= 0)
		{
			return 0;
		}
		
		int row = MathHelper.clamp(y/font.FONT_HEIGHT, 0, tLines.size() - 1);
		String lastFormat = "";
		String line;
		int idx = 0;
		
		for(int i = 0; i < row; i++)
		{
			line = tLines.get(i);
			idx += line.length();
			lastFormat = FontRenderer.getFormatFromString(lastFormat + line);
		}
		
		return idx + getCursorPos(lastFormat + tLines.get(row), x, font) - lastFormat.length();
	}
	
    private static int sizeStringToWidth(String str, int wrapWidth, FontRenderer font)
    {
        int i = str.length();
        int j = 0;
        int k = 0;
        int l = -1;

        for (boolean flag = false; k < i; ++k)
        {
            char c0 = str.charAt(k);

            switch (c0)
            {
                case '\n':
                    --k;
                    break;
                case ' ':
                    l = k;
                default:
                    j += font.getCharWidth(c0);

                    if (flag)
                    {
                        ++j;
                    }

                    break;
                case '\u00a7':

                    if (k < i - 1)
                    {
                        ++k;
                        char c1 = str.charAt(k);

                        if (c1 != 'l' && c1 != 'L')
                        {
                            if (c1 == 'r' || c1 == 'R' || isFormatColor(c1))
                            {
                                flag = false;
                            }
                        }
                        else
                        {
                            flag = true;
                        }
                    }
            }

            if (c0 == '\n')
            {
                ++k;
                l = k;
                break;
            }

            if (j > wrapWidth)
            {
                break;
            }
        }

        return k != i && l != -1 && l < k ? l : k;
    }
    
    private static boolean isFormatColor(char colorChar)
    {
        return colorChar >= '0' && colorChar <= '9' || colorChar >= 'a' && colorChar <= 'f' || colorChar >= 'A' && colorChar <= 'F';
    }
    
	public static float lerpFloat(float f1, float f2, float blend)
	{
		return (f2 * blend) + (f1 * (1F - blend));
	}
 
	public static double lerpDouble(double d1, double d2, double blend)
	{
		return (d2 * blend) + (d1 * (1D - blend));
	}
	
	public static int lerpRGB(int c1, int c2, float blend)
	{
		float a1 = c1 >> 24 & 255;
		float r1 = c1 >> 16 & 255;
		float g1 = c1 >> 8 & 255;
		float b1 = c1 & 255;
		
		float a2 = c2 >> 24 & 255;
		float r2 = c2 >> 16 & 255;
		float g2 = c2 >> 8 & 255;
		float b2 = c2 & 255;
		
		int a3 = (int)lerpFloat(a1, a2, blend);
		int r3 = (int)lerpFloat(r1, r2, blend);
		int g3 = (int)lerpFloat(g1, g2, blend);
		int b3 = (int)lerpFloat(b1, b2, blend);
		
		return (a3 << 24) + (r3 << 16) + (g3 << 8) + b3;
	}
	

	
	/**
	 * Modified version of Forge's tooltip rendering that doesn't adjust Z depth
	 */

    
    /**
     *  A version of getStringWidth that actually behaves according to the format resetting rules of colour codes. Minecraft's built in one is busted!
     */
    public static int getStringWidth(String text, FontRenderer font)
    {
        if (text == null || text.length() == 0) return 0;
        
        int maxWidth = 0;
        int curLineWidth = 0;
        boolean bold = false;

        for (int j = 0; j < text.length(); ++j)
        {
            char c0 = text.charAt(j);
            int k = font.getCharWidth(c0);

            if (k < 0 && j < text.length() - 1) // k should only be negative when the section sign has been used!
            {
                // Move the caret to the formatting character and read from there
                ++j;
                c0 = text.charAt(j);

                if (c0 != 'l' && c0 != 'L')
                {
                    int ci = "0123456789abcdefklmnor".indexOf(String.valueOf(c0).toLowerCase(Locale.ROOT).charAt(0));
                    //if (c0 == 'r' || c0 == 'R') // Minecraft's original implemention. This is broken...
                    if(ci < 16 || ci == 21) // Reset bolding. Now supporting colour AND reset codes!
                    {
                        bold = false;
                    }
                }
                else // This is the bold format on. Time to get T H I C C
                {
                    bold = true;
                }

                k = 0; // Fix the negative value the section symbol previously set
            }
            
            curLineWidth += k;

            if (bold && k > 0) // This is a bolded normal character which is 1px thicker
            {
                ++curLineWidth;
            }
            
            if(c0 == '\n') // New line. Reset counting width
            {
                maxWidth = Math.max(maxWidth, curLineWidth);
                curLineWidth = 0;
            }
        }

        return Math.max(maxWidth, curLineWidth);
    }
}
