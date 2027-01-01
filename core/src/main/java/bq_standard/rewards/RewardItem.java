package bq_standard.rewards;

import betterquesting.compat.ItemResolver;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.rewards.IReward;
import betterquesting.api.utils.BigItemStack;
import betterquesting.api.utils.JsonHelper;
import betterquesting.api2.storage.DBEntry;
import bq_standard.core.BQ_Standard;
import bq_standard.rewards.factory.FactoryRewardItem;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.log.Level;

import java.util.ArrayList;
import java.util.List;

public class RewardItem implements IReward
{
	public final List<BigItemStack> items = new ArrayList<>();
	
	@Override
	public ResourceLocation getFactoryID()
	{
		return FactoryRewardItem.INSTANCE.getRegistryName();
	}
	
	@Override
	public String getUnlocalisedName()
	{
		return "bq_standard.reward.item";
	}
	
	@Override
	public boolean canClaim(EntityPlayer player, DBEntry<IQuest> quest)
	{
		return getRefusal(player, quest) == null;
	}
	
	@Override
	public String getRefusal(EntityPlayer player, DBEntry<IQuest> quest)
	{
		for(BigItemStack r : items)
		{
			if(ItemResolver.getInstance().resolve(r.getBaseStack()).isEmpty()) return "betterquesting.refuse.unknown_item";
		}
		
		return null;
	}

	@Override
	public void claimReward(EntityPlayer player, DBEntry<IQuest> quest)
	{
		for(BigItemStack r : items)
		{
			GiveItems.give(player, r);
		}
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		items.clear();
		NBTTagList rList = nbt.getTagList("rewards", 10);
		for(int i = 0; i < rList.tagCount(); i++)
		{
			try
			{
				BigItemStack item = JsonHelper.JsonToItemStack(rList.getCompoundTagAt(i));
				if(item != null) items.add(item);
			} catch(Exception e)
			{
				BQ_Standard.logger.log(Level.ERROR, "Unable to load reward item data", e);
			}
		}
	}

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		NBTTagList rJson = new NBTTagList();
		for(BigItemStack stack : items)
		{
			rJson.appendTag(JsonHelper.ItemStackToJson(stack, new NBTTagCompound()));
		}
		nbt.setTag("rewards", rJson);
		return nbt;
	}

}
