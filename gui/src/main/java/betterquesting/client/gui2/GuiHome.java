package betterquesting.client.gui2;

import betterquesting.api2.client.gui.panels.content.PanelTextBox;
import betterquesting.api2.client.gui.panels.content.PanelTitle;
import betterquesting.api2.client.gui.panels.content.PanelProgress;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.party.IParty;
import betterquesting.api2.client.gui.GuiScreenCanvas;
import betterquesting.api2.client.gui.controls.IPanelButton;
import betterquesting.api2.client.gui.controls.PanelButton;
import betterquesting.api2.client.gui.events.PEventBroadcaster;
import betterquesting.api2.client.gui.events.PanelEvent;
import betterquesting.api2.client.gui.events.types.PEventButton;
import betterquesting.api2.client.gui.misc.GuiAlign;
import betterquesting.api2.client.gui.misc.GuiPadding;
import betterquesting.api2.client.gui.misc.GuiRectangle;
import betterquesting.api2.client.gui.misc.GuiTransform;
import betterquesting.api2.client.gui.panels.CanvasEmpty;
import betterquesting.api2.client.gui.panels.CanvasTextured;
import betterquesting.api2.client.gui.resources.textures.IGuiTexture;
import betterquesting.api2.client.gui.resources.textures.SimpleTexture;
import betterquesting.api2.client.gui.themes.presets.PresetColor;
import betterquesting.api2.client.gui.themes.presets.PresetIcon;
import betterquesting.api2.client.gui.themes.presets.PresetTexture;
import betterquesting.api2.storage.DBEntry;
import betterquesting.api2.utils.QuestTranslation;
import betterquesting.client.gui2.party.GuiPartyCreate;
import betterquesting.client.gui2.party.GuiPartyManage;
import betterquesting.questing.party.PartyManager;
import betterquesting.storage.QuestSettings;
import betterquesting.compat.gui.Minecraft;
import betterquesting.compat.gui.GuiScreen;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.gui.Vector4f;

import java.util.function.Consumer;

public class GuiHome extends GuiScreenCanvas
{
	public static GuiScreen bookmark;
	
	public GuiHome(GuiScreen parent)
	{
		super(parent);
	}
	
	@Override
	public void initPanel()
	{
		super.initPanel();
		
		PEventBroadcaster.INSTANCE.register((Consumer<PanelEvent>)this::onButtonPress, PEventButton.class);
		
		ResourceLocation homeGui = new ResourceLocation(QuestSettings.INSTANCE.getProperty(NativeProps.HOME_IMAGE));
		IGuiTexture homeSplashBG = new SimpleTexture(homeGui, new GuiRectangle(0, 0, 256, 128));
		IGuiTexture homeSplashTitle = new SimpleTexture(homeGui, new GuiRectangle(0, 128, 256, 128)).maintainAspect(true);
		float ancX = QuestSettings.INSTANCE.getProperty(NativeProps.HOME_ANC_X);
		float ancY = QuestSettings.INSTANCE.getProperty(NativeProps.HOME_ANC_Y);
		int offX = QuestSettings.INSTANCE.getProperty(NativeProps.HOME_OFF_X);
		int offY = QuestSettings.INSTANCE.getProperty(NativeProps.HOME_OFF_Y);
		
		// Background panel
		CanvasTextured bgCan = new CanvasTextured(new GuiTransform(GuiAlign.FULL_BOX, new GuiPadding(0, 0, 0, 0), 0), PresetTexture.PANEL_MAIN.getTexture());
		this.addPanel(bgCan);
		
		// Inner canvas bounds
		CanvasEmpty inCan = new CanvasEmpty(new GuiTransform(GuiAlign.FULL_BOX, new GuiPadding(16, 16, 16, 16), 0));
		bgCan.addPanel(inCan);
		
		// A theme may have a picture of its own, but the one a book brings comes first
		boolean themed = PresetTexture.HOME.isShown() && NativeProps.HOME_IMAGE.getDefault().equals(QuestSettings.INSTANCE.getProperty(NativeProps.HOME_IMAGE));
		if(themed) homeSplashBG = PresetTexture.HOME.getTexture();
		
		CanvasTextured splashCan = new CanvasTextured(new GuiTransform(GuiAlign.FULL_BOX, new GuiPadding(0, 0, 0, 32), 0), homeSplashBG);
		inCan.addPanel(splashCan);
		CanvasTextured splashTitle = new CanvasTextured(new GuiTransform(new Vector4f(ancX, ancY, ancX, ancY), new GuiPadding(offX, offY, -256 - offX, -128 - offY), 0), homeSplashTitle);
		if(themed) addTitle(splashCan);
		else splashCan.addPanel(splashTitle);
		
		PanelButton btnExit = new PanelButton(new GuiTransform(new Vector4f(0F, 1F, 0.25F, 1F), new GuiPadding(0, -32, 0, 0), 0), 0, QuestTranslation.translate("betterquesting.home.exit"));
		inCan.addPanel(btnExit);
		
		PanelButton btnQuests = new PanelButton(new GuiTransform(new Vector4f(0.25F, 1F, 0.5F, 1F), new GuiPadding(0, -32, 0, 0), 0), 1, QuestTranslation.translate("betterquesting.home.quests")).setPrimary();
		inCan.addPanel(btnQuests);
		PanelButton btnParty = new PanelButton(new GuiTransform(new Vector4f(0.5F, 1F, 0.75F, 1F), new GuiPadding(0, -32, 0, 0), 0), 2, QuestTranslation.translate("betterquesting.home.party"));
		btnParty.setActive(QuestSettings.INSTANCE.getProperty(NativeProps.PARTY_ENABLE));
		inCan.addPanel(btnParty);
		PanelButton btnTheme = new PanelButton(new GuiTransform(new Vector4f(0.75F, 1F, 1F, 1F), new GuiPadding(0, -32, 0, 0), 0), 3, QuestTranslation.translate("betterquesting.home.theme"));
		inCan.addPanel(btnTheme);
	}
	
	private void addTitle(CanvasTextured splash)
	{
		String name = QuestSettings.INSTANCE.getProperty(NativeProps.PACK_NAME);
		splash.addPanel(new PanelTitle(new GuiTransform(GuiAlign.TOP_EDGE, new GuiPadding(8, 14, 8, -38), 0), name.isEmpty() ? "Better Questing" : name));
		
		QuestProgress progress = QuestProgress.ofBook(mc.playerId());
		if(progress.total == 0) return;
		splash.addPanel(new PanelTextBox(new GuiTransform(GuiAlign.TOP_EDGE, new GuiPadding(8, 42, 8, -54), 0), QuestTranslation.translate("betterquesting.home.progress", progress.done, progress.total)).setAlignment(1).setColor(PresetColor.TEXT_AUX_0.getColor()).enableShadow(true));
		splash.addPanel(new PanelProgress(new GuiTransform(GuiAlign.TOP_CENTER, -60, 56, 120, 6, 0), progress.part()));
	}
	
	private void onButtonPress(PanelEvent event)
	{
	    if(!(event instanceof PEventButton)) return;
	    
		Minecraft mc = Minecraft.getMinecraft();
		IPanelButton btn = ((PEventButton)event).getButton();
		
		if(btn.getButtonID() == 0) // Exit
		{
			mc.displayGuiScreen(this.parent);
		} else if(btn.getButtonID() == 1) // Quests
		{
			mc.displayGuiScreen(new GuiQuestLines(this));
		} else if(btn.getButtonID() == 2) // Party
		{
			DBEntry<IParty> party = PartyManager.INSTANCE.getParty(Minecraft.getMinecraft().playerId());
			
			if(party != null)
			{
				mc.displayGuiScreen(new GuiPartyManage(this));
			} else
			{
				mc.displayGuiScreen(new GuiPartyCreate(this));
			}
		} else if(btn.getButtonID() == 3) // Theme
		{
			mc.displayGuiScreen(new GuiThemes(this));
		}
	}
}
