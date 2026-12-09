package com.periut.retroapi.facepart;

/**
 * Marks an item that places a {@link FacePartHost} block (BuildCraft's pipe item). Such an item may be used
 * on a space that holds nothing but face parts (a {@link LooseFacePartHolder} block: RedPower's cover-only
 * block): the parts come off that block, the item places its host there, and the parts move onto it. Parts
 * the host will not take are dropped. Nothing to implement; the placement itself is the item's own.
 */
public interface FacePartHostItem {
}
