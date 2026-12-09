package com.periut.retroapi.entity.spawnegg;

import com.periut.retroapi.component.RetroLayeredTexture;
import com.periut.retroapi.component.RetroTextureLayer;
import com.periut.retroapi.entity.RetroAgeable;
import com.periut.retroapi.gamemode.RetroGameMode;
import com.periut.retroapi.gamemode.RetroGameModes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityRegistry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.List;

/**
 * A spawn egg, ported from modern's {@code SpawnEggItem}.
 *
 * <p>One item per mob, as in modern: each holds the vanilla {@code EntityRegistry} string of the mob
 * it makes and asks the registry for one, so a mod's own mob needs nothing extra.
 *
 * <p>On use it is modern's {@code useOn}: place the mob in the block <em>against</em> the clicked
 * face, facing a random way, and take one off the stack unless the player is in creative. Server only.
 */
public class SpawnEggItem extends Item implements RetroLayeredTexture {

    private final String entityId;

    public SpawnEggItem(final int id, final String entityId) {
        super(id);
        this.entityId = entityId;
    }

    /** The vanilla {@code EntityRegistry} id this egg spawns, e.g. {@code "Pig"}. */
    public String getEntityId() {
        return entityId;
    }

    /** The classic two-colour look while {@link ClassicSpawnEggs#enabled} is on, else the normal sprite. */
    @Override
    public List<RetroTextureLayer> getTextureLayers(final ItemStack stack) {
        return ClassicSpawnEggs.layersFor(entityId);
    }

    /**
     * Modern's egg-on-mob: used on a grown mob of this egg's own kind that has a baby form
     * ({@link RetroAgeable}), it hatches a baby there instead. Any other mob is left alone. Server only.
     */
    @Override
    public void useOnEntity(final ItemStack stack, final LivingEntity target) {
        final World world = target.world;
        if (world == null || world.isRemote || !(target instanceof RetroAgeable parent) || parent.isBaby()
            || !entityId.equals(EntityRegistry.getId(target))) {
            return;
        }

        final LivingEntity baby = parent.createBaby(world);
        if (baby == null) {
            return;
        }
        baby.setPositionAndAnglesKeepPrevAngles(target.x, target.y, target.z, target.yaw, 0.0F);
        if (!world.spawnEntity(baby)) {
            return;
        }

        // useOnEntity is not told who used it: the user is whoever is holding this very stack.
        for (final PlayerEntity player : world.players) {
            if (player.getHand() == stack) {
                if (!RetroGameModes.is(player, RetroGameMode.CREATIVE)) {
                    stack.count--;
                }
                break;
            }
        }
    }

    @Override
    public boolean useOnBlock(final ItemStack stack, final PlayerEntity user, final World world,
                              int x, int y, int z, final int side) {
        if (world == null || world.isRemote) {
            // The client says "used" so the swing animation plays; the server does the spawning.
            return true;
        }

        // Modern: an egg used ON a spawner re-points it instead of spawning anything, which is the
        // only way to set one without commands. Spawners tells every client watching.
        if (Spawners.setMob(world, x, y, z, entityId)) {
            if (!RetroGameModes.is(user, RetroGameMode.CREATIVE)) {
                stack.count--;
            }
            return true;
        }

        // Beta's own face offsets, the ones BlockItem places against.
        switch (side) {
            case 0 -> y--;
            case 1 -> y++;
            case 2 -> z--;
            case 3 -> z++;
            case 4 -> x--;
            case 5 -> x++;
            default -> {
            }
        }

        if (!spawn(world, x + 0.5, y, z + 0.5)) {
            return false;
        }

        if (!RetroGameModes.is(user, RetroGameMode.CREATIVE)) {
            stack.count--;
        }
        return true;
    }

    /** @return whether a mob was actually made and added to the world */
    public boolean spawn(final World world, final double x, final double y, final double z) {
        final Entity entity = EntityRegistry.create(entityId, world);
        if (entity == null) {
            return false;
        }

        // The same call beta's own spawner and mob spawner block use, random facing included.
        if (entity instanceof LivingEntity living) {
            living.setPositionAndAnglesKeepPrevAngles(x, y, z, world.random.nextFloat() * 360.0F, 0.0F);
        } else {
            entity.setPositionAndAngles(x, y, z, world.random.nextFloat() * 360.0F, 0.0F);
        }
        return world.spawnEntity(entity);
    }
}
