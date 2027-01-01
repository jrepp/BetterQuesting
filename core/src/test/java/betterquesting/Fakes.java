package betterquesting;

import betterquesting.compat.Entity;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.InventoryPlayer;
import betterquesting.compat.MinecraftServer;
import betterquesting.compat.mc.ItemStack;

import java.util.*;

/** An invented player and server for the rules. */
final class Fakes
{
    static final class Inventory implements InventoryPlayer
    {
        final ItemStack[] slots = new ItemStack[9];

        Inventory() { Arrays.fill(slots, ItemStack.EMPTY); }

        public int getSizeInventory() { return slots.length; }
        public ItemStack getStackInSlot(int slot) { return slots[slot].copy(); }

        public ItemStack decrStackSize(int slot, int count)
        {
            ItemStack out = slots[slot].splitStack(count);
            if(slots[slot].getCount() <= 0) slots[slot] = ItemStack.EMPTY;
            return out;
        }

        public void setInventorySlotContents(int slot, ItemStack stack) { slots[slot] = stack.copy(); }

        public void addItemStackToInventory(ItemStack stack)
        {
            for(int i = 0; i < slots.length && !stack.isEmpty(); i++)
            {
                if(slots[i].isEmpty()) slots[i] = stack.splitStack(stack.getCount());
            }
        }

        int count(String id)
        {
            int n = 0;
            for(ItemStack s : slots) if(!s.isEmpty() && s.getItem().getRegistryName().equals(id)) n += s.getCount();
            return n;
        }
    }

    static final class Player extends EntityPlayer
    {
        final UUID uuid;
        final String name;
        boolean op;
        int level;
        float progress;
        final Inventory inventory = new Inventory();
        final List<String> messages = new ArrayList<>();
        final List<String> commands = new ArrayList<>();
        final List<ItemStack> dropped = new ArrayList<>();
        final List<String> sounds = new ArrayList<>();
        /** The arguments of the last message. */
        Object[] args;
        boolean questClient;
        /** Runs inside a command reward. */
        Runnable onCommand = () -> {};
        double x, y, z;

        Player(UUID uuid, String name)
        {
            this.uuid = uuid;
            this.name = name;
        }

        public UUID getUniqueID() { return uuid; }
        public String getName() { return name; }
        public boolean isOp() { return op; }
        public InventoryPlayer getInventory() { return inventory; }
        public void dropItem(ItemStack stack) { dropped.add(stack.copy()); }
        public int getExperienceLevel() { return level; }
        public float getExperience() { return progress; }
        public void setExperience(int total, int level, float progress) { this.level = level; this.progress = progress; }
        public double getPosX() { return x; }
        public double getPosY() { return y; }
        public double getPosZ() { return z; }
        public int getDimension() { return 0; }
        public boolean isInBiome(String biome) { return false; }
        public boolean isInsideStructure(String structure) { return false; }
        public boolean canSee(double x, double y, double z) { return true; }
        public List<Entity> getNearbyEntities(double range) { return Collections.emptyList(); }
        public boolean canRunCommands(String[] lines, boolean viaPlayer) { return Arrays.stream(lines).noneMatch((l) -> l.startsWith("broken")); }
        public void runCommands(String[] lines, boolean viaPlayer) { commands.addAll(Arrays.asList(lines)); onCommand.run(); }
        public void sendMessage(String key, Object... args) { messages.add(key); this.args = args; }
        @Override public boolean hasQuestClient() { return questClient; }
        @Override public void playSound(String sound) { sounds.add(sound); }
        public void setSpectator() {}
        public void unlockRecipes(String[] recipes) {}
        public Integer getScore(String objective, String type, String displayName) { return 0; }
        public void changeScore(String objective, String type, int value, boolean relative) {}
        public boolean hasAdvancement(String advancement) { return false; }
    }

    static final class Server extends MinecraftServer
    {
        final List<EntityPlayer> players = new ArrayList<>();

        public List<EntityPlayer> getPlayers() { return players; }
    }
}
