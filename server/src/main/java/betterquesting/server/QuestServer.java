package betterquesting.server;

import betterquesting.api.storage.BQ_Settings;
import betterquesting.compat.ItemResolver;
import betterquesting.compat.MinecraftServer;
import betterquesting.compat.log.Level;
import betterquesting.compat.log.Logger;
import betterquesting.compat.mc.EnumHand;
import betterquesting.core.BetterQuesting;
import betterquesting.handlers.EventHandler;
import betterquesting.handlers.SaveLoadHandler;
import betterquesting.network.PacketAssembly;
import betterquesting.network.PacketSender;
import betterquesting.network.PacketTypeRegistry;
import bq_standard.core.BQ_Standard;
import bq_standard.core.proxies.CommonProxy;
import bq_standard.handlers.LootSaveLoad;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Path;

/**
 * Loads and saves the quest book with the world, and passes what happens in the game on to the rules. The mod of each
 * loader calls this from the loader's own events.
 */
public final class QuestServer
{
    public static final String CHANNEL = "betterquesting:main";
    /** The largest message a client may send. Larger ones are ignored. */
    public static final int MAX_FRAME = PacketAssembly.BUFFER_SIZE + 1024;

    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("betterquesting");

    /** How the loader reaches the client side of the mod. */
    public interface Transport
    {
        /** Whether this player's client has the channel. */
        boolean canSend(ServerPlayer player);

        void send(ServerPlayer player, byte[] frame);
    }

    private static Transport transport;

    public static void init(Transport transport)
    {
        QuestServer.transport = transport;

        Logger.Sink sink = (level, message, error) -> {
            if(level == Level.ERROR) LOG.error(message, error);
            else if(level == Level.WARN) LOG.warn(message, error);
            else LOG.info(message, error);
        };
        BetterQuesting.logger.setSink(sink);
        BQ_Standard.logger.setSink(sink);

        new CommonProxy().registerExpansion();
        PacketTypeRegistry.INSTANCE.init();
        PacketSender.INSTANCE.setTransport((player, frame) -> {
            ServerPlayer target = ((LivePlayer)player).player;
            if(canSend(target)) transport.send(target, frame);
        });
    }

    static boolean canSend(ServerPlayer player)
    {
        return player.connection != null && transport.canSend(player);
    }

    /** An exception from here stops the server, so that nothing runs with half a quest book. */
    public static void load(net.minecraft.server.MinecraftServer server, Path configDir)
    {
        Path config = configDir.resolve("betterquesting");
        BQ_Settings.defaultDir = config + File.separator;
        ItemResolver.setInstance(LiveItemResolver.load(config.resolve("item_mappings.json")));
        File world = server.getWorldPath(LevelResource.ROOT).toFile();
        SaveLoadHandler.INSTANCE.loadDatabases(world);
        LootSaveLoad.INSTANCE.LoadLoot(world);
        MinecraftServer.setInstance(new ServerBridge(server));
    }

    public static void save()
    {
        if(!SaveLoadHandler.INSTANCE.isLoaded()) return;
        SaveLoadHandler.INSTANCE.saveDatabases();
        LootSaveLoad.INSTANCE.SaveLoot();
    }

    public static void unload()
    {
        SaveLoadHandler.INSTANCE.unloadDatabases();
        LootSaveLoad.INSTANCE.UnloadLoot();
        MinecraftServer.setInstance(null);
    }

    public static void tick()
    {
        ServerBridge bridge = ServerBridge.get();
        if(bridge != null) bridge.tick();
    }

    /** A message from a client. Runs on the server thread. */
    public static void receive(ServerPlayer player, byte[] frame)
    {
        ServerBridge bridge = ServerBridge.get();
        if(bridge != null && frame.length <= MAX_FRAME && !player.hasDisconnected()) PacketTypeRegistry.INSTANCE.receive(bridge.wrap(player), frame);
    }

    public static void joined(ServerPlayer player)
    {
        ServerBridge bridge = ServerBridge.get();
        if(bridge != null) EventHandler.INSTANCE.onPlayerJoin(bridge.wrap(player));
    }

    public static void left(ServerPlayer player)
    {
        ServerBridge bridge = ServerBridge.get();
        if(bridge != null) bridge.forget(player.getUUID());
    }

    /** @param alive true for a player who comes back from the End */
    public static void respawned(ServerPlayer player, boolean alive)
    {
        ServerBridge bridge = ServerBridge.get();
        if(bridge == null) return;
        LivePlayer wrapper = bridge.wrap(player);
        if(!alive) EventHandler.INSTANCE.onPlayerRespawn(wrapper);
    }

    public static void died(LivingEntity entity, DamageSource source)
    {
        ServerBridge bridge = ServerBridge.get();
        if(bridge == null) return;
        if(entity instanceof ServerPlayer dead) EventHandler.INSTANCE.onPlayerDeath(bridge.wrap(dead));
        if(source.getEntity() instanceof ServerPlayer killer && killer != entity)
        {
            tasks().onEntityKilled(bridge.wrap(killer), new LiveEntity(entity), source.getMsgId());
        }
    }

    public static void brokeBlock(Player player, BlockState state, BlockEntity blockEntity)
    {
        ServerBridge bridge = ServerBridge.get();
        if(bridge != null && player instanceof ServerPlayer p) tasks().onBlockBreak(bridge.wrap(p), new LiveBlock(state, blockEntity));
    }

    /** @return whether the item was one of the mod's own, so that nothing else may use it */
    public static boolean usedItem(Player player, InteractionHand hand)
    {
        LivePlayer wrapper = acting(player);
        if(wrapper == null) return false;
        tasks().onAirInteract(wrapper, hand(hand), false);
        if(!QuestItemUse.isQuestItem(player.getItemInHand(hand))) return false;
        QuestItemUse.use(wrapper.player, hand);
        return true;
    }

    public static void touchedBlock(Player player, InteractionHand hand, BlockPos pos, boolean hit)
    {
        LivePlayer wrapper = acting(player);
        if(wrapper != null) tasks().onBlockInteract(wrapper, hand(hand), wrapper.getHeldItem(hand(hand)), LiveBlock.at(player.level(), pos), hit);
    }

    public static void touchedEntity(Player player, InteractionHand hand, Entity entity, boolean hit)
    {
        LivePlayer wrapper = acting(player);
        if(wrapper != null) tasks().onEntityInteract(wrapper, hand(hand), wrapper.getHeldItem(hand(hand)), new LiveEntity(entity), hit);
    }

    /** A donkey would take a loot chest as its saddle bag. */
    public static boolean refusesItem(Player player, InteractionHand hand, Entity entity)
    {
        return player instanceof ServerPlayer && entity instanceof AbstractChestedHorse horse && !horse.hasChest()
                && QuestItemUse.isQuestItem(player.getItemInHand(hand));
    }

    private static LivePlayer acting(Player player)
    {
        ServerBridge bridge = ServerBridge.get();
        return bridge != null && player instanceof ServerPlayer p && !p.isSpectator() ? bridge.wrap(p) : null;
    }

    private static bq_standard.handlers.EventHandler tasks()
    {
        return bq_standard.handlers.EventHandler.INSTANCE;
    }

    private static EnumHand hand(InteractionHand hand)
    {
        return hand == InteractionHand.MAIN_HAND ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
    }

    private QuestServer() {}
}
