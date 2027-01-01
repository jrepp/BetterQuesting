package betterquesting.api.utils;

import java.util.List;
import java.util.ArrayList;
import betterquesting.compat.mc.Block;
import betterquesting.compat.mc.Item;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.mc.StringUtils;
import betterquesting.compat.mc.OreDictionary;

import betterquesting.compat.annotation.Nonnull;

/**
 * Purpose built container class for holding ItemStacks larger than 127. <br>
 * <b>For storage purposes only!
 */
public class BigItemStack
{
	private final ItemStack baseStack;
	public int stackSize;
	private String oreDict = "";
	
	public BigItemStack(ItemStack stack)
	{
		baseStack = stack.copy();
		this.stackSize = baseStack.getCount();
		baseStack.setCount(1);
	}
	
	public BigItemStack(@Nonnull Block block)
	{
		this(block, 1);
	}
	
	public BigItemStack(@Nonnull Block block, int amount)
	{
		this(block, amount, 0);
	}
	
	public BigItemStack(@Nonnull Block block, int amount, int damage)
	{
		this(new Item(block.getRegistryName()), amount, damage);
	}
	
	public BigItemStack(@Nonnull Item item)
	{
		this(item, 1);
	}
	
	public BigItemStack(@Nonnull Item item, int amount)
	{
		this(item, amount, 0);
	}
	
	public BigItemStack(@Nonnull Item item, int amount, int damage)
	{
		baseStack = new ItemStack(item, 1, damage);
		this.stackSize = amount;
	}
	
	/**
	 * @return ItemStack this BigItemStack is based on. Changing the base stack size does NOT affect the BigItemStack's size
	 */
	public ItemStack getBaseStack()
	{
		return baseStack;
	}
	
	public boolean hasOreDict()
    {
        return !StringUtils.isNullOrEmpty(this.oreDict); // The original also asked whether the ore name has any items
    }
	
	@Nonnull
	public String getOreDict()
    {
        return this.oreDict;
    }
    
    public BigItemStack setOreDict(@Nonnull String ore)
    {
        this.oreDict = ore;
        return this;
    }
	
	/**
	 * Shortcut method to the NBTTagCompound in the base ItemStack
	 */
	public NBTTagCompound GetTagCompound()
	{
		return baseStack.getTagCompound();
	}
	
	/**
	 * Shortcut method to the NBTTagCompound in the base ItemStack
	 */
	public void SetTagCompound(NBTTagCompound tags)
	{
		baseStack.setTagCompound(tags);
	}
	
	/**
	 * Shortcut method to the NBTTagCompound in the base ItemStack
	 */
	public boolean HasTagCompound()
	{
		return baseStack.hasTagCompound();
	}
	
	/**
	 * Splits a live stack of this size into stacks of at most the item's size
	 */
	public List<ItemStack> getCombinedStacks(ItemStack live, int maxSize)
	{
		List<ItemStack> list = new ArrayList<>();
		int tmp1 = Math.max(1, stackSize); // Guarantees this method will return at least 1 item
		
		while(tmp1 > 0)
		{
			int size = Math.min(tmp1, maxSize);
			ItemStack stack = live.copy();
			stack.setCount(size);
			list.add(stack);
			tmp1 -= size;
		}
		
		return list;
	}
	
	public BigItemStack copy()
	{
		BigItemStack stack = new BigItemStack(baseStack.copy());
		stack.stackSize = this.stackSize;
		stack.oreDict = this.oreDict;
		return stack;
	}
	
	public BigItemStack(@Nonnull NBTTagCompound tags) // Can load normal ItemStack NBTs. Does NOT deal with placeholders
	{
		NBTTagCompound itemNBT = tags.copy();
		itemNBT.setInteger("Count", 1);
		this.stackSize = tags.getInteger("Count");
		this.setOreDict(tags.getString("OreDict"));
        this.baseStack = new ItemStack(itemNBT); // The id is kept as it is, numeric ids are not translated
        if(tags.getShort("Damage") < 0) this.baseStack.setItemDamage(OreDictionary.WILDCARD_VALUE);
	}
	
	public NBTTagCompound writeToNBT(NBTTagCompound tags)
	{
		baseStack.writeToNBT(tags);
		tags.setInteger("Count", stackSize);
		tags.setString("OreDict", oreDict);
		return tags;
	}
}
