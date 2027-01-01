package betterquesting.items;

import betterquesting.api.api.QuestingAPI;
import betterquesting.api.properties.NativeProps;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.mc.EnumHand;
import betterquesting.network.handlers.NetLifeSync;
import betterquesting.storage.LifeDatabase;
import betterquesting.storage.QuestSettings;

import java.util.UUID;

/** What right clicking an extra life does. Halves and quarters do nothing by themselves. */
public final class ItemExtraLife
{
    /** @return true if the heart was used, and one has to be taken from a player outside creative mode */
    public static boolean onItemRightClick(EntityPlayer player, EnumHand hand, int damage)
    {
        if(damage != 0 || hand != EnumHand.MAIN_HAND) return false;

        if(!QuestSettings.INSTANCE.getProperty(NativeProps.HARDCORE))
        {
            player.sendMessage("betterquesting.msg.heart_disabled");
            return false;
        }

        UUID uuid = QuestingAPI.getQuestingUUID(player);
        int lives = LifeDatabase.INSTANCE.getLives(uuid);

        // The original took the heart before it looked at this, and so lost it
        if(lives >= QuestSettings.INSTANCE.getProperty(NativeProps.LIVES_MAX))
        {
            player.sendMessage("betterquesting.gui.full_lives");
            return false;
        }

        player.playSound("minecraft:entity.player.levelup");
        LifeDatabase.INSTANCE.setLives(uuid, lives + 1);
        player.sendMessage("betterquesting.gui.remaining_lives", "§e" + (lives + 1));
        NetLifeSync.sendSync(new EntityPlayer[]{player}, new UUID[]{uuid});
        return true;
    }

    private ItemExtraLife() {}
}
