package betterquesting.neoforge.mixin;

import betterquesting.server.QuestItemUse;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A dispenser throws a quest item out as it is. It would put a chest on a donkey. */
@Mixin(DispenserBlock.class)
abstract class DispenserBlockMixin
{
    @Inject(method = "getDispenseMethod", at = @At("HEAD"), cancellable = true)
    private void betterquesting$dispense(Level level, ItemStack stack, CallbackInfoReturnable<DispenseItemBehavior> info)
    {
        if(QuestItemUse.isQuestItem(stack)) info.setReturnValue(new DefaultDispenseItemBehavior());
    }
}
