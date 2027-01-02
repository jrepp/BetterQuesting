package betterquesting.server.mixin;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import betterquesting.server.Hooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerAdvancements.class)
abstract class PlayerAdvancementsMixin
{
    @Shadow private ServerPlayer player;

    @Inject(method = "award", at = @At("RETURN"))
    private void betterquesting$advancement(AdvancementHolder advancement, String criterion, CallbackInfoReturnable<Boolean> info)
    {
        if(info.getReturnValue()) Hooks.advancement(player, advancement);
    }
}
