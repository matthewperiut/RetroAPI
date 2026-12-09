# Face parts (`com.periut.retroapi.facepart`)

One mod's parts on another mod's block entities, with neither depending on the other: RedPower covers on
BuildCraft pipes. The part mod registers a part type by id; the host mod implements one interface and calls
a few helpers from its block. RetroAPI holds the glue only: storage, save, geometry, dispatch.

## Part provider (e.g. RedPower)

```java
RetroFaceParts.register("mymod:cover", new FacePartType() {
    public float[][] getBoxes(int side, NbtCompound data) { ... }   // block-local {x0,y0,z0,x1,y1,z1}
    public boolean isHollow(int side, NbtCompound data) { ... }     // hollow = host still connects through
    public List<ItemStack> getDrops(int side, NbtCompound data) { ... }
    // optional: getHardness, onUse (right-click on the part), isPlacementItem
});
// client entrypoint:
RetroFacePartRenderers.register("mymod:cover", (ctx, parts, sides) -> { ... chunk mesh ... });
```

- Place with `RetroFaceParts.add(world, x, y, z, side, "mymod:cover", nbt)` (checks the free slot and
  `FacePartHost.canHoldFacePart`). `canAdd` answers the same without changing anything (a multiplayer client).
- Break one part with `RetroFaceParts.remove(world, x, y, z, side, true)` from your own break hook, using the
  `FacePartHit` the player looks at (`RetroFaceParts.targeted(player)`). RetroAPI has no break hook of its own.
- Parts should stay within the outer quarter of the block on their face, so they never meet a host's core.

## Host (e.g. BuildCraft pipes)

Block entity:
```java
public class MyPipe extends BlockEntity implements FacePartHost {
    private final FaceParts faceParts = new FaceParts();
    public FaceParts getFaceParts() { return faceParts; }
    public void onFacePartsChanged() { markDirty(); RetroBlockEntities.sync(this); world.notifyNeighbors(...); }
    // writeNbt/readNbt (and writeSyncNbt/readSyncNbt): faceParts.writeNbt(nbt) / faceParts.readNbt(nbt)
}
```
`FaceParts.writeNbt` writes `retroapi:faceparts` only while a part is present, so saves without parts are
unchanged and old saves load with none. A part whose type is not registered stays saved, has no shape and
blocks nothing.

Block:

| Override | Call |
|---|---|
| connection check | `RetroFaceParts.isFaceBlocked(view, x1, y1, z1, x2, y2, z2)` (solid part on that face) |
| `raycast` | `return RetroFaceParts.raycast(world, x, y, z, src, dest, ownHit)` (a part hit is a `FacePartHit`) |
| `addIntersectingBoundingBox` | `RetroFaceParts.addCollisionBoxes(world, x, y, z, box, list)` |
| `getBoundingBox(World, ...)` | `Box b = RetroFaceParts.outline(world, x, y, z); if (b != null) return b;` |
| `getHardness(PlayerEntity)` | `float f = RetroFaceParts.partHardness(player); if (f >= 0) return f;` |
| `onUse` | `if (RetroFaceParts.use(world, x, y, z, player)) return true; if (RetroFaceParts.isPartItem(held)) return false;` |
| `onBreak` | `RetroFaceParts.dropAll(world, x, y, z)` (before `super`, while the block entity exists) |

Chunk renderer:
```java
if (RetroFacePartRenderers.isBreakingPart(ctx)) return RetroFacePartRenderers.render(ctx); // crack on the part
... draw the host ...
RetroFacePartRenderers.render(ctx);
```

## Parts without a host (a cover-only block)

A part mod whose parts can also stand alone (RedPower's cover block) registers a `LooseFacePartHolder`
(`read` the block as face parts, `clear` it without drops, `place` a block holding given parts). Then:

- **Host into parts.** An item that places a host implements the marker `FacePartHostItem` (BuildCraft's
  `ItemPipe`). Used on such a block (clicking the face in front of it, or a part's inner face inside it), RetroAPI
  clears the block, lets the item place its host, and moves the parts onto it; parts the host refuses are dropped,
  and if the item placed nothing the block is put back. A block with a part `read` cannot express (RedPower: a
  slab, edge or centre part) is not touched, so the item is refused there as before.
- **Host out of parts.** `RetroFaceParts.dropAll` from the host's `onBreak` no longer drops the parts when the host
  goes to air: once the block set is done, a holder takes them back as its block (RedPower covers stay where a pipe
  was broken, as they stay when an RP2 wire is broken). Parts no holder takes, or a host replaced by another block,
  still drop.
