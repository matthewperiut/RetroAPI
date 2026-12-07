package com.periut.retroapi.minecart;

/**
 * Implemented by a rail {@link net.minecraft.block.Block}. Called once per tick for every
 * {@link RetroMinecart} riding on it, after the cart has moved along the rail and before the vanilla
 * powered-rail boost, which is where Forge calls {@code BlockRail.onMinecartPass}. Change the cart's
 * {@code velocityX/Z} here to boost, slow or stop it. World: {@code cart.world}.
 *
 * <p>Vanilla {@code MinecartEntity}s never reach this hook.
 */
@FunctionalInterface
public interface RailHook {
	void onCartOnRail(RetroMinecart cart, int x, int y, int z);
}
