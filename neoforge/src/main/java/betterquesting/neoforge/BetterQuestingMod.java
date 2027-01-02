package betterquesting.neoforge;

import betterquesting.server.BQCommands;
import betterquesting.server.QuestServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Connects the quest server to NeoForge. */
@Mod("betterquesting")
public class BetterQuestingMod
{
    public BetterQuestingMod(IEventBus bus)
    {
        QuestServer.init(new QuestServer.Transport()
        {
            @Override
            public boolean canSend(ServerPlayer player) { return player.connection.hasChannel(QuestPayload.TYPE); }

            @Override
            public void send(ServerPlayer player, byte[] frame) { PacketDistributor.sendToPlayer(player, new QuestPayload(frame)); }
        });

        bus.addListener(BetterQuestingMod::registerNetwork);
        NeoForge.EVENT_BUS.register(BetterQuestingMod.class);
    }

    /** Optional, so that a client without the mod can join. */
    private static void registerNetwork(RegisterPayloadHandlersEvent event)
    {
        event.registrar("1").optional().playBidirectional(QuestPayload.TYPE, QuestPayload.CODEC, (payload, context) -> {
            if(context.player() instanceof ServerPlayer player && payload.frame().length > 0) QuestServer.receive(player, payload.frame());
        });
    }

    @SubscribeEvent
    static void starting(ServerAboutToStartEvent event) { QuestServer.load(event.getServer(), FMLPaths.CONFIGDIR.get()); }

    /** The game saves one level after the other, and the overworld is one of them whatever else there is. */
    @SubscribeEvent
    static void saving(LevelEvent.Save event)
    {
        if(event.getLevel() instanceof Level level && level.dimension() == Level.OVERWORLD) QuestServer.save();
    }

    @SubscribeEvent
    static void stopping(ServerStoppingEvent event) { QuestServer.save(); }

    @SubscribeEvent
    static void stopped(ServerStoppedEvent event) { QuestServer.unload(); }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post event) { QuestServer.tick(); }

    @SubscribeEvent
    static void commands(RegisterCommandsEvent event) { BQCommands.register(event.getDispatcher()); }

    @SubscribeEvent
    static void joined(PlayerEvent.PlayerLoggedInEvent event)
    {
        if(event.getEntity() instanceof ServerPlayer player) QuestServer.joined(player);
    }

    @SubscribeEvent
    static void left(PlayerEvent.PlayerLoggedOutEvent event)
    {
        if(event.getEntity() instanceof ServerPlayer player) QuestServer.left(player);
    }

    @SubscribeEvent
    static void respawned(PlayerEvent.PlayerRespawnEvent event)
    {
        if(event.getEntity() instanceof ServerPlayer player) QuestServer.respawned(player, event.isEndConquered());
    }

    // Last, because another mod can still prevent these two
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void died(LivingDeathEvent event) { QuestServer.died(event.getEntity(), event.getSource()); }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void brokeBlock(BlockEvent.BreakEvent event)
    {
        QuestServer.brokeBlock(event.getPlayer(), event.getState(), event.getLevel().getBlockEntity(event.getPos()));
    }

    @SubscribeEvent
    static void usedItem(PlayerInteractEvent.RightClickItem event)
    {
        if(!QuestServer.usedItem(event.getEntity(), event.getHand())) return;
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
    }

    @SubscribeEvent
    static void usedBlock(PlayerInteractEvent.RightClickBlock event)
    {
        QuestServer.touchedBlock(event.getEntity(), event.getHand(), event.getPos(), false);
    }

    @SubscribeEvent
    static void hitBlock(PlayerInteractEvent.LeftClickBlock event)
    {
        if(event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) QuestServer.touchedBlock(event.getEntity(), event.getHand(), event.getPos(), true);
    }

    /** One click can arrive with the position on the entity and once more without. Only the second counts as a use. */
    @SubscribeEvent
    static void usedEntityAt(PlayerInteractEvent.EntityInteractSpecific event)
    {
        if(!QuestServer.refusesItem(event.getEntity(), event.getHand(), event.getTarget())) return;
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
    }

    @SubscribeEvent
    static void usedEntity(PlayerInteractEvent.EntityInteract event)
    {
        if(QuestServer.refusesItem(event.getEntity(), event.getHand(), event.getTarget()))
        {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
            return;
        }

        QuestServer.touchedEntity(event.getEntity(), event.getHand(), event.getTarget(), false);
    }

    @SubscribeEvent
    static void hitEntity(AttackEntityEvent event)
    {
        QuestServer.touchedEntity(event.getEntity(), InteractionHand.MAIN_HAND, event.getTarget(), true);
    }
}
