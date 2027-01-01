package betterquesting.api.api;

import betterquesting.compat.log.Logger;
import betterquesting.core.BetterQuesting;

/** Only the logger: the rest of the original API hands out databases and player ids through Forge. */
public class QuestingAPI
{
    public static Logger getLogger()
    {
        return BetterQuesting.logger;
    }
}
