package betterquesting.fabric;

import betterquesting.compat.Entity;
import betterquesting.compat.nbt.NBTTagCompound;
import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.entity.EntityType;

import java.util.Locale;

public class FabricEntity implements Entity
{
    private final net.minecraft.world.entity.Entity entity;

    public FabricEntity(net.minecraft.world.entity.Entity entity)
    {
        this.entity = entity;
    }

    @Override
    public boolean isType(String savedId, boolean subtypes)
    {
        ResourceLocation saved = ResourceLocation.tryParse(savedId.toLowerCase(Locale.ROOT));
        if(saved == null) return false;

        // Entities renamed since 1.12 go by their new name
        String name = DataFixers.getDataFixer().update(References.ENTITY_NAME, new Dynamic<Tag>(NbtOps.INSTANCE, StringTag.valueOf(saved.toString())),
                FabricItemResolver.SAVED_VERSION, SharedConstants.getCurrentVersion().getDataVersion().getVersion()).getValue().getAsString();
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation(name)).orElse(null);

        if(type == null) return false;
        if(entity.getType() == type) return true;
        if(!subtypes) return false;

        // Only an instance shows which class a type is of. It is not added to the world
        var sample = type.create(entity.level());
        return sample != null && sample.getClass().isInstance(entity);
    }

    @Override
    public NBTTagCompound writeToNBT()
    {
        return Nbt.toCompat(entity.saveWithoutId(new CompoundTag()));
    }
}
