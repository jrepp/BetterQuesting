package betterquesting.api.questing.party;

import betterquesting.api2.storage.DBEntry;
import betterquesting.api2.storage.IDatabase;
import betterquesting.api2.storage.INBTPartial;
import betterquesting.compat.nbt.NBTTagList;

import betterquesting.compat.annotation.Nonnull;
import betterquesting.compat.annotation.Nullable;
import java.util.UUID;

public interface IPartyDatabase extends IDatabase<IParty>, INBTPartial<NBTTagList, Integer>
{
    IParty createNew(int id);
    
    @Nullable
    DBEntry<IParty> getParty(@Nonnull UUID uuid);
}
