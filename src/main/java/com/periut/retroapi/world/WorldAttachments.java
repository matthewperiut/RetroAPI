package com.periut.retroapi.world;

import java.util.Map;

/** Implemented on {@code World} by mixin; use {@link RetroWorlds#attached}. */
public interface WorldAttachments {
	Map<Object, Object> retroapi$attached();
}
