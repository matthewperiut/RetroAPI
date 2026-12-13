package com.periut.retronetwork.light.server;

/** A server chunk's light sections changed since the last send: bits 0-7 sky, 8-15 block, one per 16 y. */
public interface LightDirty {

	/** The bits set since the last call, cleared. */
	int retronetwork$takeLightDirty();
}
