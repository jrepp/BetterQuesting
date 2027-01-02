package betterquesting.server;

import com.mojang.brigadier.StringReader;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;

/** What the shared server code needs and Minecraft 1.20.4 or Fabric has in its own form. */
public final class Version
{
    public static ResourceLocation id(String id) { return new ResourceLocation(id); }

    static EntitySelectorParser selector(StringReader reader) { return new EntitySelectorParser(reader); }

    static CompoundTag save(BlockEntity entity) { return entity.saveWithFullMetadata(); }

    static LootTable lootTable(MinecraftServer server, ResourceLocation id) { return server.getLootData().getLootTable(id); }

    static boolean isFake(ServerPlayer player) { return player instanceof FakePlayer; }

    private Version() {}
}
