package betterquesting.server;

import betterquesting.compat.mc.Item;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.mc.OreDictionary;
import betterquesting.compat.nbt.NBTTagCompound;
import net.minecraft.core.registries.BuiltInRegistries;
import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

/** Live stacks as the rules see them: the current id, damage only where an item wears out, and the rest of the tag. */
public final class Stacks
{
    static ItemStack toCompat(net.minecraft.world.item.ItemStack stack)
    {
        if(stack.isEmpty()) return ItemStack.EMPTY;

        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        ItemStack out = new ItemStack(new Item(id), stack.getCount(), stack.isDamageableItem() ? stack.getDamageValue() : 0);

        if(stack.getTag() != null)
        {
            CompoundTag tag = stack.getTag().copy();
            tag.remove("Damage");
            if(!tag.isEmpty()) out.setTagCompound(Nbt.toCompat(tag));
        }

        return out;
    }

    /** The Minecraft item with this current id, or air. */
    static net.minecraft.world.item.Item item(String id)
    {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location == null ? Items.AIR : BuiltInRegistries.ITEM.get(location);
    }

    static net.minecraft.world.item.ItemStack toMinecraft(ItemStack stack)
    {
        if(stack.isEmpty()) return net.minecraft.world.item.ItemStack.EMPTY;

        net.minecraft.world.item.ItemStack out = new net.minecraft.world.item.ItemStack(item(stack.getItem().getRegistryName()), stack.getCount());
        NBTTagCompound tag = stack.getTagCompound();
        if(tag != null) out.setTag(Nbt.toMinecraft(tag));
        if(out.isDamageableItem() && stack.getItemDamage() != OreDictionary.WILDCARD_VALUE) out.setDamageValue(stack.getItemDamage());
        return out;
    }

    /** What a mod keeps on the stack itself. Not to be changed. */
    public static CompoundTag ownTag(net.minecraft.world.item.ItemStack stack)
    {
        return stack.getTag() == null ? new CompoundTag() : stack.getTag();
    }

    static boolean wearsOut(net.minecraft.world.item.Item item) { return item.canBeDepleted(); }

    static int maxCount(net.minecraft.world.item.Item item) { return item.getMaxStackSize(); }

    /** The current form of a stack with a tag of 1.20.4, which it already has. */
    static ItemStack update(ItemStack stack) { return stack; }

    /** A vanilla item of an older version as it is today, or null if it is gone. */
    static ItemStack update(String id, int damage, NBTTagCompound saved, int version)
    {
        CompoundTag old = new CompoundTag();
        old.putString("id", id);
        old.putByte("Count", (byte)1);
        old.putShort("Damage", (short)damage);
        if(saved != null && !saved.isEmpty()) old.put("tag", Nbt.toMinecraft(saved));

        CompoundTag result = (CompoundTag)DataFixers.getDataFixer().update(References.ITEM_STACK, new Dynamic<Tag>(NbtOps.INSTANCE, old),
                version, SharedConstants.getCurrentVersion().getDataVersion().getVersion()).getValue();
        net.minecraft.world.item.Item item = item(result.getString("id"));
        if(item == Items.AIR) return null;

        CompoundTag tag = result.getCompound("tag");
        ItemStack out = new ItemStack(new Item(BuiltInRegistries.ITEM.getKey(item).toString()), 1, wearsOut(item) ? tag.getInt("Damage") : 0);
        tag.remove("Damage");
        if(!tag.isEmpty()) out.setTagCompound(Nbt.toCompat(tag));
        return out;
    }
}
