# Particle options and liquid appearance

Beta builds particles inside a hardcoded `if/else` in `WorldRenderer.addParticle`, so there's no way to
pass anything extra to a particle. RetroAPI adds **spawn-time options** that apply to the particle object
when it's created. You can use them with any particle: vanilla names (`"bubble"`, `"splash"`, `"smoke"`,
`"reddust"`, ...) and `RetroParticleRegistry` ids alike. The options never depend on where the particle
lands.

## Options

```java
import com.periut.retroapi.particle.RetroParticleOptions;
import com.periut.retroapi.particle.RetroParticles;

RetroParticleOptions oily = RetroParticleOptions.tint(0x1F1A12);   // or tint(0.12F, 0.10F, 0.07F)
RetroParticles.spawn(world, "bubble", x, y, z, 0.0, 0.1, 0.0, oily);
RetroParticles.spawn(world, MyMod.SPARK, x, y, z, 0.0, 0.0, 0.0, oily);   // registered particle
```

- **Tint** multiplies the particle's own colour. A white bubble becomes exactly the tint, and a grey
  smoke puff becomes a darker shade of it.
- `RetroParticleOptions` is immutable. Make copies with `withTint(..)` / `withoutTint()`.
  `RetroParticleOptions.NONE` changes nothing.
- Alpha and scale aren't offered. Beta's `Particle` has no alpha, and several particles (smoke, reddust,
  flame) recompute their size every frame. The class is final with a private constructor, so properties
  can be added later.

**Sides.** Spawning follows `world.addParticle`. In singleplayer the client renders the particle. On a
dedicated server, RetroAPI's particle bridge sends it to players within 32 blocks, together with its
options. The options are written as an optional trailer on the existing particle packet.

## Scopes: options for spawn sites you can't change

```java
import com.periut.retroapi.particle.RetroParticleContext;

try (RetroParticleContext.Scope s = RetroParticleContext.push(RetroParticleOptions.tint(0x40FF40))) {
    world.addParticle("smoke", x, y, z, 0, 0, 0);    // green smoke
    someVanillaMethodThatSpawnsParticles();          // every particle it spawns is tinted too
}
RetroParticleContext.run(options, () -> ...);        // the same thing as a lambda
```

- Every particle created through `World.addParticle` while the scope is open gets the options.
- The context is thread-local and scopes nest. An inner scope's properties win, and anything it leaves
  unset comes from the outer scope. `RetroParticleContext.current()` returns the options in effect.
- Closing a scope is idempotent. Closing an outer scope also closes any inner scopes that are still open.

## Liquid appearance

A liquid block built on `Material.WATER` behaves like water in every way, including its look. By default
it has blue fog, a blue screen overlay, and white bubbles and splashes. To declare a liquid's look, have
its still and flowing blocks implement `com.periut.retroapi.fluid.RetroLiquidAppearance`:

```java
public class OilStillBlock extends StillLiquidBlock implements RetroLiquidAppearance {
    @Override public int particleTint()   { return 0x1F1A12; }  // bubbles, splashes
    @Override public float fogDensity()   { return 0.4F; }      // vanilla water 0.1; negative = vanilla
    @Override public float overlayAlpha() { return 0.85F; }     // vanilla 0.5;  negative = vanilla
    // fogColor() and overlayTint() default to particleTint(); particleOptions() defaults to tint(particleTint())
}
// For a block you don't own:
RetroLiquidAppearance.register(block, RetroLiquidAppearance.of(0x1F1A12, 0.4F, 0.85F));
```

When an appearance is declared, RetroAPI applies it in two places.

**Entity particles.** These vanilla `"bubble"`/`"splash"` calls run inside a scope that carries the
liquid's `particleOptions()`:

| Vanilla site | Particles |
|---|---|
| `Entity.baseTick` | water-entry bubbles and splash |
| `LivingEntity.baseTick` | drowning bubbles |
| `FishingBobberEntity.tick` | bite splash and bubbles |
| `BoatEntity.tick` | boat wake |
| `ArrowEntity`, `SnowballEntity`, `EggEntity`, `FireballEntity` `.tick` | bubble trail |

The liquid comes from the entity: RetroAPI checks the box that `checkWaterCollisions` scans, then the
whole bounding box, then the eye block. It doesn't look at where the particle spawns. The wolf
shaking itself dry isn't covered. Its splash comes from a remembered "wet" flag, and by then the wolf
is no longer in the liquid.

**Camera.** When the camera's eyes are in the liquid, using vanilla's own `isInFluid` test (eye block,
below the surface):

- the fog colour comes from `fogColor()`
- the GL_EXP fog density comes from `fogDensity()`
- the underwater overlay, which vanilla draws only for `Material.WATER` liquids, is multiplied by
  `overlayTint()` and drawn at `overlayAlpha()`

## Placing blocks in modded liquids

`World.canPlace` treats only the four vanilla liquid blocks (plus fire and snow) as replaceable, so
before this change you couldn't place blocks into a modded liquid such as oil. RetroAPI now treats every
`LiquidBlock` subclass as replaceable, the same as water and lava. This affects block items, reeds-style
items and falling sand.
