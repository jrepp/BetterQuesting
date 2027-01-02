package betterquesting.fabric;

import betterquesting.server.BQCommands;
import betterquesting.server.QuestServer;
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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;

/** Connects the quest server to Fabric. */
public class BetterQuestingMod implements ModInitializer
{
    private static final ResourceLocation CHANNEL = new ResourceLocation(QuestServer.CHANNEL);

    @Override
    public void onInitialize()
    {
        QuestServer.init(new QuestServer.Transport()
        {
            // A client without the mod never asks for the channel
            @Override
            public boolean canSend(ServerPlayer player) { return ServerPlayNetworking.canSend(player, CHANNEL); }

            @Override
            public void send(ServerPlayer player, byte[] frame)
            {
                ServerPlayNetworking.send(player, CHANNEL, PacketByteBufs.create().writeBytes(frame));
            }
        });

        ServerLifecycleEvents.SERVER_STARTING.register((server) -> QuestServer.load(server, FabricLoader.getInstance().getConfigDir()));
        ServerLifecycleEvents.AFTER_SAVE.register((server, flush, force) -> QuestServer.save());
        ServerLifecycleEvents.SERVER_STOPPING.register((server) -> QuestServer.save());
        ServerLifecycleEvents.SERVER_STOPPED.register((server) -> QuestServer.unload());
        ServerTickEvents.END_SERVER_TICK.register((server) -> QuestServer.tick());
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> BQCommands.register(dispatcher));

        registerNetwork();
        registerGameEvents();
    }

    private static void registerNetwork()
    {
        ServerPlayNetworking.registerGlobalReceiver(CHANNEL, (server, player, handler, buf, response) -> {
            int size = buf.readableBytes();
            if(size > QuestServer.MAX_FRAME) return;
            byte[] frame = new byte[size];
            buf.readBytes(frame);
            server.execute(() -> QuestServer.receive(player, frame));
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> QuestServer.joined(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> QuestServer.left(handler.player));
    }

    private static void registerGameEvents()
    {
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> QuestServer.respawned(newPlayer, alive));
        ServerLivingEntityEvents.AFTER_DEATH.register(QuestServer::died);
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> QuestServer.brokeBlock(player, state, blockEntity));

        UseItemCallback.EVENT.register((player, world, hand) -> QuestServer.usedItem(player, hand)
                ? InteractionResultHolder.consume(player.getItemInHand(hand))
                : InteractionResultHolder.pass(player.getItemInHand(hand)));

        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            QuestServer.touchedBlock(player, hand, hit.getBlockPos(), false);
            return InteractionResult.PASS;
        });

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            QuestServer.touchedBlock(player, hand, pos, true);
            return InteractionResult.PASS;
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if(QuestServer.refusesItem(player, hand, entity)) return InteractionResult.FAIL;
            // The callback can run twice for one click, once with the position on the entity and once without
            if(hit == null) QuestServer.touchedEntity(player, hand, entity, false);
            return InteractionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            QuestServer.touchedEntity(player, hand, entity, true);
            return InteractionResult.PASS;
        });
    }
}
