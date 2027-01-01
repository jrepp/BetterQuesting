package betterquesting.client.themes;

import bq_standard.client.theme.BQSTextures;
import java.io.InputStream;
import betterquesting.compat.gui.QuestGui;
import betterquesting.compat.gui.GuiSettings;
import betterquesting.api.utils.JsonHelper;
import betterquesting.api2.client.gui.misc.GuiPadding;
import betterquesting.api2.client.gui.misc.GuiRectangle;
import betterquesting.api2.client.gui.resources.colors.GuiColorStatic;
import betterquesting.api2.client.gui.resources.colors.IGuiColor;
import betterquesting.api2.client.gui.resources.lines.IGuiLine;
import betterquesting.api2.client.gui.resources.lines.SimpleLine;
import betterquesting.api2.client.gui.resources.textures.IGuiTexture;
import betterquesting.api2.client.gui.resources.textures.SlicedTexture;
import betterquesting.api2.client.gui.themes.GuiKey;
import betterquesting.api2.client.gui.themes.IGuiTheme;
import betterquesting.api2.client.gui.themes.IThemeRegistry;
import betterquesting.api2.client.gui.themes.presets.*;
import betterquesting.client.gui2.GuiHome;
import betterquesting.client.themes.midnight.Midnight;
import betterquesting.core.BetterQuesting;
import com.google.gson.*;
import betterquesting.compat.gui.GuiScreen;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.log.Level;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Function;

public class ThemeRegistry implements IThemeRegistry
{
	public static final ThemeRegistry INSTANCE = new ThemeRegistry();
	
	private static final IGuiTexture NULL_TEXTURE = new SlicedTexture(PresetTexture.TX_NULL, new GuiRectangle(0,0,32,32), new GuiPadding(8,8,8,8));
	private static final IGuiLine NULL_LINE = new SimpleLine();
	private static final IGuiColor NULL_COLOR = new GuiColorStatic(0xFF000000);
	
	private final HashMap<ResourceLocation, IGuiTexture> defTextures = new HashMap<>();
	private final HashMap<ResourceLocation, IGuiLine> defLines = new HashMap<>();
	private final HashMap<ResourceLocation, IGuiColor> defColors = new HashMap<>();
	private final HashMap<GuiKey<?>, Function<?, GuiScreen>> defGuis = new HashMap<>();
	
	private final LinkedHashMap<ResourceLocation, IGuiTheme> themes = new LinkedHashMap<>();
	private final List<ResourceLocation> loadedThemes = new ArrayList<>();
	
	private final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private IGuiTheme activeTheme = null;
	
	private boolean setup = false;
	
	public ThemeRegistry()
	{
		PresetTexture.registerTextures(this);
		PresetIcon.registerIcons(this);
		PresetLine.registerLines(this);
		PresetColor.registerColors(this);
		BQSTextures.registerTextures(this);
		
		registerTheme(Midnight.create());
		// Without parts of its own it shows the defaults above, the look the original starts with
		registerTheme(new ResourceTheme(null, new ResourceLocation("betterquesting:light"), "Original"));
        
        setDefaultGui(PresetGUIs.HOME, arg -> new GuiHome(arg.parent));
        	}
	
	@Override
	public void registerTheme(IGuiTheme theme)
	{
		if(theme == null || theme.getID() == null)
		{
			throw new NullPointerException("Cannot register null theme");
		} else if(themes.containsKey(theme.getID()))
		{
			//throw new IllegalArgumentException("Cannot register duplicate theme: " + theme.getID());
		}
		
		themes.put(theme.getID(), theme);
		
		if(activeTheme == null) setup = false; // A theme was registered that could possibly resolve the currently configured theme
	}
	
	/**
	 * Sets the default fallback texture. Only use if you're defining your own custom texture ID
	 */
	@Override
	public void setDefaultTexture(ResourceLocation key, IGuiTexture tex)
	{
		if(key == null || tex == null)
		{
			throw new NullPointerException("Tried to register a default theme texture with one or more NULL arguments");
		}
		
		defTextures.put(key, tex);
	}
	
	/**
	 * Sets the default fallback texture. Only use if you're defining your own custom texture ID
	 */
	@Override
	public void setDefaultLine(ResourceLocation key, IGuiLine line)
	{
		if(key == null || line == null)
		{
			throw new NullPointerException("Tried to register a default theme line with one or more NULL arguments");
		}
		
        defLines.put(key, line);
	}
	
	/**
	 * Sets the default fallback texture. Only use if you're defining your own custom texture ID
	 */
	@Override
	public void setDefaultColor(ResourceLocation key, IGuiColor color)
	{
	    if(key == null || color == null)
        {
            throw new NullPointerException("Tried to register default theme colour with one or more NULL arguments");
        }
		
        defColors.put(key, color);
	}
	
	@Override
	public <T> void setDefaultGui(GuiKey<T> key, Function<T, GuiScreen> func)
    {
        if(key == null || func == null)
        {
            throw new NullPointerException("Tried to register a default gui with one or more NULL arguments");
        }
        
        defGuis.put(key, func);
    }
	
	@Override
	public void setTheme(ResourceLocation id)
	{
		setTheme(themes.get(id), id);
	}
	
	@Override
    public IGuiTheme getTheme(ResourceLocation key)
    {
        if(key == null) return null;
        return themes.get(key);
    }
	
	private void setTheme(IGuiTheme theme, ResourceLocation id)
	{
		this.activeTheme = theme;
		
		GuiSettings.curTheme = id == null ? "" : id.toString();
		
		QuestGui.backend().saveTheme(GuiSettings.curTheme);
	}
	
	@Override
	public IGuiTheme getCurrentTheme()
	{
	    if(!setup && this.activeTheme == null)
        {
            this.activeTheme = this.getTheme(new ResourceLocation(GuiSettings.curTheme));
            setup = true;
        }
        
		return this.activeTheme;
	}
	
    /** Loads the bundled themes and applies the saved choice again. */
    public void reloadThemes()
    {
        activeTheme = null;
        setup = false;
        loadResourceThemes();
    }
	
    @Override
    public void loadResourceThemes()
    {
        loadedThemes.forEach(themes::remove);
        loadedThemes.clear();
        
        for(String domain : new String[]{"betterquesting", "bq_standard"})
        {
            String source = "/assets/" + domain + "/bq_themes.json";
            InputStream stream = betterquesting.compat.gui.Resources.open(source);
            if(stream == null) continue;
            
                try(InputStreamReader isr = new InputStreamReader(stream, StandardCharsets.UTF_8))
                {
                    JsonArray jAry = GSON.fromJson(isr, JsonArray.class);
                    isr.close();
                    
                    for(int i = 0; i < jAry.size(); i++)
                    {
                        JsonElement je = jAry.get(i);
                        
                        if(!(je instanceof JsonObject))
                        {
                            BetterQuesting.logger.log(Level.WARN, "Invalid theme entry at index " + i + " in " + source);
                            continue;
                        }
                        
                        JsonObject jThm = je.getAsJsonObject();
                        
                        if(jThm.has("themeType"))
                        {
                            BetterQuesting.logger.warn("Deprecated legacy theme entry " + i + " in " + source);
                            BetterQuesting.logger.warn("Please convert this to the new format");
                            continue;
                        }
                        
                        ResourceLocation parentID = !jThm.has("themeParent") ? null : new ResourceLocation(JsonHelper.GetString(jThm, "themeParent", "minecraft:null"));
                        String themeName = JsonHelper.GetString(jThm, "themeName", "Unnamed Theme");
                        String idRaw = JsonHelper.GetString(jThm, "themeID", themeName);
                        idRaw = idRaw.toLowerCase().trim().replaceAll(" ", "_");
                        if(!idRaw.contains(":")) idRaw = domain + ":" + idRaw;
                        ResourceLocation themeId = new ResourceLocation(idRaw);
                        
                        int n = 0;
                        while(themes.containsKey(themeId)) themeId = new ResourceLocation(domain, idRaw + n++);
                        
                        ResourceTheme resTheme;
                        
                        try
                        {
                            resTheme = new ResourceTheme(parentID, themeId, themeName);
                        } catch(Exception e)
                        {
                            BetterQuesting.logger.error("Failed to load theme entry " + i + " in " + source, e);
                            continue;
                        }
                        
                        resTheme.loadFromJson(jThm);
                        themes.put(resTheme.getID(), resTheme);
                        loadedThemes.add(resTheme.getID());
                    }
                } catch (Exception e)
                {
                    BetterQuesting.logger.error("Error reading bq_themes.json from " + source, e);
                }
        }
    }
	
	@Override
	public IGuiTexture getTexture(ResourceLocation key)
	{
		if(key == null) return NULL_TEXTURE;
		
		IGuiTexture tex = null;
		
		if(getCurrentTheme() != null) tex = activeTheme.getTexture(key);
		if(tex == null) tex = defTextures.get(key);
		return tex == null? NULL_TEXTURE : tex;
	}
	
	@Override
	public IGuiLine getLine(ResourceLocation key)
	{
		if(key == null) return NULL_LINE;
		
		IGuiLine line = null;
		
		if(getCurrentTheme() != null) line = activeTheme.getLine(key);
		if(line == null) line = defLines.get(key);
		return line == null? NULL_LINE : line;
	}
	
	@Override
	public IGuiColor getColor(ResourceLocation key)
	{
		if(key == null) return NULL_COLOR;
		
		IGuiColor color = null;
		
		if(getCurrentTheme() != null) color = activeTheme.getColor(key);
		if(color == null) color = defColors.get(key);
		return color == null? NULL_COLOR : color;
	}
	
	@Override
    @SuppressWarnings("unchecked")
	public <T> GuiScreen getGui(GuiKey<T> key, T args)
    {
        if(key == null) return null;
        
        Function<T, GuiScreen> func = null;
        
        if(getCurrentTheme() != null) func = activeTheme.getGui(key);
        if(func == null) func = (Function<T, GuiScreen>)defGuis.get(key);
        
        return func == null ? null : func.apply(args);
    }
	
	@Override
	public List<IGuiTheme> getAllThemes()
	{
		return new ArrayList<>(themes.values());
	}
    
    @Override
    public ResourceLocation[] getKnownTextures()
    {
        return defTextures.keySet().toArray(new ResourceLocation[0]);
    }
    
    @Override
    public ResourceLocation[] getKnownColors()
    {
        return defColors.keySet().toArray(new ResourceLocation[0]);
    }
    
    @Override
    public ResourceLocation[] getKnownLines()
    {
        return defLines.keySet().toArray(new ResourceLocation[0]);
    }
    
    @Override
    public GuiKey[] getKnownGuis()
    {
        return defGuis.keySet().toArray(new GuiKey[0]);
    }
}