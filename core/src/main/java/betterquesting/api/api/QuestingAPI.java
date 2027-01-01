package betterquesting.api.api;

import java.util.UUID;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.log.Logger;
import betterquesting.core.BetterQuesting;

/** Only the logger: the rest of the original API hands out databases and player ids through Forge. */
public class QuestingAPI
{
    public static Logger getLogger()
    {
        return BetterQuesting.logger;
    }
    
    /** The id progress is kept under: the profile id of a server player. */
    public static UUID getQuestingUUID(EntityPlayer player)
    {
        return player == null ? null : player.getUniqueID();
    }
}
