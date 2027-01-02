package betterquesting.compat;

import betterquesting.compat.log.Level;
import betterquesting.compat.mc.FluidStack;
import betterquesting.compat.mc.Item;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.core.BetterQuesting;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns a saved 1.12 stack into the live stacks it stands for, when it is used. The saved stack is never changed.
 * The default knows every item under its saved id, which is what unit tests want.
 */
public class ItemResolver
{
    private static volatile ItemResolver instance = new ItemResolver();
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    public static ItemResolver getInstance() { return instance; }

    public static void setInstance(ItemResolver resolver)
    {
        instance = resolver;
        REPORTED.clear();
    }

    /**
     * @return the live stacks, each with a count of 1. Several for a wildcard damage, none if there is no match.
     */
    public final List<ItemStack> resolve(ItemStack saved)
    {
        saved = unwrap(saved);
        List<ItemStack> list = translate(saved);

        if(list.isEmpty())
        {
            String id = saved.getItem().getRegistryName() + ":" + saved.getItemDamage();

            if(REPORTED.add(id))
            {
                BetterQuesting.logger.log(Level.WARN, "No item matches the saved item " + id + ". It cannot be submitted or rewarded.");
            }
        }

        return list;
    }

    /**
     * The original replaced an item that was missing with a placeholder that holds its id, and put it back once the item
     * was there again. Here the item behind a placeholder is translated like any other.
     */
    private static ItemStack unwrap(ItemStack saved)
    {
        if(!"betterquesting:placeholder".equals(saved.getItem().getRegistryName()) || !saved.hasTagCompound()) return saved;

        NBTTagCompound tag = saved.getTagCompound();
        if(tag.getString("orig_id").isEmpty()) return saved;

        int damage = saved.getItemDamage() > 0 ? saved.getItemDamage() : tag.getInteger("orig_meta");
        ItemStack original = new ItemStack(new Item(tag.getString("orig_id")), saved.getCount(), damage);
        if(tag.hasKey("orig_tag", 10)) original.setTagCompound(tag.getCompoundTag("orig_tag").copy());
        return original;
    }

    /** The name of a live item. */
    public String getName(ItemStack live) { return live.getItem().getRegistryName(); }

    protected List<ItemStack> translate(ItemStack saved)
    {
        ItemStack stack = saved.copy();
        stack.setCount(1);
        return Collections.singletonList(stack);
    }

    /** Whether the tag of this saved stack says anything about the live ones, so that a task may ask for it. */
    public final boolean comparesTag(ItemStack saved) { return keepsTag(unwrap(saved)); }

    protected boolean keepsTag(ItemStack saved) { return true; }

    /** Items in this ore dictionary group, for showing them. */
    public List<ItemStack> oreStacks(String oreDict, int limit) { return Collections.emptyList(); }

    public int getMaxStackSize(ItemStack live) { return 64; }

    public boolean isDamageable(ItemStack live) { return false; }

    public boolean oreMatches(String oreDict, ItemStack live) { return false; }

    /** The fluid a container item holds, or null. */
    public FluidStack getContainedFluid(ItemStack live) { return null; }

    /** What is left of one container item once it is emptied. */
    public ItemStack getEmptyContainer(ItemStack live) { return ItemStack.EMPTY; }
}
