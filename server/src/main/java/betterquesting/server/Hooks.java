package betterquesting.server;

import bq_standard.handlers.EventHandler;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What the mixins call, for the events Fabric does not have. */
public final class Hooks
{
    private static LivePlayer wrap(Player player)
    {
        ServerBridge bridge = ServerBridge.get();
        return bridge != null && player instanceof ServerPlayer p ? bridge.wrap(p) : null;
    }

    public static void crafted(Player player, ItemStack stack)
    {
        LivePlayer p = wrap(player);
        if(p != null) EventHandler.INSTANCE.onItemCrafted(p, Stacks.toCompat(stack));
    }

    public static void smelted(Player player, ItemStack stack)
    {
        LivePlayer p = wrap(player);
        if(p != null) EventHandler.INSTANCE.onItemSmelted(p, Stacks.toCompat(stack));
    }

    public static void anvil(Player player, ItemStack stack)
    {
        LivePlayer p = wrap(player);
        if(p != null) EventHandler.INSTANCE.onItemAnvil(p, Stacks.toCompat(stack));
    }

    public static void tamed(Player player, Entity entity)
    {
        LivePlayer p = wrap(player);
        if(p != null) EventHandler.INSTANCE.onEntityTamed(p, new LiveEntity(entity));
    }

    public static void advancement(ServerPlayer player, AdvancementHolder advancement)
    {
        LivePlayer p = wrap(player);

        if(p != null && player.getAdvancements().getOrStartProgress(advancement).isDone())
        {
            EventHandler.INSTANCE.onAdvancement(p, advancement.id().toString());
        }
    }
}
