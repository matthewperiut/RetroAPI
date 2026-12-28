# Entities and block entities on a server

Registering through RetroAPI is enough for a modded entity or block entity written for singleplayer to appear on
clients of a dedicated server and stay current. No packets, no spawn interfaces. It is part of RetroAPI core, so the
`-Pstandalone` jar has it too. A vanilla client, or a client with an older RetroAPI, is not sent any of it.

Both sides must run the same registrations.

## Entities

```java
RetroEntities.register(id("Moa"), EntityMoa.class);   // saved as "mymod:Moa"
RetroEntities.network(id("Moa"), EntityMoa.class);    // already registered elsewhere (vanilla, ModLoader): networking only
```

Detected, each overridable on the returned `EntityRegistration`:

| What | Detected | Override |
|---|---|---|
| mob or object | `instanceof LivingEntity` | `living()`, `nonLiving()` |
| client construction | the `(World)` constructor, else `(World, x, y, z)` | `factory(...)` |
| tracking distance, interval, velocity | what vanilla uses for the closest kind | `tracking(distance, period, velocity)` |
| state from `writeNbt`/`readNbt` | on | `syncNbt(false)`, or implement `RetroSyncedEntity` |
| plain fields of the mod's own classes | on | `syncFields(false)`, `excludeFields("wingAngle")` |
| who rides it, what it rides | on | `syncRiders(false)` |
| rider's jump and movement keys, to the server | mobs | `riderInput(boolean)` |
| how often changes are looked for | every 4 ticks | `syncInterval(ticks)` |

A class that implements `RetroEntitySpawnData` or `RetroMobSpawnData` has its own networking, so NBT and field sync
are off for it unless `autoSync(true)` is set.

## Block entities

```java
RetroBlockEntities.register(id("enchanter"), TileEnchanter.class);   // synced automatically
RetroBlockEntities.autoSync(TileEnchanter.class);                    // registered some other way
RetroBlockEntities.autoSync(TileEnchanter.class).interval(10).fields(false).exclude("angle");
RetroBlockEntities.noAutoSync(TileEnchanter.class);
```

Sent when a chunk is sent and whenever the bytes change while somebody watches it. A class implementing
`RetroSyncedBlockEntity` works as before and is never synced automatically. A class that was only registered (no
`autoSync` call) and returns a packet from `createUpdatePacket()`, as signs do, is left to that packet.

## Container screens

The block or entity code that opens the screen must run on the server and call `RetroGuis.openGUI`. For a screen
that reads more than slots from its block entity (progress, fuel), register it with
`RetroGuiRegistry.registerForTarget`: it is then given the client's own, synced, block entity or entity.

## Mods that already network themselves

Automatic sync also applies to registrations made before it existed. What changes, and how to opt out:

- A `register`ed block entity without `RetroSyncedBlockEntity` is now synced: the client runs its `readNbt` with the
  server's state, over anything the mod's own packets put there. Opt out with `RetroBlockEntities.noAutoSync`.
- A registered entity without `RetroEntitySpawnData`/`RetroMobSpawnData` now has its NBT and fields synced. Opt out
  with `autoSync(false)` (and `syncRiders(false)`, `riderInput(false)`).
- A living entity without `RetroMobSpawnData` used not to appear at all; RetroAPI now spawns it. A mod that sends its
  own spawn packet should remove it. Until then the mod's entity is kept when both arrive, provided the mod adds it
  with `ClientWorld.forceEntity` under the server's id (with `spawnEntity` after RetroAPI's spawn there are two).
- An entity registered without `tracking(...)` used to get 80 blocks, every 3 ticks, no velocity. It now gets the
  values of the closest vanilla kind (mobs 160/3, arrows 64/20, and so on). Call `tracking` to keep the old ones.

## Limits

- Fields: primitives, boxes, strings, enums, arrays of primitives or strings, `ItemStack`, `ItemStack[]`, entity
  references. Lists, maps and the mod's own objects are only synced if the NBT methods save them. Fields that
  vanilla superclasses declare are left to vanilla.
- A changed value is sent whole; there is no interpolation of synced fields.
- The client still runs a non-living entity's `tick` and a block entity's `tick`. Singleplayer code that spawns,
  breaks or consumes things there needs `world.isRemote` checks; RetroAPI does not add them.
- A state over the packet limit (about 32 KB) is not sent.
- A screen opened by client code alone (no server container) still does nothing useful on a server.
