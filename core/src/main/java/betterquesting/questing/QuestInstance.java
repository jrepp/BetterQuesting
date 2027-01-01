package betterquesting.questing;

import betterquesting.api.enums.EnumLogic;
import betterquesting.api.enums.EnumQuestState;
import betterquesting.api.enums.EnumQuestVisibility;
import betterquesting.api.properties.IPropertyType;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.rewards.IReward;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.api.utils.BigItemStack;
import betterquesting.api2.storage.DBEntry;
import betterquesting.api2.storage.IDatabaseNBT;
import betterquesting.core.BetterQuesting;
import betterquesting.questing.rewards.RewardStorage;
import betterquesting.questing.tasks.TaskStorage;
import betterquesting.storage.PropertyContainer;
import betterquesting.compat.mc.Items;
import betterquesting.compat.nbt.*;
import betterquesting.compat.log.Level;

import betterquesting.compat.annotation.Nonnull;
import betterquesting.compat.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.UUID;

public class QuestInstance implements IQuest
{
	private final TaskStorage tasks = new TaskStorage();
	private final RewardStorage rewards = new RewardStorage();
	
	private final HashMap<UUID, NBTTagCompound> completeUsers = new HashMap<>();
    private int[] preRequisites = new int[0];
	
	private final PropertyContainer qInfo = new PropertyContainer();
	
	public QuestInstance()
	{
		this.setupProps();
	}
	
	private void setupProps()
	{
		setupValue(NativeProps.NAME, "New Quest");
		setupValue(NativeProps.DESC, "No Description");
		
		setupValue(NativeProps.ICON, new BigItemStack(Items.NETHER_STAR));
		
		setupValue(NativeProps.SOUND_COMPLETE);
		setupValue(NativeProps.SOUND_UPDATE);
		//setupValue(NativeProps.SOUND_UNLOCK);
		
		setupValue(NativeProps.LOGIC_QUEST, EnumLogic.AND);
		setupValue(NativeProps.LOGIC_TASK, EnumLogic.AND);
		
		setupValue(NativeProps.REPEAT_TIME, -1);
		setupValue(NativeProps.REPEAT_REL, true);
		setupValue(NativeProps.LOCKED_PROGRESS, false);
		setupValue(NativeProps.AUTO_CLAIM, false);
		setupValue(NativeProps.SILENT, false);
		setupValue(NativeProps.MAIN, false);
		setupValue(NativeProps.GLOBAL_SHARE, false);
		setupValue(NativeProps.SIMULTANEOUS, false);
		setupValue(NativeProps.VISIBILITY, EnumQuestVisibility.NORMAL);
	}
	
	private <T> void setupValue(IPropertyType<T> prop)
	{
		this.setupValue(prop, prop.getDefault());
	}
	
	private <T> void setupValue(IPropertyType<T> prop, T def)
	{
		qInfo.setProperty(prop, qInfo.getProperty(prop, def));
	}
	
	@Override
	public boolean hasClaimed(UUID uuid)
	{
		if(rewards.size() <= 0) return true;
  
		synchronized(completeUsers)
        {
            if(qInfo.getProperty(NativeProps.GLOBAL) && !qInfo.getProperty(NativeProps.GLOBAL_SHARE))
            {
                // TODO: Figure out some replacement to track participation
                for(NBTTagCompound entry : completeUsers.values())
                {
                    if(entry.getBoolean("claimed")) return true;
                }
                
                return false;
            }
    
            NBTTagCompound entry = getCompletionInfo(uuid);
            return entry != null && entry.getBoolean("claimed");
        }
	}
	
	@Override
	public boolean isUnlocked(UUID uuid)
	{
		if(preRequisites.length <= 0) return true;
		
		int A = 0;
		int B = preRequisites.length;
		
		for(DBEntry<IQuest> quest : QuestDatabase.INSTANCE.bulkLookup(getRequirements()))
		{
			if(quest.getValue().isComplete(uuid))
			{
				A++;
			}
		}
		
		return qInfo.getProperty(NativeProps.LOGIC_QUEST).getResult(A, B);
	}
	
	@Override
	public void setComplete(UUID uuid, long timestamp)
    {
        if(uuid == null) return;
        
        synchronized(completeUsers)
        {
            NBTTagCompound entry = this.getCompletionInfo(uuid);
    
            if(entry == null)
            {
                entry = new NBTTagCompound();
                completeUsers.put(uuid, entry);
            }
    
            entry.setBoolean("claimed", false);
            entry.setLong("timestamp", timestamp);
        }
    }
    
	/**
	 * Returns true if the quest has been completed at least once
	 */
	@Override
	public boolean isComplete(UUID uuid)
	{
		if(qInfo.getProperty(NativeProps.GLOBAL))
		{
			return completeUsers.size() > 0;
		} else
		{
			return getCompletionInfo(uuid) != null;
		}
	}
	
	@Override
	public EnumQuestState getState(UUID uuid)
	{
		if(this.isComplete(uuid))
		{
			if(this.hasClaimed(uuid))
			{
				return EnumQuestState.COMPLETED;
			} else
			{
				return EnumQuestState.UNCLAIMED;
			}
		} else if(this.isUnlocked(uuid))
		{
			return EnumQuestState.UNLOCKED;
		}
		
		return EnumQuestState.LOCKED;
	}
	
	@Override
	public NBTTagCompound getCompletionInfo(UUID uuid)
	{
	    synchronized(completeUsers)
        {
            return completeUsers.get(uuid);
        }
	}
	
	@Override
    public void setCompletionInfo(UUID uuid, NBTTagCompound nbt)
    {
        if(uuid == null) return;
        
        synchronized(completeUsers)
        {
            if(nbt == null)
            {
                completeUsers.remove(uuid);
            } else
            {
                completeUsers.put(uuid, nbt);
            }
        }
    }
	
	/**
	 * Resets task progress and claim status. If performing a full reset, completion status will also be erased
	 */
	@Override
	public void resetUser(@Nullable UUID uuid, boolean fullReset)
	{
	    synchronized(completeUsers)
        {
            if(fullReset)
            {
                if(uuid == null)
                {
                    completeUsers.clear();
                } else
                {
                    completeUsers.remove(uuid);
                }
            } else
            {
                if(uuid == null)
                {
                    completeUsers.forEach((key, value) -> {
                        value.setBoolean("claimed", false);
                        value.setLong("timestamp", 0);
                    });
                } else
                {
                    NBTTagCompound entry = getCompletionInfo(uuid);
                    if(entry != null)
                    {
                        entry.setBoolean("claimed", false);
                        entry.setLong("timestamp", 0);
                    }
                }
            }
    
            tasks.getEntries().forEach((value) -> value.getValue().resetUser(uuid));
        }
	}
	
	@Override
	public IDatabaseNBT<ITask, NBTTagList, NBTTagList> getTasks()
	{
		return tasks;
	}
	
	@Override
	public IDatabaseNBT<IReward, NBTTagList, NBTTagList> getRewards()
	{
		return rewards;
	}
	
	@Nonnull
	@Override
    public int[] getRequirements()
    {
        return this.preRequisites;
    }
    
    public void setRequirements(@Nonnull int[] req)
    {
        this.preRequisites = req;
    }
	
	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound jObj)
	{
		jObj.setTag("properties", qInfo.writeToNBT(new NBTTagCompound()));
		jObj.setTag("tasks", tasks.writeToNBT(new NBTTagList(), null));
		jObj.setTag("rewards", rewards.writeToNBT(new NBTTagList(), null));
		jObj.setTag("preRequisites", new NBTTagIntArray(getRequirements()));
		
		return jObj;
	}
	
	@Override
	public void readFromNBT(NBTTagCompound jObj)
	{
		this.qInfo.readFromNBT(jObj.getCompoundTag("properties"));
		this.tasks.readFromNBT(jObj.getTagList("tasks", 10), false);
		this.rewards.readFromNBT(jObj.getTagList("rewards", 10), false);
		
		if(jObj.getTagId("preRequisites") == 11) // Native NBT
		{
		    setRequirements(jObj.getIntArray("preRequisites"));
		} else // Probably an NBTTagList
		{
			NBTTagList rList = jObj.getTagList("preRequisites", 4);
			int[] req = new int[rList.tagCount()];
			for(int i = 0; i < rList.tagCount(); i++)
			{
				NBTBase pTag = rList.get(i);
				req[i] = pTag instanceof NBTPrimitive ? ((NBTPrimitive)pTag).getInt() : -1;
			}
			setRequirements(req);
		}
		
		this.setupProps();
	}
	
	@Override
	public NBTTagCompound writeProgressToNBT(NBTTagCompound json, @Nullable List<UUID> users)
	{
	    synchronized(completeUsers)
        {
            NBTTagList comJson = new NBTTagList();
            for(Entry<UUID, NBTTagCompound> entry : completeUsers.entrySet())
            {
                if(users != null && !users.contains(entry.getKey())) continue;
                NBTTagCompound tags = entry.getValue().copy();
                tags.setString("uuid", entry.getKey().toString());
                comJson.appendTag(tags);
            }
            json.setTag("completed", comJson);
    
            NBTTagList tskJson = tasks.writeProgressToNBT(new NBTTagList(), users);
            json.setTag("tasks", tskJson);
    
            return json;
        }
	}
	
	@Override
	public void readProgressFromNBT(NBTTagCompound json, boolean merge)
	{
	    synchronized(completeUsers)
        {
            if(!merge) completeUsers.clear();
            NBTTagList comList = json.getTagList("completed", 10);
            for(int i = 0; i < comList.tagCount(); i++)
            {
                NBTTagCompound entry = comList.getCompoundTagAt(i).copy();
                
                try
                {
                    UUID uuid = UUID.fromString(entry.getString("uuid"));
                    completeUsers.put(uuid, entry);
                } catch(Exception e)
                {
                    BetterQuesting.logger.log(Level.ERROR, "Unable to load UUID for quest", e);
                }
            }
    
            tasks.readProgressFromNBT(json.getTagList("tasks", 10), merge);
        }
	}
	
    @Override
	public void setClaimed(UUID uuid, long timestamp)
	{
		synchronized(completeUsers)
        {
            NBTTagCompound entry = this.getCompletionInfo(uuid);
    
            if(entry != null)
            {
                entry.setBoolean("claimed", true);
                entry.setLong("timestamp", timestamp);
            } else
            {
                entry = new NBTTagCompound();
                entry.setBoolean("claimed", true);
                entry.setLong("timestamp", timestamp);
                completeUsers.put(uuid, entry);
            }
        }
	}
    
    @Override
    public <T> T getProperty(IPropertyType<T> prop)
    {
        return qInfo.getProperty(prop);
    }
    
    @Override
    public <T> T getProperty(IPropertyType<T> prop, T def)
    {
        return qInfo.getProperty(prop, def);
    }
    
    @Override
    public boolean hasProperty(IPropertyType<?> prop)
    {
        return qInfo.hasProperty(prop);
    }
    
    @Override
    public <T> void setProperty(IPropertyType<T> prop, T value)
    {
        qInfo.setProperty(prop, value);
    }
    
    @Override
    public void removeProperty(IPropertyType<?> prop)
    {
        qInfo.removeProperty(prop);
    }
    
    @Override
    public void removeAllProps()
    {
        qInfo.removeAllProps();
    }
}
