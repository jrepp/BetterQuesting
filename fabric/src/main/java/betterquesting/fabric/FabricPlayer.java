package betterquesting.fabric;

import betterquesting.compat.Entity;
import betterquesting.compat.EntityPlayer;
import betterquesting.compat.InventoryPlayer;
import betterquesting.compat.log.Level;
import betterquesting.compat.mc.EnumHand;
import betterquesting.compat.mc.ItemStack;
import betterquesting.core.BetterQuesting;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.*;

/** A server player as the rules see it. */
public class FabricPlayer extends EntityPlayer
{
    ServerPlayer player;
    net.minecraft.world.item.ItemStack[] lastInventory;

    private final InventoryPlayer inventory = new InventoryPlayer()
    {
        @Override
        public int getSizeInventory() { return player.getInventory().getContainerSize(); }

        @Override
        public ItemStack getStackInSlot(int slot) { return Stacks.toCompat(player.getInventory().getItem(slot)); }

        @Override
        public ItemStack decrStackSize(int slot, int count)
        {
            return Stacks.toCompat(player.getInventory().removeItem(slot, count));
        }

        @Override
        public void setInventorySlotContents(int slot, ItemStack stack)
        {
            player.getInventory().setItem(slot, Stacks.toMinecraft(stack));
        }

        @Override
        public void addItemStackToInventory(ItemStack stack)
        {
            net.minecraft.world.item.ItemStack live = Stacks.toMinecraft(stack);
            player.getInventory().add(live);
            stack.setCount(live.getCount());
        }
    };

    FabricPlayer(ServerPlayer player)
    {
        this.player = player;
    }

    public ServerPlayer getPlayer() { return player; }

    @Override
    public UUID getUniqueID() { return player.getUUID(); }

    @Override
    public String getName() { return player.getGameProfile().getName(); }

    @Override
    public boolean isOp() { return player.hasPermissions(2); }

    @Override
    public boolean isFake() { return player instanceof FakePlayer; }

    @Override
    public boolean hasQuestClient()
    {
        return player.connection != null && ServerPlayNetworking.canSend(player, BetterQuestingMod.CHANNEL);
    }

    @Override
    public void playSound(String sound)
    {
        var event = SoundEvent.createVariableRangeEvent(new ResourceLocation(sound));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), event, SoundSource.PLAYERS, 1F, 1F);
    }

    @Override
    public List<ItemStack> rollLootTable(String table)
    {
        ResourceLocation id = ResourceLocation.tryParse(table);
        if(id == null) return List.of();

        var params = new LootParams.Builder(player.serverLevel())
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .withParameter(LootContextParams.ORIGIN, player.position())
                .withLuck(player.getLuck())
                .create(LootContextParamSets.CHEST);

        return player.server.getLootData().getLootTable(id).getRandomItems(params).stream()
                .filter((stack) -> !stack.isEmpty())
                .map(Stacks::toCompat)
                .toList();
    }

    @Override
    public boolean isEntityAlive() { return player.isAlive(); }

    @Override
    public InventoryPlayer getInventory() { return inventory; }

    @Override
    public ItemStack getHeldItem(EnumHand hand)
    {
        return Stacks.toCompat(player.getItemInHand(hand == EnumHand.MAIN_HAND ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND));
    }

    @Override
    public void dropItem(ItemStack stack) { player.drop(Stacks.toMinecraft(stack), false); }

    @Override
    public int getExperienceLevel() { return player.experienceLevel; }

    @Override
    public float getExperience() { return player.experienceProgress; }

    @Override
    public void setExperience(int total, int level, float progress)
    {
        player.setExperienceLevels(level); // Also makes the client take up the new values
        player.experienceProgress = progress;
        player.totalExperience = total;
    }

    @Override
    public double getPosX() { return player.getX(); }

    @Override
    public double getPosY() { return player.getY(); }

    @Override
    public double getPosZ() { return player.getZ(); }

    @Override
    public double getEyeHeight() { return player.getEyeHeight(); }

    @Override
    public int getDimension()
    {
        var dimension = player.level().dimension();
        if(dimension == net.minecraft.world.level.Level.OVERWORLD) return 0;
        if(dimension == net.minecraft.world.level.Level.NETHER) return -1;
        if(dimension == net.minecraft.world.level.Level.END) return 1;
        return Integer.MIN_VALUE;
    }

    @Override
    public boolean isInBiome(String biome)
    {
        ResourceLocation id = ResourceLocation.tryParse(biome);
        return id != null && player.serverLevel().getBiome(player.blockPosition()).unwrapKey().map((key) -> key.location().equals(id)).orElse(false);
    }

    @Override
    public boolean isInsideStructure(String name)
    {
        String id = switch(name)
        {
            case "Fortress" -> "minecraft:fortress";
            case "Monument" -> "minecraft:monument";
            case "Stronghold" -> "minecraft:stronghold";
            case "Mansion" -> "minecraft:mansion";
            case "EndCity" -> "minecraft:end_city";
            case "Village" -> "#minecraft:village";
            case "Mineshaft" -> "#minecraft:mineshaft";
            default -> name.toLowerCase(Locale.ROOT);
        };
        boolean isTag = id.startsWith("#");
        ResourceLocation location = ResourceLocation.tryParse(isTag ? id.substring(1) : id);
        if(location == null) return false;

        ServerLevel level = player.serverLevel();
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);

        if(isTag)
        {
            return level.structureManager().getStructureWithPieceAt(player.blockPosition(), TagKey.create(Registries.STRUCTURE, location)).isValid();
        }

        var structure = structures.get(location);
        return structure != null && level.structureManager().getStructureWithPieceAt(player.blockPosition(), structure).isValid();
    }

    @Override
    public boolean canSee(double x, double y, double z)
    {
        Vec3 eyes = player.getEyePosition();
        var hit = player.level().clip(new ClipContext(eyes, new Vec3(x, y, z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() != HitResult.Type.BLOCK;
    }

    @Override
    public List<Entity> getNearbyEntities(double range)
    {
        List<Entity> list = new ArrayList<>();
        player.level().getEntities(player, player.getBoundingBox().inflate(range)).forEach((e) -> list.add(new FabricEntity(e)));
        return list;
    }

    // The original ran reward commands as the player with operator rights, or as the server standing where the player is
    private CommandSourceStack source(boolean viaPlayer)
    {
        if(viaPlayer) return player.createCommandSourceStack().withPermission(4).withSuppressedOutput();

        return player.server.createCommandSourceStack().withLevel(player.serverLevel()).withPosition(player.position()).withSuppressedOutput();
    }

    @Override
    public boolean canRunCommands(String[] lines, boolean viaPlayer)
    {
        var dispatcher = player.server.getCommands().getDispatcher();

        for(String line : lines)
        {
            var parsed = dispatcher.parse(line, source(viaPlayer));
            if(parsed.getReader().canRead() || Commands.getParseException(parsed) != null || parsed.getContext().getCommand() == null) return false;
        }

        return true;
    }

    @Override
    public void runCommands(String[] lines, boolean viaPlayer)
    {
        for(String line : lines) player.server.getCommands().performPrefixedCommand(source(viaPlayer), line);
    }

    @Override
    public void sendMessage(String key, Object... args)
    {
        player.sendSystemMessage(Messages.of(key, args));
    }

    @Override
    public void setSpectator() { player.setGameMode(GameType.SPECTATOR); }

    @Override
    public void unlockRecipes(String[] recipes)
    {
        var manager = player.server.getRecipeManager();

        for(String name : recipes)
        {
            ResourceLocation id = ResourceLocation.tryParse(name.trim());
            if(id != null) manager.byKey(id).ifPresent((recipe) -> player.awardRecipes(List.of(recipe)));
        }
    }

    private Objective objective(String name, String type, String displayName)
    {
        var board = player.server.getScoreboard();
        Objective objective = board.getObjective(name);

        if(objective == null)
        {
            var criteria = ObjectiveCriteria.byName(type);

            if(criteria.isEmpty())
            {
                BetterQuesting.logger.log(Level.ERROR, "Unable to create score '" + name + "': unknown criteria " + type);
                return null;
            }

            objective = board.addObjective(name, criteria.get(), Component.literal(displayName), criteria.get().getDefaultRenderType(), false, null);
        }

        return objective;
    }

    @Override
    public Integer getScore(String name, String type, String displayName)
    {
        Objective objective = objective(name, type, displayName);
        return objective == null ? null : player.server.getScoreboard().getOrCreatePlayerScore(player, objective).get();
    }

    @Override
    public void changeScore(String name, String type, int value, boolean relative)
    {
        Objective objective = objective(name, type, name);
        if(objective == null || objective.getCriteria().isReadOnly()) return;

        var score = player.server.getScoreboard().getOrCreatePlayerScore(player, objective);
        score.set(relative ? score.get() + value : value);
    }

    @Override
    public boolean hasAdvancement(String advancement)
    {
        ResourceLocation id = ResourceLocation.tryParse(advancement);
        var holder = id == null ? null : player.server.getAdvancements().get(id);
        return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
    }
}
