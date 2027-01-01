package betterquesting.compat.gui;

import java.util.List;
import java.util.Collections;

import java.util.UUID;

/**
 * Who is asking. What the screens ask of the server goes through the messages in core. Nothing in the screens changes the
 * databases: the answer of the server does, after which the host calls {@link QuestGui#refresh()}.
 */
public interface QuestClient
{
    UUID playerId();
    String playerName();
    /** Names to offer in the party invite screen. */
    default List<String> onlinePlayers()
    {
        return Collections.emptyList();
    }
}
