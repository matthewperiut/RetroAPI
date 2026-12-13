# RetroNetwork: overview

Package: `com.periut.retronetwork` (bundled with RetroAPI and RetroTweaks; excluded from `-Pstandalone`
builds together with them). All options are the "networking" section of `config/retrotweaks.json`,
editable in game under Options > Configs... > RetroTweaks > Networking (one subsection per part; values
from the old per-part `config/retronetwork*.json` files are carried over once). "Server" options are read only by a dedicated server; "client"
options only by a client. Details per part: `retronetwork-prediction.md`, `retronetwork-chunks.md`.

**Summary.** Beta's netcode is slow for reasons that have nothing to do with bandwidth: packets wait for
the next tick or the writer thread, terrain trickles out one column per movement packet, and every action
waits a full round trip before anything happens on screen. RetroNetwork fixes those without changing
vanilla's packets. Everything on by default works against vanilla peers or negotiates the extra part over
OSL channels, so mixed setups fall back to vanilla behaviour instead of breaking.

---

## 1. Parts

### 1.1 Transport (`networking.transport`, `networking.server`, `networking.debug`)

Both sides apply their own copy to their own connections. No protocol change.

| Key | Default | Side | Does |
|---|---|---|---|
| `transport.instantSend` | on | both | write and flush a packet as it is queued, not at the writer thread's next wake-up |
| `transport.handleEveryFrame` | on | client | apply server packets every rendered frame, not once per tick |
| `transport.framePacketBudgetMs` | 4 | client | 0-50 ms per frame for packet handling; a backlog earns up to 8x. 0 restores a fixed 100 packets per frame |
| `transport.bufferedReads` | on | both | read packets through a buffer instead of a socket call per field; read when a connection opens |
| `transport.fastBlockResets` | on | client | no O(n^2) scan per server block change; takes effect on the next world |
| `transport.perFrameInput` | on | client | act on clicks and the drop key the frame they happen, not at the next tick (multiplayer only) |
| `transport.offThreadPings` | on | both | answer ping probes/echoes (`OffThreadChannels`) on the connection's reader thread, not the main thread |
| `server.handleBetweenTicks` | on | server | act on player packets as they arrive, between ticks |
| `server.wakeOnPacket` | on | server | the run loop parks between ticks and a reader thread wakes it per packet, instead of 1 ms sleep polls |
| `server.itemUpdateInterval` | 20 | server | ticks between item position updates (1-20; vanilla 20, lower does not shrink corrections) |
| `debug.simulatedPing` | 0 | client | adds this round trip in ms (0-1000), half on each direction, in process; works against any server |
| `debug.timingLog` | off | client | `[RNET]` log of each stage of action packets (queued, written, flushed, received, processed) |

### 1.2 Stats (`networking.display`)

`display.showNetworkStats` (client, default on): ping, server TPS and average/max MSPT on the F3 screen. The
client pings about once a second while F3 is up (`retronetwork:stats_ping`, answered by `stats_pong`); the
display stays hidden on a server that does not answer, so it shows nothing on a vanilla server.

Two numbers, kept apart on purpose. **Ping** is the network round trip: both ends answer `stats_ping` /
`list_probe` on their reader threads (`transport.offThreadPings`), like modern's keep-alive, so it is ~1-2 ms on
localhost. Before, both were queued for the main threads and the "ping" was mostly the client's render loop
(35-70 ms median at 12-20 fps) plus ~1 ms of server polling. **Server response** (on the ping line) is how long
this player's packets waited between the server's reader thread and the main thread applying them, averaged
(and max) since the previous ping: the main thread's share of a dig or a click. The Tab list ping is the mean of
the last 4 probes (it was an integer EMA that took ~20 s to come down after a spike).

### 1.3 Prediction (`networking.prediction`, all client)

Block breaks, item drops, hit feedback, smoothed entity corrections, and mod actions happen on screen at once,
with the server still authoritative and a rollback if it disagrees. Keys, all default on except `log`:
`enabled` (master), `breaks`, `drops`, `dropsOnVanillaServers`, `hitFeedback`, `smoothEntities`, `modActions`,
`ghosts` (projectiles and vehicles), `adaptiveLerp`, `localScreens`, `log` (off).

### 1.4 Chunks (`networking.chunks`)

A paced, nearest-first sender with off-thread compression replaces vanilla's one-column-per-movement-packet
loop; the view fills in 2.4-3.6 s instead of about 20 s. It sends vanilla packets, so it works with any client.

| Key | Default | Side | Does |
|---|---|---|---|
| `server.sender` | on | server | paced sender from the tick (off: vanilla's) |
| `server.nearestFirst` | on | server | closest missing column first |
| `server.asyncCompression` | on | server | deflate on worker threads |
| `server.chunksPerTick` | 16 | server | 1-64 columns started per player per tick |
| `server.maxQueued` | 8 | server | 1-64 world packets waiting per player |
| `server.maxQueuedKb` | 384 | server | 64-900 KB unsent before it stops adding |
| `server.ackWindow` | 48 | server | 4-256 columns in flight to a client that acks |
| `server.log` | off | server | `[RCHUNK]` log |
| `client.acks` | on | client | tell the server which columns arrived, so it paces to the link |

### 1.5 Sync (`networking.sync`)

| Key | Default | Side | Does |
|---|---|---|---|
| `server.dismountSync` | on | server | no position reset when getting in or out of a vehicle |
| `server.clickCorrection` | on | server | fix only the slots a click got wrong instead of resending the window (needs a RetroNetwork client) |
| `server.log` | off | server | `[RSYNC]` log of move corrections and click rejects |
| `client.feetTeleports` | on | client | apply server positions at the feet, whatever the pose |
| `client.clickPredictions` | on | client | send click predictions so the server can correct single slots |

### 1.6 Modsync (`networking.modPackets`, server)

How mod block entity state (`RetroBlockEntities.sync`) goes out. A client that did not register
`retronetwork:be_batch` gets the usual `retroapi:block_entity_sync` payloads.

| Key | Default | Does |
|---|---|---|
| `server.coalesce` | on | one update per block entity per tick, after the tick's block changes, with no block resend (off: every sync dirties the block, and from 10 changes in a chunk in one tick a whole region is resent) |
| `server.skipUnchanged` | on | do not resend a state that is byte-identical to what its watchers were last sent |
| `server.batch` | on | to supporting clients: one packet per tick per player, only the changed top-level tags; needs `coalesce` |
| `server.compress` | on | to clients with `retronetwork:be_batch_z`: each batch deflated (a wire network or tube line changing is many near-identical records; about 5x smaller) |
| `server.regionResends` | on | when vanilla resends a chunk region (10+ changed blocks, often only a lamp's light), its synced block entities go through this queue, so only changed ones are sent, instead of every one in full; a resend caused by light changes alone sends none; needs `coalesce` |

### 1.7 RetroTweaks server features (`config/retrotweaks.json`, System section, server)

| Key | Default | Does |
|---|---|---|
| `serverChunkQueue` (Server Chunk Queue) | on | chunks entering a player's view load nearest first, on `chunkBudget` ms (default 3) per tick and between ticks, instead of all inside the movement packet; chunks within a few of the player still load at once |
| `spreadAutosave` | on | the periodic save does its chunks a few per tick (about 2 ms) and saves every changed chunk; explicit saves (`save-all`, stop) still save all at once |
| `backgroundSaving` | on | chunk compression and disk writes on a save thread; explicit saves wait for the disk |
| `fastLogin` | on | a joining player's handshake and login packets are handled as they arrive, not at the next tick |
| `randomTickSections` | on | random ticks skip 16-block layers with no random-ticking block; same rates, about a third of a busy tick saved |
| `serverTickLog` | off | tick times and chunk work every 10 s |

The multiplayer client's light drain also has a frame budget (`WorldThreadingMixin`, needs `threadedLighting`):
past 100,000 queued updates a frame spends 20-50 ms and never drains without limit. See
`retronetwork-chunks.md` 2.4.

### 1.8 Entity tracking (`networking.tracking`)

Plain vanilla packets, so vanilla clients benefit from the server half. Code: `tracking/`.

| Key | Default | Does |
|---|---|---|
| `server.riddenVehicleInterval` | 1 | ticks between position updates of a minecart or boat a player rides (vanilla 5; 0 = vanilla) |
| `server.perPlayer` | on | each watcher's entity moves are relative to what that watcher was last sent (vanilla: one shared base), so watchers can be updated at different rates; also fixes vanilla's offset on entities coming into view. Players keep vanilla tracking |
| `server.tiers` | on | past `nearRadius` (32) a watcher gets an entity's update every `midInterval` (6) ticks, past `midRadius` (64) every `farInterval` (9), never faster than vanilla, and only when it moved or turned (one "stopped" update, then at least every 60 ticks); near watchers get every vanilla update |
| `client.smoothRiddenVehicle` | on | when the ridden vehicle's updates come every tick, replay them as a path at an even speed, `riddenVehicleBuffer` (3) ticks behind, instead of a 5-tick lerp per packet (vanilla also ticks a ridden vehicle on its rider's movement packets, so per-tick samples hold 0 or 2 steps) |

A faster near tier (every tick for close mobs) plugs in through `PerPlayerTracking.nearInterval`.

---

## 2. What needs what

- **Negotiation.** Each optional channel is registered by both ends; OSL marks it ready only when both did, so
  `ClientPlayNetworking.isPlayReady(channel)` is the negotiation, with no new vanilla packet id. Channels:
  `retronetwork:predict` / `predict_ack`, `stats_ping` / `stats_pong`, `click_predict`, `be_batch`, `be_batch_z`,
  `chunk_ack`. Without a channel the matching feature quietly falls back.
- **RetroAPI on both ends (the baseline).** A RetroAPI server writes RetroAPI's widened packets and refuses a
  client without RetroAPI at login (`RetroWire`: marker in the login username/seed fields). A RetroAPI
  client reads vanilla's format from any server without the marker.
- **RetroNetwork on both ends:** server-confirmed prediction of breaks, drops and mod actions
  (`predict`), the F3 stats, per-slot click correction, batched and delta block entity sync, chunk acks.
- **Server only, works with any client that can join:** paced chunk sender, `handleBetweenTicks`,
  `itemUpdateInterval`, `dismountSync`, `coalesce` and `skipUnchanged`, and all RetroTweaks server features.
- **Client only, works against any server:** `instantSend`, `handleEveryFrame`, frame budget, `bufferedReads`,
  `fastBlockResets`, `perFrameInput`, simulated ping, `feetTeleports`, hit feedback, entity smoothing, adaptive
  lerp, and drops (matched heuristically, `dropsOnVanillaServers`). On a vanilla, CraftBukkit or Poseidon server
  the F3 stats stay hidden and breaks keep vanilla behaviour.
- **Singleplayer:** no server, so no prediction and no negotiation; per-frame input and the other client
  options apply to multiplayer only.

## 3. Public APIs for mods

Mods should not link against RetroNetwork; call it by reflection or guard it so the same jar runs on a
standalone RetroAPI.

- `com.periut.retronetwork.predict.RetroPrediction`: `blocks(world, positions, action)` and
  `predict(world, positions, action)` (returns false when not predicting) snapshot positions, run the
  deterministic action and let the server confirm or roll back; `openScreen(player, guiId)`; `smoothEntity(cls)`,
  `isSmoothed(entity)`, `smoothing()`. No-ops in singleplayer and without the channel.
- `com.periut.retroapi.client.input.RetroKeyClaims`: `register(IntPredicate)` declares keys the mod is using
  right now; `isClaimed(key)` lets a mod that polls the keyboard read them as up.
- `RetroKeyBindings.requireShift(KeyBinding)` (same package): the controls screen shows the binding as
  "Shift + Z"; the mod still checks Shift itself.
- `com.periut.retroapi.client.gui.RetroScreenExtents.registerLeft(ToIntFunction<Screen>)`: pixels left of a
  screen's background the mod draws in, so overlays such as NEI keep clear.
- `com.periut.retroapi.gamemode.PickableBlock`: implement on a block to say what creative pick-block gives
  (`getPickedStack(world, x, y, z)`; null for the default).
- `com.periut.retroapi.sound.api.RetroWorldSounds`: `playFromServer(world, excluded, ..., sound, volume, pitch)`
  plays and sends to everyone in range except the acting player (who predicted it); `playToAll` for server-only
  sounds; `playLocal` for this side only. A plain `world.playSound` is never sent.

## 4. Debug flags

| Flag | Where | Does |
|---|---|---|
| `-Dretronetwork.trace=true` | both | force the `[RNET]` stage log on |
| `-Dretronetwork.predict.log=true` | client | log every ack, handoff and rollback |
| `-Dretronetwork.sync.log=true` | server | `[RSYNC]` log |
| `-Dretronetwork.chunk.log=true` | server | `[RCHUNK]` log |
| `-Dretronetwork.chunk.formatstats=true` | server | compress each column four more ways and log sizes |
| `-Dretronetwork.chunk.simulateNoAck=true` | client | behave like a client without the ack channel |
| `-Dretronetwork.bench=<cycles>` (`.gap`, `.role`, `.server`) | client | scripted transport benchmark |
| `-Dretronetwork.predict.bench=<frameDir>` (`.server`, `.suite=mods`) | client | scripted prediction test |
| `-Dretronetwork.chunkbench=<seconds>` (`.server`, `.radius`, `.speed`, `.y`) | client | chunk streaming benchmark |
| `-Dretronetwork.syncbench=<move|inv|all|vanilla>` (`.only`, `.server`) | client | sync benchmark; `vanilla`: no commands, checks a plain b1.7.3 server (movement, chat, no channels, F3/Tab hidden, chunks) |
| `-Dretronetwork.tracking.dump=<file>` | server | every entity's position each time a time packet goes out (convergence tests) |
| `-Dretronetwork.tracking.nearInterval=<ticks>` | server | test value for the near-tier seam (living entities) |
| `-Dretronetwork.tracking.vtrace=true` | client | `[VTRACE]` ridden vehicle position each tick |
| `-Dretrotweaks.tickLog=true` | server | same as `serverTickLog` |
| `-Dretrotweaks.saveLog=true` (`.file=<path>`) | server | per 200 ticks, main-thread time spent saving |
| `-Dretroapi.joinLog=true` | both | timeline of each stage of a multiplayer join |
