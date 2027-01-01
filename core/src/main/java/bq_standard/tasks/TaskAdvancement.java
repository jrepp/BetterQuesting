package bq_standard.tasks;

import betterquesting.api.questing.tasks.ITask;
import bq_standard.core.BQ_Standard;
import bq_standard.tasks.factory.FactoryTaskAdvancement;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.compat.nbt.NBTTagString;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.mc.StringUtils;
import betterquesting.compat.log.Level;

import betterquesting.compat.annotation.Nullable;
import java.util.*;

public class TaskAdvancement implements ITask
{
	private final Set<UUID> completeUsers = new TreeSet<>();
	public ResourceLocation advID;
    
    @Override
    public String getUnlocalisedName()
    {
        return "bq_standard.task.advancement";
    }
    
    @Override
    public ResourceLocation getFactoryID()
    {
        return FactoryTaskAdvancement.INSTANCE.getRegistryName();
    }
    
    @Override
    public boolean isComplete(UUID uuid)
    {
        return completeUsers.contains(uuid);
    }
    
    @Override
    public void setComplete(UUID uuid)
    {
        completeUsers.add(uuid);
    }
    
    @Override
    public void resetUser(@Nullable UUID uuid)
    {
        if(uuid == null)
        {
            completeUsers.clear();
        } else
        {
            completeUsers.remove(uuid);
        }
    }
    
    @Override
    public NBTTagCompound writeProgressToNBT(NBTTagCompound nbt, @Nullable List<UUID> users)
    {
		NBTTagList jArray = new NBTTagList();
		
		completeUsers.forEach((uuid) -> {
		    if(users == null || users.contains(uuid)) jArray.appendTag(new NBTTagString(uuid.toString()));
		});
		
		nbt.setTag("completeUsers", jArray);
		
		return nbt;
    }
    
    @Override
    public void readProgressFromNBT(NBTTagCompound nbt, boolean merge)
    {
		if(!merge) completeUsers.clear();
		NBTTagList cList = nbt.getTagList("completeUsers", 8);
		for(int i = 0; i < cList.tagCount(); i++)
		{
			try
			{
				completeUsers.add(UUID.fromString(cList.getStringTagAt(i)));
			} catch(Exception e)
			{
				BQ_Standard.logger.log(Level.ERROR, "Unable to load UUID for task", e);
			}
		}
    }
    
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt)
    {
        nbt.setString("advancement_id", advID == null ? "" : advID.toString());
        return nbt;
    }
    
    @Override
    public void readFromNBT(NBTTagCompound nbt)
    {
        String id = nbt.getString("advancement_id");
        advID = StringUtils.isNullOrEmpty(id) ? null : new ResourceLocation(id);
    }
}
