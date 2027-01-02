package betterquesting.server;

import com.mojang.brigadier.StringReader;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.util.FakePlayer;

/** What the shared server code needs and Minecraft 1.21.1 or NeoForge has in its own form. */
public final class Version
{
    public static ResourceLocation id(String id) { return ResourceLocation.parse(id); }

    static EntitySelectorParser selector(StringReader reader) { return new EntitySelectorParser(reader, true); }

    static CompoundTag save(BlockEntity entity) { return entity.saveWithFullMetadata(Stacks.registries()); }

    static LootTable lootTable(MinecraftServer server, ResourceLocation id)
    {
        return server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
    }

    static boolean isFake(ServerPlayer player) { return player instanceof FakePlayer; }

    private Version() {}
}
