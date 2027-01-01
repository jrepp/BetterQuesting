package betterquesting.fabric;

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
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Path;

/** Loads and saves the quest book with the world, and passes what happens in the game on to the rules. */
public class BetterQuestingMod implements ModInitializer
{
    public static final ResourceLocation CHANNEL = new ResourceLocation("betterquesting", "main");

    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("betterquesting");

    @Override
    public void onInitialize()
    {
        Logger.Sink sink = (level, message, error) -> {
            if(level == Level.ERROR) LOG.error(message, error);
            else if(level == Level.WARN) LOG.warn(message, error);
            else LOG.info(message, error);
        };
        BetterQuesting.logger.setSink(sink);
        BQ_Standard.logger.setSink(sink);

        new CommonProxy().registerExpansion();
        PacketTypeRegistry.INSTANCE.init();

        registerLifecycle();
        registerGameEvents();
        registerNetwork();
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> BQCommands.register(dispatcher));
    }

    private static void registerLifecycle()
    {
        ServerLifecycleEvents.SERVER_STARTING.register(BetterQuestingMod::load);
        ServerLifecycleEvents.AFTER_SAVE.register((server, flush, force) -> save());
        ServerLifecycleEvents.SERVER_STOPPING.register((server) -> save());
        ServerLifecycleEvents.SERVER_STOPPED.register((server) -> {
            SaveLoadHandler.INSTANCE.unloadDatabases();
            LootSaveLoad.INSTANCE.UnloadLoot();
            MinecraftServer.setInstance(null);
        });
        ServerTickEvents.END_SERVER_TICK.register((server) -> {
            ServerBridge bridge = ServerBridge.get();
            if(bridge != null) bridge.tick();
        });
    }

    /** An exception from here stops the server, so that nothing runs with half a quest book. */
    private static void load(net.minecraft.server.MinecraftServer server)
    {
        Path config = FabricLoader.getInstance().getConfigDir().resolve("betterquesting");
        BQ_Settings.defaultDir = config + File.separator;
        ItemResolver.setInstance(FabricItemResolver.load(config.resolve("item_mappings.json")));
        File world = server.getWorldPath(LevelResource.ROOT).toFile();
        SaveLoadHandler.INSTANCE.loadDatabases(world);
        LootSaveLoad.INSTANCE.LoadLoot(world);
        MinecraftServer.setInstance(new ServerBridge(server));
    }

    private static void save()
    {
        if(!SaveLoadHandler.INSTANCE.isLoaded()) return;
        SaveLoadHandler.INSTANCE.saveDatabases();
        LootSaveLoad.INSTANCE.SaveLoot();
    }

    private static void registerNetwork()
    {
        PacketSender.INSTANCE.setTransport((player, frame) -> {
            ServerPlayer target = ((FabricPlayer)player).player;
            // A client without the mod never asks for the channel
            if(target.connection != null && ServerPlayNetworking.canSend(target, CHANNEL))
            {
                ServerPlayNetworking.send(target, CHANNEL, PacketByteBufs.create().writeBytes(frame));
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(CHANNEL, (server, player, handler, buf, response) -> {
            int size = buf.readableBytes();
            if(size > PacketAssembly.BUFFER_SIZE + 1024) return;
            byte[] frame = new byte[size];
            buf.readBytes(frame);
            server.execute(() -> {
                ServerBridge bridge = ServerBridge.get();
                if(bridge != null && !player.hasDisconnected()) PacketTypeRegistry.INSTANCE.receive(bridge.wrap(player), frame);
            });
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerBridge bridge = ServerBridge.get();
            if(bridge != null) EventHandler.INSTANCE.onPlayerJoin(bridge.wrap(handler.player));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerBridge bridge = ServerBridge.get();
            if(bridge != null) bridge.forget(handler.player.getUUID());
        });
    }

    private static EnumHand hand(InteractionHand hand)
    {
        return hand == InteractionHand.MAIN_HAND ? EnumHand.MAIN_HAND : EnumHand.OFF_HAND;
    }

    private static void registerGameEvents()
    {
        bq_standard.handlers.EventHandler tasks = bq_standard.handlers.EventHandler.INSTANCE;

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            ServerBridge bridge = ServerBridge.get();
            if(bridge == null) return;
            FabricPlayer player = bridge.wrap(newPlayer);
            if(!alive) EventHandler.INSTANCE.onPlayerRespawn(player); // Alive means coming back from the End
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            ServerBridge bridge = ServerBridge.get();
            if(bridge == null) return;
            if(entity instanceof ServerPlayer dead) EventHandler.INSTANCE.onPlayerDeath(bridge.wrap(dead));
            if(source.getEntity() instanceof ServerPlayer killer && killer != entity)
            {
                tasks.onEntityKilled(bridge.wrap(killer), new FabricEntity(entity), source.getMsgId());
            }
        });

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            ServerBridge bridge = ServerBridge.get();
            if(bridge != null && player instanceof ServerPlayer p) tasks.onBlockBreak(bridge.wrap(p), new FabricBlockState(state, blockEntity));
        });

        UseItemCallback.EVENT.register((player, world, hand) -> {
            ServerBridge bridge = ServerBridge.get();
            if(bridge != null && player instanceof ServerPlayer p && !p.isSpectator())
            {
                FabricPlayer wrapper = bridge.wrap(p);
                tasks.onAirInteract(wrapper, hand(hand), false);

                if(QuestItemUse.isQuestItem(p.getItemInHand(hand)))
                {
                    QuestItemUse.use(p, hand);
                    return InteractionResultHolder.consume(p.getItemInHand(hand));
                }
            }
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        });

        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            ServerBridge bridge = ServerBridge.get();
            if(bridge != null && player instanceof ServerPlayer p && !p.isSpectator())
            {
                FabricPlayer wrapper = bridge.wrap(p);
                tasks.onBlockInteract(wrapper, hand(hand), wrapper.getHeldItem(hand(hand)), FabricBlockState.at(world, hit.getBlockPos()), false);
            }
            return InteractionResult.PASS;
        });

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            ServerBridge bridge = ServerBridge.get();
            if(bridge != null && player instanceof ServerPlayer p && !p.isSpectator())
            {
                FabricPlayer wrapper = bridge.wrap(p);
                tasks.onBlockInteract(wrapper, hand(hand), wrapper.getHeldItem(hand(hand)), FabricBlockState.at(world, pos), true);
            }
            return InteractionResult.PASS;
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            // A donkey would take a loot chest as its saddle bag
            if(player instanceof ServerPlayer && entity instanceof AbstractChestedHorse horse && !horse.hasChest()
                    && QuestItemUse.isQuestItem(player.getItemInHand(hand)))
            {
                return InteractionResult.FAIL;
            }

            ServerBridge bridge = ServerBridge.get();
            // The callback can run twice for one click, once with the position on the entity and once without
            if(bridge != null && hit == null && player instanceof ServerPlayer p && !p.isSpectator())
            {
                FabricPlayer wrapper = bridge.wrap(p);
                tasks.onEntityInteract(wrapper, hand(hand), wrapper.getHeldItem(hand(hand)), new FabricEntity(entity), false);
            }
            return InteractionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            ServerBridge bridge = ServerBridge.get();
            if(bridge != null && player instanceof ServerPlayer p && !p.isSpectator())
            {
                FabricPlayer wrapper = bridge.wrap(p);
                tasks.onEntityInteract(wrapper, hand(hand), wrapper.getHeldItem(hand(hand)), new FabricEntity(entity), true);
            }
            return InteractionResult.PASS;
        });
    }
}
