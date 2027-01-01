package betterquesting.api2.client.gui.panels.content;

import betterquesting.api2.client.gui.misc.IGuiRect;
import betterquesting.api2.client.gui.panels.IGuiPanel;

import betterquesting.compat.gui.QuestGui;
import java.util.List;
import java.util.UUID;

public class PanelPlayerPortrait implements IGuiPanel
{
	private final IGuiRect transform;
	private boolean enabled = true;
	
	private final UUID playerID;
	
	public PanelPlayerPortrait(IGuiRect rect, UUID playerID, String username)
	{
		this.transform = rect;
		this.playerID = playerID;
	}
	
	@Override
	public void initPanel()
	{
	}
	
	@Override
	public void setEnabled(boolean state)
	{
		this.enabled = state;
	}
	
	@Override
	public boolean isEnabled()
	{
		return this.enabled;
	}
	
	@Override
	public IGuiRect getTransform()
	{
		return transform;
	}
	
	@Override
	public void drawPanel(int mx, int my, float partialTick)
	{
		// The original renders the player's model; only the face is drawn here
		IGuiRect bounds = this.getTransform();
		int size = Math.min(bounds.getWidth(), bounds.getHeight()) * 3 / 4;
		QuestGui.backend().playerHead(playerID, bounds.getX() + (bounds.getWidth() - size) / 2, bounds.getY() + (bounds.getHeight() - size) / 2, size, size);
	}
	
	@Override
	public boolean onMouseClick(int mx, int my, int click)
	{
		return false;
	}
	
	@Override
	public boolean onMouseRelease(int mx, int my, int click)
	{
		return false;
	}
	
	@Override
	public boolean onMouseScroll(int mx, int my, int scroll)
	{
		return false;
	}
	
	@Override
	public boolean onKeyTyped(char c, int keycode)
	{
		return false;
	}
	
	@Override
	public List<String> getTooltip(int mx, int my)
	{
		return null;
	}
}
