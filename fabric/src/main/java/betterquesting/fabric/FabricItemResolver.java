package betterquesting.fabric;

import betterquesting.api.utils.JsonHelper;
import betterquesting.api.utils.UnreadableFileException;
import betterquesting.compat.ItemResolver;
import betterquesting.compat.mc.FluidStack;
import betterquesting.compat.mc.Item;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.mc.OreDictionary;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.items.QuestItems;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.Items;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.StreamSupport;

/**
 * Turns saved 1.12 items into current ones: vanilla items through Minecraft's own data fixer, everything else through a
 * mapping file the pack can replace.
 */
public class FabricItemResolver extends ItemResolver
{
    /** The data version of 1.12.2. */
    public static final int SAVED_VERSION = 1343;

    private record From(String id, int damage) {}

    private static final int ANY = -1;

    private final Map<From, String> items = new HashMap<>();
    private final Map<String, List<ResourceLocation>> ores = new HashMap<>();
    private final Map<NBTTagCompound, List<ItemStack>> cache = new ConcurrentHashMap<>();

    FabricItemResolver() {}

    /** Writes an empty mapping file if there is none. An unreadable one stops loading. */
    public static FabricItemResolver load(Path file)
    {
        if(!Files.exists(file))
        {
            try(var empty = FabricItemResolver.class.getResourceAsStream("/betterquesting/item_mappings.json"))
            {
                Files.createDirectories(file.getParent());
                Files.copy(Objects.requireNonNull(empty), file);
            } catch(IOException e)
            {
                throw new UnreadableFileException(file.toFile(), "it can not be created", e);
            }
        }

        return parse(JsonHelper.ReadFromFile(file.toFile()), file.toFile());
    }

    public static FabricItemResolver parse(JsonObject json, File file)
    {
        FabricItemResolver resolver = new FabricItemResolver();

        try
        {
            if(json.has("items"))
            {
                for(JsonElement element : json.getAsJsonArray("items"))
                {
                    JsonObject entry = element.getAsJsonObject();
                    int damage = entry.has("damage") ? entry.get("damage").getAsInt() : ANY;
                    resolver.items.put(new From(entry.get("from").getAsString().toLowerCase(Locale.ROOT), damage), entry.get("to").getAsString());
                }
            }

            if(json.has("ores"))
            {
                for(JsonElement element : json.getAsJsonArray("ores"))
                {
                    JsonObject entry = element.getAsJsonObject();
                    resolver.ores.computeIfAbsent(entry.get("ore").getAsString(), (k) -> new ArrayList<>()).add(new ResourceLocation(entry.get("tag").getAsString()));
                }
            }
        } catch(RuntimeException e)
        {
            throw new UnreadableFileException(file, "it does not have the form of a mapping file", e);
        }

        return resolver;
    }

    @Override
    protected List<ItemStack> translate(ItemStack saved)
    {
        NBTTagCompound key = saved.writeToNBT(new NBTTagCompound());
        key.removeTag("Count");
        return cache.computeIfAbsent(key, (k) -> convert(saved)).stream().map(ItemStack::copy).toList();
    }

    @Override
    public String getName(ItemStack live)
    {
        return Stacks.toMinecraft(live).getHoverName().getString();
    }

    private List<ItemStack> convert(ItemStack saved)
    {
        ItemStack quest = QuestItems.toLive(saved, Messages::english);
        if(quest != null) return List.of(quest);

        String id = saved.getItem().getRegistryName().toLowerCase(Locale.ROOT);
        if(!id.contains(":")) id = "minecraft:" + id;
        int damage = saved.getItemDamage();

        if(damage != OreDictionary.WILDCARD_VALUE)
        {
            ItemStack one = one(id, damage, saved);
            return one == null ? List.of() : List.of(one);
        }

        // Any damage: one stack for an item that wears out, else each item the old damage values became
        ItemStack first = one(id, 0, saved);

        if(first != null && isDamageable(first))
        {
            first.setItemDamage(OreDictionary.WILDCARD_VALUE);
            return List.of(first);
        }

        Map<String, ItemStack> found = new LinkedHashMap<>();

        for(int i = 0; i < 16; i++)
        {
            ItemStack next = i == 0 ? first : one(id, i, saved);
            if(next != null) found.putIfAbsent(next.getItem().getRegistryName(), next);
        }

        return List.copyOf(found.values());
    }

    private ItemStack one(String id, int damage, ItemStack saved)
    {
        String mapped = items.get(new From(id, damage));
        if(mapped == null) mapped = items.get(new From(id, ANY));

        String newId;
        CompoundTag tag = saved.hasTagCompound() ? Nbt.toMinecraft(saved.getTagCompound()) : new CompoundTag();
        int newDamage = damage;

        if(mapped != null)
        {
            newId = mapped;
        } else if(id.startsWith("minecraft:"))
        {
            CompoundTag old = new CompoundTag();
            old.putString("id", id);
            old.putByte("Count", (byte)1);
            old.putShort("Damage", (short)damage);
            if(!tag.isEmpty()) old.put("tag", tag);

            Tag fixed = DataFixers.getDataFixer().update(References.ITEM_STACK, new Dynamic<Tag>(NbtOps.INSTANCE, old),
                    SAVED_VERSION, SharedConstants.getCurrentVersion().getDataVersion().getVersion()).getValue();
            CompoundTag result = (CompoundTag)fixed;
            newId = result.getString("id");
            tag = result.getCompound("tag");
            newDamage = tag.getInt("Damage");
        } else
        {
            return null;
        }

        net.minecraft.world.item.Item item = Stacks.item(newId);
        if(item == Items.AIR) return null;

        ItemStack out = new ItemStack(new Item(BuiltInRegistries.ITEM.getKey(item).toString()), 1, item.canBeDepleted() ? newDamage : 0);
        tag.remove("Damage");
        if(!tag.isEmpty()) out.setTagCompound(Nbt.toCompat(tag));
        return out;
    }

    /** The tags a 1.12 ore dictionary name stands for, from the mapping file. */
    List<ResourceLocation> oreTags(String oreDict)
    {
        return ores.getOrDefault(oreDict, List.of());
    }

    @Override
    public List<ItemStack> oreStacks(String oreDict, int limit)
    {
        return oreTags(oreDict).stream()
                .flatMap((tag) -> StreamSupport.stream(BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, tag)).spliterator(), false))
                .limit(limit)
                .map((holder) -> Stacks.toCompat(new net.minecraft.world.item.ItemStack(holder.value())))
                .toList();
    }

    @Override
    public boolean oreMatches(String oreDict, ItemStack live)
    {
        var stack = Stacks.toMinecraft(live);
        return oreTags(oreDict).stream().anyMatch((tag) -> stack.is(TagKey.create(Registries.ITEM, tag)));
    }

    @Override
    public int getMaxStackSize(ItemStack live)
    {
        return Stacks.item(live.getItem().getRegistryName()).getMaxStackSize();
    }

    @Override
    public boolean isDamageable(ItemStack live)
    {
        return Stacks.item(live.getItem().getRegistryName()).canBeDepleted();
    }

    @Override
    public FluidStack getContainedFluid(ItemStack live)
    {
        var item = Stacks.item(live.getItem().getRegistryName());
        if(item == Items.WATER_BUCKET) return new FluidStack("water", 1000);
        if(item == Items.LAVA_BUCKET) return new FluidStack("lava", 1000);
        return null;
    }

    @Override
    public ItemStack getEmptyContainer(ItemStack live)
    {
        return new ItemStack(new Item("minecraft:bucket"), 1, 0);
    }
}
