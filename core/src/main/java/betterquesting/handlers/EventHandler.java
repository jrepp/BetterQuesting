package betterquesting.handlers;

import betterquesting.api.api.QuestingAPI;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.party.IParty;
import betterquesting.api2.cache.QuestCache;
import betterquesting.api2.storage.DBEntry;
import betterquesting.api2.utils.ParticipantInfo;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.MinecraftServer;
import betterquesting.compat.mc.ItemStack;
import betterquesting.network.handlers.NetBulkSync;
import betterquesting.network.handlers.NetNameSync;
import betterquesting.network.handlers.NetNotices;
import betterquesting.network.handlers.NetQuestSync;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.party.PartyInvitations;
import betterquesting.questing.party.PartyManager;
import betterquesting.storage.LifeDatabase;
import betterquesting.storage.NameCache;
import betterquesting.storage.QuestSettings;

import java.util.*;

/** The rules that run on server events. The server module says when. */
public class EventHandler
{
    public static final EventHandler INSTANCE = new EventHandler();

    private int serverTicks = 0;

    public void onPlayerTick(EntityPlayer player)
    {
        if(player.ticksExisted%20 != 0) return; // Only triggers once per second

        QuestCache qc = player.questCache;
        boolean editMode = QuestSettings.INSTANCE.getProperty(NativeProps.EDIT_MODE);
        UUID uuid = QuestingAPI.getQuestingUUID(player);

        List<DBEntry<IQuest>> activeQuests = QuestDatabase.INSTANCE.bulkLookup(qc.getActiveQuests());
        List<DBEntry<IQuest>> pendingAutoClaims = QuestDatabase.INSTANCE.bulkLookup(qc.getPendingAutoClaims());
        QuestCache.QResetTime[] pendingResets = qc.getScheduledResets();

        boolean refreshCache = false;

        if(!editMode && player.ticksExisted%60 == 0) // Passive quest state check every 3 seconds
        {
            List<Integer> com = new ArrayList<>();

            for(DBEntry<IQuest> quest : activeQuests)
            {
                if(!quest.getValue().isUnlocked(uuid)) continue; // Although it IS active, it cannot be completed yet

                if(quest.getValue().canSubmit(player)) quest.getValue().update(player);

                if(quest.getValue().isComplete(uuid) && !quest.getValue().canSubmit(player))
                {
                    refreshCache = true;
                    qc.markQuestDirty(quest.getID());
                    com.add(quest.getID());

                    if(!quest.getValue().getProperty(NativeProps.SILENT)) postPresetNotice(quest.getValue(), player, 2);
                }
            }
        }

        if(!editMode)
        {
            // === Scheduled resets ===
            for(QuestCache.QResetTime rTime : pendingResets)
            {
                IQuest entry = QuestDatabase.INSTANCE.getValue(rTime.questID);
                if(entry == null) continue;

                if(System.currentTimeMillis() >= rTime.time && !entry.canSubmit(player)) // Time to reset
                {
                    if(entry.getProperty(NativeProps.GLOBAL))
                    {
                        entry.resetUser(null, false);
                    } else
                    {
                        entry.resetUser(uuid, false);
                    }

                    refreshCache = true;
                    qc.markQuestDirty(rTime.questID);
                    if(!entry.getProperty(NativeProps.SILENT)) postPresetNotice(entry, player, 1);
                } else break; // Entries are sorted by time so we fail fast and skip checking the others
            }

            // === Pending auto claims ===
            for(DBEntry<IQuest> entry : pendingAutoClaims)
            {
                if(entry.getValue().canClaim(player))
                {
                    entry.getValue().claimReward(player);
                    refreshCache = true;
                    // Not going to notify of auto-claims anymore. Kinda pointless if they're already being pinged for completion
                }
            }
        }

        if(refreshCache || player.ticksExisted % 200 == 0) qc.updateCache(player);

        if(qc.getDirtyQuests().length > 0)
        {
            NetQuestSync.sendSync(player, qc.getDirtyQuests(), false, true);
            qc.cleanAllQuests();
        }
    }

    // TODO: Create a new message inbox system for these things. On screen popups aren't ideal in combat
    private static void postPresetNotice(IQuest quest, EntityPlayer player, int preset)
    {
        if(!(preset >= 0 && preset <= 2)) return;

        ItemStack icon = quest.getProperty(NativeProps.ICON).getBaseStack();
        String mainText = new String[]{"betterquesting.notice.unlock", "betterquesting.notice.update", "betterquesting.notice.complete"}[preset];
        String subText = quest.getProperty(NativeProps.NAME);
        String sound = quest.getProperty(preset == 0 ? NativeProps.SOUND_UNLOCK : preset == 1 ? NativeProps.SOUND_UPDATE : NativeProps.SOUND_COMPLETE);

        EntityPlayer[] targets = new EntityPlayer[]{player};
        MinecraftServer server = MinecraftServer.getInstance();
        if(quest.getProperty(NativeProps.GLOBAL) && server != null) targets = server.getPlayers().toArray(new EntityPlayer[0]);

        NetNotices.sendNotice(targets, icon, mainText, subText, sound);
    }

    public void onPlayerJoin(EntityPlayer player)
    {
        updateName(player);
        player.questCache.updateCache(player);
        NetBulkSync.sendReset(player, true, true);
    }

    public void onPlayerRespawn(EntityPlayer player)
    {
        if(!QuestSettings.INSTANCE.getProperty(NativeProps.HARDCORE)) return;

        int lives = LifeDatabase.INSTANCE.getLives(QuestingAPI.getQuestingUUID(player));

        if(lives <= 0)
        {
            player.setSpectator();
        } else if(lives == 1)
        {
            player.sendMessage("betterquesting.lives.last");
        } else
        {
            player.sendMessage("betterquesting.lives.remaining", lives);
        }
    }

    public void onPlayerDeath(EntityPlayer player)
    {
        if(!QuestSettings.INSTANCE.getProperty(NativeProps.HARDCORE)) return;

        UUID uuid = QuestingAPI.getQuestingUUID(player);
        LifeDatabase.INSTANCE.setLives(uuid, LifeDatabase.INSTANCE.getLives(uuid) - 1);
    }

    /** Once at the end of each server tick. */
    public void onServerTick()
    {
        if(++serverTicks % 60 != 0) return;

        PartyInvitations.INSTANCE.cleanExpired();

        // The original watched the op and deop commands. Looking every few seconds finds the same changes
        MinecraftServer server = MinecraftServer.getInstance();
        if(server != null) server.getPlayers().forEach(this::updateName);
    }

    private void updateName(EntityPlayer player)
    {
        if(!NameCache.INSTANCE.updateName(player)) return;

        DBEntry<IParty> party = PartyManager.INSTANCE.getParty(QuestingAPI.getQuestingUUID(player));

        if(party != null)
        {
            NetNameSync.quickSync(null, party.getID());
        } else
        {
            NetNameSync.sendNames(new EntityPlayer[]{player}, new UUID[]{QuestingAPI.getQuestingUUID(player)}, null);
        }
    }
}
