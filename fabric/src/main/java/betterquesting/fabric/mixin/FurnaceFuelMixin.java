package betterquesting.fabric.mixin;

import betterquesting.fabric.QuestItemUse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A chest burns, a loot chest does not. */
@Mixin(AbstractFurnaceBlockEntity.class)
abstract class FurnaceFuelMixin
{
    @Inject(method = "getBurnDuration", at = @At("HEAD"), cancellable = true)
    private void betterquesting$burnDuration(ItemStack fuel, CallbackInfoReturnable<Integer> info)
    {
        if(QuestItemUse.isQuestItem(fuel)) info.setReturnValue(0);
    }

    @Inject(method = "isFuel", at = @At("HEAD"), cancellable = true)
    private static void betterquesting$isFuel(ItemStack stack, CallbackInfoReturnable<Boolean> info)
    {
        if(QuestItemUse.isQuestItem(stack)) info.setReturnValue(false);
    }
}
