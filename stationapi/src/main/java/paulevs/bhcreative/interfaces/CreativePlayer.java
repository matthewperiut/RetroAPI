package paulevs.bhcreative.interfaces;

/**
 * BHCreative's player view, injected into {@code PlayerEntity} by RetroAPI and answered from RetroAPI's
 * game modes ({@code com.periut.retroapi.gamemode.RetroGameModes}).
 */
public interface CreativePlayer {
	default boolean creative_isCreative() {
		return false;
	}

	default void creative_setCreative(boolean creative) {
	}

	default boolean creative_isFlying() {
		return false;
	}

	default void creative_setFlying(boolean flying) {
	}
}
