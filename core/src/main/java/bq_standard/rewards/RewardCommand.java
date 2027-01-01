package bq_standard.rewards;

import java.util.List;
import java.util.ArrayList;
import betterquesting.api.api.QuestingAPI;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.rewards.IReward;
import betterquesting.api2.storage.DBEntry;
import bq_standard.rewards.factory.FactoryRewardCommand;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.mc.ResourceLocation;


public class RewardCommand implements IReward
{
	public String command = "#Script Comment\nsay Running reward script...\nsay @s Claimed a reward";
	public String title = "bq_standard.reward.command";
	public String desc = "Run a command script";
	public boolean viaPlayer = false;
	public boolean hideIcon = true;
	public boolean asScript = true;
	
	@Override
	public ResourceLocation getFactoryID()
	{
		return FactoryRewardCommand.INSTANCE.getRegistryName();
	}
	
	@Override
	public String getUnlocalisedName()
	{
		return title;
	}
	
	@Override
	public boolean canClaim(EntityPlayer player, DBEntry<IQuest> quest)
	{
		return getRefusal(player, quest) == null;
	}
	
	// The original ran whatever was there. Commands written for 1.12 may not parse now, and the reward would be lost.
	@Override
	public String getRefusal(EntityPlayer player, DBEntry<IQuest> quest)
	{
		return player.canRunCommands(getCommands(player), viaPlayer) ? null : "betterquesting.refuse.bad_command";
	}
	
	private String[] getCommands(EntityPlayer player)
	{
		// NOTE: These replacements are only kept for legacy reasons. Entity selectors are much more suitable and more powerful
		String tmp = command.replaceAll("VAR_NAME", player.getName());
		String finCom = tmp.replaceAll("VAR_UUID", QuestingAPI.getQuestingUUID(player).toString());
		
		List<String> lines = new ArrayList<>();
		
		// New functions don't support preceeding forward slash so we remove them on legacy commands
		for(String line : finCom.split("\n"))
		{
			line = line.trim();
			if(line.startsWith("/")) line = line.substring(1);
			if(!line.isEmpty() && !line.startsWith("#")) lines.add(line);
		}
		
		return lines.toArray(new String[0]);
	}
	
    @Override
	public void claimReward(final EntityPlayer player, DBEntry<IQuest> quest)
	{
		player.runCommands(getCommands(player), viaPlayer);
	}
	
	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		command = nbt.getString("command");
		title = nbt.hasKey("title", 8) ? nbt.getString("title") : "bq_standard.reward.command";
		desc = nbt.hasKey("description", 8) ? nbt.getString("description") : "Run a command script";
		viaPlayer = nbt.getBoolean("viaPlayer");
		hideIcon = !nbt.hasKey("hideBlockIcon", 1) || nbt.getBoolean("hideBlockIcon");
		asScript = !nbt.hasKey("asScript", 1) || nbt.getBoolean("asScript");
	}
	
	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		nbt.setString("command", command);
		nbt.setString("title", title);
		nbt.setString("description", desc);
		nbt.setBoolean("viaPlayer", viaPlayer);
		nbt.setBoolean("hideBlockIcon", hideIcon);
		nbt.setBoolean("asScript", asScript);
		return nbt;
	}
	
}
