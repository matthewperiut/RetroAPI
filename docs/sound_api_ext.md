# Sound API extension: loops, moving sources, fades, prediction + authority

This extends `docs/sound_hooks.md`. RetroAPI provides the primitives and the prediction/authority plumbing.
The ambient logic (Matmos) stays in the mod.

## 1. Public API

### Handle primitives, client (`com.periut.retroapi.sound.hook.SoundHooks`)
```java
int     play(String soundId, double x, double y, double z, float volume, float pitch);   // one-shot
int     loop(String soundId, double x, double y, double z, float volume, float pitch);   // looping
int     start(String soundId, double x, double y, double z, float volume, float pitch, boolean loop);
void    setPosition(int h, double x, double y, double z);   // call per tick to follow something
void    setVolume(int h, float v);   void setPitch(int h, float p);     // cancel a running fade/glide
void    fadeTo(int h, float target, int ticks);  void pitchTo(int h, float target, int ticks);
void    fadeOut(int h, int ticks);   // fade, then stop + remove
void    stop(int h);  void stopAll();
boolean isLive(int h); boolean isLooping(int h); boolean isFadingOut(int h);
float   getVolume(int h); float getPitch(int h); double[] getPosition(int h); String getSoundId(int h); int liveCount();
void    addTickListener(SoundHooks.TickListener l); void removeTickListener(...);   // per-tick hook
```
`NONE` (0) means nothing started (unknown id, sound setting 0, volume <= 0, or a dedicated server).
Each tick (`ClientTick`, at the end of `Minecraft.tick()`) runs in this order: the tick listeners, then the
reconciler (`ClientSoundSync`), then fades and pitch glides advance. After that, a change to the player's sound
volume is re-applied to live handles, one-shots the engine reports finished are dropped, and loops the
engine dropped (paulscode steals channels) are restarted in place. The finished/dropped check runs every 20
ticks, once a handle is 20 ticks old.

### Keyed sounds
`SoundState(key, soundId, x, y, z, volume, pitch, loop)` is immutable, with `SoundState.loop(..)`,
`SoundState.oneShot(..)` and `with*`. The key is chosen by the mod, e.g. `"matmos:rain"`.

Client prediction (`com.periut.retroapi.sound.sync.ClientSoundSync`):
```java
void predict(SoundState s, int fadeTicks);   // start or update; call every tick if you like
void predictStop(String key, int fadeTicks);
void clearPrediction(String key);
int  handle(String key); SoundState playing(String key); SoundState serverState(String key); boolean isOwned(String key);
void setPredictionTimeout(int ticks);        // default 40
```
Server authority (`com.periut.retroapi.sound.sync.RetroSoundAuthority`, common code):
```java
void    start(PlayerEntity p, SoundState s, int fadeInTicks);
boolean move(PlayerEntity p, String key, double x, double y, double z);
boolean setVolume(PlayerEntity p, String key, float v, int fadeTicks);
boolean setPitch(PlayerEntity p, String key, float pitch, int glideTicks);
boolean update(PlayerEntity p, String key, int mask, double x, double y, double z, float v, float pitch, int fadeTicks);
void    stop(PlayerEntity p, String key, int fadeTicks);
SoundState get(PlayerEntity p, String key);
SoundAuthority.declareOwned(String keyPrefix);   // call in initRetro (both sides)
```
`SoundAuthority` has the same operations keyed by player name and holds the per-player tables. Calls made
with a player whose world `isRemote` (a multiplayer client) are ignored, so shared code can call these
without checking the side first.

## 2. Packet protocol
Server to client only. OSL channels are registered in `RetroAPINetworking`, and the bodies are
`SoundSyncCodec` (`java.io` Data* format):

| channel | body |
|---|---|
| `retroapi:sound_start` | key, soundId, x, y, z (double), volume, pitch (float), loop, fadeTicks (int) |
| `retroapi:sound_update` | key, mask byte (1 = pos, 2 = volume, 4 = pitch), only the masked fields, fadeTicks |
| `retroapi:sound_stop` | key, fadeTicks |
| `retroapi:sound_sync` | owned prefixes, then the player's full table of loop states |

`SoundSyncServer` checks `ServerPlayNetworking.isPlayReady(player, channel)` before every send, so nothing
goes out early. `SYNC` is sent at `ServerConnectionEvents.PLAY_READY`, so any state set before the player was
ready reaches them there. The table is forgotten at `DISCONNECT`. One-shots are sent but never stored, so
`SYNC` never replays them.

## 3. How prediction and authority reconcile
- Each key has at most one handle, so a prediction and a server start of the same key never both play.
- A key is **owned** by the server if the server has mentioned it, or if it matches a declared prefix
  (taken from `SYNC`, or read directly in singleplayer). Unowned keys are client-only: the prediction is final.
- Any server message about a key (start, update, stop or sync) clears that key's prediction, so server
  state overrides predicted state. A prediction made after that message can lead again.
- On an owned key, a prediction that disagrees about *whether* it plays or *which sound* it is can lead for
  `predictionTimeout` ticks. After that the client rolls back to the server's state (fading over 10 ticks)
  and stays there until the server or the prediction comes into agreement. Position, volume and pitch of a
  sound both sides agree on follow whichever side wrote last.
- If a server start finds the same sound already playing under the key, it adopts that handle and does not
  restart it. Value changes become fades or glides over the given `fadeTicks`.
- A predicted one-shot plays immediately. A server start of the same key and sound within the timeout counts
  as its confirmation and is not played again.
- A full `SYNC` replaces all server state: owned or mentioned keys that are not listed go silent.

## 4. Singleplayer
Beta has no integrated server, so the singleplayer world (`isRemote == false`) is the server. The client
entrypoint installs a local `SoundAuthority.Transport`: authority calls encode the same bytes a dedicated
server would send and hand them directly to `ClientSoundSync.receive` on the main thread. There is no network
hop or delay, and because playback is keyed, a prediction and an authority start in the same tick produce one
source. This is covered by tests. When a singleplayer world opens, the in-process owned prefixes apply. When
the world closes (`setWorld(null)`), both the client state and the authority tables are cleared.

## 5. Lifecycle and teardown
`Minecraft.setWorld` HEAD (`SoundHookWorldMixin`) stops every handle in all cases, then:
- `null` resets everything.
- Opening a singleplayer world starts a local session.
- Going straight from singleplayer to multiplayer starts a remote session.
- Any other change (a dimension change, or the first multiplayer world) keeps the server state. Server
  loops restart on the next tick and predictions are dropped.

The client `DISCONNECT` event resets everything. `SoundManager.stop()` HEAD drops bookkeeping. A new
backend (`forceResourceReload` builds a new `SoundManager`, but the paulscode system is static) stops the
old sources first.

## 6. StationAPI
- `SoundHookManagerMixin` uses `@Inject` at TAIL of `loadSounds` and HEAD of `stop`, and never cancels.
  `SoundManagerAccessor` adds only accessors. `SoundHookWorldMixin` uses `@Inject` at HEAD of
  `Minecraft.setWorld(World,String,PlayerEntity)` and never cancels. There is no `@Redirect` or `@Overwrite`.
- I checked StationAPI 2.0.0-alpha.6.2's jars. The only `SoundManager` mixin is
  `station-audio-loader`'s `SoundManagerMixin`, which appends at the same `loadSounds` TAIL. Neither side
  cancels or reads the other's state, so order does not matter and both keep the default priority (unlike
  the furnace, where a cancel had to run first at priority 500). No StationAPI mixin targets
  `Minecraft.setWorld`.
- The mixins are not in `STATIONAPI_DISABLED_MIXINS`: they stay live under StationAPI. Sound ids resolve
  through `SoundEntry.get`, which StationAPI's loader fills with the same ids.
- The previous `@Implements(prefix = "retroapi$")` is gone (see 0b8aa55). The backend is a separate
  client class, so injectors use the normal `retroapi$` prefix.

## 7. Biny names used (all checked in `.mcsrc` or the jar)
- `SoundManager`: `loadSounds(GameOptions)V`, `stop()V`, `static SoundSystem soundSystem`, `static boolean started`,
  `SoundEntry sounds`, `GameOptions gameOptions`. `SoundEntry.get(String)` returns `Sound` (`id`, `soundFile`). `GameOptions.soundVolume`.
- `Minecraft.setWorld(World,String,PlayerEntity)V`, `Minecraft.world`. `World.isRemote`, `Entity.world`, `PlayerEntity.name`.
- `paulscode.sound.SoundSystem` (from the b1.7.3 client jar): `newSource(ZLjava/lang/String;Ljava/net/URL;Ljava/lang/String;ZFFFIF)V`,
  `setPosition`, `setVolume`, `setPitch`, `setDistOrRoll`, `play`, `stop`, `removeSource`, `playing(String)Z`.
- OSL: `ServerConnectionEvents.PLAY_READY/DISCONNECT`, `ClientConnectionEvents.DISCONNECT`, `ServerPlayNetworking.isPlayReady/send`,
  `ClientPlayNetworking.registerListener`.

## 8. Gaps
- Verified: `build`, `soundApiExtTest` (61 checks) and `soundHookTest` pass. `smokeTest -Pstationapi`: the server
  and StationAPI server runs pass on Java 21. The client and StationAPI client runs pass on Java 25 (RetroDragon
  needs Java 25 or later), where the mixin sweep applies every target, including `SoundManager` and `Minecraft`.
  A singleplayer `runClient` on Java 25 starts and stays up at the title screen.
- Not verified: entering a world and hearing a loop, fade, or move, and a dedicated-server round trip with a
  real client. The fake-engine tests cover the logic, not paulscode itself.
- paulscode queues its commands, so `playing()` lags `play()`. Finished one-shots are only noticed after 20 to
  40 ticks, and a loop the engine dropped comes back within about 1 to 2 seconds.
- Volume above 1 widens the range (as vanilla does) and is otherwise capped at 1. The paulscode/OpenAL
  pitch range applies.
- Fades and ticks keep running while singleplayer is paused, because `ClientTick` fires regardless.
- Server `update` traffic is one packet per call. Moving a source every tick from the server costs bandwidth.
  Prefer moving it client-side through `predict` (position follows the most recent writer).
- Authority tables are dropped at disconnect. A mod re-asserts its sounds when the player rejoins.
- Owned prefixes need RetroAPI with the mod on the server, and a server without it never sends `SYNC`. With
  no `SYNC`, every key is client-only, so pure client prediction still works.
