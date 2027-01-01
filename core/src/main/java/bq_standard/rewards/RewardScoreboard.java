package bq_standard.rewards;

import betterquesting.api.questing.rewards.IReward;
import bq_standard.rewards.factory.FactoryRewardScoreboard;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.mc.ResourceLocation;

public class RewardScoreboard implements IReward
{
	public String score = "Reputation";
	public String type = "dummy";
	public boolean relative = true;
	public int value = 1;
	
	@Override
	public ResourceLocation getFactoryID()
	{
		return FactoryRewardScoreboard.INSTANCE.getRegistryName();
	}
	
	@Override
	public String getUnlocalisedName()
	{
		return "bq_standard.reward.scoreboard";
	}
	
	@Override
	public void readFromNBT(NBTTagCompound json)
	{
		score = json.getString("score");
		type = json.getString("type");
		value = json.getInteger("value");
		relative = json.getBoolean("relative");
	}
	
	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound json)
	{
		json.setString("score", score);
		json.setString("type", "dummy");
		json.setInteger("value", value);
		json.setBoolean("relative", relative);
		return json;
	}

}
