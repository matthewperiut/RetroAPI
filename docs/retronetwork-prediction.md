# RetroNetwork prediction: making a 100 ms server feel local

Package: `com.periut.retronetwork.predict` (part of the RetroNetwork module; excluded from `-Pstandalone`
together with RetroTweaks). The transport fixes in RetroNetwork (writer-thread sleeps, Nagle, flushing,
tracker intervals) are a separate piece of work and are not described here.

The goal: at about 100 ms round trip, breaking, dropping, hitting, placing and using things should look
and sound instant, while the server stays authoritative. Every prediction either ends up matching the
server or is rolled back to the server's state without a visible pop.

---

## 1. Survey

### 1.1 What vanilla Beta 1.7.3 already predicts

The multiplayer client (`MultiplayerInteractionManager`) runs most of singleplayer's logic on its own
world, sends the packet and lets the server correct it. `ClientWorld` writes made by the client (not by
packets) record a `BlockReset` that puts the old block back after **80 ticks (4 s)** unless a server
packet for that position arrives first (`setBlockWithMetaFromPacket`, chunk delta and chunk data all
call `clearBlockResets`).

| Action | Client today | How the server corrects it | Where it pops |
|---|---|---|---|
| Block break | `breakBlock` sets air locally, plays the 2001 effect, damages the tool | `BlockUpdate` of the pos (always for `action 2` if the block is still there; ChunkMap flush when it breaks) | (a) Server defers the break (`continueMining` with `f < 0.7`, it breaks later in `update()`): the server first sends the **old block back**, then air, so the block reappears and vanishes again. (b) Silent rejects (more than 6 blocks away): the block comes back only after the 4 s BlockReset. (c) Block entity data (sign text, RetroAPI synced BEs) is lost on rollback. |
| Drops from breaking | none, they are server entities | spawn packet | appear one RTT plus up to one tracker tick late |
| Place block (`useOnBlock`) | runs locally, `count--` | `BlockUpdate` of the clicked pos and the adjacent pos, slot update | fine unless the server disagrees |
| Doors, levers, buttons, trapdoors | `Block.onUse` runs locally (meta flip, 1003 sound) | `BlockUpdate` of the pos | buttons stay down until the server's release (scheduled ticks do not run on the client) |
| Drop item (Q) | **only sends `PlayerAction 4`**; nothing changes locally | slot update, then item spawn | the hotbar count and the thrown item both lag a full RTT |
| Attack entity | `player.attack(target)` locally, but `LivingEntity.damage` returns at once when `isRemote` | `EntityStatus 2` (red flash, hurt sound), velocity | no red flash, no sound and no knockback for one RTT |
| Inventory clicks | `onSlotClick` locally, with a transaction id | ack accepted, or rejected followed by a full window resend | a reject resends the whole window |
| Bucket | `use` runs locally (fluid set, stack swapped) | block update, slot update | fine |
| Bow / snowball / egg | sound locally, projectile `if (!isRemote)` | entity spawn | the projectile appears one RTT late |
| Eating | `count--`, `heal` locally | `HealthUpdate` | fine |
| Minecart / boat placement | `count--` locally, entity server-only | spawn packet | the vehicle appears late |
| Sign | placed locally, editor opens locally | `UpdateSign` | fine |
| Item, sand, TNT, arrow motion | client simulates physics; `Entity.setPositionAndAnglesAvoidEntities` **snaps** to every tracker update (items every 20 ticks) | position packets | visible jumps every second on moving items |
| Mobs and players | 3-step lerp (`LivingEntity.bodyTrackingIncrements`) | position packets every 2 to 3 ticks | stutter when packets bunch up |

### 1.2 What RetroAPI and RetroTweaks already do

- **Keyed sounds** (`sound.sync.ClientSoundSync`, `RetroSoundAuthority`, `docs/sound_api_ext.md`): a client
  prediction per key, server ownership through `SYNC`, rollback after `predictionTimeout`. This is the model
  the block and entity framework copies: one key per prediction, any server word about it wins, timeout
  equals rollback.
- **World sounds** (`RetroWorldSounds.playFromServer(excluded = actingPlayer)`): the acting client predicts
  and the server sends to everybody else. Prediction code must keep that rule (never play a sound locally
  that the server will also send to this player).
- **Creative slot sync** (`GameModeNetworking.setCreativeSlot`): "do it locally, tell the server, the server
  checks and overwrites". Same shape as everything below.
- **Flight toggle**: asked and done at once; the server answer overwrites.
- **RetroBlockData** sync: written locally on both sides; the server pushes `BLOCK_DATA` for post-load
  changes. There is no rollback, so a rejected client write stays wrong until the chunk is resent.
- **RetroTweaks `EntityJitterMixin`**: remote living entities ignore their own client physics (the server
  owns their position), so client-side knockback is not visible on mobs. Hit feedback therefore predicts the
  flash and sound, not the push.
- **`MultiplayerMiningDelayFixMixin`**, **`PlayerDropStackMixin`** (Ctrl+Q drops via two slot clicks): both
  coexist with prediction (Ctrl+Q is left to RetroTweaks).

### 1.3 Pack mods

Paths relative to `mods/`.

| Mod | Laggy today | Safe to predict | Must stay server-only |
|---|---|---|---|
| **IC2** | Wrench rotate (`ItemToolWrench.java:55`, server-only); GUIs open after a round trip (`BlockMultiID.java:84`) | Wrench rotate (`setFacing(side)`, deterministic). Placement facing is **already** predicted (`BlockMultiID.java:119`) | Wrench dismantle (RNG drop rate, EU cost), energy net, crops, reactor, `active` |
| **IC2 Advanced Machines** | as IC2 | already predicts facing (`BlockAdvancedMachines.java:97`) | everything else |
| **MFFS** | MFD wrench rotate/pop server-only (`ItemMFD_wrench.java:17`); GUIs | rotate to clicked side | field power, zapper damage, projector cores, the dismantle drop |
| **ComputerCraft** | monitor facing and merge arrive late (`BlockPeripheral.java:186`) | monitor meta/dir | merge (`contract`/`expand`), terminal, Lua, turtle movement |
| **BuildCraft engines** | wrench `switchOrientation` server-only; piston jumps when a late sync overwrites `progress` (`TileEngine.java:317`) | `switchOrientation`; smooth piston progress instead of overwriting it | energy, strokes |
| **BuildCraft pipes** | items in transit **snap** on correction (`PipeTransportItems.handleItemPacket`, `setPosition`) | correction smoothing (same error-decay as item entities); route is already shared (`resolveDestination`) | extraction, inventory insertion, `deterministicRandomization` |
| **BuildCraft quarry** | arm jumps once per mined block (synced `speed` is 0, `TileQuarry.java:92`) | client extrapolation of the head toward `target` | `findTarget`, digging, drops |
| **RedPower** | covers/panels appear a round trip late (`ItemMicro.java:112`); broken parts vanish late (`BlockMultipart.java:234`) | cover add (mask bit, `canAddCover` already runs on the client), part removal | drops, machine inventories, wiring |
| **EE2** | area mining, catalyst craters and transmutation appear all at once a round trip late | the set of affected blocks (`EETools` shapes and the transmutation table are deterministic) | droplist, fuel, charge, cooldown, EMC, `dropAtBlock` (RNG) |
| **Simple Backpack** | GUI opens a round trip late (`BackpackItem.java:48`) | open the screen locally from the stack's component (`SimpleBackpackClient.java:24` already builds the inventory) | contents changes |
| **Clad Blocks** | right-click cladding is not predicted (`CladInteraction.java:62`); placement prediction has no rollback | already predicts placement camo (`CladBlockItem.java:161`); needs a snapshot of RetroBlockData to roll back | dropping the old cladding |
| **Railcraft** | none worth fixing (gate already toggles locally) | | track logic, cart linking |
| **Wrenches (all)** | rotation waits a round trip | rotation | dismantle (drops) |

Two patterns cover nearly all of it: **"mutate a few positions now, keep the result unless the server says
otherwise"** (wrenches, covers, cladding, EE2 shapes, facing) and **"spawn a ghost entity now, hand it over
to the server's entity later"** (drops, projectiles, vehicles). Both need the same plumbing: a sequence
number, a server barrier, and a snapshot to roll back to.

---

## 2. Design

### 2.1 Negotiation and vanilla compatibility

- Two OSL channels: `retronetwork:predict` (client to server) and `retronetwork:predict_ack` (server to client).
  OSL's handshake only marks a channel ready when **both** sides registered it, so
  `ClientPlayNetworking.isPlayReady(PREDICT)` is the negotiation. No new vanilla packet ids, no change to
  the login marker.
- A RetroAPI server refuses clients without RetroAPI (`RetroWire.SERVER_MARKER` / `CLIENT_MASK`), so the
  "vanilla client on a RetroAPI server" case does not exist. A RetroAPI server running a RetroAPI build
  **without** RetroNetwork (standalone) simply never registers the channel, and the client falls back.
- **RetroAPI client on a vanilla, Poseidon or CraftBukkit server** (`RetroWire.serverExtended() == false`, and
  the channel is never ready):
  - block breaks keep vanilla behaviour (local air plus BlockReset);
  - drops use the **heuristic handoff** (match the spawn by stack and distance; vanilla packet sent);
    togglable with `dropsOnVanillaServers`;
  - hit feedback and entity smoothing are purely client-side and work everywhere.
- Singleplayer has no server and no prediction: every hook checks that the world is a `ClientWorld`.

### 2.2 The predicted action

```
PredictedAction {
    int seq;                 // per connection, increasing, varint on the wire
    int type;                // BREAK, DROP, USE (mods), ...
    long sentTick;           // client tick, for timeout and RTT
    List<BlockSnapshot> blocks;   // positions this action predicted
    ...type data (ghost entity, item signature)
}
BlockSnapshot { x, y, z, prevId, prevMeta, prevBlockEntityNbt, predictedId, predictedMeta,
                serverTouched, serverId, serverMeta }
```

Lifecycle:

1. **Local apply.** The client snapshots every position it is about to change, applies the change
   (vanilla's own code does that for breaks), and registers the action.
2. **Send.** `predict` packet: `varint type, varint seq, payload`. It is sent *after* any vanilla packet for
   the same action, so the server has already run vanilla's handler when it reads it (OSL runs listeners on
   the main thread, in stream order).
3. **Server barrier.** The server queues `(seq, readiness check)` and sends `predict_ack(seq, payload)` at the
   end of `PlayerManager.updateAllChunks()` in the first tick where the action is *settled*. Because the
   ChunkMap has flushed by then, **every block change caused by the action precedes its ack on the
   wire**. Readiness for a break: the server is not still mining that position with the block unchanged
   (`ServerPlayerInteractionManager.mining`) and every world packet queued for that player (block changes, chunk columns) has been written, so the ack cannot overtake the block change it vouches for; timeout 40 ticks.
4. **Server writes during the window.** Every server write to a predicted position (BlockUpdate, ChunkDelta,
   region chunk data; detected through `ClientWorld.clearBlockResets`, which all three call) is recorded as
   that position's *server state*. After the network tick (before any frame is drawn) the predicted state
   is put back, so a stale "old block" packet cannot flash on screen.
5. **Ack: reconcile each position.**
   - Server wrote it: the last server state wins (apply it if it differs from what is shown), **except** a
     server state equal to the pre-prediction block on a break that the server confirmed (that is the
     stale `action 2` resend, and the air that followed has already been applied).
   - Server did not write it: the server did not make that change, so **roll back** to the snapshot,
     including the block entity's NBT.
   - Clear the vanilla BlockReset for the position either way.
6. **Timeout** (client side, 70 ticks): resolve as if acked. Disconnect or world change: drop everything.

There is no separate "reject" message for blocks: "the server's barrier passed and it never wrote this
position" *is* the reject. That also covers servers that reject silently (distance check).

### 2.3 Blocks: break prediction

- Hook `MultiplayerInteractionManager.breakBlock` (both the instant-break and progress-complete paths go
  through it). Snapshot id, meta and block-entity NBT before vanilla sets air.
- Payload: `x, y, z, brokenId`. The server checks readiness as above.
- Result: no reappear/vanish flicker when the server defers the break; an exact, immediate rollback when
  the server refuses; sign text and synced block-entity data survive a rollback.
- Extended state (RetroStates xmeta, RetroBlockData) is not snapshotted: on a rollback the server's own
  resend carries it (RetroAPI's block update and state sync), so a missing value self-heals within a packet.

### 2.4 Entities: drop prediction and handoff

- Hook `MultiplayerClientPlayerEntity.dropSelectedItem`. Locally: remove one item from the selected slot,
  spawn a **ghost** `ItemEntity` at the server's spawn point (`minY + 1.32`, the server-side eye height
  formula, not the client's) with vanilla's throw velocity, `pickupDelay = 40`.
- RetroAPI server: the client sends `DROP(seq, vx, vy, vz)` **instead of** `PlayerAction 4`. The server runs
  `dropSelectedItem()` while capturing the spawned `ItemEntity`, adopts the client's velocity if it is within
  tolerance of what the server computed (same yaw/pitch formula, bounded jitter), and acks with the entity
  id, or `-1` if nothing was dropped.
- Handoff, when the server entity's spawn packet arrives (the ack always arrives first; acks go out before
  the entity tracker ticks): copy the ghost's position, previous positions, velocity, age, spin and
  `onGround` into the server entity, then remove the ghost. Both sides simulate the same physics from the
  same start, so later tracker corrections are tiny and get smoothed (2.6).
- Vanilla server: the client still sends `PlayerAction 4` and matches the first item spawn with the same
  item, damage and count within 2.5 blocks of the ghost's origin and within 40 ticks.
- Reject or timeout: the ghost is removed and the server's slot update restores the hotbar.

The same ghost-and-handoff path predicts bows, snowballs, eggs, fishing bobbers, minecarts and boats, and mod
projectiles and carts (`GhostEntities`; ghosts unclaimed after 40 ticks are removed); only the matching key
differs (entity type instead of stack):

- Vanilla types match on the vanilla spawn packet's type; mod entities on RetroAPI's spawn packet, by class
  (`EntitySpawnClient.spawnListener`, called once the entity has its owner, tracker data and extra data).
- Same owner when the packet names one; the spawn point within 2.5 blocks of the first 3 ticks of the ghost's
  launch path (the server's copy can tick once before the tracker sends it); among several candidates
  (scatter laser, blunderbuss, volleys) the closest launch direction.
- A projectile hands over position and angles and keeps the server's velocity when the packet carried one (the
  server's own random spread); its later corrections are carried forward by a lead of the ghost's age less the
  ticks the spawn was already along the path. Mod projectile classes are registered for smoothing on their
  first ghost. A vehicle gives way to the server's.
- A ghost already gone when its server entity arrives (it hit something, or a bobber was reeled in at once)
  takes the server's client copy with it, so the shot is not seen twice.

Mods ghost through `RetroPrediction.ghost(entity, dy)` (2.8) from the client branch of their item code, and only
where the client can tell the server will fire: the ammo, charge, mode and reload state it sees (see Round 4).
A ghost runs its normal client tick, so it can only do what the client copy of the server's entity already
does; every pack entity involved keeps blocks, explosions, fire, damage and drops behind `!world.isRemote`.

The fishing bobber needs one more piece: the server's spawn packet carries no owner, so a vanilla client never
links a bobber to its player (no line is drawn and the rod never reels in locally). The cast ghost links itself
as the player's `fishHook`, the server's bobber takes the link over at handoff, and a reel-in on the client only
takes the bobber away (`FishingBobberReelGhostMixin`: the vanilla body would pull the hooked entity and spawn a
caught fish on the client); the catch, the pull and the rod damage come from the server. A bobber the server
removes clears the link.

### 2.5 Hit feedback, knockback and being hit

Hit feedback is cosmetic, needs no packets and works on every server:

- On `attackEntity` against a `LivingEntity` that is alive and out of its hurt cooldown
  (`hearts <= maxHealth / 2`, the same check the server makes): set `hurtTime`, `damagedTime`, `hearts`,
  the walk-swing, and play the target's hurt sound at once.
- **Other players** (`hitFeedbackPlayers`): only when the server said PvP is on. The client cannot see the
  server's `pvp` property, so a RetroNetwork server answers a one-off `INFO` request on the predict channel
  with it. On vanilla and older servers the answer never comes and hits on players
  are not predicted (the server's own status still shows them a round trip later).
- When the server's `EntityStatus 2` arrives within 20 ticks, apply it without its sound (that sound already
  played). If it never arrives (the server rejected the hit) the flash has simply ended; nothing to roll back.
- **Knockback** (`knockback`, `client.RemoteMotion`): on a predicted hit the server's impulse
  (`LivingEntity.applyKnockback`: 0.4 away from the attacker; up, half the current vertical motion plus 0.4,
  capped at 0.4, which for a mob on the ground is 0.3608) is simulated with the server's friction (0.546 on the
  ground, 0.91 in the air) and gravity, giving a path `K(t)`, stopped by blocks. The target is drawn at
  `lerped + K(t) - L(t)`, where `L` is what the lerped position will show of the knockback: nothing until a
  position packet shows the target lifted, then the client's own lerp (each packet resets the steps, each tick
  moves 1/steps of the way) run on `K` at the target's measured packet interval and steps. So the target moves at
  once, follows the server's arc (same peak, lands where it lands) and hands over without a jump, whatever the
  latency and update rate. A hit the server confirms but whose lift never shows, or that status 2 does not
  confirm in time, has its offset faded out (x0.65 per tick), and the drawn height never goes below both where
  it was hit and where the server has it. The offset is taken off before the entity's tick and put back after
  it, so the vanilla lerp and `EntityJitterMixin` keep owning the server position; the real `x/y/z` carry it,
  so the crosshair hits what is drawn. The round trip is measured from hit confirmations (3 ticks until the first
  one). An earlier version assumed a fixed delay (`K(t) - K(t - D)`) and a 0.4 lift: the real lerp smooths and
  shifts the server's arc, so that drew a pig up to 1.9 blocks high (0.97 in singleplayer) and then up to 0.9
  blocks into the ground.
- **Being hit**: the server sends status 2 and the knockback velocity in the same tick and the health update
  later in its tick, so they often land a tick apart and the health update restarted the camera tilt
  (`hurtTime = 10` again). `singleHurtTilt` (`client.HurtTilt`) keeps a running tilt: the server gives no new
  hurt within its 10-tick cooldown, which is exactly as long as the tilt. Only the timer is kept: the tilt
  divides by `damagedTime`, and an earlier version that also shortened it restarted the curve at its end, a
  visible double jiggle. The hurt sound only comes from status 2, so it plays once.
- **Mob hurt and death sounds** (`singleDeathSound`, `client.MobSounds`): singleplayer plays one hurt sound per
  hit and, on the killing blow, the death sound only. A Beta server sends a killing blow as status 2 and status 3
  in the same tick, and the client plays the hurt sound for one and the death sound for the other, so every
  multiplayer kill played both: a chicken, cow, sheep, skeleton or slime (hurt and death are the same sound)
  sounded twice. A predicted hit made it more audible, since its hurt sound plays at the click and the death
  sound a round trip later, past RetroTweaks' 50 ms duplicate merge. Now a status-2 hurt sound is played at the
  end of the frame's packets unless status 3 followed; when a hurt sound already played in the last 20 ticks (a
  predicted hit), the death sound is skipped if it is the same sound, otherwise the hurt sound is stopped and
  the death sound plays.
- **Hurt direction** (`hurtDirection`, `HURT` on the predict channel, `mixin.server.PlayerHurtDirectionMixin`):
  the tilt leans away from what hit you (`damagedSwingDir`: the attacker's direction minus your yaw, or 0 or 180
  at random with no attacker). Beta's server computes it in `damage()`, but in multiplayer the client only gets
  status 2, which sets it to 0, so every hit tilted the same way. A RetroNetwork server now sends it right after
  status 2, as modern does with `ClientboundHurtAnimationPacket` (1.19.4+, `yaw` of the damage source); against
  other servers the client stays vanilla. The knockback velocity is applied by the player's next tick after the packet; it is
  never lost or doubled (one velocity packet per hit, measured).

**Modern Minecraft for comparison** (26.1 source): the attacker predicts nothing: `MultiPlayerGameMode.attack`
sends the packet and runs `Player.attack`, but on the client `hurtClient` returns false, so no flash, sound or
knockback happen until `ClientboundHurtAnimationPacket` / `ClientboundDamageEventPacket` and
`ClientboundSetEntityMotionPacket` arrive. Knockback is server-authoritative and reaches a remote entity as a
motion packet; the client runs the entity's movement and `InterpolationHandler` adds that local movement to the
interpolation target. Beta's client cannot do that here (`EntityJitterMixin` cancels remote movement because
client physics fought the server's positions), and Beta's knockback is large (about 1.5 blocks), so a round trip
of nothing is very visible. We deviate from modern by predicting both, kept safe by the cooldown check, PvP
gating, the self-cancelling `K(t) - L(t)` offset and the fade on rejection.

### 2.6 Entity interpolation and extrapolation

- **Client-simulated non-living entities** (`ItemEntity`, `FallingBlockEntity`, `TntEntity`, plus anything a
  mod registers): their own physics already *is* extrapolation. A tracker correction no longer snaps:
  the error is stored and 35 % of what remains is applied each tick (about 8 ticks to settle), while
  physics keeps running. Errors over 4 blocks still snap (teleports).
- **Living entities** keep vanilla's lerp but with adaptive steps, implemented as `AdaptiveLerp`: the lerp
  steps are set to the measured packet interval of each entity plus one (clamped 3 to 10: at least modern's fixed 3, so every-tick updates that arrive 0 or 2 per tick still move evenly; up to 10 so far-tier mobs updated every 6 to 9 ticks do not pause) so bunched packets do
  not stall and then jump. Modern does the same for remote players' motion (`RemotePlayer.lerpMotion` uses
  `updateInterval + 1` steps; position interpolation is a fixed 3).
- **Lead** (`lead`, off by default, `client.RemoteMotion`): the lerped position trails the last packet, so remote
  mobs and players can be drawn 2 ticks ahead along their last packet-to-packet velocity, capped at 0.5 blocks and
  eased halfway each tick. Measured, it cut the drawn delay of a strafing player by about 50 ms but added
  frame-to-frame jumps at stops and turns (snaps 0 to 8 at 100 ms, 19 at 150 ms), so it is opt-in. Modern does not
  lead either: it draws remote entities purely interpolated.
- **Near mobs every tick** (server, `NetConfig` `nearMobsEveryTick`, on): vanilla Beta reports a mob every
  3 ticks (modern too: `ServerEntity` `updateInterval` 3), so a remote pig walks in 3-tick segments, and its limb
  swing, which the client derives from per-tick movement (`walkAnimationSpeed` from `x - prevX`), pulses. With this
  on, a mob within Entity Tracking's Near Radius (default 32) is reported to that player every tick; farther
  players keep the tracking module's tiers. It goes through the tracking module's `PerPlayerTracking.nearInterval`
  seam, so each watcher's own base keeps the relative moves exact. On that tier any head turn of 1/256 or more is sent (modern's
  tolerance) instead of vanilla's 8/256 (11.25 degrees; `PerPlayerTracking.nearTurn`), riding on the move packet
  for 2 more bytes. Plain vanilla packets: vanilla clients benefit too. Deviation from modern, which keeps 3 ticks; Beta has no client-side movement smoothing to make up for it.
- **Late packets**: if the lerp runs out before the next packet, the lerped position keeps moving along the last
  velocity for at most 2 ticks (and 0.5 blocks including the lead), and the next packet's lerp starts from
  there, so the error decays over the lerp steps (modern's `InterpolationHandler` also starts each
  interpolation from the current position).
- **Player update interval** (server, `NetConfig` `server.playerUpdateInterval`): vanilla and modern send a
  player's position to others every 2 ticks; 1 halves the wait before a move goes out. Plain vanilla packets
  (7 to 9 bytes per watcher per tick), so vanilla clients benefit too.
- Minecarts and boats already lerp (they override `setPositionAndAnglesAvoidEntities`).

### 2.6.1 Hit registration

The Beta server accepts an attack when the target is within 6 blocks centre to centre and its eyes can be seen
(`handleInteractEntity`). Modern checks the eye-to-bounding-box distance against the attack range plus a fixed
3-block buffer (`isWithinAttackRange(..., 3.0)`), also with no rewind. The client reaches 3 to 4 blocks, so at
150 ms (a player walks 0.65 blocks in that time) the server's own tolerance already covers the desync; no
server-side lag compensation is added (see the measured acceptance in section 4).

### 2.7 Inventory

Vanilla already predicts clicks with transaction ids. The reject path is handled by RetroNetwork's sync module
(`com.periut.retronetwork.sync`, `ClickPredictions` / `ClickCorrection`, config `sync.client.clickPredictions` and
`sync.server.clickCorrection`): the client sends its predicted slots with every click, and the server answers
a disagreeing click with slot updates for only the slots (and cursor) that differ, without the reject, the
whole-window resend or vanilla's click pause. On a RetroNetwork server the "reject, then full window" case no
longer happens, so reject diffing (priority 13) is covered there and prediction adds nothing of its own.

Against a server without the sync channel the full resend remains, and a client-side diff would not change
what is drawn: slots render their contents, and the held-item renderer already ignores a new stack object with
the same id and damage (`HeldItemRenderer.tick`), so keeping old objects for equal stacks gives no visible
difference. The clicks the server drops while it waits for the client's ack cannot be fixed client-side.
The `DROP` path keeps the hotbar consistent by predicting the count change locally and accepting the server's
slot update as confirmation.

### 2.8 How mods declare a predictable action (API)

```java
// Client side, inside the code path that already runs on the MP client (onUse / useOnBlock / a wrench):
RetroPrediction.blocks(world, positions, () -> { /* the same deterministic code the server runs */ });
```

`RetroPrediction.blocks` is a no-op wrapper in singleplayer and on a server without the predict channel
(the code runs as it always did). On a RetroAPI server it snapshots `positions`, runs the action, and sends
a `USE` barrier. The server answers the barrier at the end of the tick in which it handled the vanilla
interact packet; reconciliation is exactly 2.2, so the mod writes no network code and no rollback code.

Rules for what may go in the lambda:

- deterministic world writes only: block id and meta, facing fields, cover masks, RetroBlockData;
- no RNG, drops, inventory changes, energy, EMC, or sounds that the server also sends to this player;
- guard everything else with `if (!world.isRemote)` as today.

Blocks and items can also opt in declaratively, so the vanilla client path predicts them without the mod
calling anything:

```java
RetroPrediction.smoothEntity(Class<? extends Entity> cls);   // error-decay instead of snapping
RetroPrediction.predict(world, positions, action);   // like blocks(), but does nothing (returns false) when not predicting
RetroPrediction.openScreen(player, guiId);           // open a RetroGuiRegistry screen before the server's open_gui
RetroPrediction.smoothing();                         // whether entity smoothing is on (for mod-side smoothing)
RetroPrediction.ghost(entity, dy);                   // client branch of a spawn: show it now, hand it to the server's
```

`ghost` takes an entity built with the server's own constructor in the client world, moved up by `dy` to where
the server's copy starts: a client player's `y` is its eye and its `getEyeHeight()` 0.12, a server player's are its
feet and 1.62, so a constructor that starts at `y + getEyeHeight()` needs `(minY + 1.62) - (y + getEyeHeight())`.

`predictableUse(Block)` was dropped: every pack hook turned out to be an item use or an `onUse` with its own
guards (facing checks, cover-fit checks, fuel), so each needs explicit client code anyway.

Mods do not link against RetroNetwork: each predicted mod carries a small `PredictBridge` that finds
`RetroPrediction` by reflection, so the same jar runs on a standalone RetroAPI (no prediction) and compiles
against RetroAPI 0.5.3. The snapshot also covers RetroBlockData; a server BE sync or block data sync for a
predicted position counts as the server's word for that part (no NBT / data restore).

### 2.9 Config (`networking.prediction` in `config/retrotweaks.json`, all client-scope)

| Option | Default | Effect |
|---|---|---|
| `enabled` | true | master switch |
| `breaks` | true | break barrier and rollback (RetroNetwork server only) |
| `drops` | true | local drop, ghost and handoff |
| `dropsOnVanillaServers` | true | heuristic handoff when the server lacks the channel |
| `hitFeedback` | true | immediate flash and sound on hit |
| `hitFeedbackPlayers` | true | the same on other players, only when the server said PvP is on |
| `knockback` | true | predicted knockback on the mob or player you hit (`RemoteMotion`) |
| `extrapolate` | true | up to 2 ticks (max 0.5 blocks) of motion through a late packet for remote mobs and players |
| `lead` | false | draw remote mobs and players 2 ticks ahead along their velocity (max 0.5 blocks); less smooth |
| `singleHurtTilt` | true | the health update of a hit does not restart the camera tilt its status already started |
| `singleDeathSound` | true | a killing blow plays the mob's death sound once instead of hurt plus death |
| `hurtDirection` | true | the camera hurt tilt leans away from the attacker, as in singleplayer (RetroNetwork server) |
| `smoothEntities` | true | error-decay for item, sand, TNT, arrow, snowball and egg corrections; BuildCraft pipe items |
| `groundedSmoothing` | true | items, sand and TNT: drop the tick-offset part of a correction (along the velocity) and collide the glide with blocks, so landing items never sink into the ground and bounce out |
| `modActions` | true | `RetroPrediction.blocks/predict` from mods (wrenches, covers, cladding, EE2 areas) |
| `ghosts` | true | local arrow, snowball, egg, fishing bobber, minecart, boat and mod projectiles / carts (`RetroPrediction.ghost`, RetroAPI minecart items), replaced or handed off on spawn |
| `adaptiveLerp` | true | mob and player lerp steps follow the measured packet interval |
| `localScreens` | true | chest and RetroGuiRegistry (backpack) screens open locally, adopt the server's window |
| `log` | false | logs every ack, handoff and rollback (also `-Dretronetwork.predict.log=true`) |

Server side, `networking.server` in `config/retrotweaks.json`: `playerUpdateInterval` (1 or 2, default and vanilla 2) sets how
often a player's position goes to other players; `nearMobsEveryTick` (default true) reports mobs to
players within the tracking Near Radius every tick (needs the tracking module's Per-Player Positions).

Simulated latency is RetroNetwork's own `Networking > Debug > Simulated Ping` (`networking.debug.simulatedPing`
in `config/retrotweaks.json`), which delays both directions in-process; prediction adds no second latency knob.

---

## 3. Priorities

Ordered by felt impact over risk. Items 1 to 12 are implemented and 13 is covered by the sync module (see section 4).

1. **Item drop prediction with handoff**: the most visible lag in vanilla (nothing happens for a whole RTT). Low risk, one item, server-confirmed.
2. **Item and falling-entity smoothing**: removes the once-a-second jump of every moving item. Client-only.
3. **Hit feedback**: makes combat feel responsive. Cosmetic, client-only.
4. **Break barrier and rollback**: fixes the reappear/vanish flicker and the 4 s ghost block; preserves block-entity data. Server-assisted.
5. **Debug latency**: needed to verify everything else.
6. Wrench rotation (IC2, MFFS, BC engines) through `RetroPrediction.blocks`: highest-traffic mod action, deterministic.
7. RedPower cover and part prediction; Clad Blocks right-click cladding with RetroBlockData snapshot.
8. Projectile and vehicle ghosts (bow, snowball, egg, minecart, boat) on the drop handoff path.
9. Pipe-item and quarry-arm smoothing in BuildCraft (same error-decay; quarry head extrapolation).
10. Adaptive living-entity lerp.
11. Predicted GUI opening (Simple Backpack first: the client already has the inventory), reconciling the window sync id when the server's open arrives.
12. EE2 area shapes through `RetroPrediction.blocks` (show the crater at once, drops stay server-side).
13. Inventory reject diffing: covered by `sync.ClickCorrection` (per-slot correction, see 2.7).

## 4. Implementation status

Implemented: priorities 1 to 4, 6 to 12 (13 is covered by the sync module, 2.7), and the `RetroPrediction.blocks` / `smoothEntity` API (5 is RetroNetwork's
Simulated Ping). Code in `src/main/java/com/periut/retronetwork/predict/`, mixins in
`retronetwork-predict.mixins.json`, excluded from `-Pstandalone` builds together with the
rest of RetroNetwork.

| Class | Role |
|---|---|
| `RetroPredict` (`retroapi` entrypoint) | config, channels, default smoothed types |
| `PredictChannels` | `retronetwork:predict` / `predict_ack`, type ids |
| `RetroPrediction` | public API (`blocks`, `predict`, `openScreen`, `smoothing`, `smoothEntity`, `isSmoothed`) |
| `server.PredictServer` (`retroapi-server`) | BREAK/DROP/USE handling, ack after `PlayerManager.updateAllChunks` |
| `client.PredictClient` (`retroapi-client`) | seq numbers, ack listener, per-tick and per-frame sweep |
| `client.BlockPredictions` | snapshots, held positions, settle/rollback incl. block entity NBT |
| `client.DropPredictions` | ghost item, slot sync, handoff (ack or heuristic), restore on reject |
| `client.HitFeedback` | flash and sound on hit, de-duplicated server status |
| `client.EntitySmoothing` | error decay with lead compensation for handed-off drops; for items, sand and TNT the part of a correction along the velocity (up to 3 ticks of motion, the server/client tick offset) is dropped and the glide collides with blocks, so a landing item is never pushed into the ground (which made push-out-of-block bounce it back up) |
| `debug.PredictBench` | scripted test (`-Dretronetwork.predict.bench=<frameDir>`), inert otherwise |
| `client.GhostEntities` | local projectiles and vehicles, handoff or replacement on the server spawn |
| `client.ScreenPredictions` | local chest / RetroGui screens, adopts the server's window, 60-tick timeout |
| `client.AdaptiveLerp` | per-entity packet interval average, lerp steps 2 to 6 |
| `debug.PredictBenchMods` | mod action script (`-Dretronetwork.predict.bench.suite=mods`) |
| `debug.PredictBenchServer` | server half of the mod script: `-Dretronetwork.predict.bench.feed=<class>:<energy>` feeds that block entity's `powerProvider` every tick (the quarry runs without engines); inert otherwise |

No `@Redirect`/`@Overwrite`. Cancels: `dropSelectedItem` (only when the prediction sent the drop itself),
`setPositionAndAnglesAvoidEntities` (only registered types, corrections under 4 blocks),
`processServerEntityStatus` (only status 2 within 20 ticks of a predicted hit), `cancelBlockBreaking`
(bench only).

### Verified (2026-12-09, pack mod set from ShaderTest, scratch copy of the test server, Xvfb, 100 ms simulated ping)

- Drop: hotbar count and thrown item change on the key-press tick (baseline with prediction off: count
  unchanged that tick, item first visible about 190 ms later). Server entity acked and handed over 1 to 2
  ticks later; first correction after handoff 0.07 to 0.19 blocks (0.7 to 0.8 before lead compensation),
  glided, not snapped.
- Break confirmed: `confirmed->server ... after 1t`, no reappear.
- Break refused (player de-opped, spawn protection): the stale "still there" packet was held, then
  `rollback->server` one round trip after the break.
- Hit: flash and hurt sound on the attack tick; server status 2 confirmed one tick later without a second
  sound. A hit during the target's hurt cooldown is not predicted (as the server ignores it).
- Item corrections (server item interval 5): 505 corrections over a run, median 0.2 and p90 0.8 blocks,
  all glided.
- Vanilla b1.7.3 server (`minecraft-server.jar`): joins, `protocol=false`; drops predicted and matched
  heuristically 2 to 4 ticks later; breaks use vanilla behaviour; no kicks or errors.

### Mod actions (2026-12-09, same setup, `-Dretronetwork.predict.bench.suite=mods`, prediction on vs `enabled=false`)

"Server" is when the server's answer became visible with prediction off; "predicted" is the first client tick
with prediction on (the change is made inside the click, the bench only polls once per tick).

| Action | Predicted | Server (off) | Outcome with prediction |
|---|---|---|---|
| IC2 wrench rotate (BatBox) | +1t (91 ms) | +2t (123 ms) | confirmed after 1t (BE sync) |
| MFFS MFD wrench | +1t (53 ms) | +3t (136 ms) | confirmed after 2t |
| BC engine orientation | +1t (43 ms) | +2t (125 ms) | confirmed after 1t |
| RedPower new cover / second cover | +1t (66 / 96 ms) | +2t (109 / 175 ms) | confirmed after 3t / 2t |
| RedPower part removal | +4t (229 ms, dig time) | +6t (289 ms) | confirmed after 2t |
| Clad Blocks cladding | +1t (55 ms) | +2t (143 ms) | confirmed after 2t (block data sync) |
| EE2 destruction catalyst, 3x3 | +1t (67 ms) | +1t (122 ms) | 9/9 confirmed after 3t |
| Snowball / egg / arrow | same frame | 111 / 114 / 102 ms | handed off 1 / 2 / 4t later |
| Minecart / boat | same frame | 140 / 121 ms | ghost replaced by the server entity after 1t |
| Chest / Simple Backpack screen | same frame (6 / 2 ms) | 185 / 126 ms | server window adopted after 4t / 3t |
| Mob lerp stalls (6 pigs, 400 ticks) | 18 of 2486 moving spans (0.7%) | 195 of 2166 (9.0%) | |

No rollbacks or timeouts in the run. ComputerCraft monitor facing was predicted and confirmed, but block placement
is already local in vanilla, so the bench cannot separate the facing change in the baseline. Frames:
on vs off for the catalyst, wrench and chest at about 50 to 150 ms after the click show the change only with
prediction on.

### Round 3 (2026-12-10, same setup: pack mods, scratch server, Xvfb, 100 ms simulated ping, `SUITE=mods`)

The mod script now also covers the EE2 dark matter hammer, shovel and pickaxe and the hyper catalyst (each
charged to level 1 through EE2's own charge key packet; the hyper catalyst at level 0), and a BuildCraft quarry
fed by `PredictBenchServer` that outputs through 8 stone pipes into a chest, sampled for 1200 ticks.

| Action | Predicted | Server (off) | Outcome with prediction |
|---|---|---|---|
| EE2 dark matter hammer, 3x3 | in the click | +2t (116 ms) | 9/9 confirmed |
| EE2 dark matter shovel, 3x3 dirt | in the click | +2t (120 ms) | 9/9 confirmed after 2t |
| EE2 dark matter pickaxe, 9-block iron ore vein | in the click | +2t (108 ms) | 9/9 confirmed after 2t |
| EE2 hyper catalyst, 3x3 | in the click | +2t (121 ms) | 9/9 confirmed after 2t |

| Quarry, 1200 ticks | Drill head moving ticks | Per-tick move p50 / p99 / max | Moves over 0.25 blocks |
|---|---|---|---|
| Old client (synced speed 0, `-Dretronetwork.predict.bench.quarryNoSpeed`) | 61 of 916 | 0.94 / 2.25 / 2.25 | 55 (one per mined block) |
| Speed sync, server head applied on every sync (two runs) | 1077 of 1126, 1096 of 1127 | 0.06 / 0.16 to 0.22 / 0.52 to 0.61 | 3, 2 |
| Speed sync, head kept when within a block of the server's (current) | 1120 of 1125 | 0.06 / 0.10 / 0.12 | 0 |

Pipe items (quarry output through stone pipes): 294 server corrections, p50 0.01, max 0.02 blocks, drawn moves
at most 0.02 blocks per tick, with or without smoothing. The client's own route and speed already match the
server's on a straight run, so the glide has little to do; it matters where the client's route guess was wrong
(a fork), and corrections over 2 blocks still snap.

No rollbacks or timeouts. The rest of the mod table above was rerun in the same run and is unchanged
(wrenches, covers, cladding, monitor, catalyst at +1t; projectiles, vehicles and screens in the same frame).
Mob lerp stalls: 0.0 to 1.9% of moving spans with prediction on (four runs) and 0.1 to 0.9% off (two runs), so the earlier
9% baseline no longer reproduces (entity packet timing has changed since); adaptive lerp shows no measurable
difference now.

Fixed in this round:

- **EE2 charged tools were not predicted after charging.** A charge level-up changes the stack's
  chargeTicks 10 -> 0 and chargeLevel + 1 in its `ee2:tag` component, but the damage value (level * 10 + ticks)
  stays the same. The server's `sendContentUpdates` only resends a slot whose id, count or damage changed
  (`ItemStack.areEqual` ignores components), so the client kept "level 0, ticks 10" and predicted nothing for
  the hammer and shovel (the server still dug the area a round trip later). `EEPredict.level` reads that state as
  the next level, which is what the server holds; the hammer and pickaxe client branches use it. The underlying
  sync gap (a component-only change is not resent until another field changes) is in RetroAPI's slot sync and
  affects any mod that stores state in stack components.
- **Quarry drill head jumps.** With the speed sync the head still jumped up to 0.6 blocks when a sync landed
  (the client runs at the server's last speed and starts half a round trip late). `TileQuarry.postPacketHandling`
  now keeps the client's head when it is within a block of the server's and heads for the new target from
  there; both stop at the same targets, so they never drift apart. Gated by `PredictBridge.smoothing()`.

Considered and left out:

- Mod projectile ghosts and the fishing bobber were left out here; Round 4 adds them.
- `predictableUse(Block)`: still no pack block whose `onUse` could be predicted without its own guards.

### Round 4: mod projectile and cart ghosts, fishing bobber (2026-12-10, same setup, 100 ms simulated ping)

Script: `debug.PredictBenchGhosts` (`-Dretronetwork.predict.bench.suite=ghosts`, also run at the end of `mods`).
Each action from its own cell; a refused use for each kind. "Ghost" is the ghost's own log line, written inside
the click (the frame rendered after the click shows it); "server" is when the server's entity arrived, which is
when it first became visible without prediction.

| Action | Client check before ghosting | Ghosts | Server entity | Outcome |
|---|---|---|---|---|
| IC2 mining laser, modes Mining, Low-Focus, Long-Range, Super-Heat, Explosive | mode switch key up; charge minus predicted spend >= mode cost | 1, in the click | 105 to 186 ms | handed off, spawn 0.02 to 0.03 blocks off the ghost's launch path |
| IC2 mining laser, Scatter | same | 25, in the click | 105 to 112 ms | 25 of 25 handed off, by launch direction |
| IC2 mining laser, Horizontal (click on a block) | mode 3, the server's height test | 1, in the click | 157 ms | handed off |
| IC2 mining laser, no charge | | none | none | nothing predicted |
| EE2 Evertide / Volcanite / Philosopher's Stone, R | none needed (the server's release cannot fail) | 1, in the key press | 106 to 125 ms | handed off |
| EE2 Hyperkinetic Lens R / left / right click, Catalytic Lens R | none needed | 1 each | 137 to 186 ms | handed off |
| EE2 Swiftwolf ring R / right click, Arcana right click (mode from damage), Ignition and Zero left click | none needed | 1 each | 102 to 141 ms | handed off (Zero: a vanilla snowball) |
| EE2 Archangel's Smite right click / left-click volley (5 arrows) | arrows or 14 dirt / sand / cobble, taken locally; nothing with a Klein Star | 1 / 5 | 101 to 128 ms | 6 of 6 handed off |
| EE2 Archangel's Smite, no ammo | | none | none | nothing predicted |
| Balkon javelin, spear, knife, crossbow, musket, blowgun, dynamite | the item's own client code (ammo, reload state), unchanged | 1 each | 117 to 163 ms | handed off |
| Balkon blunderbuss | same | 10 | 128 ms | 10 of 10 handed off |
| Balkon crossbow, no bolts | | none | none | nothing predicted |
| Railcraft TNT cart / work cart on a rail | the item's own rail check | 1 each | 110 / 147 ms | ghost replaced |
| Railcraft cart on bare stone | | none | none | nothing predicted |
| Fishing rod cast / reel in | no bobber out | 1 | 144 to 160 ms | handed off and linked: line drawn, reel-in removes the bobber locally |
| Fishing rod cast and reel in the same tick | | 1 | 175 ms | ghost already gone: the server's copy hidden, no second bobber |

No ghost timed out and none was left pending 30 ticks after its action in four runs. Every handoff started
within 0.05 blocks of the ghost's launch path, which checks each start height (`dy`) against the server: the
mining laser and EE's `Projectiles.launch` start 1.5 blocks higher on a server than their constructors give on a
client (their eye formulas add the server player's 1.62 eye height twice), Balkon's weapons and EE's ring shots
0.12 lower, EE's essences and the bobber at the same height.

First correction after handoff: at most one tick of flight (0 to 2 blocks for the 1 to 2 blocks per tick
essences and laser, 0.75 to 1.1 for spear, knife, javelin and dynamite, up to 3.6 for the 4-block-per-tick
bolt), glided by the smoothing. The lead was age + 1 ticks for vanilla ghosts; for mod projectiles it measured
one tick too long (two with the extra tick), so it is the ghost's age less one, less any ticks the server's spawn
was already along the path (0 in every run). Packet timing moves the remainder by a tick either way.

Changes:

- `RetroPrediction.ghost(entity, dy)` (2.8) and `GhostEntities` matching by class, owner and launch direction;
  `EntitySpawnClient.spawnListener` in RetroAPI core, called at the end of its modded entity spawn handler (the
  only change outside RetroNetwork; null unless RetroNetwork's client sets it).
- `RetroMinecartItemGhostMixin`: RetroAPI's `RetroMinecartItem` (Railcraft's carts) ghosts its cart like vanilla's.
- `FishingRodItemGhostMixin`, `FishingBobberReelGhostMixin`: the cast ghost, owner link and client reel-in.
- IC2 `LaserPredict`: the server's mode and charge test on the client. The mode switch and a shot that leaves
  the damage bar unchanged are component-only changes the slot sync does not resend, so the client mirrors the
  mode switch on its stack and keeps the charge its predicted shots spent per stack object (a stack the server
  sends replaces the object and the count). Charge the server adds from armor first only makes the client's
  estimate low. Known gap: shots fired within a round trip of a resent stack are forgotten by the new object,
  so a laser within a few shots of empty can be predicted once too often (the ghost then times out).
- EE2 `EEGhosts`: R and left click from `EEKeysClient.send` before the key goes out, right click from the items'
  client branches.
- Balkon's weapons: their item code already runs on the client (ammo, reload component, the stack shrinking);
  the client branch now ghosts what the server spawns. Knife and spear throwing obey the client's own
  `can-throw-knife` / `can-throw-spear` config, which is not synced; on a server that turns throwing off, the
  client already showed the knife leaving the hand, and the ghost times out.

### Round 5: combat, other players and nearby mobs (2026-12-10)

Setup: scratch copy of the test server, pack mods, two Xvfb clients (`-Dretronetwork.predict.bench.suite=combat`,
`.role=attacker|victim`, `.sync=<file>`; server `-Dretronetwork.predict.bench.heal=true` keeps players alive and
logs attack checks; `.trace=true` logs the knockback offset). The machine was heavily loaded (clients at 10 to 40
fps), so frame-level times are coarse. "Before" is the same build with `hitFeedbackPlayers`, `knockback`,
`extrapolate` and `singleHurtTilt` off (mob hit flash was already predicted); "after" had the lead on, which is
now off by default.

| Simulated ping | 0 ms before / after | 100 ms before / after | 150 ms before / after |
|---|---|---|---|
| PvP click to flash (median) | 64 / 23 ms | 152 / 24 ms | 222 / 27 ms |
| PvP click to visible knockback | 312 / 92 ms | 470 / 81 ms | 633 / 82 ms |
| Mob click to visible knockback | 181 / 110 ms | 298 / 82 ms | 370 / 118 ms |
| Hits on a strafing player accepted by the server | 30/30, 18/18 | 3/3, 26/26 | 27/27, 24/24 |
| Victim: camera tilt restarts per hit | 2/36 / 0/24 | 1/9 / 0/32 | 1/33 / 0/30 |
| Victim: knockback velocity applied after arrival | 24 / 38 ms | 29 / 36 ms | 34 / 42 ms |

One velocity packet per hit on the victim, none lost or doubled, before and after. Every server attack check
passed (no lag compensation needed). The predicted knockback hands over to the server's with a median 0.1 to 0.5
block correction (up to 1.4 on a strafing target). Remote player drawn delay (best fit): 240 / 190 ms at 0 ms,
330 / 280 ms at 100 ms with the lead, at the cost of more frame jumps (0 to 8 at 100 ms, 4 to 19 at 150 ms), so the
lead is now opt-in. `playerUpdateInterval` 1 against 2 was inconclusive under the load and stays 2.

Nearby mobs (`-Dretronetwork.predict.bench.suite=feel`, `.sp=true` for singleplayer; four pigs 2 to 7 blocks
away, 25 s, per-tick positions the renderer interpolates between, so independent of fps):

| | SP | MP 0 ms vanilla rate | MP 0 ms every tick | MP 100 ms vanilla rate | MP 100 ms every tick |
|---|---|---|---|---|---|
| Position packet gap | - | 3 ticks (71 %) | 1 tick (97 %) | 3 ticks | 1 tick (96 %) |
| Moving ticks drawn stalled | 3.0 % | 1.8 % | 0.1 % | 1.1 % | 0.0 % |
| Step-to-step speed change, p90 (fraction of local speed) | 0.55 | 0.79 | 0.42 | 0.91 | 0.43 |
| Limb amplitude second difference, p90 | 0.087 | 0.065 | 0.040 | 0.079 | 0.045 |
| Head held still while turning | 9.6 % | 33.5 % | 29.0 % | 39.5 % | 42 %* |

\* run with the 2/256 rotation threshold; the 1/256 one was measured at 0 ms only. With vanilla's 3-tick
interval a remote pig moves in 3-tick pulses (step change p90 0.8 to 0.9 against 0.55 in singleplayer, whose
pig AI also varies its speed); every-tick updates with a lerp of at least 3 steps bring that below
singleplayer. A first try with a 2-step lerp was worse than vanilla rate (stalled 4.5 to 9.8 %) because 1-tick
packets arrive 0 or 2 per client tick; the minimum of 3 fixed it. The head turns in visible holds in MP either
way: the remaining gap to singleplayer is the pig's look AI, which the server runs at server ticks while
singleplayer draws it directly.

Cost with 100 pigs within 12 blocks of one player (0 ms, server `-Dretronetwork.predict.bench.cost=true`):
entity movement packets 6.6 KB/s at vanilla rate, 19 KB/s every tick (about 125 bytes/s more per mob per
watching player); entity tracker 0.02 ms/tick before, 0.04 to 0.07 ms/tick after.

Vanilla b1.7.3 server with this build (`SUITE=vanilla`, 100 ms): joined, bench completed, normal quit, no kicks
or errors.

Not verified: hit feedback against a vanilla server (no `/summon` there; the code path needs no packets),
`RetroPrediction.blocks` from a real mod (the bridges use `predict`), CraftBukkit/Poseidon servers, the mods on a
standalone RetroAPI (the bridge's no-op path; the bench itself is not in the standalone build), forked pipe
routes, PvP hit feedback with server PvP off, near-mob updates with many players, a real human session.
