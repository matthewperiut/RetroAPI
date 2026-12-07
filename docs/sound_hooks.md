# Client sound hooks (`com.periut.retroapi.sound.hook`)

> Superseded in part by `docs/sound_api_ext.md`: loops, moving sources, fades, the per-tick hook, keyed
> prediction/authority, and the backend is now `client.sound.VanillaSoundBackend` via `SoundManagerAccessor`
> (no more `@Implements`). The notes below describe the original one-shot version.

## API
```java
int  SoundHooks.play(String soundId, double x, double y, double z, float volume, float pitch); // 0 (NONE) = not started
void SoundHooks.stop(int handle);          // double stop / NONE harmless
void SoundHooks.stopAll();
void SoundHooks.setVolume(int handle, float volume);   // x player sound setting, like vanilla
void SoundHooks.setPitch(int handle, float pitch);
boolean SoundHooks.isLive(int handle); int SoundHooks.liveCount();
```
`soundId` is the same string RetroSounds registers ("modid:path") or a vanilla id ("step.stone").
Per-tick hook: reuse the existing `com.periut.retroapi.event.client.ClientTick.EVENT` (end of
`Minecraft.tick()`; read `minecraft.world`, `minecraft.player`, time, light, weather from it). No new event.
Dedicated server: no backend is ever set, every call is a no-op returning NONE.

## Implementation
- `SoundBackend` interface (common, no game classes) is what `SoundHooks` talks to; tests use a fake.
- `mixin/client/sound/SoundHookManagerMixin` (client list): soft-implements `SoundBackend` on the vanilla
  `SoundManager` (`@Implements`), registers it at TAIL of `loadSounds`, and drops handle bookkeeping at HEAD of `stop()`.
  Playback mirrors vanilla `playSound(...)` but uses own source names `retroapi_hook_<n>` so sources can be stopped.
- `mixin/client/sound/SoundHookWorldMixin`: HEAD of `Minecraft.setWorld(World,String,PlayerEntity)` calls `stopAll()`
  (every world load/unload/dimension change), so no handle outlives its world.
- Only `@Inject`; no Redirect/Overwrite. `defaultRequire 1` kept.

## Biny names used
- `net.minecraft.client.sound.SoundManager`: `loadSounds(Lnet/minecraft/client/option/GameOptions;)V`, `stop()V`;
  fields `static SoundSystem soundSystem`, `static boolean started`, `SoundEntry sounds`, `GameOptions gameOptions`.
- `net.minecraft.client.sound.SoundEntry.get(String)` -> `Sound` (`Sound.id`, `Sound.soundFile`).
- `net.minecraft.client.Minecraft.setWorld(Lnet/minecraft/world/World;Ljava/lang/String;Lnet/minecraft/entity/player/PlayerEntity;)V`.
- `paulscode.sound.SoundSystem`: `newSource(ZLjava/lang/String;Ljava/net/URL;Ljava/lang/String;ZFFFIF)`, `setPitch`, `setVolume`,
  `play`, `stop(String)`, `removeSource(String)`.
- `GameOptions.soundVolume`.

## Verified
- `./gradlew build soundHookTest --offline` passes: everything compiles against biny, `soundHookTest` covers handle
  bookkeeping with a fake backend (play/stop/double stop/stopAll/dropAll/failed start).

## Not verified / gaps
- Not run in a game: mixin application (defaultRequire 1 will crash at launch if a target is wrong) and actual audio.
- Sounds are fire-and-forget (`newSource(..., loop=false ...)`): no looping. A finished one-shot stays in the
  handle table until `stop`/`stopAll`/world change (SoundSystem exposes no completion callback used here); callers
  should stop handles they are done with. Looping would be a one-flag change (the `false` loop argument) if Matmos needs it.
- Source position is fixed at play time; moving a source (`SoundSystem.setPosition`) is not exposed (TODO: SoundHooks.setPosition).
- Max-volume > 1 only widens the attenuation range (vanilla behaviour); volume is clamped to 1.
- Skipped when the player sound volume is 0, the sound id is unknown, or volume <= 0 (returns NONE).
- If StationAPI audio loader is present, `sounds.get(id)` still resolves through RetroAPI/Station-registered ids; unchecked.
