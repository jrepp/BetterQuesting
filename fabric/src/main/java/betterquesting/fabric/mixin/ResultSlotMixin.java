package betterquesting.fabric.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import betterquesting.fabric.Hooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ResultSlot.class)
abstract class ResultSlotMixin
{
    @Shadow private int removeCount;
    @Shadow private Player player;

    @Inject(method = "checkTakeAchievements", at = @At("HEAD"))
    private void betterquesting$crafted(ItemStack stack, CallbackInfo info)
    {
        if(removeCount > 0) Hooks.crafted(player, stack.copyWithCount(removeCount));
    }
}
