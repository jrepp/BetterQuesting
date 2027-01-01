package betterquesting.items;

import betterquesting.compat.mc.Item;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.mc.OreDictionary;
import betterquesting.compat.nbt.NBTTagCompound;
import betterquesting.compat.nbt.NBTTagList;
import betterquesting.compat.nbt.NBTTagString;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * The items of the mod, as ordinary items with a tag. New registry entries would shut out every client without the mod.
 * The tag is what makes them: {@code {bq_standard:{loot_chest:damage}}} and {@code {betterquesting:{extra_life:damage}}},
 * next to whatever the saved item had in its tag.
 */
public final class QuestItems
{
    public static final String LOOT_CHEST = "bq_standard:loot_chest";
    public static final String EXTRA_LIFE = "betterquesting:extra_life";

    public static final String LOOT_CHEST_BASE = "minecraft:chest";
    public static final String EXTRA_LIFE_BASE = "minecraft:heart_of_the_sea";

    /**
     * The live stack that stands for a saved one, or null if the saved item is not one of these.
     *
     * @param lang the original English text of a language key
     */
    public static ItemStack toLive(ItemStack saved, UnaryOperator<String> lang)
    {
        String id = saved.getItem().getRegistryName();
        boolean chest = LOOT_CHEST.equals(id);
        if(!chest && !EXTRA_LIFE.equals(id)) return null;

        int damage = saved.getItemDamage() == OreDictionary.WILDCARD_VALUE ? 0 : saved.getItemDamage();
        NBTTagCompound tag = saved.hasTagCompound() ? saved.getTagCompound().copy() : new NBTTagCompound();

        NBTTagCompound mark = new NBTTagCompound();
        mark.setInteger(chest ? "loot_chest" : "extra_life", damage);
        tag.setTag(chest ? "bq_standard" : "betterquesting", mark);

        NBTTagCompound display = tag.getCompoundTag("display");
        if(!display.hasKey("Name")) display.setString("Name", text(name(chest, damage, lang), null));

        // The original had a tooltip only on chests that asked for one, whatever the name of the flag says
        if(chest && tag.getBoolean("hideLootInfo"))
        {
            NBTTagList lore = new NBTTagList();
            for(String line : tooltip(damage, tag, lang)) lore.appendTag(new NBTTagString(text(line, "gray")));
            display.setTag("Lore", lore);
        }

        tag.setTag("display", display);

        // The glint: an enchantment list with one empty entry
        if((chest ? damage == 102 : damage == 0) && !tag.hasKey("Enchantments"))
        {
            NBTTagList glint = new NBTTagList();
            glint.appendTag(new NBTTagCompound());
            tag.setTag("Enchantments", glint);
        }

        ItemStack live = new ItemStack(new Item(chest ? LOOT_CHEST_BASE : EXTRA_LIFE_BASE), 1, 0);
        live.setTagCompound(tag);
        return live;
    }

    /** The damage value of a live loot chest, or -1 if the stack is not one. */
    public static int lootChest(ItemStack live)
    {
        return mark(live, "bq_standard", "loot_chest");
    }

    /** The damage value of a live extra life, half or quarter, or -1 if the stack is not one. */
    public static int extraLife(ItemStack live)
    {
        return mark(live, "betterquesting", "extra_life");
    }

    public static boolean isQuestItem(ItemStack live)
    {
        return lootChest(live) >= 0 || extraLife(live) >= 0;
    }

    private static int mark(ItemStack live, String domain, String name)
    {
        if(live == null || !live.hasTagCompound()) return -1;
        NBTTagCompound mark = live.getTagCompound().getCompoundTag(domain);
        return mark.hasKey(name, 99) ? mark.getInteger(name) : -1;
    }

    private static String name(boolean chest, int damage, UnaryOperator<String> lang)
    {
        if(chest) return lang.apply("item.bq_standard.loot_chest.name");
        String size = damage % 3 == 2 ? "quarter" : damage % 3 == 1 ? "half" : "full";
        return lang.apply("item.betterquesting.extra_life." + size + ".name");
    }

    private static List<String> tooltip(int damage, NBTTagCompound tag, UnaryOperator<String> lang)
    {
        List<String> lines = new ArrayList<>();

        if(damage == 104)
        {
            lines.add(String.format(lang.apply("bq_standard.tooltip.fixed_loot"), tag.getString("fixedLootName")));
            lines.add(String.format(lang.apply("bq_standard.tooltip.fixed_loot_size"), String.valueOf(tag.getTagList("fixedLootList", 10).tagCount())));
        } else if(damage == 103)
        {
            lines.add(String.format(lang.apply("bq_standard.tooltip.loot_table"), tag.getString("loottable")));
        } else if(damage > 101)
        {
            lines.add(lang.apply("betterquesting.btn.edit"));
        } else
        {
            String rarity = damage == 101 ? "???" : Math.max(0, Math.min(damage, 100)) + "%";
            lines.add(String.format(lang.apply("bq_standard.tooltip.loot_chest"), rarity));
        }

        return lines;
    }

    private static String text(String text, String color)
    {
        JsonObject json = new JsonObject();
        json.addProperty("text", text);
        json.addProperty("italic", false);
        if(color != null) json.addProperty("color", color);
        return json.toString();
    }

    private QuestItems() {}
}
