package betterquesting.server;

import betterquesting.api.utils.ItemComparison;
import betterquesting.api.utils.NBTConverter;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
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
public class LiveItemResolver extends ItemResolver
{
    /** The data version of 1.12.2. */
    public static final int SAVED_VERSION = 1343;

    private record From(String id, int damage) {}

    private static final int ANY = -1;

    /**
     * @param tag what the saved item must have in its tag, or null. Old mods kept the tier of a block there.
     * @param dropTag whether the saved tag means nothing to the new item, so that tasks do not compare it
     */
    private record To(String id, NBTTagCompound tag, boolean dropTag) {}

    private final Map<From, List<To>> items = new HashMap<>();
    private final Map<String, List<ResourceLocation>> ores = new HashMap<>();
    private final Map<NBTTagCompound, List<ItemStack>> cache = new ConcurrentHashMap<>();

    LiveItemResolver() {}

    /** Writes an empty mapping file if there is none. An unreadable one stops loading. */
    public static LiveItemResolver load(Path file)
    {
        if(!Files.exists(file))
        {
            try(var empty = LiveItemResolver.class.getResourceAsStream("/betterquesting/item_mappings.json"))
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

    public static LiveItemResolver parse(JsonObject json, File file)
    {
        LiveItemResolver resolver = new LiveItemResolver();

        try
        {
            if(json.has("items"))
            {
                for(JsonElement element : json.getAsJsonArray("items"))
                {
                    JsonObject entry = element.getAsJsonObject();
                    int damage = entry.has("damage") ? entry.get("damage").getAsInt() : ANY;
                    NBTTagCompound tag = entry.has("tag") ? NBTConverter.JSONtoNBT_Object(entry.getAsJsonObject("tag"), new NBTTagCompound(), true) : null;
                    To to = new To(entry.get("to").getAsString(), tag, entry.has("dropTag") && entry.get("dropTag").getAsBoolean());
                    List<To> found = resolver.items.computeIfAbsent(new From(entry.get("from").getAsString().toLowerCase(Locale.ROOT), damage), (k) -> new ArrayList<>());
                    if(tag == null) found.removeIf((other) -> other.tag() == null); // The last of two equal entries counts
                    found.add(to);
                }
            }

            if(json.has("ores"))
            {
                for(JsonElement element : json.getAsJsonArray("ores"))
                {
                    JsonObject entry = element.getAsJsonObject();
                    resolver.ores.computeIfAbsent(entry.get("ore").getAsString(), (k) -> new ArrayList<>()).add(Version.id(entry.get("tag").getAsString()));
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

    @Override
    protected boolean keepsTag(ItemStack saved)
    {
        if(!saved.hasTagCompound()) return true;
        int damage = saved.getItemDamage() == OreDictionary.WILDCARD_VALUE ? 0 : saved.getItemDamage();
        To mapped = mapped(oldId(saved), damage, saved);
        return mapped == null || !mapped.dropTag();
    }

    private static String oldId(ItemStack saved)
    {
        String id = saved.getItem().getRegistryName().toLowerCase(Locale.ROOT);
        return id.contains(":") ? id : "minecraft:" + id;
    }

    private List<ItemStack> convert(ItemStack saved)
    {
        ItemStack quest = QuestItems.toLive(saved, Messages::english);
        if(quest != null) return List.of(Stacks.update(quest));

        String id = oldId(saved);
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
        To mapped = mapped(id, damage, saved);

        if(mapped == null) return id.startsWith("minecraft:") ? Stacks.update(id, damage, saved.getTagCompound(), SAVED_VERSION) : null;

        net.minecraft.world.item.Item item = Stacks.item(mapped.id());
        if(item == Items.AIR) return null;

        ItemStack out = new ItemStack(new Item(BuiltInRegistries.ITEM.getKey(item).toString()), 1, Stacks.wearsOut(item) ? damage : 0);

        if(saved.hasTagCompound() && !mapped.dropTag())
        {
            NBTTagCompound tag = saved.getTagCompound().copy();
            tag.removeTag("Damage");
            if(!tag.isEmpty()) out.setTagCompound(tag);
        }

        return out;
    }

    private To mapped(String id, int damage, ItemStack saved)
    {
        To mapped = mapped(new From(id, damage), saved);
        return mapped == null ? mapped(new From(id, ANY), saved) : mapped;
    }

    /** An entry that asks for something in the tag goes before one that does not. */
    private To mapped(From from, ItemStack saved)
    {
        To plain = null;

        for(To to : items.getOrDefault(from, List.of()))
        {
            if(to.tag() == null) plain = to;
            else if(saved.hasTagCompound() && ItemComparison.CompareNBTTag(to.tag(), saved.getTagCompound(), true)) return to;
        }

        return plain;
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
        return Stacks.maxCount(Stacks.item(live.getItem().getRegistryName()));
    }

    @Override
    public boolean isDamageable(ItemStack live)
    {
        return Stacks.wearsOut(Stacks.item(live.getItem().getRegistryName()));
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
