package betterquesting.client.themes.midnight;

import betterquesting.api2.client.gui.resources.colors.GuiColorPulse;
import betterquesting.api2.client.gui.resources.colors.GuiColorStatic;
import betterquesting.api2.client.gui.resources.colors.IGuiColor;
import betterquesting.api2.client.gui.resources.lines.IGuiLine;
import betterquesting.api2.client.gui.resources.lines.SimpleLine;
import betterquesting.api2.client.gui.resources.textures.IGuiTexture;
import betterquesting.api2.client.gui.themes.presets.PresetColor;
import betterquesting.api2.client.gui.themes.presets.PresetLine;
import betterquesting.api2.client.gui.themes.presets.PresetTexture;
import betterquesting.client.themes.ResourceTheme;
import betterquesting.compat.mc.ResourceLocation;

/** The look of this port: the colors of Minosoft's menus, drawn instead of painted. */
public final class Midnight
{
    public static final ResourceLocation ID = new ResourceLocation("betterquesting", "midnight");
    
    static final int ACCENT = 0xFF7CE38B;
    static final int INFO = 0xFF4FB3FF;
    static final int GOLD = 0xFFFFC857;
    static final int BORDER = 0xFF405060;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int LOCKED = 0xFF5B6B7C;
    
    public static ResourceTheme create()
    {
        ResourceTheme theme = new ResourceTheme(null, ID, "Midnight");
        
        set(theme, PresetTexture.PANEL_MAIN, new BoxTexture(0xF8223140, 0xF80B1117, 0xFF4D6175, 1).pool());
        set(theme, PresetTexture.PANEL_DARK, new BoxTexture(0xF8121B24, 0xF80B1117, BORDER, 0));
        set(theme, PresetTexture.PANEL_INNER, new BoxTexture(0xFF16212C, 0xFF0D151D, BORDER, 0).pool());
        set(theme, PresetTexture.CARD, new BoxTexture(0xFF1A2733, 0xFF121C25, 0xFF3A4B5B, 0));
        set(theme, PresetTexture.ITEM_FRAME, new BoxTexture(0xFF0D151D, 0xFF1B2630, BORDER, 0));
        set(theme, PresetTexture.AUX_FRAME_0, new MapTexture());
        set(theme, PresetTexture.AUX_FRAME_1, new BoxTexture(0xFF16212C, 0xFF0D151D, BORDER, 0));
        set(theme, PresetTexture.TOOLTIP, new BoxTexture(0xF81E2C3A, 0xF80B1117, 0xFF5A7086, 0));
        set(theme, PresetTexture.HOME, new SceneTexture());
        
        IGuiTexture off = new BoxTexture(0x90222D38, 0x90161F28, 0xFF2B3641, 0).gap(1);
        IGuiTexture control = new BoxTexture(0xFF334452, 0xFF1B2630, BORDER, 2).gap(1).light(ACCENT);
        for(PresetTexture key : new PresetTexture[]{PresetTexture.BTN_NORMAL_0, PresetTexture.BTN_CLEAN_0, PresetTexture.BTN_ALT_0, PresetTexture.BTN_PRIMARY_0}) set(theme, key, off);
        for(PresetTexture key : new PresetTexture[]{PresetTexture.BTN_NORMAL_1, PresetTexture.BTN_NORMAL_2, PresetTexture.BTN_CLEAN_1,
                PresetTexture.BTN_CLEAN_2, PresetTexture.BTN_ALT_1, PresetTexture.BTN_ALT_2}) set(theme, key, control);
        IGuiTexture primary = new BoxTexture(0xFF3A7D55, 0xFF1F4A33, 0xFF5BB873, 2).gap(1).light(0xFFB8FFC4);
        set(theme, PresetTexture.BTN_PRIMARY_1, primary);
        set(theme, PresetTexture.BTN_PRIMARY_2, primary);
        set(theme, PresetTexture.BTN_SELECTED, new BoxTexture(0xFF2C5E44, 0xFF1F4A33, ACCENT, 0).gap(1));
        
        IGuiTexture track = new BoxTexture(0xFF0B1117, 0xFF0D151D, 0xFF28323C, 0);
        IGuiTexture bar = new BoxTexture(0xFF4A6072, 0xFF334452, 0xFF5A7086, 0);
        IGuiTexture barHover = new BoxTexture(0xFF3A7D55, 0xFF1F4A33, ACCENT, 0);
        IGuiTexture barOff = new BoxTexture(0xFF1B2630, 0xFF1B2630, 0xFF28323C, 0);
        set(theme, PresetTexture.SCROLL_V_BG, track);
        set(theme, PresetTexture.SCROLL_V_0, barOff);
        set(theme, PresetTexture.SCROLL_V_1, bar);
        set(theme, PresetTexture.SCROLL_V_2, barHover);
        set(theme, PresetTexture.SCROLL_H_BG, track);
        set(theme, PresetTexture.SCROLL_H_0, barOff);
        set(theme, PresetTexture.SCROLL_H_1, bar);
        set(theme, PresetTexture.SCROLL_H_2, barHover);
        
        IGuiTexture fill = new BoxTexture(0xFF8FF09D, 0xFF4FAE63, 0xFF2F6B40, 0);
        set(theme, PresetTexture.METER_V_0, track);
        set(theme, PresetTexture.METER_V_1, fill);
        set(theme, PresetTexture.METER_H_0, track);
        set(theme, PresetTexture.METER_H_1, fill);
        set(theme, PresetTexture.PROGRESS_0, track);
        set(theme, PresetTexture.PROGRESS_1, fill);
        
        IGuiTexture quest = new QuestTexture(false, false);
        IGuiTexture questGlow = new QuestTexture(false, true);
        IGuiTexture main = new QuestTexture(true, false);
        IGuiTexture mainGlow = new QuestTexture(true, true);
        set(theme, PresetTexture.QUEST_NORM_0, quest);
        set(theme, PresetTexture.QUEST_NORM_1, questGlow);
        set(theme, PresetTexture.QUEST_NORM_2, questGlow);
        set(theme, PresetTexture.QUEST_NORM_3, quest);
        set(theme, PresetTexture.QUEST_AUX_0, quest);
        set(theme, PresetTexture.QUEST_AUX_1, questGlow);
        set(theme, PresetTexture.QUEST_AUX_2, questGlow);
        set(theme, PresetTexture.QUEST_AUX_3, quest);
        set(theme, PresetTexture.QUEST_MAIN_0, main);
        set(theme, PresetTexture.QUEST_MAIN_1, mainGlow);
        set(theme, PresetTexture.QUEST_MAIN_2, mainGlow);
        set(theme, PresetTexture.QUEST_MAIN_3, main);
        set(theme, PresetTexture.QUEST_HOVER, new QuestMark(QuestMark.Kind.HOVER));
        set(theme, PresetTexture.QUEST_MARK_0, new QuestMark(QuestMark.Kind.LOCKED));
        set(theme, PresetTexture.QUEST_MARK_2, new QuestMark(QuestMark.Kind.REWARD));
        set(theme, PresetTexture.QUEST_MARK_3, new QuestMark(QuestMark.Kind.DONE));
        
        set(theme, PresetTexture.TEXT_BOX_0, new BoxTexture(0xFF161F28, 0xFF161F28, 0xFF28323C, 0));
        set(theme, PresetTexture.TEXT_BOX_1, new BoxTexture(0xFF0B1117, 0xFF0D151D, BORDER, 0));
        set(theme, PresetTexture.TEXT_BOX_2, new BoxTexture(0xFF0B1117, 0xFF0D151D, ACCENT, 0));
        
        for(PresetColor key : new PresetColor[]{PresetColor.TEXT_AUX_0, PresetColor.TEXT_AUX_1, PresetColor.BTN_IDLE, PresetColor.BTN_HOVER}) set(theme, key, new GuiColorStatic(TEXT));
        set(theme, PresetColor.TEXT_HEADER, new GuiColorStatic(0xFFA6F7B2));
        set(theme, PresetColor.TEXT_MAIN, new GuiColorStatic(0xFFD5DEE8));
        set(theme, PresetColor.TEXT_HIGHLIGHT, new GuiColorStatic(INFO));
        set(theme, PresetColor.TEXT_WATERMARK, new GuiColorStatic(0xFF6F7F8F));
        set(theme, PresetColor.BTN_DISABLED, new GuiColorStatic(0xFF7A8896));
        set(theme, PresetColor.GUI_DIVIDER, new GuiColorStatic(0x28FFFFFF));
        set(theme, PresetColor.GRID_MAJOR, new GuiColorStatic(0x30FFFFFF));
        set(theme, PresetColor.GRID_MINOR, new GuiColorStatic(0x18FFFFFF));
        set(theme, PresetColor.UPDATE_NOTICE, new GuiColorPulse(GOLD, 0xFF9A7A38, 1.6, 0F));
        
        set(theme, PresetColor.QUEST_LINE_LOCKED, new GuiColorStatic(Paint.alpha(LOCKED, 0.55F)));
        set(theme, PresetColor.QUEST_LINE_UNLOCKED, new GuiColorStatic(INFO));
        set(theme, PresetColor.QUEST_LINE_PENDING, new GuiColorStatic(GOLD));
        set(theme, PresetColor.QUEST_LINE_COMPLETE, new GuiColorStatic(0xFF55A866));
        set(theme, PresetColor.QUEST_ICON_LOCKED, new GuiColorStatic(LOCKED));
        set(theme, PresetColor.QUEST_ICON_UNLOCKED, new GuiColorStatic(INFO));
        set(theme, PresetColor.QUEST_ICON_PENDING, new GuiColorStatic(GOLD));
        set(theme, PresetColor.QUEST_ICON_COMPLETE, new GuiColorStatic(ACCENT));
        
        set(theme, PresetLine.GUI_DIVIDER, new SimpleLine());
        set(theme, PresetLine.QUEST_LOCKED, new SimpleLine());
        set(theme, PresetLine.QUEST_UNLOCKED, new GlowLine(true));
        set(theme, PresetLine.QUEST_PENDING, new GlowLine(false));
        set(theme, PresetLine.QUEST_COMPLETE, new GlowLine(false));
        return theme;
    }
    
    private static void set(ResourceTheme theme, PresetTexture key, IGuiTexture texture)
    {
        theme.setTexture(key.getKey(), texture);
    }
    
    private static void set(ResourceTheme theme, PresetColor key, IGuiColor color)
    {
        theme.setColor(key.getKey(), color);
    }
    
    private static void set(ResourceTheme theme, PresetLine key, IGuiLine line)
    {
        theme.setLine(key.getKey(), line);
    }
}
