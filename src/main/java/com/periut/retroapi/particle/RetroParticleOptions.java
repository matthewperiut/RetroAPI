package com.periut.retroapi.particle;

/**
 * Extra parameters handed to a particle when it is actually created, for ANY particle - vanilla names
 * ({@code "bubble"}, {@code "splash"}, {@code "smoke"}, {@code "reddust"}, ...) and RetroAPI-registered ones.
 *
 * <p>Immutable; build with the static factories and the {@code with*} copies:
 * <pre>
 * RetroParticleOptions oily = RetroParticleOptions.tint(0x1F1A12);
 * RetroParticles.spawn(world, "bubble", x, y, z, 0, 0.1, 0, oily);
 *
 * // vanilla code you cannot call with options: every particle it spawns inside the scope gets them
 * try (RetroParticleContext.Scope s = RetroParticleContext.push(oily)) {
 *     entity.baseTick();
 * }
 * </pre>
 *
 * <p><b>Tint</b> multiplies the particle's own colour (a white bubble becomes exactly the tint; a grey
 * smoke puff becomes a darker shade of it), so it composes with particles that pick their own colour.
 *
 * <p>Beta's {@code Particle} has no alpha channel and several particles recompute their size every frame,
 * so only tint is offered for now; the class is final with a private constructor so fields can be added
 * without breaking callers.
 */
public final class RetroParticleOptions {

	/** No options: particles spawn exactly as vanilla would. */
	public static final RetroParticleOptions NONE = new RetroParticleOptions(false, 1.0F, 1.0F, 1.0F);

	private final boolean hasTint;
	private final float red;
	private final float green;
	private final float blue;

	private RetroParticleOptions(boolean hasTint, float red, float green, float blue) {
		this.hasTint = hasTint;
		this.red = red;
		this.green = green;
		this.blue = blue;
	}

	/** Options with a colour multiplier given as {@code 0xRRGGBB}. */
	public static RetroParticleOptions tint(int rgb) {
		return NONE.withTint(rgb);
	}

	/** Options with a colour multiplier, each channel 0..1. */
	public static RetroParticleOptions tint(float red, float green, float blue) {
		return NONE.withTint(red, green, blue);
	}

	public RetroParticleOptions withTint(int rgb) {
		return withTint(((rgb >> 16) & 0xFF) / 255.0F, ((rgb >> 8) & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);
	}

	public RetroParticleOptions withTint(float red, float green, float blue) {
		return new RetroParticleOptions(true, red, green, blue);
	}

	/** A copy without a tint. */
	public RetroParticleOptions withoutTint() {
		return new RetroParticleOptions(false, 1.0F, 1.0F, 1.0F);
	}

	public boolean hasTint() {
		return this.hasTint;
	}

	public float red() {
		return this.red;
	}

	public float green() {
		return this.green;
	}

	public float blue() {
		return this.blue;
	}

	/** True when these options change nothing. */
	public boolean isEmpty() {
		return !this.hasTint;
	}

	/**
	 * Layers {@code inner} over these options: every property {@code inner} sets wins, everything else
	 * is kept. Used for nested {@link RetroParticleContext} scopes. Null means "nothing to layer".
	 */
	public RetroParticleOptions overlay(RetroParticleOptions inner) {
		if (inner == null || inner.isEmpty()) {
			return this;
		}
		if (this.isEmpty()) {
			return inner;
		}
		return inner.hasTint ? inner : this;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof RetroParticleOptions other)) return false;
		return this.hasTint == other.hasTint && Float.compare(this.red, other.red) == 0
			&& Float.compare(this.green, other.green) == 0 && Float.compare(this.blue, other.blue) == 0;
	}

	@Override
	public int hashCode() {
		int h = Boolean.hashCode(this.hasTint);
		h = 31 * h + Float.hashCode(this.red);
		h = 31 * h + Float.hashCode(this.green);
		return 31 * h + Float.hashCode(this.blue);
	}

	@Override
	public String toString() {
		return this.hasTint ? "RetroParticleOptions[tint=" + this.red + "," + this.green + "," + this.blue + "]"
			: "RetroParticleOptions[]";
	}
}
