package betterquesting.api2.client.gui;

import betterquesting.api.client.gui.misc.IVolatileScreen;
import betterquesting.api.utils.RenderUtils;
import betterquesting.api2.client.gui.misc.*;
import betterquesting.api2.client.gui.panels.IGuiPanel;
import betterquesting.api2.client.gui.popups.PopChoice;
import betterquesting.api2.client.gui.themes.presets.PresetIcon;
import betterquesting.api2.utils.QuestTranslation;
import betterquesting.compat.gui.*;

import betterquesting.compat.annotation.Nonnull;
import java.util.List;
import java.util.ListIterator;
import java.util.concurrent.CopyOnWriteArrayList;

public class GuiScreenCanvas extends GuiScreen implements IScene
{
	private final List<IGuiPanel> guiPanels = new CopyOnWriteArrayList<>();
	private final GuiRectangle rootTransform = new GuiRectangle(0, 0, 0, 0, 0);
	private final GuiTransform transform = new GuiTransform(GuiAlign.FULL_BOX, new GuiPadding(16, 16, 16, 16), 0);
	private boolean enabled = true;
	private boolean useMargins = true;
	private boolean useDefaultBG = false;
	private boolean isVolatile = false;
	
	public final GuiScreen parent;
	
	private IGuiPanel popup = null;
	//private IGuiPanel focused = null;
	
	public GuiScreenCanvas(GuiScreen parent)
	{
		this.parent = parent;
	}
    
    @Override
    public void openPopup(@Nonnull IGuiPanel panel)
    {
        panel.getTransform().setParent(rootTransform);
        popup = panel;
        panel.initPanel();
        //forceFocus(panel);
    }
    
    @Override
    public void closePopup()
    {
        popup = null;
        //resetFocus();
    }
    
    @Override
	public IGuiRect getTransform()
	{
		return this.transform;
	}
	
	@Nonnull
	@Override
	public List<IGuiPanel> getChildren()
    {
        return this.guiPanels;
    }
    
	public GuiScreenCanvas useMargins(boolean enable)
    {
        this.useMargins = enable;
        return this;
    }
	
	public GuiScreenCanvas useDefaultBG(boolean enable)
    {
        this.useDefaultBG = enable;
        return this;
    }
    
    public GuiScreenCanvas setVolatile(boolean state)
    {
        this.isVolatile = state;
        return this;
    }
	
	/**
	 * Use initPanel() for embed support
	 */
	@Override
	public final void initGui()
	{
		initPanel();
	}
	
	@Override
    public void onGuiClosed()
    {
		Keyboard.enableRepeatEvents(false);
    }
	
	@Override
	public void initPanel()
	{
	    rootTransform.w = this.width;
	    rootTransform.h = this.height;
	    transform.setParent(rootTransform);
	    
	    if(useMargins)
        {
            int marginX = GuiSettings.guiWidth <= 0 ? 16 : Math.max(16, (this.width - GuiSettings.guiWidth) / 2);
            int marginY = GuiSettings.guiHeight <= 0 ? 16 : Math.max(16, (this.height - GuiSettings.guiHeight) / 2);
            transform.getPadding().setPadding(marginX, marginY, marginX, marginY);
		} else
        {
            transform.getPadding().setPadding(0, 0, 0, 0);
        }
		
		this.guiPanels.clear();
                
	    if(popup != null)
        {
            popup = null;
        }
	}
	
	@Override
	public void setEnabled(boolean state)
	{
		// Technically supported if you wanted something like a multiscreen where this isn't actually the root screen
		this.enabled = state;
	}
	
	@Override
	public boolean isEnabled()
	{
		return this.enabled;
	}
	
	/**
	 * Use initPanel() for embed support
	 */
	@Override
	public final void drawScreen(int mx, int my, float partialTick)
	{
		if(useDefaultBG) QuestGui.backend().gradientRect(0, 0, width, height, 0xC0101010, 0xD0101010);
		
		GlStateManager.pushMatrix();
		GlStateManager.color(1F, 1F, 1F, 1F);
		
		this.drawPanel(mx, my, partialTick);
		
		GlStateManager.popMatrix();
		
		List<String> tt = getTooltip(mx, my);
		
		if(tt != null && tt.size() > 0)
		{
			QuestGui.backend().drawTooltip(tt, null, mx, my, width, height);
		}
	}
	
	@Override
	public void mouseClick(int mx, int my, int click)
	{
		super.mouseClick(mx, my, click);
		this.onMouseClick(mx, my, click);
	}
	
	@Override
	public void mouseRelease(int mx, int my, int click)
	{
		super.mouseRelease(mx, my, click);
		this.onMouseRelease(mx, my, click);
	}
	
	@Override
	public void mouseScroll(int mx, int my, int direction)
	{
		if(direction != 0) this.onMouseScroll(mx, my, Integer.signum(direction));
	}
	
	@Override
    public void keyTyped(char c, int keyCode)
    {
        if(keyCode == Keyboard.KEY_ESCAPE)
        {
        	close();
			return;
        }
        
        this.onKeyTyped(c, keyCode);
    }
	
	/** Asks first if the screen holds unsaved changes. */
	@Override
	public void close()
	{
		if(this.isVolatile || this instanceof IVolatileScreen)
		{
			openPopup(new PopChoice(QuestTranslation.translate("betterquesting.gui.closing_warning") + "\n\n" + QuestTranslation.translate("betterquesting.gui.closing_confirm"), PresetIcon.ICON_NOTICE.getTexture(), this::confirmClose, QuestTranslation.translate("gui.yes"), QuestTranslation.translate("gui.no")));
		} else
		{
			this.mc.displayGuiScreen(null);
		}
	}
	
	@Override
	public void back()
	{
		this.mc.displayGuiScreen(parent);
	}
	
	@Override
	public void drawPanel(int mx, int my, float partialTick)
	{
		for(IGuiPanel entry : guiPanels)
		{
			if(entry.isEnabled())
			{
				entry.drawPanel(mx, my, partialTick);
			}
		}
		
		if(popup != null && popup.isEnabled())
        {
            popup.drawPanel(mx, my, partialTick);
        }
	}
	
	@Override
	public boolean onMouseClick(int mx, int my, int click)
	{
		boolean used = false;
		
		if(popup != null && popup.isEnabled())
        {
            popup.onMouseClick(mx, my, click);
            return true;// Regardless of whether this is actually used we prevent other things from being edited
        }
		
		ListIterator<IGuiPanel> pnIter = guiPanels.listIterator(guiPanels.size());
		
		while(pnIter.hasPrevious())
		{
			IGuiPanel entry = pnIter.previous();
			
			if(entry.isEnabled() && entry.onMouseClick(mx, my, click))
			{
				used = true;
				break;
			}
		}
		
		return used;
	}
	
	@Override
	public boolean onMouseRelease(int mx, int my, int click)
	{
		boolean used = false;
		
		if(popup != null && popup.isEnabled())
        {
            popup.onMouseRelease(mx, my, click);
            return true;// Regardless of whether this is actually used we prevent other things from being edited
        }
		
		ListIterator<IGuiPanel> pnIter = guiPanels.listIterator(guiPanels.size());
		
		while(pnIter.hasPrevious())
		{
			IGuiPanel entry = pnIter.previous();
			
			if(entry.isEnabled() && entry.onMouseRelease(mx, my, click))
			{
				used = true;
				break;
			}
		}
		
		return used;
	}
	
	@Override
	public boolean onMouseScroll(int mx, int my, int scroll)
	{
		boolean used = false;
		
		if(popup != null && popup.isEnabled())
        {
            popup.onMouseScroll(mx, my, scroll);
            return true;// Regardless of whether this is actually used we prevent other things from being edited
        }
		
		ListIterator<IGuiPanel> pnIter = guiPanels.listIterator(guiPanels.size());
		
		while(pnIter.hasPrevious())
		{
			IGuiPanel entry = pnIter.previous();
			
			if(entry.isEnabled() && entry.onMouseScroll(mx, my, scroll))
			{
				used = true;
				break;
			}
		}
		
		return used;
	}
	
	@Override
	public boolean onKeyTyped(char c, int keycode)
	{
		boolean used = false;
		
		if(popup != null)
        {
            if(popup.isEnabled())
            {
                popup.onKeyTyped(c, keycode);
                return true;// Regardless of whether this is actually used we prevent other things from being edited
            }
        }
		
		ListIterator<IGuiPanel> pnIter = guiPanels.listIterator(guiPanels.size());
		
		while(pnIter.hasPrevious())
		{
			IGuiPanel entry = pnIter.previous();
			
			if(entry.isEnabled() && entry.onKeyTyped(c, keycode))
			{
				used = true;
				break;
			}
		}
		
		if(!used && GuiSettings.closeKey == keycode)
		{
			close();
		}
		
		return used;
	}
	
	@Override
	public List<String> getTooltip(int mx, int my)
	{
		ListIterator<IGuiPanel> pnIter = guiPanels.listIterator(guiPanels.size());
		List<String> tt;
		
		if(popup != null && popup.isEnabled())
        {
            tt = popup.getTooltip(mx, my);
            if(tt != null) return tt;
        }
		
		while(pnIter.hasPrevious())
		{
			IGuiPanel entry = pnIter.previous();
			if(!entry.isEnabled()) continue;
			
			tt = entry.getTooltip(mx, my);
			if(tt != null) return tt;
		}
		
		return null;
	}
	
	@Override
	public void addPanel(IGuiPanel panel)
	{
		if(panel == null || guiPanels.contains(panel))
		{
			return;
		}
		
		guiPanels.add(panel);
		guiPanels.sort(ComparatorGuiDepth.INSTANCE);
		panel.getTransform().setParent(getTransform());
		panel.initPanel();
	}
	
	@Override
	public boolean removePanel(IGuiPanel panel)
	{
		return guiPanels.remove(panel);
	}
	
	@Override
	public void resetCanvas()
	{
		guiPanels.clear();
	}
	
	@Override
    public boolean doesGuiPauseGame()
    {
        return false; // Halts packet handling if paused
    }
	
	private void confirmClose(int id)
    {
        if(id == 0)
        {
            this.mc.displayGuiScreen(null);
        }
    }
}
