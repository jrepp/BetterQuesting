package bq_standard.rewards;

import betterquesting.api.questing.rewards.IReward;
import betterquesting.api.utils.BigItemStack;
import betterquesting.api.utils.JsonHelper;
import bq_standard.rewards.factory.FactoryRewardChoice;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.compat.mc.ResourceLocation;

import java.util.*;

public class RewardChoice implements IReward
{
	/**
	 * The selected reward index to be claimed.<br>
	 * Should only ever be used client side. NEVER onHit server
	 */
	public final List<BigItemStack> choices = new ArrayList<>();
	private final TreeMap<UUID,Integer> selected = new TreeMap<>();
	
	@Override
	public ResourceLocation getFactoryID()
	{
		return FactoryRewardChoice.INSTANCE.getRegistryName();
	}
	
	@Override
	public String getUnlocalisedName()
	{
		return "bq_standard.reward.choice";
	}
	
	public int getSelecton(UUID uuid)
	{
		if(!selected.containsKey(uuid))
		{
			return -1;
		}
		
		return selected.get(uuid);
	}
	
	public void setSelection(UUID uuid, int value)
	{
		selected.put(uuid, value);
	}
	
	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		choices.clear();
		NBTTagList cList = nbt.getTagList("choices", 10);
		for(int i = 0; i < cList.tagCount(); i++)
		{
			choices.add(JsonHelper.JsonToItemStack(cList.getCompoundTagAt(i)));
		}
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		NBTTagList rJson = new NBTTagList();
		for(BigItemStack stack : choices)
		{
			rJson.appendTag(JsonHelper.ItemStackToJson(stack, new NBTTagCompound()));
		}
		nbt.setTag("choices", rJson);
		return nbt;
	}

}
