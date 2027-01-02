package betterquesting.api.utils;

import betterquesting.items.QuestItems;
import betterquesting.compat.ItemResolver;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.nbt.*;
import betterquesting.compat.mc.StringUtils;
import betterquesting.compat.mc.OreDictionary;

import java.util.ArrayList;
import java.util.List;

/**
 * Helper class for comparing ItemStacks in quests
 */
@SuppressWarnings({"WeakerAccess", "unused"})
public class ItemComparison
{
    /**
     * Check whether two stacks match with optional NBT and Ore Dictionary checks
     */
    public static boolean StackMatch(ItemStack stack1, ItemStack stack2, boolean nbtCheck, boolean partialNBT)
    {
    	// Some quick checks
    	if(stack1 == stack2)
    	{
    		return true;
    	} else if(stack1 == null || stack2 == null)
    	{
    		return false;
    	}
    	
    	// A loot chest is not a chest, and a heart is not what it looks like, whatever else is ignored
    	if(QuestItems.lootChest(stack1) != QuestItems.lootChest(stack2) || QuestItems.extraLife(stack1) != QuestItems.extraLife(stack2))
    	{
    		return false;
    	}
    	
    	if(nbtCheck)
    	{
    		if(!CompareNBTTag(stack1.getTagCompound(), stack2.getTagCompound(), partialNBT))
    		{
    			return false;
    		}
    	}
    	
    	return stack1.getItem().equals(stack2.getItem()) && (stack1.getItemDamage() == stack2.getItemDamage() || ItemResolver.getInstance().isDamageable(stack1) || stack1.getItemDamage() == OreDictionary.WILDCARD_VALUE);
    }
    
    public static boolean CompareNBTTag(NBTBase tag1, NBTBase tag2, boolean partial)
    {
    	if(isEmptyNBT(tag1) != isEmptyNBT(tag2)) // One is null, the other is not
    	{
    		return false;
    	} else if(isEmptyNBT(tag1)) // The opposing tag will always be null at this point if the other already is
    	{
    		return true;
    	} else if(!(tag1 instanceof NBTPrimitive && tag2 instanceof NBTPrimitive) && tag1.getId() != tag2.getId()) return false; // Incompatible tag types (and not a numbers we can cast)
    	
    	if(tag1 instanceof NBTTagCompound && tag2 instanceof NBTTagCompound)
    	{
    		return CompareNBTTagCompound((NBTTagCompound)tag1, (NBTTagCompound)tag2, partial);
    	} else if(tag1 instanceof NBTTagList && tag2 instanceof NBTTagList)
    	{
    		NBTTagList list1 = (NBTTagList)tag1;
    		NBTTagList list2 = (NBTTagList)tag2;
    		
    		if(list1.tagCount() > list2.tagCount() || (!partial && list1.tagCount() != list2.tagCount()))
    		{
    			return false; // Sample is missing requested tags or is not exact
    		}
    		
    		topLoop:
    		for(int i = 0; i < list1.tagCount(); i++)
    		{
    			NBTBase lt1 = list1.get(i);
    			
    			for(int j = 0; j < list2.tagCount(); j++)
    			{
    				if(CompareNBTTag(lt1, list2.get(j), partial))
    				{
    					continue topLoop;
    				}
    			}
    			
    			return false; // Couldn't find requested tag in list
    		}
    	} else if(tag1 instanceof NBTTagIntArray && tag2 instanceof NBTTagIntArray)
    	{
    		NBTTagIntArray list1 = (NBTTagIntArray)tag1;
    		NBTTagIntArray list2 = (NBTTagIntArray)tag2;
    		
    		if(list1.getIntArray().length > list2.getIntArray().length || (!partial && list1.getIntArray().length != list2.getIntArray().length))
    		{
    			return false; // Sample is missing requested tags or is not exact
    		}
    		
    		List<Integer> usedIdxs = new ArrayList<>(); // Duplicate control
    		
    		topLoop:
    		for(int i = 0; i < list1.getIntArray().length; i++)
    		{
    			for(int j = 0; j < list2.getIntArray().length; j++)
    			{
    				if(!usedIdxs.contains(j) && list1.getIntArray()[i] == list2.getIntArray()[j])
    				{
    					usedIdxs.add(j);
    					continue topLoop;
    				}
    			}
    			
    			return false; // Couldn't find requested integer in list
    		}
    		
    		return true;
    	} else if(tag1 instanceof NBTTagByteArray && tag2 instanceof NBTTagByteArray)
    	{
    		NBTTagByteArray list1 = (NBTTagByteArray)tag1;
    		NBTTagByteArray list2 = (NBTTagByteArray)tag2;
    		
    		if(list1.getByteArray().length > list2.getByteArray().length || (!partial && list1.getByteArray().length != list2.getByteArray().length))
    		{
    			return false; // Sample is missing requested tags or is not exact for non-partial match
    		}
    		
    		List<Integer> usedIdxs = new ArrayList<>(); // Duplicate control
    		
    		topLoop:
    		for(int i = 0; i < list1.getByteArray().length; i++)
    		{
    			for(int j = 0; j < list2.getByteArray().length; j++)
    			{
    				if(!usedIdxs.contains(j) && list1.getByteArray()[i] == list2.getByteArray()[j])
    				{
    					usedIdxs.add(j);
    					continue topLoop;
    				}
    			}
    			
    			return false; // Couldn't find requested integer in list
    		}
    	} else if(tag1 instanceof NBTTagLongArray && tag2 instanceof NBTTagLongArray)
    	{
    		NBTTagLongArray list1 = (NBTTagLongArray)tag1;
    		NBTTagLongArray list2 = (NBTTagLongArray)tag2;
    		
    		final long[] la1 = NBTConverter.readLongArray(list1);
    		final long[] la2 = NBTConverter.readLongArray(list2);
    		
    		if(la1.length > la2.length || (!partial && la1.length != la2.length))
    		{
    			return false; // Sample is missing requested tags or is not exact for non-partial match
    		}
    		
    		List<Integer> usedIdxs = new ArrayList<>(); // Duplicate control
    		
    		topLoop:
            for(long l : la1)
            {
                for(int j = 0; j < la2.length; j++)
                {
                    if(!usedIdxs.contains(j) && l == la2[j])
                    {
                        usedIdxs.add(j);
                        continue topLoop;
                    }
                }
            
                return false; // Couldn't find requested integer in list
            }
        } else if(tag1 instanceof NBTTagString && tag2 instanceof NBTTagString)
    	{
    		return tag1.equals(tag2);
    	} else if(tag1 instanceof NBTPrimitive && tag2 instanceof NBTPrimitive) // Standardize numbers to not care about format
    	{
    		Number num1 = NBTConverter.getNumber(tag1);
    		Number num2 = NBTConverter.getNumber(tag2);
    		
    		// Check if floating point precesion needs to be preserved in comparison
    		if(tag1 instanceof NBTTagFloat || tag1 instanceof NBTTagDouble || tag2 instanceof NBTTagFloat || tag2 instanceof NBTTagDouble)
    		{
    			return num1.doubleValue() == num2.doubleValue();
    		} else
    		{
    			return num1.longValue() == num2.longValue();
    		}
    	} else
    	{
    		return tag1.equals(tag2);
    	}
    	
    	return true;
    }
    
    private static boolean CompareNBTTagCompound(NBTTagCompound reqTags, NBTTagCompound sample, boolean partial)
    {
        if(isEmptyNBT(reqTags) != isEmptyNBT(sample)) // One is null, the other is not
    	{
    		return false;
    	} else if(isEmptyNBT(reqTags)) // The opposing tag will always be null at this point if the other already is
    	{
    		return true;
    	}
    	
    	for(String key : reqTags.getKeySet())
    	{
    		if(!sample.hasKey(key))
    		{
    			return false;
    		} else if(!CompareNBTTag(reqTags.getTag(key), sample.getTag(key), partial))
    		{
    			return false;
    		}
    	}
    	
    	return true;
    }
    
    private static boolean isEmptyNBT(NBTBase tag)
    {
        return tag == null || tag.isEmpty();
    }
    
    /**
     * Does a live stack satisfy a saved, required one? The required item is translated first, and an item without a
     * match is never satisfied. The stand in for the ore dictionary check is asked of the resolver.
     */
    public static boolean Matches(BigItemStack required, ItemStack live, boolean nbtCheck, boolean partialNBT)
    {
        if(required == null || live == null) return false;
        ItemResolver resolver = ItemResolver.getInstance();
        nbtCheck &= resolver.comparesTag(required.getBaseStack());
        
        for(ItemStack candidate : resolver.resolve(required.getBaseStack()))
        {
            if(StackMatch(candidate, live, nbtCheck, partialNBT)) return true;
        }
        
        String ore = required.getOreDict();
        return !ore.isEmpty() && !QuestItems.isQuestItem(live) && resolver.oreMatches(ore, live) && (!nbtCheck || CompareNBTTagCompound(live.getTagCompound(), required.GetTagCompound(), partialNBT));
    }
}
