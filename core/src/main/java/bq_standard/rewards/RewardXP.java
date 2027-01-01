package bq_standard.rewards;

import betterquesting.api.questing.rewards.IReward;
import bq_standard.rewards.factory.FactoryRewardXP;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.mc.ResourceLocation;

public class RewardXP implements IReward
{
	public int amount = 1;
	public boolean levels = true;
	
	@Override
	public ResourceLocation getFactoryID()
	{
		return FactoryRewardXP.INSTANCE.getRegistryName();
	}
	
	@Override
	public String getUnlocalisedName()
	{
		return "bq_standard.reward.xp";
	}
	
	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		amount = nbt.getInteger("amount");
		levels = nbt.getBoolean("isLevels");
	}
	
	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		nbt.setInteger("amount", amount);
		nbt.setBoolean("isLevels", levels);
		return nbt;
	}
	
}
