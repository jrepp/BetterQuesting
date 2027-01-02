package betterquesting.server;

import betterquesting.compat.log.Level;
import betterquesting.compat.mc.Item;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.mc.OreDictionary;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.core.BetterQuesting;
import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Live stacks as the rules see them: the current id, damage only where an item wears out, and one tag for the rest.
 * Since 1.20.5 a stack has components instead of a tag. The rules compare tags, so here the components are entries of
 * the tag under their names, such as {@code minecraft:enchantments}, next to what a mod keeps in
 * {@code minecraft:custom_data}. Only names of components have a colon.
 */
public final class Stacks
{
    private static final String CUSTOM = "minecraft:custom_data";
    private static final String DAMAGE = "minecraft:damage";
    /** The data version of 1.20.4, the last one where items had a tag. */
    private static final int LAST_TAG_VERSION = 3700;

    private static HolderLookup.Provider vanilla;

    /** The registries of the running server. Without one, as in a unit test, those of the plain game. */
    static HolderLookup.Provider registries()
    {
        var server = ServerLifecycleHooks.getCurrentServer();
        if(server != null) return server.registryAccess();
        if(vanilla == null) vanilla = VanillaRegistries.createLookup();
        return vanilla;
    }

    static ItemStack toCompat(net.minecraft.world.item.ItemStack stack)
    {
        if(stack.isEmpty()) return ItemStack.EMPTY;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        ItemStack out = new ItemStack(new Item(id), stack.getCount(), stack.isDamageableItem() ? stack.getDamageValue() : 0);

        if(!stack.getComponentsPatch().isEmpty())
        {
            Tag components = DataComponentPatch.CODEC.encodeStart(registries().createSerializationContext(NbtOps.INSTANCE), stack.getComponentsPatch())
                    .resultOrPartial((error) -> report("read", id, error)).orElseGet(CompoundTag::new);
            CompoundTag tag = join((CompoundTag)components);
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
        String id = stack.getItem().getRegistryName();
        net.minecraft.world.item.ItemStack out = new net.minecraft.world.item.ItemStack(item(id), stack.getCount());
        NBTTagCompound tag = stack.getTagCompound();

        if(tag != null)
        {
            var ops = registries().createSerializationContext(NbtOps.INSTANCE);
            CompoundTag components = split(Nbt.toMinecraft(tag));

            // One by one, so that the rest is kept if the game does not take one of them
            for(String key : components.getAllKeys())
            {
                CompoundTag one = new CompoundTag();
                one.put(key, components.get(key));
                DataComponentPatch.CODEC.parse(ops, one).resultOrPartial((error) -> report("give", id, error)).ifPresent(out::applyComponents);
            }
        }

        if(out.isDamageableItem() && stack.getItemDamage() != OreDictionary.WILDCARD_VALUE) out.setDamageValue(stack.getItemDamage());
        return out;
    }

    private static void report(String what, String id, String error)
    {
        BetterQuesting.logger.log(Level.WARN, "Unable to " + what + " all data of " + id + ": " + error);
    }

    /** From components to the tag of the rules. */
    private static CompoundTag join(CompoundTag components)
    {
        CompoundTag tag = components.getCompound(CUSTOM).copy();
        for(String key : components.getAllKeys())
        {
            if(!key.equals(CUSTOM) && !key.equals(DAMAGE)) tag.put(key, components.get(key));
        }
        return tag;
    }

    private static CompoundTag split(CompoundTag tag)
    {
        CompoundTag components = new CompoundTag(), custom = new CompoundTag();
        for(String key : tag.getAllKeys()) (key.contains(":") ? components : custom).put(key, tag.get(key));
        if(!custom.isEmpty()) components.put(CUSTOM, custom);
        return components;
    }

    /** What a mod keeps on the stack itself. Not to be changed. */
    @SuppressWarnings("deprecation") // The other way makes a copy, and this is asked for each slot of a recipe
    public static CompoundTag ownTag(net.minecraft.world.item.ItemStack stack)
    {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).getUnsafe();
    }

    static boolean wearsOut(net.minecraft.world.item.Item item)
    {
        return item.components().has(DataComponents.MAX_DAMAGE);
    }

    static int maxCount(net.minecraft.world.item.Item item) { return item.getDefaultMaxStackSize(); }

    /** The current form of a stack with a tag of 1.20.4. */
    static ItemStack update(ItemStack stack)
    {
        return update(stack.getItem().getRegistryName(), stack.getItemDamage(), stack.getTagCompound(), LAST_TAG_VERSION);
    }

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

        CompoundTag components = result.getCompound("components");
        ItemStack out = new ItemStack(new Item(BuiltInRegistries.ITEM.getKey(item).toString()), 1, wearsOut(item) ? components.getInt(DAMAGE) : 0);
        CompoundTag tag = join(components);
        if(!tag.isEmpty()) out.setTagCompound(Nbt.toCompat(tag));
        return out;
    }

    private Stacks() {}
}
