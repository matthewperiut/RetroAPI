package paulevs.bhcreative.interfaces;

/**
 * BHCreative's per-world creative flag. Provided by RetroAPI for linkage only: RetroAPI's game mode is
 * per player, so this is not injected into any world class.
 */
public interface CreativeLevel {
	default boolean creative_isCreative() {
		return false;
	}

	default void creative_setCreative(boolean creative) {
	}
}
