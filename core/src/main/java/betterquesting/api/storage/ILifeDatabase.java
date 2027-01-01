package betterquesting.api.storage;

import betterquesting.api2.storage.INBTPartial;
import betterquesting.compat.nbt.NBTTagCompound;

import betterquesting.compat.annotation.Nonnull;
import java.util.UUID;

public interface ILifeDatabase extends INBTPartial<NBTTagCompound, UUID>
{
	int getLives(@Nonnull UUID uuid);
	void setLives(@Nonnull UUID uuid, int value);
	
	void reset();
}
