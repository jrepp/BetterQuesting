package betterquesting.fabric.mixin;

import betterquesting.fabric.QuestItemUse;
import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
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
    @Inject(method = "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/Container;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;", at = @At("HEAD"), cancellable = true)
    private <C extends Container, T extends Recipe<C>> void betterquesting$recipe(RecipeType<T> type, C container, Level level, CallbackInfoReturnable<Optional<RecipeHolder<T>>> info)
    {
        if(betterquesting$holdsQuestItem(container)) info.setReturnValue(Optional.empty());
    }

    @Inject(method = "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/Container;Lnet/minecraft/world/level/Level;Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;", at = @At("HEAD"), cancellable = true)
    private <C extends Container, T extends Recipe<C>> void betterquesting$cachedRecipe(RecipeType<T> type, C container, Level level, ResourceLocation last, CallbackInfoReturnable<Optional<Pair<ResourceLocation, RecipeHolder<T>>>> info)
    {
        if(betterquesting$holdsQuestItem(container)) info.setReturnValue(Optional.empty());
    }

    @Inject(method = "getRecipesFor", at = @At("HEAD"), cancellable = true)
    private <C extends Container, T extends Recipe<C>> void betterquesting$recipes(RecipeType<T> type, C container, Level level, CallbackInfoReturnable<List<RecipeHolder<T>>> info)
    {
        if(betterquesting$holdsQuestItem(container)) info.setReturnValue(List.of());
    }

    private static boolean betterquesting$holdsQuestItem(Container container)
    {
        for(int i = 0; i < container.getContainerSize(); i++)
        {
            if(QuestItemUse.isQuestItem(container.getItem(i))) return true;
        }

        return false;
    }
}
