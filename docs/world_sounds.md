# World sounds in multiplayer: who hears what

`com.periut.retroapi.sound.api.RetroWorldSounds` (common code; safe to call on either side).

## The rule

Beta 1.7.3 has no packet for a named sound. `world.playSound(...)` reaches the listeners of the world it is
called on and nothing else:

| Where the call runs | Who hears a plain `world.playSound` |
|---|---|
| Singleplayer (one world, `isRemote == false`) | you |
| Multiplayer client (`isRemote == true`) | that client only |
| Dedicated server | nobody |

Vanilla is built around this. Every client simulates the sounds itself: it predicts its own block
placing, breaking and item use, it moves its own copy of every mob, and note blocks, pistons, explosions,
doors (world event 1003) and records (1005) arrive as their own packets, which each client turns into a
sound. RetroAPI keeps that rule. **A plain `world.playSound` is never sent to anyone.**

Earlier versions relayed every server-side `world.playSound` to the players in range, and tried to drop
the copies the client had already played with a time window. That doubled every sound a client also
simulates (placing a block, footsteps, mob sounds, explosions) whenever the echo came back later than
the window. Sending is now explicit.

## API

```java
// Modern Minecraft's level.playSound(player, ...):
RetroWorldSounds.playFromServer(World world, PlayerEntity excluded, double x, double y, double z,
                                String sound, float volume, float pitch);
RetroWorldSounds.playFromServer(World world, PlayerEntity excluded, Entity at, String sound, float volume, float pitch);

// = playFromServer(world, null, ...): everyone in range hears it once.
RetroWorldSounds.playToAll(World world, double x, double y, double z, String sound, float volume, float pitch);
RetroWorldSounds.playToAll(World world, Entity at, String sound, float volume, float pitch);

// This side only, never sent (same as world.playSound).
RetroWorldSounds.playLocal(World world, double x, double y, double z, String sound, float volume, float pitch);
```

What `playFromServer` does on each side:

| Side | Effect |
|---|---|
| Dedicated server | Sends to every player of this world within hearing range except `excluded`. |
| Singleplayer | Plays it (the one player hears it once, `excluded` or not). |
| Multiplayer client | Plays it only if `excluded` is the local player (that is the prediction); otherwise does nothing, because the server sends it. |

The `Entity` overloads use the position vanilla's `world.playSound(entity, ...)` uses
(`y - standingEyeHeight`). Hearing range is vanilla's: 16 blocks, or `16 * volume` above volume 1.

### Which one to call

- **Code that runs on the server only** (block entity work behind `!world.isRemote`, scheduled or random
  ticks, redstone, mob AI, server-side hit detection, packet handlers, custom explosions without a
  vanilla explosion packet): `playToAll`. Otherwise nobody hears it in multiplayer.
- **Code that runs on both sides** (an `Item.use`, `useOnBlock` or `Block.onUse` without an `isRemote`
  guard, an entity whose client copy reaches the same branch): either leave `world.playSound` (each side
  plays its own copy; the right-click relay below sends it to the other players) or call
  `playFromServer(world, player, ...)` with the acting player. `playToAll` is also safe here (the client
  copy is a no-op), at the cost of the actor hearing it one round trip late.
- **Client-only code** (`randomDisplayTick`, screens, renderers, client packet handlers): `world.playSound`
  or `playLocal`. `playToAll` there would be silent.
- **Looping or moving sounds** (machines, ambience): the keyed-sound API, see `sound_api_ext.md`.

## Relayed for you

Two vanilla paths are relayed by RetroAPI, both excluding the acting player, whose client predicted them:

- **A player's right click.** Sounds played while the server handles `interactBlock` (block `onUse`,
  item `useOnBlock`, including placing a block) or `interactItem` (item `use`) go to every other player in
  range. The acting player's client already played them.
- **A player's footsteps** (and the fizz of a burning player entering water), from `Entity.move`.
  Remote players never run `move` on a client, so without this nobody else would hear them.

Inside those scopes a server-only branch that the actor must hear too calls `playToAll`, which overrides
the exclusion for that one sound.

Never relayed, even inside a right click: vanilla explosions (`createExplosion`) and note block / piston
block actions. Their vanilla packets already make every client play the sound.

## For mixin authors: relay scopes

To make vanilla code you wrap send its sounds, open a scope around it on the server:

```java
Object prev = RetroWorldSounds.beginRelay(actingPlayerOrNull);   // null = everyone
try {
    original.call(...);
} finally {
    RetroWorldSounds.endRelay(prev);
}
```

`suspendRelay()` (paired with `endRelay`) does the opposite for code whose sound already reaches clients
some other way. Scopes nest and are per thread.

## Implementation

- `mixin/network/ServerWorldSoundMixin` (server): `ServerWorldEventListener.playSound` sends over
  `retroapi:play_sound` only inside a relay scope, skipping the excluded player.
- `mixin/network/ServerSoundActorMixin` (server): the right-click scopes.
- `mixin/network/PlayerStepSoundRelayMixin` (server): footsteps.
- `mixin/network/ServerSoundSuspendMixin` (server): no relay inside `ServerWorld.createExplosion` and
  `playNoteBlockActionAt`.
- `client/RetroAPIClient`: plays what arrives; no dedup is needed, because the server never sends a sound
  to the player who predicted it.
