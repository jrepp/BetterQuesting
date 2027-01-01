package bq_standard.tasks;

import betterquesting.api.questing.tasks.ITask;
import java.util.UUID;
import java.util.Collections;
import betterquesting.api.questing.IQuest;
import betterquesting.api2.storage.DBEntry;
import betterquesting.api2.utils.ParticipantInfo;
import bq_standard.core.BQ_Standard;
import bq_standard.tasks.factory.FactoryTaskScoreboard;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.compat.nbt.NBTTagString;
import betterquesting.compat.mc.ResourceLocation;
import betterquesting.compat.log.Level;

import betterquesting.compat.annotation.Nonnull;
import betterquesting.compat.annotation.Nullable;
import java.util.*;

public class TaskScoreboard implements ITask, ITaskTickable
{
	private final Set<UUID> completeUsers = new TreeSet<>();
	public String scoreName = "Score";
	public String scoreDisp = "Score";
	public String type = "dummy";
	public int target = 1;
	public float conversion = 1F;
	public String suffix = "";
	public ScoreOperation operation = ScoreOperation.MORE_OR_EQUAL;
	
	@Override
	public ResourceLocation getFactoryID()
	{
		return FactoryTaskScoreboard.INSTANCE.getRegistryName();
	}
	
	@Override
	public String getUnlocalisedName()
	{
		return "bq_standard.task.scoreboard";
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
	public void tickTask(@Nonnull ParticipantInfo pInfo, DBEntry<IQuest> quest)
	{
		if(pInfo.PLAYER.ticksExisted%20 == 0) detect(pInfo, quest); // Auto-detect once per second
	}
	
	@Override
	public void detect(@Nonnull ParticipantInfo pInfo, DBEntry<IQuest> quest)
	{
		Integer points = pInfo.PLAYER.getScore(scoreName, type, scoreDisp);
		if(points == null) return;
		
		if(operation.checkValues(points, target))
		{
		    setComplete(pInfo.UUID);
		    pInfo.markDirty(Collections.singletonList(quest.getID()));
		}
    }

	@Override
	public NBTTagCompound writeToNBT(NBTTagCompound nbt)
	{
		nbt.setString("scoreName", scoreName);
		nbt.setString("scoreDisp", scoreDisp);
		nbt.setString("type", type);
		nbt.setInteger("target", target);
		nbt.setFloat("unitConversion", conversion);
		nbt.setString("unitSuffix", suffix);
		nbt.setString("operation", operation.name());
		
		return nbt;
	}
	
	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		scoreName = nbt.getString("scoreName");
		scoreName = scoreName.replaceAll(" ", "_");
		scoreDisp = nbt.getString("scoreDisp");
		type = nbt.hasKey("type", 8) ? nbt.getString("type") : "dummy";
		target = nbt.getInteger("target");
		conversion = nbt.getFloat("unitConversion");
		suffix = nbt.getString("unitSuffix");
		try
        {
            operation = ScoreOperation.valueOf(nbt.hasKey("operation", 8) ? nbt.getString("operation") : "MORE_OR_EQUAL");
        } catch(Exception e)
        {
            operation = ScoreOperation.MORE_OR_EQUAL;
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
	
	public enum ScoreOperation
	{
		EQUAL("="),
		LESS_THAN("<"),
		MORE_THAN(">"),
		LESS_OR_EQUAL("<="),
		MORE_OR_EQUAL(">="),
		NOT("=/=");
		
		private final String text;
		
		ScoreOperation(String text)
		{
			this.text = text;
		}
		
		public String GetText()
		{
			return text;
		}
		
		public boolean checkValues(int n1, int n2)
		{
			switch(this)
			{
				case EQUAL:
					return n1 == n2;
				case LESS_THAN:
					return n1 < n2;
				case MORE_THAN:
					return n1 > n2;
				case LESS_OR_EQUAL:
					return n1 <= n2;
				case MORE_OR_EQUAL:
					return n1 >= n2;
				case NOT:
					return n1 != n2;
			}
			
			return false;
		}
	}

}
