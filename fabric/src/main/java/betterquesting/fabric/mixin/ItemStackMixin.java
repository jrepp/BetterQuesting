package betterquesting.fabric.mixin;

import betterquesting.fabric.QuestItemUse;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A quest item that is a block, the loot chest, is never placed. A client without the mod takes the click for placing
 * and sends nothing more, so the chest is opened here.
 */
@Mixin(ItemStack.class)
abstract class ItemStackMixin
{
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void betterquesting$useOn(UseOnContext context, CallbackInfoReturnable<InteractionResult> info)
    {
        ItemStack stack = (ItemStack)(Object)this;
        if(!(stack.getItem() instanceof BlockItem) || !QuestItemUse.isQuestItem(stack)) return;

        // In adventure mode the click falls through to a use in the air, as it does on the client
        if(!(context.getPlayer() instanceof ServerPlayer player) || !player.getAbilities().mayBuild)
        {
            info.setReturnValue(InteractionResult.PASS);
            return;
        }

        QuestItemUse.use(player, context.getHand());
        info.setReturnValue(context.getHand() == InteractionHand.MAIN_HAND ? InteractionResult.CONSUME : InteractionResult.FAIL);
    }
}
