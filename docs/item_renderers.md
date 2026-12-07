# Custom item renderers (`RetroItemRenderer`)

Beta draws an item either as a 3D block (only for a block id < 256 whose render type is side-lit)
or as a flat sprite. `RetroItemRenderer` lets a mod draw any item as its own 3D model, like Forge's
`IItemRenderer` (BuildCraft pipes, for example).

Client only. Register from the `retroapi-client` entrypoint:

```java
import com.periut.retroapi.client.render.RetroItemRenderer;
import com.periut.retroapi.client.render.RetroItemRenderers;

RetroItemRenderers.register(myPipeItem, (context, stack, blocks) -> {
    myBlock.setBoundingBox(0.25F, 0.0F, 0.25F, 0.75F, 1.0F, 0.75F);
    RetroItemRenderers.renderFaces(blocks, myBlock, mySprite);   // six faces, one terrain sprite
    myBlock.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
});
```

## Contract

- `render(Context, ItemStack, BlockRenderManager)` draws in **block-item space**: a unit cube
  centred on the origin (`-0.5..0.5`), the same frame beta uses for a 3D block item.
- Before the call RetroAPI has bound `/terrain.png` (the expanded terrain atlas), set the GL colour
  to the item's `getColorMultiplier(meta)` times the light level, and applied the context transform.
  The renderer only draws and must leave the matrix stack balanced.
- `handles(Context, ItemStack)` (default `true`) can decline a context; that context then draws the
  vanilla flat sprite (Forge's `handleRenderType`).
- `RetroItemRenderers.renderFaces(blocks, block, sprite)` / the six-sprite overload draws the faces of
  `block`'s current bounding box, centred, with beta's standard block-item normals.

## Contexts

| Context | Where | Frame |
|---|---|---|
| `GUI` | inventory slots, hotbar, cursor, achievement icons | beta's isometric block icon |
| `FIRST_PERSON` | the local player's hand | where a held block is drawn |
| `THIRD_PERSON` | held by any entity seen from outside | the flat sprite's frame, model centred on the sprite (the entity renderer has already chosen its flat-item hand pose) |
| `ENTITY` | dropped item | bob + spin, scale `DroppedItemScale.of(stack, 0.5F)`, one draw per stacked copy |

## Implementation and compatibility

`CustomItemRenderMixin` (ItemRenderer: `renderGuiItem(TextRenderer, TextureManager, ItemStack, int, int)`
and `render(ItemEntity, ...)`) and `CustomHeldItemMixin` (HeldItemRenderer: `renderItem`, plus a
`render(F)` wrapper that marks the first-person pass). All are `@WrapMethod`: a stack with a renderer
skips the vanilla body, every other stack calls the original untouched. So they coexist with the
layered-item wrappers, the atlas injectors and osl-items' block-id injectors, which all act inside
the original body. The int-id overload `renderGuiItem(..., int item, int meta, int sprite, ...)`
(only used by the stats screen) is not covered.
