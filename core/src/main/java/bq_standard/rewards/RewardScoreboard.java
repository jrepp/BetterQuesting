package bq_standard.rewards;

import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.rewards.IReward;
import betterquesting.api2.storage.DBEntry;
import bq_standard.core.BQ_Standard;
import bq_standard.rewards.factory.FactoryRewardScoreboard;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.log.Level;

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
	public boolean canClaim(EntityPlayer player, DBEntry<IQuest> quest)
	{
		return true;
	}
	
	@Override
	public void claimReward(EntityPlayer player, DBEntry<IQuest> quest)
	{
		player.changeScore(score, type, value, relative);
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
