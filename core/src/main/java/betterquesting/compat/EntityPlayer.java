package betterquesting.compat;

import betterquesting.api2.cache.QuestCache;
import betterquesting.compat.mc.EnumHand;
import betterquesting.compat.mc.ItemStack;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * The stand-in for a server player. It offers only what the ported rules call. A server implements it, and tests
 * implement it with a fake.
 */
public abstract class EntityPlayer
{
    /** Counts up by one each server tick. */
    public int ticksExisted;

    /** The tick of the last full sync this player asked for. */
    public Integer lastFullSync;

    /** The original attached this to the player as a capability. */
    public final QuestCache questCache = new QuestCache();

    public abstract UUID getUniqueID();
    public abstract String getName();
    public abstract boolean isOp();
    public abstract InventoryPlayer getInventory();

    /** Drops a live stack at the player's feet. */
    public abstract void dropItem(ItemStack stack);

    public ItemStack getHeldItem(EnumHand hand)
    {
        return ItemStack.EMPTY;
    }

    public boolean isFake() { return false; }
    /** Does the player's client have this mod, so that it can show windows? */
    public boolean hasQuestClient() { return false; }
    /** A sound at the player, which those nearby hear too. */
    public void playSound(String sound) {}
    /** Rolls a vanilla loot table for the player. The result is live stacks, none if there is no such table. */
    public List<ItemStack> rollLootTable(String table) { return Collections.emptyList(); }
    public boolean isEntityAlive() { return true; }

    // === Experience ===

    public abstract int getExperienceLevel();
    /** Progress to the next level, 0 to 1. */
    public abstract float getExperience();
    public abstract void setExperience(int total, int level, float progress);

    // === Position ===

    public abstract double getPosX();
    public abstract double getPosY();
    public abstract double getPosZ();
    public double getEyeHeight() { return 1.62D; }
    /** The 1.12 dimension number: 0 overworld, -1 nether, 1 end. Other dimensions are {@code Integer.MIN_VALUE}. */
    public abstract int getDimension();
    /** Is the player in the biome with this saved id? */
    public abstract boolean isInBiome(String biome);
    /** Is the player inside the structure with this saved name? */
    public abstract boolean isInsideStructure(String structure);
    /** Is there no block between the player's eyes and this point? */
    public abstract boolean canSee(double x, double y, double z);
    /** Living things and other entities within this distance of the player's bounding box, without the player. */
    public abstract List<Entity> getNearbyEntities(double range);

    // === Commands, messages and other effects ===

    /** Would every line parse as a command on this server? */
    public abstract boolean canRunCommands(String[] lines, boolean viaPlayer);
    /** Runs the lines, with operator rights. */
    public abstract void runCommands(String[] lines, boolean viaPlayer);
    /** A chat message. The key is an original translation key. */
    public abstract void sendMessage(String key, Object... args);
    public abstract void setSpectator();
    public abstract void unlockRecipes(String[] recipes);

    /** The value of a scoreboard objective, creating it if needed. Null if it can not be created. */
    public abstract Integer getScore(String objective, String type, String displayName);
    public abstract void changeScore(String objective, String type, int value, boolean relative);

    public abstract boolean hasAdvancement(String advancement);
}
