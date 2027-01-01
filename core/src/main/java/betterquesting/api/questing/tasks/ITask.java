package betterquesting.api.questing.tasks;

import betterquesting.api2.storage.INBTProgress;
import betterquesting.api2.storage.INBTSaveLoad;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.mc.ResourceLocation;

import betterquesting.compat.annotation.Nullable;
import java.util.UUID;

public interface ITask extends INBTSaveLoad<NBTTagCompound>, INBTProgress<NBTTagCompound>
{
	String getUnlocalisedName();
	ResourceLocation getFactoryID();
	
	boolean isComplete(UUID uuid);
	void setComplete(UUID uuid);
	
	void resetUser(@Nullable UUID uuid);
	
}
