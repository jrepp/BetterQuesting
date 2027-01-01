package betterquesting.fabric;

import betterquesting.compat.mc.Item;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.mc.OreDictionary;
import betterquesting.compat.nbt.NBTTagCompound;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

/** Live stacks as the rules see them: the current id, damage only where an item wears out, and the rest of the tag. */
final class Stacks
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
}
