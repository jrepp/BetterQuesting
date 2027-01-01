package betterquesting.api.storage;

import betterquesting.api2.storage.INBTPartial;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.nbt.NBTTagList;

import betterquesting.compat.annotation.Nonnull;
import java.util.List;
import java.util.UUID;

public interface INameCache extends INBTPartial<NBTTagList, UUID>
{
    boolean updateName(@Nonnull EntityPlayer player);
	String getName(@Nonnull UUID uuid);
	UUID getUUID(@Nonnull String name);
	
	List<String> getAllNames();
	
	// Primarily used client side for GUIs
	boolean isOP(@Nonnull UUID uuid);
	
	int size();
	
	void reset();
}
