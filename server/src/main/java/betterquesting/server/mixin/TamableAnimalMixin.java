package betterquesting.server.mixin;

import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import betterquesting.server.Hooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TamableAnimal.class)
abstract class TamableAnimalMixin
{
    @Inject(method = "tame", at = @At("TAIL"))
    private void betterquesting$tamed(Player player, CallbackInfo info)
    {
        Hooks.tamed(player, (TamableAnimal)(Object)this);
    }
}
