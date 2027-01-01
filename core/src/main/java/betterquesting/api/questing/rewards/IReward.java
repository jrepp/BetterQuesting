package betterquesting.api.questing.rewards;

import betterquesting.api2.storage.INBTSaveLoad;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.mc.ResourceLocation;


public interface IReward extends INBTSaveLoad<NBTTagCompound>
{
	String getUnlocalisedName();
	ResourceLocation getFactoryID();
	
}
