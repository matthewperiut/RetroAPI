package com.periut.retroapi.itemgroup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Where {@link RetroItemGroups#addAfter} runs land in a tab. Plain list logic with no game classes, so
 * {@code ItemGroupPlacementTest} can check it without a running game.
 *
 * <p>Rules: a run goes right after the first entry in the tab whose key matches its anchor (an entry
 * another run placed counts); runs on the same anchor go in modId order (ties keep the order they were
 * added in); a run whose anchor is missing, {@code null}, or in a cycle goes after everything else, also
 * in modId order.
 */
final class ItemGroupPlacement {
    private ItemGroupPlacement() {
    }

    /** One mod's stacks, with the key of the entry they go after ({@code null}: end of the tab). */
    static final class Run<T> {
        final String modId;
        final Long anchorKey;
        final List<T> items;

        Run(final String modId, final Long anchorKey, final List<T> items) {
            this.modId = modId;
            this.anchorKey = anchorKey;
            this.items = items;
        }
    }

    /** The key an anchor matches by: item id and metadata. */
    static long key(final int itemId, final int meta) {
        return ((long) itemId << 32) | (meta & 0xFFFFFFFFL);
    }

    /**
     * Returns a new list: {@code base} with every run inserted at its anchor. {@code base} is not changed.
     *
     * <p>Runs are placed in rounds. Round one anchors to {@code base}; a run whose anchor is only a run
     * placed in an earlier round goes after that run. Whatever never finds its anchor, or has none, goes
     * to the end in modId order. Only modIds and anchors decide the result, never the order of {@code runs}.
     */
    static <T> List<T> place(final List<T> base, final Function<T, Long> keyOf, final List<Run<T>> runs) {
        final List<Run<T>> sorted = new ArrayList<>(runs);
        // Stable sort: runs on one anchor keep their add order, and modId sets the order between mods.
        sorted.sort(Comparator.comparing(run -> run.modId));
        final boolean[] placed = new boolean[sorted.size()];

        List<T> out = new ArrayList<>(base);
        boolean progress = true;
        while (progress) {
            progress = false;
            // First match wins, so an anchor always means the first slot that carries that id and meta.
            final Map<Long, Integer> firstIndex = new HashMap<>();
            for (int i = 0; i < out.size(); i++) {
                firstIndex.putIfAbsent(keyOf.apply(out.get(i)), i);
            }
            final Map<Integer, List<T>> after = new HashMap<>();
            for (int r = 0; r < sorted.size(); r++) {
                final Run<T> run = sorted.get(r);
                if (placed[r] || run.anchorKey == null) {
                    continue;
                }
                final Integer at = firstIndex.get(run.anchorKey);
                if (at != null) {
                    after.computeIfAbsent(at, k -> new ArrayList<>()).addAll(run.items);
                    placed[r] = true;
                    progress = true;
                }
            }
            if (progress) {
                final List<T> next = new ArrayList<>(out.size() + after.size() * 4);
                for (int i = 0; i < out.size(); i++) {
                    next.add(out.get(i));
                    final List<T> extra = after.get(i);
                    if (extra != null) {
                        next.addAll(extra);
                    }
                }
                out = next;
            }
        }

        for (int r = 0; r < sorted.size(); r++) {
            if (!placed[r]) {
                out.addAll(sorted.get(r).items);
            }
        }
        return out;
    }
}
