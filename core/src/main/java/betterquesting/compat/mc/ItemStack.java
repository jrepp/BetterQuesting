package betterquesting.compat.mc;

import betterquesting.compat.nbt.NBTBase;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagString;

/**
 * The saved form of a 1.12 item stack: id, Count, Damage, tag and ForgeCaps. The id tag is kept as read (a name, or a
 * number in very old files) and is never looked up.
 */
public class ItemStack
{
    public static final ItemStack EMPTY = new ItemStack(Items.AIR, 0, 0);

    private final NBTBase id;
    private int count;
    private int itemDamage;
    private NBTTagCompound stackTagCompound;
    private final NBTTagCompound capNBT;

    public ItemStack(Item item, int amount, int meta)
    {
        this(new NBTTagString(item.getRegistryName()), amount, meta, null);
    }

    private ItemStack(NBTBase id, int amount, int meta, NBTTagCompound capNBT)
    {
        this.id = id;
        this.count = amount;
        this.itemDamage = Math.max(0, meta);
        this.capNBT = capNBT;
    }

    public ItemStack(NBTTagCompound compound)
    {
        this.id = compound.hasKey("id") ? compound.getTag("id").copy() : new NBTTagString("");
        this.count = compound.getByte("Count");
        this.itemDamage = Math.max(0, compound.getShort("Damage"));
        this.stackTagCompound = compound.hasKey("tag", 10) ? compound.getCompoundTag("tag").copy() : null;
        this.capNBT = compound.hasKey("ForgeCaps", 10) ? compound.getCompoundTag("ForgeCaps").copy() : null;
    }

    public NBTTagCompound writeToNBT(NBTTagCompound nbt)
    {
        nbt.setTag("id", id.copy());
        nbt.setByte("Count", (byte)count);
        nbt.setShort("Damage", (short)itemDamage);
        if(stackTagCompound != null) nbt.setTag("tag", stackTagCompound.copy());
        if(capNBT != null) nbt.setTag("ForgeCaps", capNBT.copy());
        return nbt;
    }

    public ItemStack copy()
    {
        ItemStack stack = new ItemStack(id.copy(), count, itemDamage, capNBT == null ? null : capNBT.copy());
        stack.stackTagCompound = stackTagCompound == null ? null : stackTagCompound.copy();
        return stack;
    }

    public Item getItem()
    {
        return new Item(id instanceof NBTTagString ? ((NBTTagString)id).getString() : id.toString());
    }

    public boolean isEmpty()
    {
        return count <= 0 || getItem().equals(Items.AIR);
    }

    public void shrink(int amount) { count -= amount; }
    public void grow(int amount) { count += amount; }

    public ItemStack splitStack(int amount)
    {
        int n = Math.min(amount, count);
        ItemStack stack = copy();
        stack.setCount(n);
        shrink(n);
        return stack;
    }

    public int getCount() { return count; }
    public void setCount(int size) { count = size; }
    public int getItemDamage() { return itemDamage; }
    public void setItemDamage(int meta) { itemDamage = Math.max(0, meta); }
    public NBTTagCompound getTagCompound() { return stackTagCompound; }
    public void setTagCompound(NBTTagCompound nbt) { stackTagCompound = nbt; }
    public boolean hasTagCompound() { return stackTagCompound != null; }
}
