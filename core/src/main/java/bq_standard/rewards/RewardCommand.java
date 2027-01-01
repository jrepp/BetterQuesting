package bq_standard.rewards;

import betterquesting.api.questing.rewards.IReward;
import bq_standard.rewards.factory.FactoryRewardCommand;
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
