package betterquesting.gametest;

import betterquesting.server.Version;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/** What the tests need and Minecraft 1.20.4 or Fabric has in its own form. */
interface TestVersion extends FabricGameTest
{
    static void enchant(GameTestHelper test, ItemStack stack, String enchantment, int level)
    {
        stack.enchant(BuiltInRegistries.ENCHANTMENT.get(Version.id(enchantment)), level);
    }

    static void mark(ItemStack stack, String domain, CompoundTag mark) { stack.addTagElement(domain, mark); }

    static void attack(ServerPlayer player, Entity entity)
    {
        AttackEntityCallback.EVENT.invoker().interact(player, player.serverLevel(), InteractionHand.MAIN_HAND, entity, null);
    }

    static InteractionResult interact(ServerPlayer player, Entity entity)
    {
        return UseEntityCallback.EVENT.invoker().interact(player, player.serverLevel(), InteractionHand.MAIN_HAND, entity, null);
    }
}
