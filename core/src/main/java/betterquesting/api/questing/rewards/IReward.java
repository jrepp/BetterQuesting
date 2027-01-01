package betterquesting.api.questing.rewards;

import betterquesting.api.questing.IQuest;
import betterquesting.api2.storage.DBEntry;
import betterquesting.api2.storage.INBTSaveLoad;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.mc.ResourceLocation;


public interface IReward extends INBTSaveLoad<NBTTagCompound>
{
	String getUnlocalisedName();
	ResourceLocation getFactoryID();
	
	boolean canClaim(EntityPlayer player, DBEntry<IQuest> quest);
	void claimReward(EntityPlayer player, DBEntry<IQuest> quest);

	/** A translation key saying why this reward can not be given at all, for the player who asks. Null if it can. */
	default String getRefusal(EntityPlayer player, DBEntry<IQuest> quest)
	{
		return null;
	}
	
}
