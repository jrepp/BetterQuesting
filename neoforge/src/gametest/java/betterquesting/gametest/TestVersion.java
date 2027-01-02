package betterquesting.gametest;

import betterquesting.server.Version;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** What the tests need and Minecraft 1.21.1 or NeoForge has in its own form. */
interface TestVersion
{
    String EMPTY_STRUCTURE = "empty";

    static void enchant(GameTestHelper test, ItemStack stack, String enchantment, int level)
    {
        stack.enchant(test.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(ResourceKey.create(Registries.ENCHANTMENT, Version.id(enchantment))), level);
    }

    static void mark(ItemStack stack, String domain, CompoundTag mark)
    {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, (tag) -> tag.put(domain, mark));
    }

    static void attack(ServerPlayer player, Entity entity) { player.attack(entity); }

    static InteractionResult interact(ServerPlayer player, Entity entity) { return player.interactOn(entity, InteractionHand.MAIN_HAND); }
}
