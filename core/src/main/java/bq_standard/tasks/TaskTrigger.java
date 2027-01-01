package bq_standard.tasks;

import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.api2.storage.DBEntry;
import betterquesting.api2.utils.ParticipantInfo;
import bq_standard.core.BQ_Standard;
import bq_standard.tasks.factory.FactoryTaskTrigger;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.compat.nbt.NBTTagString;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.mc.StringUtils;
import betterquesting.compat.log.Level;

import betterquesting.compat.annotation.Nullable;
import java.util.*;

public class TaskTrigger implements ITask
{
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    
	private final Set<UUID> completeUsers = new TreeSet<>();
    
    private String triggerID = "minecraft:impossible";
    private String critJson = "{}";
    
    public String desc = "";
    
    public String getCriteriaJson()
    {
        return this.critJson;
    }
    
    public void setCriteriaJson(String json)
    {
        if(critJson.equals(json)) return;
        critJson = StringUtils.isNullOrEmpty(json) ? "{}" : json;
        try
        {
            GSON.fromJson(json, JsonObject.class);
        } catch(Exception e)
        {
            BQ_Standard.logger.error("Unable to parse JSON for trigger task");
            critJson = "{}";
        }
    }
    
    public String getTriggerID()
    {
        return this.triggerID;
    }
    
    public void setTriggerID(String id)
    {
        if(this.triggerID.equals(id)) return;
        this.triggerID = id;
    }
    
    @Override
    public String getUnlocalisedName()
    {
		return BQ_Standard.MODID + ".task.trigger";
    }
    
    @Override
    public ResourceLocation getFactoryID()
    {
        return FactoryTaskTrigger.INSTANCE.getRegistryName();
    }
    
    @Override
    public void detect(ParticipantInfo pInfo, DBEntry<IQuest> quest)
    {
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
        nbt.setString("description", desc);
        nbt.setString("trigger", triggerID);
        nbt.setString("conditions", critJson);
        return nbt;
    }
    
    @Override
    public void readFromNBT(NBTTagCompound nbt)
    {
        this.desc = nbt.getString("description");
        this.setTriggerID(nbt.getString("trigger"));
        this.setCriteriaJson(nbt.getString("conditions"));
    }
}
