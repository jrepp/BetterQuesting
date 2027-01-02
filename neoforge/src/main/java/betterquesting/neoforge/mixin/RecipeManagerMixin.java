package betterquesting.neoforge.mixin;

import betterquesting.server.QuestItemUse;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Optional;

/** No recipe takes a quest item for the item it is made of: not in a crafting grid, a furnace or a smithing table. */
@Mixin(RecipeManager.class)
abstract class RecipeManagerMixin
{
    /** The other two forms of getRecipeFor end here. */
    @Inject(method = "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/crafting/RecipeHolder;)Ljava/util/Optional;", at = @At("HEAD"), cancellable = true)
    private <I extends RecipeInput, T extends Recipe<I>> void betterquesting$recipe(RecipeType<T> type, I input, Level level, RecipeHolder<T> last, CallbackInfoReturnable<Optional<RecipeHolder<T>>> info)
    {
        if(betterquesting$holdsQuestItem(input)) info.setReturnValue(Optional.empty());
    }

    @Inject(method = "getRecipesFor", at = @At("HEAD"), cancellable = true)
    private <I extends RecipeInput, T extends Recipe<I>> void betterquesting$recipes(RecipeType<T> type, I input, Level level, CallbackInfoReturnable<List<RecipeHolder<T>>> info)
    {
        if(betterquesting$holdsQuestItem(input)) info.setReturnValue(List.of());
    }

    private static boolean betterquesting$holdsQuestItem(RecipeInput input)
    {
        for(int i = 0; i < input.size(); i++)
        {
            if(QuestItemUse.isQuestItem(input.getItem(i))) return true;
        }
        return false;
    }
}
