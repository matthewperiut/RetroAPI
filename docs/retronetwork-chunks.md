# RetroNetwork chunks: streaming terrain to Beta clients

Package: `com.periut.retronetwork.chunk` (RetroNetwork module, excluded from `-Pstandalone` with the rest
of RetroNetwork). Mixin config: `retronetwork-chunk.mixins.json`. Config: `networking.chunks` in `config/retrotweaks.json`
(Options > Configs... > RetroTweaks > Networking > Chunks). Log tag: `[RCHUNK]`.

Transport (writer thread, Nagle, flushing, per-tick packet handling) belongs to `transport/`, client
prediction to `predict/`, and server-side world generation and lighting threads to the server-responsiveness
work. This document covers how the server picks, builds, paces and sends chunk columns.

**Summary.** Vanilla Beta fills a 441-column view in about 20 s and leaves holes under a player flying at
20 blocks/s, not for lack of bandwidth (the view is 1.5 MB) or CPU (0.2 s), but because the server sends one
column per movement packet, at most 4 queued, in queue order. The new server-side sender (vanilla packets,
works with any client) sends from the tick, nearest first, paced by what is still unsent, with the deflate on
worker threads: the view completes in 2.4-3.6 s, flights at 20 and 40 b/s show no holes near the player, and
the main-thread cost per column drops from 0.46 ms to 0.015 ms. An optional client ack (negotiated over an
OSL channel) bounds columns in flight. Wire format changes (light split, palettes) were measured and are not
worth it.

---

## 1. How Beta 1.7.3 does it today

### 1.1 Server: `ChunkMap` (one per dimension)

- `ChunkMap(server, dimension, viewRadius)`: `view-distance` from `server.properties`, clamped to 3..15
  (default 10). One radius for every player; the client's render distance is never consulted.
- `addPlayer` (join, respawn, dimension change) walks a spiral outwards from the player's chunk and, for each
  of the (2r+1)^2 = 441 columns at r=10:
  - creates the `TrackedChunk`, whose constructor calls `chunkCache.loadChunk`: the chunk is read from disk
    or **generated, synchronously, on the main thread** (RetroTweaks' pregen threads take part of this);
  - sends `ChunkStatusUpdate` (packet 50, "PreChunk") with `load=true` at once, so the client gets 441
    packet-50s before any terrain;
  - appends the chunk to `player.pendingChunkUpdates` (a `LinkedList`) and to `player.activeChunks`.
- `updatePlayerChunks` (every accepted movement packet) does nothing until the player is 8 blocks from where
  the view was last centred. Then it adds the newly visible columns (load + PreChunk + pending) and removes
  the ones that left (`removePlayer`: drops it from `pendingChunkUpdates`, sends packet 50 `load=false` if
  the chunk was ever announced). New columns are appended **row by row** (x outer, z inner), behind whatever
  is still queued: when flying, the backlog is served before the chunk under the player.
- The view is centred on `(int) player.x >> 4`, which truncates towards zero: for negative coordinates the
  square is off by one column from the chunk the player is in.
- `player.activeChunks` is never pruned (only `add` is ever called), so it is "every chunk ever announced".
- Block changes: `markBlockForUpdate` collects up to 10 positions per chunk per tick and `updateChunks`
  (once per tick) sends `BlockUpdate` (53) for one, `ChunkDelta` (52) for 2..9, and for 10 or more a
  partial `ChunkData` (51) covering the bounding box of the changes. Vanilla's 52 branch sends the block
  entities at the wrong positions (it reads the change count, not the position); RetroAPI's
  `ChunkMapBlockEntitySyncMixin` already fixes that.

### 1.2 Server: the send loop (`ServerPlayerEntity.playerTick`)

`playerTick` runs **only when a movement packet from that player is handled** (the client sends one every
client tick). Each call sends **at most one** chunk, and only while the connection's world-packet queue
holds fewer than 4 packets:

```java
if (shouldSendChunkUpdates && !pendingChunkUpdates.isEmpty()) {
    ChunkPos pos = pendingChunkUpdates.get(0);                     // FIFO
    if (networkHandler.getBlockDataSendQueueSize() < 4) {
        pendingChunkUpdates.remove(pos);
        networkHandler.sendPacket(new ChunkDataS2CPacket(x*16, 0, z*16, 16, 128, 16, world)); // copy + deflate, main thread
        ... block entities of the chunk ...
    }
}
```

So the ceiling is one column per client tick (20/s): **at least 22 s for a 441-column view**, and less when
the writer thread has not yet drained the queue (vanilla's writer sleeps 100 ms between drains; Transport's
Instant Send fixes that part). The chunk is copied (`World.getChunkData`, 80 KiB) and deflated (level 6)
on the main thread inside the movement packet handler.

### 1.3 The packets

| Id | Packet | Content |
|---|---|---|
| 50 | `ChunkStatusUpdate` ("PreChunk") | x, z, load flag. Load: the client allocates an all-air column with full sky light. Unload: drops it. |
| 51 | `ChunkData` ("MapChunk") | x, y, z, size-1 per axis, then zlib of blocks (1 B), meta, block light, sky light (4 bits each) for the box. Full column: 81,920 raw bytes. |
| 52 | `ChunkDelta` ("MultiBlockChange") | chunk x, z, count, positions (short), ids, metas |
| 53 | `BlockUpdate` | x, y, z, id, meta |

51, 52, 53 (and `UpdateSign`, `MapUpdate`) are "world packets": `Connection` puts them on a second queue
(`delayedSendQueue`) that the writer drains after the normal queue, one per loop. A `Connection` whose
queued bytes pass 1 MiB is closed (`disconnect.overflow`).

RetroAPI widens 51 and 52 when both ends are RetroAPI (extended block ids, secondary meta and RetroBlockData
appended after the vanilla body: `WorldChunkPacketMixin`, filled in `ChunkSendMixin` at `sendPacket` time
from the live chunk), and sends cubic biomes on its own channel next to each 51
(`CubicBiomeChunkSendMixin`). The client asks for synced block entities once a 51 lands
(`ChunkDataRequestMixin`).

### 1.4 Client

- `MultiplayerChunkCache`: a `HashMap<ChunkPos, Chunk>`. `loadChunk` (packet 50 load) allocates an empty
  column; `getChunk` of an unknown position returns a shared `EmptyChunk`; `isChunkLoaded` always answers
  true. There is no cache radius: a chunk stays until the server's packet 50 `load=false`.
- Packet 51 is inflated on the **reader thread** (`ChunkDataS2CPacket.read`), then applied on the main thread
  (`World.handleChunkDataUpdate`: array copies, height map, `setBlocksDirty` of the box plus a 1-block
  margin, which also dirties the neighbouring columns' edge sections). Light comes from the packet; the client
  does not relight.
- Unload marks the column dirty; RetroAPI's `UnloadedChunkMeshMixin` drops its meshes at once.
- RetroDragon meshes dirty 16^3 sections nearest first on one worker thread, from a `WorldRegion` built on
  the render thread. A column arriving re-meshes its 8 sections and the edge sections of 4 neighbours.
- Join: the "Downloading terrain" screen closes when the first player position packet arrives, which is
  queued after the 441 PreChunks but before almost any terrain. Teleport and dimension change go through the
  same remove-all / add-all path as a join.

### 1.5 Modern Minecraft, for comparison

| Technique | Modern (1.14 .. 1.21) | Beta today |
|---|---|---|
| Send order | Nearest first: chunks sorted by distance to the player, re-sorted as they move (`PlayerChunkSender`) | Spiral at join, row by row when moving, FIFO behind the backlog |
| Rate | Per tick budget; since 1.20.2 batches (`ChunkBatchStart`/`ChunkBatchFinished`), the client answers each batch with `ChunkBatchReceived(desiredChunksPerTick)` computed from how long it took to process chunks; at most a few unacknowledged batches | 1 per movement packet, < 4 queued |
| Build | Serialization and compression on the netty threads, off the main thread | Copy and deflate on the main thread, inside the movement handler |
| Light | Separate light update packet, section masks, empty light sections omitted | Light in every 51: half of the raw bytes |
| Format | 16^3 sections, palettes, empty sections skipped, heightmaps | One flat 16x128x16 array set, zlib |
| Unload | `ForgetLevelChunk` | Packet 50 `load=false` (equivalent) |
| View vs simulation | Separate view distance (sent) and simulation distance (ticked), client sends its own view distance (`ClientInformation`), server uses the min | One radius for both, server-wide |
| Client cache | Client keeps a cache radius slightly larger than the server view, tolerates the centre moving (`SetChunkCacheCenter`) | Exactly what the server announced |
| Loading | Tickets and levels, async load/generate, chunk sent when FULL | Synchronous load/generate in `ChunkMap` |

---

## 2. Measurements

### 2.1 Setup

- Scratch copy of the user's dedicated server (`/home/matthewperiut/Desktop/test/server`: the full Tekkit
  mod set, RetroDragon), `view-distance=10`, `online-mode=false`, seed 4242, RetroAPI replaced by this build.
  Client: the ShaderTest instance's mods copied to a scratch game dir, same RetroAPI build, headless under
  Xvfb (1280x800, RetroDragon renderer), clouds off. Both on one machine (localhost, so no bandwidth limit;
  "ping 150" is RetroNetwork's client-side Simulated Ping, which delays but does not throttle).
- `ChunkBench` (client) joins, logs when every column within radius 2, 5 and 9 of the player has arrived
  (9, not 10, because the server centres the view with `(int) x >> 4`), waits 4 s, climbs to y 120, flies
  east for 30 s at 20 blocks/s (1 block per tick, 1.25 columns/s, about 26 new columns/s needed) and logs
  every tick how many columns within radius 2 ("near hole": what the player is above) and radius 9 are
  missing, then hovers and logs how long the view takes to complete. Screenshots after join, mid-flight,
  at the end of the flight and after settling.
- `[RCHUNK]` server log: per-5 s tick times, columns and KB sent, main-thread time spent building chunk
  packets (vanilla's sender is timed around its `new ChunkDataS2CPacket`), worker time, time in
  `ChunkMap.addPlayer/updatePlayerChunks` (where tracked chunks are loaded and generated).
- "base" world: generated once by a first run along the whole flight path, copied fresh for every run, so
  these numbers are about sending, not generating. Fresh-world runs are listed separately.
- V0 = vanilla networking (RetroNetwork Transport off, chunk sender off). V1 = Transport on (Instant Send,
  per-frame and between-tick packet handling; Agent T's work), chunk sender off: **today's default before
  this change**. P* = this work on top of V1.

### 2.2 Join and flight (base world, localhost, view distance 10)

Times are from pressing connect, measured on the client. "Server fill" is the server's own measure: from
the player's first tick until its queue of 441 columns is empty. Main-thread cost is per column sent.

| Run | Sender | Terrain screen closes | r2 complete | r5 complete | r9 complete | Server fill | Main thread / column |
|---|---|---|---|---|---|---|---|
| V0 | vanilla, Transport off | 0.95 s | 2.9 s | 8.2 s | **20.7 s** | 24.3 s | 0.49 ms |
| V1 | vanilla, Transport on (before) | 0.77 s | 1.8 s | 6.9 s | **19.0 s** | 22.7 s | 0.46 ms |
| P1 | paced, queue order, deflate on main thread | 0.74 s | 1.1 s | 1.9 s | 3.4 s | 3.5 s | 0.47 ms |
| P2 | paced, nearest first, deflate on main thread | 0.65 s | 0.92 s | 1.3 s | **2.4 s** | 2.0 s | 0.44 ms |
| P4 | paced, nearest first, off-thread, acks (defaults) | 0.66 s | 0.94 s | 1.7 s | **3.6 s** | 3.3 s | **0.015 ms** |
| P4, client without the ack channel | same server | 0.61 s | 0.91 s | 1.7 s | 2.7 s | 2.5 s | 0.021 ms |

| Run | Flight speed | Ticks with a hole within r2 | Columns missing within r9 (avg / max) | View complete again after flight | Worst client tick gap |
|---|---|---|---|---|---|
| V0 | 20 b/s | 38% (up to all 25 missing) | 109 / 236 | 14.7 s | 518 ms |
| V1 (before) | 20 b/s | 10% | 74 / 163 | 8.3 s | 163 ms |
| P1 | 20 b/s | 0% | 0.0 / 1 | 0.05 s | 101 ms |
| P2 | 20 b/s | 0% | 0.0 / 3 | 0.05 s | 107 ms |
| P4 | 20 b/s | 0% | 0.0 / 0 | 0.05 s | 95 ms |
| V1 (before) | 40 b/s | 83% | 283 / 361 (nothing around the player) | 21.5 s | **18.7 s** (client froze; in an earlier run the server timed it out) |
| P4 | 40 b/s (past the pre-generated area: generating) | 0% | 1.2 / 40 | 0.03 s | 93 ms |

With 150 ms of simulated ping (client-side, both directions):

| Run | r9 complete | Server fill | Flight 20 b/s: holes within r2 | missing within r9 avg |
|---|---|---|---|---|
| V1 (before) | 19.5 s | 22.9 s | 13% | 78 |
| P4, ack window 48 (default) | 3.7 s | 3.2 s | 0% | 0.2 |
| P4, ack window 128 | 3.2 s | 2.7 s | 0% | 0.0 |

Fresh world (generation included; RetroTweaks' pregen threads on, as in the pack):

| Run | r9 complete | Server fill | Flight: holes within r2 | missing within r9 avg | View complete after flight |
|---|---|---|---|---|---|
| V1 (before) | 19.3 s | 23.0 s | 11% | 75 | 9.3 s |
| P4 | 3.0 s | 2.8 s | 0% | 0.0 | 0.04 s |

### 2.3 Bytes and CPU

- A column is **3.4-3.7 KB** compressed (81,920 raw); the 441-column view is **1.55 MB**, in every run. The
  sender changes when bytes go out, not how many.
- Vanilla builds a column in **0.44-0.49 ms of main-thread time** (copy + level-6 deflate), inside the
  movement packet handler: about 200 ms per join, spread over 20 s. The paced sender with off-thread
  compression spends **0.015-0.02 ms** per column on the main thread (the copy, plus the rare stale column
  rebuilt in-tick); the deflate is 0.45-0.5 ms on a worker. Stale snapshots: 0.4-3% of columns on the base
  world (water, growth), up to 6% while generating.
- Format experiment (`formatstats`, 449 fresh columns): level 6 3,570 B; level 1 4,630 B but 4x faster
  (0.11 vs 0.47 ms); level 9 3,280 B (-8%); without any light 3,030 B (-15%); without sky light 3,190 B
  (-11%); 2.5 of the 8 16^3 cubes per column are all air.
- Server tick: every configuration shows one 500-700 ms tick at login (player data, the Bekkit starter kit,
  spawn chunk work) and otherwise 2-12 ms averages; time inside `ChunkMap.addPlayer/updatePlayerChunks`
  (chunk load/generate) stayed under 50 ms per 5 s at 20 b/s with pregen, up to 250 ms per 5 s when vanilla's
  slow sender let the player outrun pregen at 40 b/s. Chunk packet building is not what stalls the tick; at
  vanilla's rate it costs about 10 ms per second.

### 2.4 What the numbers say

- The 20 s join is the send loop, not bandwidth or CPU: 1.5 MB, 0.2 s of CPU, sent at 16-20 columns/s
  because one column goes out per movement packet with at most 4 queued.
- Flying at 20 b/s needs about 26 new columns/s; vanilla's ceiling is about 20, and the new row queues
  behind the backlog, so holes open under the player within seconds (screenshots: void below the player at
  the end of a V1 flight; full terrain in P4 at the same spot).
- Nearest first (P2 vs P1) is worth another 30% on the full view and makes the first 5x5 arrive in under a
  second. Off-thread compression costs some join speed on localhost (P4 vs P2: completed jobs wait for the
  next run-loop wake-up and the ack window) and buys a 30x smaller main-thread cost; on a real server with
  several players joining or flying at once that is the part that keeps ticks short.
- The ack window makes no difference on localhost and with 150 ms of latency costs a little (48 columns
  in flight per 150 ms is about 320 columns/s). Its purpose is the slow link, where the socket buffer, not
  the server queue, would hold seconds of columns and defeat nearest-first; that case could not be measured
  here (no bandwidth shaping without root).

The 18.7 s client freeze in V1 at 40 b/s (and 2.3 s once in an early P3 run before completed columns were
queued between ticks) was a client light flood. Its source: region updates (0x34) sent into columns the client
had not received yet carried the whole column's modded blocks, so the client got modded ores floating over air
at sky light 15 and relit whole caves (1.45 M modded entries in a 30 s flight). Vanilla's height-map update also
read modded blocks as air on the server. Both are fixed (block changes held until a column is sent, region
updates carry only modded blocks inside their box, height map rescanned with modded blocks; peak client light
backlog 833k -> under 8k). Before those fixes, flying fast queued about half a million light updates and the
multiplayer client drained the whole backlog in one frame. It was made worse by RetroDragon's `Batch.touch`,
which scanned its pending list on every change, so each of those updates cost O(pending). Fixed in two places:

- RetroTweaks `WorldThreadingMixin` (`retrotweaks$budgetLighting`): on a multiplayer client, past 100,000
  queued light updates a frame spends 20 ms, rising with the backlog to at most 50 ms, and never drains
  without limit; vanilla's million-update discard stays the backstop. Needs "Threaded Lighting" on (the
  default); below 100,000 the normal "Lighting Budget" applies.
- RetroDragon commit `394a5f1`: `Batch.touch` no longer scans the pending list per change.

At 40 b/s with the vanilla sender the worst client frame went from 22.3 s to 120 ms. With the current sender
the worst client tick gap in every run was under 115 ms.

Screenshots (scratch, not committed): end of the 20 b/s flight, V1 shows sky through the missing terrain
below the player, P4 the full desert at the same spot:
`/tmp/claude-1000/s/388706303089/scratchpad/chunks/out/V1-transport/shots/2026-12-09_17.32.25.png` and
`/tmp/claude-1000/s/388706303089/scratchpad/chunks/out/P3-full/shots/2026-12-09_17.36.50.png`.

## 3. What to adopt, and what not

The measurements say one thing clearly: **bytes are not the problem, scheduling is.** A full view (441
columns) is about 1.6 MB compressed, 3.5 to 4 KB a column; even a 10 Mbit/s link moves it in 1.3 s. Vanilla
takes 20 to 25 s because it sends one column per movement packet behind a queue cap of 4, from the movement
handler, in FIFO order. Every technique below is judged against that.

| Modern technique | Verdict | Why |
|---|---|---|
| Nearest-first order, re-evaluated every pick | **Adopt (done)** | Server-only. Turns "the chunk under me arrives after 300 others" into "the 3x3 around me arrives first", at join, after teleports and while flying. |
| Per-tick budget instead of per-movement-packet sending | **Adopt (done)** | Server-only. Decouples chunk rate from the client's packet rate, and from Transport's between-tick packet handling. |
| Pace by what is unsent (queue length, queued bytes) | **Adopt (done)** | Server-only. On a slow link the writer blocks, the queue grows, and the server stops adding: the same effect as modern's batch pacing, without asking the client. Also keeps the 1 MiB overflow kick far away. |
| Client-acknowledged pacing (1.20.2 batches) | **Adopt, simplified (done, negotiated)** | A cumulative "applied N more" ack on an OSL channel bounds chunks in flight end to end (socket buffers included), so nearest-first still decides the order when the player moves. No batch packets, no desired-rate computation: Beta's client applies a column in well under a millisecond (inflate is on the reader thread), so the client is never the bottleneck the modern calculator protects against. |
| Serialization and compression off the main thread | **Adopt (done)** | Server-only. The copy stays on the main thread (it must see a consistent chunk); the deflate (the expensive half) moves to worker threads. A snapshot whose chunk changed before it went out is thrown away and rebuilt within one tick, so ordering with block-change packets is exactly vanilla's. |
| Prompt unloading / forget packet | **Already there** | Vanilla sends packet 50 `load=false` the moment a column leaves the view, and RetroAPI's `UnloadedChunkMeshMixin` drops its meshes at once. What was missing was not sending a column the client was just told to forget; the sender drops those snapshots. |
| Light split from block data | Reject | Light is about 15% of the compressed column (measured over 449 fresh columns: 3,570 B with light, 3,030 B without). Dropping it means the Beta client relights every column on arrival, which costs far more than 600 bytes and is how Beta's lighting bugs are reached. |
| Section palettes, empty-section skipping | Reject for now | Deflate already eats air: 2.4 of 8 16^3 cubes per column are all air and cost almost nothing compressed. A palette format would need a new packet on both ends for maybe 10-20%, and RetroAPI's extended-block tail, RetroBlockData and region packets would all have to learn it. Level-9 deflate would save 8% for 1.5x the CPU; not worth a knob. |
| Separate view and simulation distance | Later (P3) | Beta ticks entities in loaded chunks, not by distance from players; the server's `view-distance` only decides what is tracked and sent. A real simulation distance belongs to the server-responsiveness work. |
| Client-sent view distance (server uses the min) | Later (P2), negotiated | Worth it: a client on Normal (8) would need 289 columns instead of 441. Needs a per-player radius inside `ChunkMap` (it has one field for everyone) and a shrink path that does not resend the whole view. |
| Client chunk cache radius | Later (P3), negotiated | Keeping columns a few chunks past the server's view would avoid resending them when a player walks back and forth, but the server then needs to know which columns the client still holds and that they are current. Large change for a small win at 3.6 KB per column. |
| Ticket-based async loading | Not here | The `TrackedChunk` constructor loads (or generates) synchronously. That is the server-responsiveness agent's area; the sender is ready for it (section 6.4). |

### 3.1 Join, teleport and fast movement

- **Join**: vanilla sends 441 PreChunks, then the position packet (the terrain screen closes), then terrain
  in spiral order at about 16-20 columns/s. With the sender, the same PreChunks and position go out, then
  terrain nearest first at up to `chunksPerTick` per tick, limited by `maxQueued` packets / `maxQueuedKb`
  waiting and (for an acking client) `ackWindow` unacknowledged columns.
- **Teleport, respawn, dimension change**: the same remove-all / add-all as a join; nearest-first means the
  column under the player arrives first instead of whichever the spiral or the row order put first.
- **Moving fast**: vanilla appends the new row behind the backlog, so a player outrunning 16 columns/s flies
  into holes that only fill once the whole backlog is through. Nearest-first serves the leading edge first
  and lets far columns wait.

## 4. What needs RetroNetwork on both ends

RetroAPI already negotiates its widened packets at login (`RetroWire`: `SERVER_MARKER` in the login
username field, `CLIENT_MASK` in the seed), and a RetroAPI server turns away clients without RetroAPI.
RetroNetwork, though, is dropped from the `-Pstandalone` jar, so a RetroAPI client or server may still lack
it, and the client still joins vanilla, CraftBukkit and Poseidon servers. Anything RetroNetwork adds to the
wire is therefore negotiated through OSL channels, not the login marker: OSL tells each side which channels
the **other** side listens on, once the play handshake is done (shortly after login).

| Feature | Server needs | Client needs | Wire | Against a peer without it |
|---|---|---|---|---|
| Nearest-first, per-tick pacing, queue limits | RetroNetwork | nothing | vanilla 50/51 | Works with any client, including vanilla Beta |
| Off-thread compression | RetroNetwork | nothing | byte-identical 51 | Same |
| Ack window | RetroNetwork | RetroNetwork (`retronetwork:chunk_ack` listener) | c2s `varint n`: n more full columns applied | Server: `isPlayReady(player, ACK)` false, no window, paces by its queue. Client: `ClientPlayNetworking.isPlayReady(ACK)` false, sends nothing. |
| Client view distance (P2) | RetroNetwork | RetroNetwork | c2s radius | Server default radius |
| Compact column format (not planned) | both | both | new channel replacing 51 | would have to fall back to 51 |

The ack is a delta, so acks lost to the join window (columns applied before the handshake finished) are
carried by the client and sent with the first one after; the server clamps acked to sent, so a client that
counts a column the server did not send through the sender (a 10-block region update that happens to be a
full column) only loosens the window. A client that announced the channel but stops acking (option turned
off mid-game) is ignored after 2 s of silence while the window is full.

## 5. Prioritized list

| # | Item | Where | Status |
|---|---|---|---|
| P0 | Send from the server tick, several per tick, paced by queued packets and bytes | server only | **done** (`Paced Chunk Sender`, `Chunks Per Tick`, `Queued Chunks`, `Queued KB`) |
| P0 | Nearest-first, re-evaluated at every pick | server only | **done** (`Nearest First`) |
| P0 | Copy on the main thread, deflate on workers, stale snapshots rebuilt in-tick | server only | **done** (`Compress Off Thread`) |
| P1 | Client ack window | negotiated | **done** (`Client Ack Window`, client `Acknowledge Chunks`) |
| P1 | Do not send a column the client was told to forget | server only | **done** (part of the sender) |
| P1 | Async load/generate of tracked chunks (send what is loaded, wait for the rest) | server, S's work | hook ready: `ChunkSender.loadOnMainThread` |
| P2 | Client view distance, per-player radius in `ChunkMap` | negotiated | not started |
| P2 | Centre the view with `floor`, not `(int)`, so negative coordinates get a symmetric square | server only | not started (changes which columns vanilla clients get; harmless) |
| P3 | Client cache radius beyond the server view | negotiated | not planned |
| P3 | Defer PreChunk (50 load) until the column's data goes out | server only | rejected for now: entities and block changes for announced-but-empty columns would land in the shared `EmptyChunk` and be lost |
| - | Light split, palettes, empty-section skipping, level 9 | negotiated | rejected (section 3) |

## 6. Implementation

### 6.1 Files

| File | Side | What |
|---|---|---|
| `chunk/ChunkConfig.java` | both | the options (6.3) |
| `chunk/ChunkChannels.java` | both | `retronetwork:chunk_ack`, registered both ways |
| `chunk/RetroChunks.java` | both | `retroapi` entrypoint: config, channel |
| `chunk/server/ChunkSender.java` | server | picking, pacing, snapshot, worker deflate, completion, send |
| `chunk/server/PlayerChunkState.java`, `ChunkPlayer.java` | server | per-player state (duck on `ServerPlayerEntity`) |
| `chunk/server/ChunkStats.java` | server | `[RCHUNK]` log: fill times, bytes, main/worker time, tick times, format experiment |
| `chunk/server/RetroChunksServer.java` | server | `retroapi-server` entrypoint: ack listener |
| `chunk/client/ChunkAckClient.java`, `RetroChunksClient.java` | client | counts applied full columns, sends acks; `retroapi-client` entrypoint registers the listener that announces the channel |
| `chunk/debug/ChunkBench.java` | client | scripted join / fly / settle benchmark (`-Dretronetwork.chunkbench=<s>`) |
| `chunk/mixin/server/ServerPlayerChunkMixin` | server | `@ModifyExpressionValue` on `pendingChunkUpdates.isEmpty()` in `playerTick`: vanilla's sender sees an empty queue while the paced sender is on; times vanilla's build otherwise (`@WrapOperation` on the `new`) |
| `chunk/mixin/server/MinecraftServerChunkMixin` | server | runs the sender right after `updateAllChunks` in `MinecraftServer.tick`; tick timing |
| `chunk/mixin/server/ChunkMapChunkMixin` | server | `markBlockForUpdate` invalidates in-flight snapshots; times `addPlayer`/`updatePlayerChunks` |
| `chunk/mixin/server/TrackedChunkMixin` | server | `removePlayer`: cancels that player's in-flight snapshot of the column; `addPlayer`/`removePlayer`: which columns each player tracks; holds block changes of unsent columns |
| `chunk/mixin/server/ServerChunkCacheDecorateMixin`, `WorldGenWriteMixin` | server | around `decorate`: record the chunks generation writes into, then resend them (6.2.1) |
| `chunk/mixin/server/*Accessor`, `*Invoker` | server | `Connection.sendQueueSize`, `ChunkDataS2CPacket.chunkDataSize`, `ServerPlayerEntity.updateBlockEntity` |
| `chunk/mixin/client/ClientChunkAckMixin` | client | `handleChunkData` TAIL: ack; `onChunkStatusUpdate` HEAD: bench bookkeeping |
| `chunk/mixin/client/MinecraftChunkBenchMixin` | client | bench tick |

Shared files touched: `fabric.mod.json` (three entrypoints, one mixin config), `build.gradle` (the new mixin
config is dropped from `-Pstandalone` like the other RetroNetwork configs).

### 6.2 The send path, step by step

Every server tick, after `PlayerManager.updateAllChunks` (so this tick's block changes are already queued):

1. **Complete**: every finished worker job, in submission order. Dropped if the player left, changed world,
   or the column was untracked meanwhile (`TrackedChunk.removePlayer`). If any block in the column was
   marked for update since the copy (`ChunkMap.markBlockForUpdate` covers every change the server sends),
   the job is thrown away, the column goes to the front of the player's queue and is marked "build in-tick
   next time": copy, deflate and queue in the same tick, so a column that changes every tick (flowing water,
   busy machines) can never starve. Otherwise a vanilla `ChunkDataS2CPacket` is filled in (no-arg
   constructor, so `worldPacket` is set as vanilla does), queued, and the column's block entities follow it
   exactly as in vanilla's `playerTick`.
   Finished jobs are also collected between ticks, at the server run loop's 1 ms wake-up (the same spot
   Transport drains incoming packets), so a column is queued about a millisecond after its deflate ends.
2. **Start**: for each player, while the per-tick budget lasts and the limits allow, pick the nearest pending
   column that is loaded (or the first, with Nearest First off), copy it with `World.getChunkData` and hand
   the bytes to a worker (or deflate in place with Compress Off Thread off, then queue at once).

RetroAPI's own hooks see an ordinary packet 51 going through `ServerPlayNetworkHandler.sendPacket`. The
extended-block and RetroBlockData tail is filled when the snapshot is taken (`Job` constructor), so vanilla
bytes and modded blocks are of one moment; `ChunkSendMixin` leaves an already filled packet alone. (It used to
be filled at send time from the live chunk: a modded block written by world generation in between, which
marks nothing, arrived with the snapshot's meta nibble, e.g. basalt shown as marble.)
`CubicBiomeChunkSendMixin` sends the column's cubic biomes alongside, and
`CubicBiomeChunkSendMixin` sends the column's cubic biomes alongside. On the client nothing changes:
`ChunkDataRequestMixin` still asks for synced block entities, `UnloadedChunkMeshMixin` still drops unloaded
meshes. RetroDragon meshes columns as they arrive; nearest-first makes the sections the player is looking at
the first ones dirtied, which also helps its nearest-first mesh queue.

### 6.2.1 World generation writing into sent chunks

`ServerChunkCache.decorate(x, z)` runs only once chunks x+1, z+1 and x+1/z+1 are loaded and writes trees,
ores and mod structures (RedPower volcanoes) into chunks x..x+1, z..z+1 straight into the arrays: no block
update, so no client hears of it. A chunk is therefore finished only when it and its -x, -z, -x-z neighbours
are decorated. With RetroTweaks' Server Chunk Queue loading one chunk at a time nearest first and the sender
sending each one as soon as it is loaded, most chunks went out before that: on a fresh volcano 108k of 806k
blocks differed on the client (69k basalt missing, 1.6k basalt shown as marble, ores and gravel missing),
until the player rejoined. Vanilla has the same hole for the outermost ring of the view.

- **Resend Decorated Chunks** (`ServerChunkCacheDecorateMixin` brackets `decorate`, `WorldGenWriteMixin`
  records the chunks of every silent `World.setBlock*WithoutNotifyingNeighbors` inside it; vanilla's window
  is x..x+1, z..z+1, but RedPower's marble blobs spread in every direction): after the outermost decoration,
  every player who is tracking one of the written chunks and is not still waiting for it gets it again (an in-flight snapshot goes stale; a sent one goes back on `pendingChunkUpdates`, which also holds
  its block changes until it is resent). Works with vanilla's sender too.
- **Finished Chunks First** (`pick`): a loaded chunk whose decoration is not complete waits up to 40 ticks
  for its neighbours (unless it is within one chunk of the player), so the resend is rarely needed.

### 6.3 Options (`networking.chunks` in `config/retrotweaks.json`)

| Option | Default | Side | Effect when off / range |
|---|---|---|---|
| `server.sender` (Paced Chunk Sender) | on | server | off: vanilla's one-per-movement-packet sender, untouched |
| `server.nearestFirst` | on | server | off: queue order (vanilla's) |
| `server.asyncCompression` | on | server | off: copy and deflate on the main thread, queued at once |
| `server.chunksPerTick` | 16 | server | 1-64 columns started per player per tick |
| `server.maxQueued` | 8 | server | 1-64 world packets (columns, block changes) waiting in the connection; columns being compressed are capped separately at `chunksPerTick` |
| `server.maxQueuedKb` | 384 | server | 64-900: stop adding while this much of anything is unsent (vanilla kicks at 1024) |
| `server.ackWindow` | 48 | server | 4-256 columns unacknowledged, for clients that ack |
| `server.holdUnsentUpdates` | on | server | off: block changes for a column the client has not received are sent anyway |
| `server.resendDecorated` | on | server | off: chunks written by world generation after they were sent stay wrong on the client (6.2.1) |
| `server.decoratedFirst` | on | server | off: chunks are sent as soon as loaded, decorated or not (more resends) |
| `server.log` | off | server | `[RCHUNK]` lines; also `-Dretronetwork.chunk.log=true` |
| `client.acks` (Acknowledge Chunks) | on | client | off: never acks; the server then paces by its queue only |

Debug properties: `-Dretronetwork.chunk.formatstats=true` (server: compress each column four more ways and
log the sizes), `-Dretronetwork.chunk.simulateNoAck=true` (client: behave like a client without the channel),
`-Dretronetwork.chunkbench=<seconds>` with `.server=host:port`, `.radius`, `.speed` (client benchmark).

### 6.4 Hooks for the other RetroNetwork work

- **Server responsiveness (threaded loading/generation)**: the sender only sends columns that are loaded,
  nearest first, and loads one itself only when nothing pending is loaded. If tracked columns are loaded in
  the background, set `ChunkSender.loadOnMainThread = false` and the sender simply waits for them.
  Block changes during generation and population invalidate in-flight snapshots (up to 6% of sends on a
  fresh world); they are rebuilt in-tick, so nothing is lost, but it is wasted worker time.
- **Transport**: no hook needed. The sender relies on the writer draining the world-packet queue promptly
  (Instant Send); without it the `maxQueued` limit is reached sooner and the rate drops towards vanilla's.
  Chunk packets share the world-packet queue with block changes (52/53), so at most `maxQueued` columns
  (about 30 KB) sit in front of a block change on the server side.
- **Prediction** (done, see `retronetwork-prediction.md`: the server now sends the ack only once the player's world-packet queue is empty): block changes (52/53) are world packets and wait in
  `Connection.delayedSendQueue`, behind any chunk columns queued earlier; OSL custom payloads such as the
  prediction ack go to the normal queue (all but `RetroAPINetworking.BEHIND_BLOCKS`: light, block states, block data,
  block entities), and the writer takes one from each queue per loop. So an ack can
  overtake the block change it vouches for whenever columns are queued. Vanilla has the same race (up to 4
  columns during loading, map updates); the sender makes the world queue busier while streaming (up to
  `maxQueued`). Fix on the prediction side: set `worldPacket = true` on the ack's custom payload packet so it
  queues behind the block changes, or hold the ack until `getBlockDataSendQueueSize()` is 0. The sender
  queues its columns after `updateAllChunks`, so a column never sits between a block change and an ack sent
  in that same flush.

## 7. Verification

In game, headless (Xvfb), scratch copies of the user's server and of the ShaderTest instance's mods, this
RetroAPI build on both ends:

- Join, view fill, 30 s flight at 20 and 40 b/s, settle, with every toggle combination in section 2; no
  exceptions, no kicks, no mixin errors in either log; RetroDragon renders the streamed terrain (screenshots
  after join, mid-flight, flight end, settled for every run).
- Negotiation: server log `acks=true` with a RetroNetwork client, `acks=false` with
  `-Dretronetwork.chunk.simulateNoAck=true` (a client that does not announce the channel); both stream
  normally.
- A client with this build against a server running RetroAPI 0.5.3 (no RetroNetwork): joins and receives the
  full view at vanilla speed (r9 22.7 s), no errors; the client never sends an ack.
- Not tested: a real vanilla Beta client (a RetroAPI server refuses it at login regardless, see `RetroWire`);
  this change writes byte-identical vanilla packets 50/51, so nothing on the wire differs from what vanilla
  sends. A bandwidth-limited link (no traffic shaping available). Several players joining at once. A
  dimension change and death/respawn while columns are compressing (the code paths drop those jobs via
  `TrackedChunk.removePlayer`, but no run exercised them). StationAPI builds: the sender does not depend on
  RetroAPI's widened 51 and should work unchanged, untested.

The final build (with the bench's climb fix) was re-run once: r9 complete 3.1 s, server fill 3.0 s, main
thread 0.015 ms per column; its flight was mostly blocked by the server's collision correction (a tree over
the spawn point, a bench artifact also seen in three earlier runs with either sender), so the flight figures
above come from the runs before it, with the same sender code.

Benchmark harness: `/tmp/claude-1000/s/388706303089/scratchpad/chunks/run.sh` (and `batch*.sh`,
`summ.py`), scratch only.
