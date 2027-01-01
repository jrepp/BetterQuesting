package betterquesting.client.gui2;

import betterquesting.api.enums.EnumQuestVisibility;
import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.api.questing.IQuestLine;
import betterquesting.api.questing.IQuestLineEntry;
import betterquesting.api2.storage.DBEntry;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.QuestLineDatabase;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** How many quests a player has finished. Quests the book hides are left out, so that the count does not give them away. */
final class QuestProgress
{
    final int done;
    final int total;
    
    private QuestProgress(Set<Integer> quests, UUID player)
    {
        int finished = 0;
        int counted = 0;
        for(int id : quests)
        {
            IQuest quest = QuestDatabase.INSTANCE.getValue(id);
            if(quest == null || quest.getProperty(NativeProps.VISIBILITY) == EnumQuestVisibility.HIDDEN) continue;
            counted++;
            if(quest.isComplete(player)) finished++;
        }
        done = finished;
        total = counted;
    }
    
    static QuestProgress of(IQuestLine line, UUID player)
    {
        Set<Integer> quests = new HashSet<>();
        for(DBEntry<IQuestLineEntry> entry : line.getEntries()) quests.add(entry.getID());
        return new QuestProgress(quests, player);
    }
    
    static QuestProgress ofBook(UUID player)
    {
        Set<Integer> quests = new HashSet<>();
        for(DBEntry<IQuestLine> line : QuestLineDatabase.INSTANCE.getEntries())
        {
            if(line.getValue().getProperty(NativeProps.VISIBILITY) == EnumQuestVisibility.HIDDEN) continue;
            for(DBEntry<IQuestLineEntry> entry : line.getValue().getEntries()) quests.add(entry.getID());
        }
        return new QuestProgress(quests, player);
    }
    
    float part()
    {
        return total == 0 ? 0F : done / (float)total;
    }
}
