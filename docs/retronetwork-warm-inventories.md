# RetroNetwork warm inventories, local machine simulation, ComputerCraft terminals

Package: `com.periut.retronetwork.warm` (bundled with RetroNetwork, excluded from `-Pstandalone`). Config:
`networking.warm.server` / `networking.warm.client` in `config/retrotweaks.json`, Options > Configs... >
RetroTweaks > Networking > Warm Inventories. Mixins: `retronetwork-warm.mixins.json`.

Goal: at 100-200 ms ping, opening a chest, furnace or machine within reach shows its real contents on the first
frame, progress bars keep moving between server updates, and a ComputerCraft terminal opens and types as in
singleplayer. The server stays authoritative: nothing here changes what the server does with items.

---

## 1. Warm inventories

### 1.1 Negotiation

| Channel | Dir | Payload |
|---|---|---|
| `retronetwork:warm_hello` | c2s | `varint version (1), varint keepSeconds` - sent once per world when the channel is ready |
| `retronetwork:warm` | s2c | `byte flags` (bit 0: deflated), then the body (deflated: `varint rawLength` + zlib stream) |

Body: `byte radius, varint n`, then per entry `byte op, int x, short y, int z` and for `op 0` (put)
`varint blockId, utf guiId ("" = none), varint length, NBT bytes`; `op 1` drops the position.

The entry NBT is `{N: size, S: [{Slot: short, ...ItemStack.writeNbt}], BE?: blockEntity.writeNbt}`. Slots come
from `Inventory.getStack` (vanilla `Inventory`, so RetroAPI's `SidedInventory` and every modded inventory block
entity are covered, whatever their own NBT layout). `BE` is included only for classes with a registered predictor
(vanilla furnace built in; mods via `RetroWarm.registerPredictor`), because reading a block entity's full NBT on a
client copy is only known to be safe for those (a ComputerCraft turtle's `readNbt` would boot a computer).

The server sends nothing to a player that did not say hello: vanilla clients, standalone RetroAPI clients and
clients with the feature off get nothing new. A client on a server without the channel never sends hello and
keeps the existing behaviour (chest screen opens empty and fills on the server's window items).

### 1.2 Server: what is sent, budgets

Every `interval` ticks per player (staggered by entity id), `WarmServer` looks at loaded chunks around the
player and collects block entities that are `Inventory` within `radius` blocks (default 6: survival reach is
4, plus a margin for walking towards it). Per player it remembers, per position, the item signature and the
state signature last sent and when.

- **Only changed inventories.** An entry goes out when the item signature (id, count, damage per slot) differs
  from what that player was sent, or, at most every `stateInterval` ticks (20), when the full encoded entry
  or its GUI id differs (machine progress, energy, item components).
- **Coalesced.** Changes within an interval collapse into one entry with the latest state; one packet per player
  per interval, deflated when that is smaller.
- **Nearest first, bounded.** Candidates are sorted by distance; the player's allowance is
  `budgetKbPerSecond` (16) x interval; the nearest entry always goes, later ones wait for the next scan when the
  allowance is used (over-spend is carried as debt, so the long-run rate is the budget). Entries over
  `maxEntryKb` (16) are never warmed.
- **Not while open.** An inventory the player has open is skipped: vanilla's window sync covers it.
- **Forget.** A position the player has not been within radius of for the client's `keepSeconds` minus 2 s is
  forgotten (so a later visit re-sends it); a remembered position whose block entity is gone is dropped (`op 1`).
  Dimension change forgets everything.
- The mod GUI id for an entry is learned on the server: every `RetroGuis.openGUI` whose inventory is a block
  entity records `class -> gui id` (not for a sneaking player, whose click never opens early); the table is saved to `config/retronetwork-warm-guis.txt`, so it survives
  restarts. Without a learned id, or when the class opens more than one screen (engines, pipes), a mod machine is
  still warmed (its contents are known) but its screen is not opened early.

### 1.3 Client cache

`WarmCache`: position -> (block id, gui id, NBT, tick received, tick last within radius). Entries are dropped
`keepSeconds` (30) after the player was last within the server's radius of them, on world change and on
disconnect. Nothing reads the cache except the open path below, so a stale entry can at worst show a wrong
item for one round trip.

### 1.4 Opening from the cache

One client hook (`InteractionManagerWarmMixin`, a `@WrapOperation` on `Block.onUse` in
`InteractionManager.interactBlock`) runs after the block's client-side `onUse` returned true, on a multiplayer
client with a cache entry for that position whose block id still matches:

- **Chest** (single or double): the existing `ScreenPredictions.openChest` already put up an empty local chest
  screen; its slots are filled from the cache (both halves, in vanilla's `DoubleInventory` order; filled only if
  both halves are cached).
- **Furnace / dispenser**: a `FurnaceBlockEntity` / `DispenserBlockEntity` copy is built from the entry, the
  furnace caught up by the simulation (section 2), and the vanilla screen opened through
  `ScreenPredictions.openPrepared`, which adopts the server's window when its `OpenScreen` arrives (same class).
- **Mod screens** (entry has a gui id, player not sneaking, the click did not change the block, as a wrench does): `ScreenPredictions.openRetroGui`, then the screen's
  container inventory (first slot not backed by the player inventory) is filled slot by slot, and, for predictor
  classes, `readNbt(BE)` plus catch-up. `RetroWarm.onLocalOpen(guiId, hook)` lets a mod finish the screen
  (ComputerCraft points a turtle screen at the real turtle).

### 1.5 Reconciliation, no loss, no dupes

- The local screen takes no clicks or keys until the server's window is adopted (`ScreenPredictions`); clicks
  always carry the server's window id.
- On adoption the server sends its `InventoryS2C` (every slot) and properties; they overwrite the local slots
  silently. Items are never created or moved by the cache: a wrong cached slot is only drawn, and a click on it
  goes through vanilla's transaction check (and RetroNetwork's per-slot click correction).
- If the server never opens (another mod cancelled it), a mod screen closes when the server has answered the click
  (`ScreenPredictions.askServer`), any other after 60 ticks, as before.

## 2. Local machine simulation

`RetroWarm.registerPredictor(Class<?> cls, BiConsumer<Object, Boolean> tick)`; `tick(machine, complete)` advances
the client copy one tick. `complete` is true when catching up a cached machine (finish operations: move input to
output, take fuel), false while its screen is open and the server streams properties (the server's packet completes the
operation; the model only keeps the bar moving). Registered from common init (the server uses the registry to
decide which entries carry `BE`); the lambda only ever runs on the client. Lookup walks superclasses.

- **Catch-up on open**: the copy runs `min(age, 1200)` ticks, age = client ticks since the entry arrived.
- **While open** (`WarmSim`, client tick, multiplayer only): the open container's machine inventory is ticked
  with `complete = false`.
- **Vanilla furnace** (built in): vanilla's own rules: burn time down, fuel taken through `getFuelTime`
  (RetroAPI/RetroTweaks fuel hooks apply), cook time up while `canAcceptRecipeOutput` (RetroAPI's metadata smelting
  applies), `craftRecipe` at 200 when completing. Reconcile: `FurnaceScreenHandler.setProperty` for cook time
  keeps the local value when it is at most `toleranceTicks` (2) ahead of the server's (latency); otherwise the
  server's value is applied (snap). Burn time and fuel time are applied as sent.
- **IC2** (in the ic2 unit, `WarmBridge`): `TileEntityElectricMachine` (macerator, electric furnace, extractor,
  compressor, and the other 1.103 single-slot machines): progress advances while `canOperate()` and stored energy
  covers one step; overclocker rates applied; energy is not drained in the model (cable input is unknown, the
  server's value arrives with each property packet); `operate()` only when completing.

## 3. ComputerCraft

What benefits most, by how often it is done: (1) opening a computer or turtle (every interaction starts there),
(2) typing (dozens of round trips per command), (3) disk drive screen. Chosen:

1. **Terminal opens on the first frame.** The client already holds every loaded computer's screen: a client
   computer block entity asks for its terminal when created and the server sends every change to all players.
   So the cache is the client block entity itself (kept while its chunk is loaded, which covers walking away and
   back). `BlockComputer.onUse` on the client opens `GuiComputer` at once; the server's `OpenComputerGUI` for the
   same computer is then ignored. Turtles open through the warm path (their inventory is warm) and the
   `computercraft:turtle` local-open hook points the screen's terminal at the real turtle.
2. **Typing is local until Enter.**
   - Client: each key gets a sequence number and goes into a queue flushed as one packet (type 19,
     `KeysTypedByClient`: `x, y, z, lastSeq, key...` + one string of chars) at most once per tick (the first key
     after a pause goes at once, so a single key is never delayed).
   - Editing keys are applied at once to a **shadow** copy of the terminal (`TerminalEcho`): printable chars,
     backspace, delete, left/right, home/end, and up/down in `edit`. No Lua runs; it is text editing at the
     cursor. Two models, picked from the screen: `edit` (bottom line ends in `Ln <n>`; status line updated on
     up/down) and `read()` (shell and any prompt: insert/delete within the line, left/right bounded by the prompt
     and the text end; delete/home/end are no-ops as in `read()`; up/down is history, not predicted).
   - Any key the model cannot be sure of (Enter, Tab, Ctrl and anything with Ctrl held, history, line joins,
     reaching the screen edge where `read()`/`edit` would scroll) is sent unpredicted and freezes the shadow:
     nothing more is predicted until the server has caught up.
   - Server: keys are queued as Lua events; the last event of each key carries its sequence number and, when the
     Lua side has run it, `Computer` records it as acked. Terminal packets (type 3) now always carry
     `dataInt[9] = ack` and are also sent when only the ack moved (a program that does not echo).
   - Reconcile: while keys are unacked, server screens update the real terminal but the shadow is shown (no
     jitter behind typing). When the ack reaches the last sent key, the shadow is dropped and the server's screen
     shown; it normally matches. A program that did not echo, a different program, or a resize simply shows the
     server's screen at that point. No ack within 3 s (old server): shadow dropped. A client that never saw an
     ack-carrying packet does not predict at all.
   - Several players typing into one computer: the ack is per computer, so another player's keys can end a
     shadow early; the result is the correct server screen one round trip sooner than predicted, never a wrong one.
3. **Disk drive**: its slot is warm, and its gui id is learned, so the screen opens with the disk shown. Added in the
   second CC pass (all in `mods/computercraft`, server authoritative):
   - **Sneak-insert** (right-click with a floppy or record): `BlockPeripheral.onUse` on the client calls
     `TileEntityDiskDrive.predictInsert`: if the drive looks empty, the stack leaves the hand and the drive front
     lights at once, and the insert is remembered. The server always answers the clicking player with packet 20
     (`DiskInsertResult: x, y, z, accepted, contents`). Accepted: nothing to do (vanilla's slot update empties the
     hand anyway). Refused (drive was full, not a disk): the stack goes back into the hand slot if that slot is still
     empty, and the drive front takes the server's contents. Why an answer packet: on a refusal vanilla sends no slot
     update (the server's hand equals the stack the client sent), so without it the client would show an empty hand
     until the next inventory sync. No answer within 2 s (the server never ran `onUse`: spawn protection, reach): the
     hand is restored and the drive's state is re-requested. Only predicted against a server whose packet 8 carries
     `dataInt[4] = 1` (it sends packet 20), and only with the `terminals` switch on. Items are never created: the
     hand copy is drawing only; the server's inventory and its slot updates stay the truth.
   - **Caveat found by the bench:** with RetroTweaks' shift-placing on (`ShiftPlacingServerMixin` and the client
     `InteractionManagerMixin`), sneak + item in hand skips `Block.onUse` on both sides, so the sneak-insert path
     (1.2.5 behaviour) is never reached in this pack and the prediction above never runs; neither does the vanilla
     insert. Not verified in play.
   - **GUI slot clicks** already move items locally (vanilla click prediction, once the server window is adopted);
     the drive's stand-in slot now also shows its contents on the drive front (`ComputerCraftClient.standInDrive`,
     position from the last right-clicked drive), and the server's window contents overwrite it.
   - **Eject** (`disk.eject` from Lua, or a drive broken) is server-initiated: nothing client-side starts it, so it
     is not predicted; the front light (packet 8) and the item entity arrive one way-trip later.
4. **Monitors** (CC 1.41 has no `monitor_touch` and no monitor right-click: nothing to predict there). Screens are
   warm: `TileEntityMonitor` implements RetroAPI's `RetroSyncedBlockEntity`, so its layout (index, size, facing,
   text scale) and, on the origin block, the whole screen (a packet-3 body from `NetworkedTerminalHelper.fullPacket`)
   go out with the chunk. A monitor therefore shows current text on the frame its chunk lands, instead of blank
   for one round trip (its packet-5 request). Further changes still come as packets 3/17, sent to every player.
   The "cache" is the chunk itself: a monitor out of view range is dropped with its chunk and comes back, current,
   with the chunk, so no separate 30 s cache is needed. The first-tick packet-5 request is kept (it refreshes a
   stash RetroAPI applied late). Cost: the screen also rides vanilla's chunk region resends (10+ blocks changed in
   the chunk), up to ~12 KB for an 8x6 wall at scale 0.5.
5. **Turtle movement** (no Lua on the client; nothing in turtles is client-initiated, so no client-initiated
   prediction). The server sends packet 50 when a move or turn *starts*. Before, the block updates for a move leave
   at the end of the server tick and usually arrive after packet 50, which found no turtle at the new position and
   was dropped; the glide was picked up from a "grave" on the new block entity's first tick, so the old turtle
   vanished and the new one appeared at frame granularity (pops), and on a beta client the old block entity was
   never removed (a ghost turtle drawn where the turtle had been: the bench saw two turtles drawn on 191-430 of 600
   ticks). Now (`TileEntityTurtle`):
   - `predictArrival` (from `ComputerCraftClient.handlePacket`): packet 50 with a move for a position with no client
     turtle moves the client's copy from the neighbour behind it at once (block, block entity, terminal mirror,
     upgrades), removes the old block entity, and starts the glide from the server's start. The server's block
     updates follow and are identical (no-ops); ClientWorld's block resets restore both positions if they never come.
   - Client glides: move offset and turn angle run on their own channels (`updateClientGlides`); a move or turn that
     arrives before the previous glide finished continues from where the turtle is drawn (offset carried over in
     the same direction, angle taken from the drawn angle) and still ends in 8 ticks. A block entity starts its
     arrival glide once (`m_arrivalStarted`), whichever of packet 50 and the grave comes first.
   - `dropIfStale`: a client turtle block entity the chunk no longer holds is removed (no ghosts).

## 4. Config

`networking.warm.server` (dedicated server):

| Key | Default | Does |
|---|---|---|
| `enabled` | on | send warm inventories to clients that ask |
| `radius` | 6 | blocks around the player (2-16) |
| `interval` | 5 | ticks between scans per player (1-20) |
| `budgetKbPerSecond` | 16 | per-player allowance (1-256) |
| `stateInterval` | 20 | min ticks between state-only resends of one inventory (1-200) |
| `maxEntryKb` | 16 | larger inventories are not warmed (1-30) |
| `log` | off | `[RWARM]` per-player bytes every 10 s, and each entry sent |

`networking.warm.client`:

| Key | Default | Does |
|---|---|---|
| `enabled` | on | ask the server for warm inventories |
| `keepSeconds` | 30 | keep an entry this long after leaving its radius (5-300) |
| `openFromCache` | on | furnace, dispenser and mod screens open from the cache; chests filled (needs Prediction > Open Screens At Once) |
| `simulate` | on | local machine models (catch-up and open screens) |
| `toleranceTicks` | 2 | furnace cook time: keep a local value this far ahead of the server's |
| `terminals` | on | ComputerCraft: open terminals at once, local typing |

## 5. API (`com.periut.retronetwork.warm.RetroWarm`, reach by reflection)

- `registerPredictor(Class<?>, BiConsumer<Object, Boolean>)` (common init)
- `onLocalOpen(String guiId, BiConsumer<Object screen, int[] xyz>)` (client init)
- `terminals()` -> boolean: ComputerCraft's switch for terminal prediction (client)

## 6. Verification

`WarmBench` (client, `-Dretronetwork.warmbench=1 -Dretronetwork.warmbench.server=host:port
-Dretronetwork.warmbench.ping=<ms>`) against a dedicated server running `WarmBenchServer`
(`-Dretronetwork.warmbench.server=true`, same `-Dretronetwork.warmbench.base=x,y,z`). The server builds the
scene (chest grid, double chest, two furnaces, dispenser, marker/sink chests, a computer), logs furnace state
every tick and the total of diamonds in the world and in players every second. The client walks through the
steps and logs `[WBENCH]`. Headless runs, Tekkit pack, `simulatedPing` 100, 150 and 200 ms:

| Check | Result |
|---|---|
| GUI contents on the click frame | double chest, dispenser, furnace, marker chest, catch-up furnace: all filled on the frame of the click (0 ms); slots MATCH the server's after its window is adopted |
| Same, cache off (baseline) | contents after 124-245 ms (3-5 ticks) |
| Server window adopted | 112-281 ms after the click, no visible change |
| Furnace kept open 900 ticks | client minus server progress: median 0, within 2 ticks on 99-100 % of ticks (worst -3 once at 200 ms) |
| Catch-up after 15 s away | opened on the frame of the click, within 1 tick of the server for the 60 ticks watched |
| Loss / dupes | server moves a diamond marker -> sink every 5 s while the client opens the marker chest from the cache and shift-clicks stacks out: world + player total constant (128) |
| Bandwidth, idle at the scene | 0.20 KB/s (radius 6: 21 inventories) |
| Bandwidth, 30 chests changing every tick | 2.15 KB/s (budget 16 KB/s); arrival burst 1.4-2.3 KB |
| Cache expiry (keep 30 s) | entry present 30 s after leaving, gone at 31 s |
| CC typing, prediction on | every typed key visible on the frame it was typed; server echo (ack) 143-281 ms median at 100-200 ms ping; local screen equals the server's after every step (type, backspace, left, insert mid-line, Enter) |
| CC typing, prediction off | 0 keys visible on the frame typed; visible after 180-223 ms |
| CC terminal open | `GuiComputer` on the frame of the click, showing the computer's terminal |

ComputerCraft second pass (`dan200.computer.debug.CCBench` / `CCBenchServer`, `-Dcomputercraft.bench=host:port`,
`.ping`, `.baseline`; server `-Dcomputercraft.bench.server=true`): see the results added at the end of this section.

Not verified headless: modded machine GUIs other than the IC2 electric machines' model (registered, not run in
the bench), turtles (warm open path and terminal hook), `edit` up/down (model written from `edit`'s source,
not exercised), and the feel in a real game window.

### ComputerCraft second pass, headless results (dedicated server, simulated ping 150 ms, one run)

| Check | Result |
|---|---|
| Monitor text on join | text 3-5 ticks after the block arrived (join-time sync, `sendNearby`); clock line 144-289 ms old |
| Monitor text coming back after 20 s, 320 blocks away | text on the same tick the block arrived (0 ticks), clock line 171-208 ms old |
| Monitor freshness while watching | clock line mean age 198-213 ms, max 326-339 ms (one way 75 ms + 5-tick write interval); never without text |
| Turtle motion, 30 s loop (4 forward, turn around), before this pass's ghost cleanup | 191-430 of 600 ticks with two turtles drawn, frame-to-frame jumps up to 2 blocks |
| Turtle motion, final | 66-69 arrivals predicted, no tick with zero or two turtles drawn, largest frame-to-frame step 0.31 block / 29 deg (3 frames over 0.3 block: frame hitches at glide speed) |
| Disk floppies, server count every second | constant (3), no dupes, no loss |
| Disk sneak-insert / refusal / eject timing | not measured: blocked by shift-placing (above) |
| GUI clicks on the drive | not measured (drive A stayed empty because the insert never happened) |

Not run: 200 ms ping, the baseline (`-Dcomputercraft.bench.baseline=true`), a 1.2.5-style client without RetroNetwork.
The "away" check found the monitor chunk still loaded on the client at 320 blocks (RetroNetwork keeps more chunks),
so the drop-and-reload path is only partly exercised.
