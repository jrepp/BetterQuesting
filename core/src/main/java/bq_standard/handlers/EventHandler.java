package bq_standard.handlers;

import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.tasks.ITask;
import betterquesting.api.properties.NativeProps;
import betterquesting.api2.storage.DBEntry;
import betterquesting.api2.utils.ParticipantInfo;
import betterquesting.compat.BlockState;
import betterquesting.compat.Entity;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.mc.EnumHand;
import betterquesting.compat.mc.ItemStack;
import betterquesting.questing.QuestDatabase;
import betterquesting.storage.QuestSettings;
import bq_standard.tasks.*;

import java.util.function.BiConsumer;

/** What happens in the game, passed on to the tasks of the quests a player and their party have open. */
public class EventHandler
{
    public static final EventHandler INSTANCE = new EventHandler();

    /** A use or hit of air, a block state of air. */
    private static final BlockState AIR = new BlockState()
    {
        public boolean isAir() { return true; }
        public boolean matches(String savedId, int meta) { return false; }
        public boolean matchesOre(String oreDict) { return false; }
        public betterquesting.compat.nbt.NBTTagCompound getTileData() { return null; }
    };

    private <T> void forTasks(EntityPlayer player, Class<T> type, BiConsumer<DBEntry<IQuest>, T> action, ParticipantInfo pInfo)
    {
        for(DBEntry<IQuest> entry : QuestDatabase.INSTANCE.bulkLookup(pInfo.getSharedQuests()))
        {
            for(DBEntry<ITask> task : entry.getValue().getTasks().getEntries())
            {
                if(type.isInstance(task.getValue())) action.accept(entry, type.cast(task.getValue()));
            }
        }
    }

    public void onAirInteract(EntityPlayer player, EnumHand hand, boolean isHit)
    {
        onBlockInteract(player, hand, player.getHeldItem(hand), AIR, isHit);
    }

    public void onBlockInteract(EntityPlayer player, EnumHand hand, ItemStack item, BlockState state, boolean isHit)
    {
        if(player.isFake()) return;
        ParticipantInfo pInfo = new ParticipantInfo(player);
        forTasks(player, TaskInteractItem.class, (q, t) -> t.onInteract(pInfo, q, hand, item, state, isHit), pInfo);
    }

    public void onEntityInteract(EntityPlayer player, EnumHand hand, ItemStack item, Entity entity, boolean isHit)
    {
        if(player.isFake()) return;
        ParticipantInfo pInfo = new ParticipantInfo(player);
        forTasks(player, TaskInteractEntity.class, (q, t) -> t.onInteract(pInfo, q, hand, item, entity, isHit), pInfo);
    }

    public void onItemCrafted(EntityPlayer player, ItemStack crafted)
    {
        if(player.isFake()) return;
        ParticipantInfo pInfo = new ParticipantInfo(player);
        forTasks(player, TaskCrafting.class, (q, t) -> t.onItemCraft(pInfo, q, crafted.copy()), pInfo);
    }

    public void onItemSmelted(EntityPlayer player, ItemStack smelted)
    {
        if(player.isFake()) return;
        ParticipantInfo pInfo = new ParticipantInfo(player);
        forTasks(player, TaskCrafting.class, (q, t) -> t.onItemSmelt(pInfo, q, smelted.copy()), pInfo);
    }

    public void onItemAnvil(EntityPlayer player, ItemStack output)
    {
        if(player.isFake()) return;
        ParticipantInfo pInfo = new ParticipantInfo(player);
        forTasks(player, TaskCrafting.class, (q, t) -> t.onItemAnvil(pInfo, q, output.copy()), pInfo);
    }

    public void onEntityKilled(EntityPlayer player, Entity killed, String damageType)
    {
        if(player.isFake()) return;
        ParticipantInfo pInfo = new ParticipantInfo(player);
        forTasks(player, TaskHunt.class, (q, t) -> t.onKilledByPlayer(pInfo, q, killed, damageType), pInfo);
    }

    public void onEntityTamed(EntityPlayer player, Entity tamed)
    {
        if(player.isFake()) return;
        ParticipantInfo pInfo = new ParticipantInfo(player);
        forTasks(player, TaskTame.class, (q, t) -> t.onAnimalTamed(pInfo, q, tamed), pInfo);
    }

    public void onBlockBreak(EntityPlayer player, BlockState state)
    {
        if(player.isFake()) return;
        ParticipantInfo pInfo = new ParticipantInfo(player);
        forTasks(player, TaskBlockBreak.class, (q, t) -> t.onBlockBreak(pInfo, q, state), pInfo);
    }

    public void onPlayerTick(EntityPlayer player)
    {
        if(player.isFake() || player.ticksExisted % 20 != 0 || QuestSettings.INSTANCE.getProperty(NativeProps.EDIT_MODE)) return;
        ParticipantInfo pInfo = new ParticipantInfo(player);
        forTasks(player, ITaskTickable.class, (q, t) -> t.tickTask(pInfo, q), pInfo);
    }

    public void onInventoryChange(EntityPlayer player)
    {
        if(player.isFake()) return;
        ParticipantInfo pInfo = new ParticipantInfo(player);
        forTasks(player, ITaskInventory.class, (q, t) -> t.onInventoryChange(q, pInfo), pInfo);
    }

    public void onAdvancement(EntityPlayer player, String advancement)
    {
        if(player.isFake()) return;
        ParticipantInfo pInfo = new ParticipantInfo(player);
        forTasks(player, TaskAdvancement.class, (q, t) -> t.onAdvancementGet(q, pInfo, advancement), pInfo);
    }
}
