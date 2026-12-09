package com.periut.retroapi.facepart;

/**
 * Implemented by a block entity that lets another mod's face parts sit on its six faces: covers on a pipe,
 * say, without the pipe mod knowing the covers mod. The host owns one {@link FaceParts} (storage, save, sync);
 * what a part is, looks like and drops is up to its {@link FacePartType}, found by id.
 *
 * <p>What a host does, all of it small:
 * <ul>
 *   <li>keep a {@code FaceParts}, call {@link FaceParts#writeNbt}/{@link FaceParts#readNbt} from its own NBT
 *       (and its client sync NBT);</li>
 *   <li>treat a face where {@link FaceParts#blocks(int)} is true as closed (no pipe connection there);</li>
 *   <li>in its block: add {@link RetroFaceParts#raycast}, {@link RetroFaceParts#addCollisionBoxes},
 *       {@link RetroFaceParts#outline}, {@link RetroFaceParts#use}, {@link RetroFaceParts#isPartItem},
 *       {@link RetroFaceParts#partHardness} and {@link RetroFaceParts#dropAll} to the matching overrides;</li>
 *   <li>in its chunk renderer: {@code RetroFacePartRenderers.render(ctx)} after drawing itself.</li>
 * </ul>
 *
 * <p>Face slots are the beta side indices 0-5 (down, up, north, south, west, east). A part is meant to stay
 * within the outer quarter of the block on its face, so it never runs into a host's own core.
 */
public interface FacePartHost {
	/** This host's parts. The same object for the host's whole life. */
	FaceParts getFaceParts();

	/**
	 * Whether a part may go on {@code side} at all; {@code hollow} parts leave the middle of the face open.
	 * Asked before a part is added (the slot being free is checked separately).
	 */
	default boolean canHoldFacePart(int side, boolean hollow) {
		return true;
	}

	/**
	 * A part was added, removed or had its data changed (on the server, or in singleplayer). Save, send to
	 * clients, re-check connections and notify neighbours. Not called on a multiplayer client: there the
	 * host's own sync brings the new parts.
	 */
	void onFacePartsChanged();
}
