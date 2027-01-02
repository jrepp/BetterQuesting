package betterquesting.server.mixin;

import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import betterquesting.server.Hooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractHorse.class)
abstract class AbstractHorseMixin
{
    @Inject(method = "tameWithName", at = @At("TAIL"))
    private void betterquesting$tamed(Player player, CallbackInfoReturnable<Boolean> info)
    {
        Hooks.tamed(player, (AbstractHorse)(Object)this);
    }
}
