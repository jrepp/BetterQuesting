package betterquesting.api2.client.gui.resources.textures;

import betterquesting.api2.client.gui.resources.colors.GuiColorStatic;
import betterquesting.api2.client.gui.resources.colors.IGuiColor;
import betterquesting.compat.gui.Minecraft;
import betterquesting.compat.gui.GlStateManager;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.gui.GuiUtils;
import betterquesting.api2.client.gui.misc.IGuiRect;

public class SimpleTexture implements IGuiTexture
{
	private static final IGuiColor defColor = new GuiColorStatic(255, 255, 255, 255);
	
	private final ResourceLocation texture;
	private final IGuiRect texBounds;
	private boolean maintainAspect = false;
	
	public SimpleTexture(ResourceLocation texture, IGuiRect bounds)
	{
		this.texture = texture;
		this.texBounds = bounds;
	}
	
	public SimpleTexture maintainAspect(boolean enable)
	{
		this.maintainAspect = enable;
		return this;
	}
	
	@Override
	public void drawTexture(int x, int y, int width, int height, float zLevel, float partialTick)
	{
		drawTexture(x, y, width, height, zLevel, partialTick, defColor);
	}
	
	@Override
	public void drawTexture(int x, int y, int width, int height, float zLevel, float partialTick, IGuiColor color)
	{
	    if(width <= 0 || height <= 0) return;
	    
		GlStateManager.pushMatrix();
		
		float sx = (float)width / (float)texBounds.getWidth();
		float sy = (float)height / (float)texBounds.getHeight();
		
		if(maintainAspect)
		{
			float sa = Math.min(sx, sy);
			float dx = (sx - sa) * texBounds.getWidth() / 2F;
			float dy = (sy - sa) * texBounds.getHeight() / 2F;
			sx = sa;
			sy = sa;
			GlStateManager.translate(x + dx, y + dy, 0F);
		} else
		{
			GlStateManager.translate(x, y, 0F);
		}
		
		GlStateManager.scale(sx, sy, 1F);
		color.applyGlColor();
		
		
		Minecraft.getMinecraft().renderEngine.bindTexture(texture);
		GuiUtils.drawTexturedModalRect(0, 0, texBounds.getX(), texBounds.getY(), texBounds.getWidth(), texBounds.getHeight(), zLevel);
		
		GlStateManager.popMatrix();
	}
	
	@Override
	public ResourceLocation getTexture()
	{
		return this.texture;
	}
	
	@Override
	public IGuiRect getBounds()
	{
		return this.texBounds;
	}
}
