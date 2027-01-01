package bq_standard.client.theme;

import betterquesting.client.themes.ThemeRegistry;
import betterquesting.api2.client.gui.misc.GuiRectangle;
import betterquesting.api2.client.gui.resources.textures.IGuiTexture;
import betterquesting.api2.client.gui.resources.textures.SimpleTexture;
import betterquesting.api2.client.gui.themes.IThemeRegistry;
import betterquesting.compat.mc.ResourceLocation;

public enum BQSTextures
{
    LOOT_CHEST("loot_chest"),
    LOOT_GLOW("loot_glow"),
    
    HAND_LEFT("hand_left"),
    HAND_RIGHT("hand_right"),
    ATK_SYMB("attack_symb"),
    USE_SYMB("use_symb");
    
    public static final ResourceLocation TX_UI_ELEMENTS = new ResourceLocation("bq_standard", "textures/gui/gui_elements.png");
    
    private final ResourceLocation key;
	
	BQSTextures(String key)
	{
		this.key = new ResourceLocation("bq_standard", key);
	}
	
	public IGuiTexture getTexture()
	{
		return ThemeRegistry.INSTANCE.getTexture(this.key);
	}
	
	public ResourceLocation getKey()
	{
		return this.key;
	}
	
	// The registry passes itself in, as it calls this while it is still being made
	public static void registerTextures(IThemeRegistry tReg)
    {
        tReg.setDefaultTexture(LOOT_CHEST.key, new SimpleTexture(TX_UI_ELEMENTS, new GuiRectangle(0, 0, 128, 68)));
        tReg.setDefaultTexture(LOOT_GLOW.key, new SimpleTexture(TX_UI_ELEMENTS, new GuiRectangle(128, 0, 32, 32)));
        
        tReg.setDefaultTexture(HAND_LEFT.key, new SimpleTexture(TX_UI_ELEMENTS, new GuiRectangle(0, 80, 16, 16)));
        tReg.setDefaultTexture(HAND_RIGHT.key, new SimpleTexture(TX_UI_ELEMENTS, new GuiRectangle(16, 80, 16, 16)));
        tReg.setDefaultTexture(ATK_SYMB.key, new SimpleTexture(TX_UI_ELEMENTS, new GuiRectangle(32, 80, 16, 16)));
        tReg.setDefaultTexture(USE_SYMB.key, new SimpleTexture(TX_UI_ELEMENTS, new GuiRectangle(48, 80, 16, 16)));
    }
}
