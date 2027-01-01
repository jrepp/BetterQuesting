package betterquesting.fabric;

import betterquesting.compat.BlockState;
import betterquesting.compat.ItemResolver;
import betterquesting.compat.mc.Item;
import betterquesting.compat.mc.ItemStack;
import betterquesting.compat.mc.OreDictionary;
import betterquesting.compat.nbt.NBTTagCompound;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

public class FabricBlockState implements BlockState
{
    private final net.minecraft.world.level.block.state.BlockState state;
    private final BlockEntity entity;

    public FabricBlockState(net.minecraft.world.level.block.state.BlockState state, BlockEntity entity)
    {
        this.state = state;
        this.entity = entity;
    }

    static FabricBlockState at(Level level, BlockPos pos)
    {
        return new FabricBlockState(level.getBlockState(pos), level.getBlockEntity(pos));
    }

    @Override
    public boolean isAir() { return state.isAir(); }

    // A 1.12 block is found through the item of the same id and metadata
    @Override
    public boolean matches(String savedId, int meta)
    {
        ItemStack saved = new ItemStack(new Item(savedId), 1, meta < 0 ? OreDictionary.WILDCARD_VALUE : meta);

        for(ItemStack live : ItemResolver.getInstance().resolve(saved))
        {
            Block block = Block.byItem(Stacks.item(live.getItem().getRegistryName()));
            if(!block.defaultBlockState().isAir() && state.is(block)) return true;
        }

        return false;
    }

    @Override
    public boolean matchesOre(String oreDict)
    {
        return ItemResolver.getInstance() instanceof FabricItemResolver resolver
                && resolver.oreTags(oreDict).stream().anyMatch((tag) -> state.is(TagKey.create(Registries.BLOCK, tag)));
    }

    @Override
    public NBTTagCompound getTileData()
    {
        return entity == null ? null : Nbt.toCompat(entity.saveWithFullMetadata());
    }
}
