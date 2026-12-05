package com.periut.retroapi;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.minecraft.block.Block;

/**
 * Breaks the order-sensitive vanilla static-init cycle before <em>any</em> mod's {@code init} runs.
 *
 * <p>{@code Item} and {@code Block} are mutually dependent at class-init time:
 * <ul>
 *   <li>{@code Item.<clinit>} builds tool items (e.g. {@code ShovelItem}) that reference effectiveness
 *       {@code Block}s, so it triggers {@code Block.<clinit>}; and</li>
 *   <li>{@code Block.<clinit>} reaches {@code Stats} -> {@code Achievements}, whose constructors build an
 *       {@code ItemStack} from {@code Item} statics, so it needs {@code Item.<clinit>} to have run.</li>
 * </ul>
 * Whichever class is touched first becomes the cycle's entry point. Entering from {@code Block} is the
 * order vanilla itself uses and resolves cleanly; entering from {@code Item} - which happens the instant
 * a mod constructs a modded item before anything has touched {@code Block} - reads an unassigned
 * {@code Item} static and throws {@code NullPointerException: ... item is null} inside
 * {@code ItemStack.<init>}.
 *
 * <p>{@link RetroAPI#init()} also forces {@code Block} first, but {@code init} order between mods is not
 * guaranteed. {@code preLaunch} runs strictly before every {@code init} entrypoint, so forcing
 * {@code Block.<clinit>} here makes the safe order deterministic.
 *
 * <p><strong>StationAPI gate.</strong> Skipped when StationAPI is present: its {@code station-flattening}
 * module mixes into {@code Stats.<clinit>} (which {@code Block.<clinit>} triggers) and needs StationAPI's
 * {@code BlockRegistry} populated, which happens <em>after</em> {@code preLaunch}; forcing here crashes
 * with {@code NoSuchElementException: No value present}. Under StationAPI the init order is its
 * responsibility, and {@link RetroAPI#init()} touches {@code Block} later, once the registry is ready.
 */
public class RetroAPIPreLaunch implements PreLaunchEntrypoint {
	@Override
	public void onPreLaunch() {
		if (FabricLoader.getInstance().isModLoaded("stationapi")) {
			// Do NOT touch Block here; see the class doc.
			RetroAPI.LOGGER.debug("RetroAPI preLaunch: StationAPI present - deferring Block-first static init to StationAPI");
			return;
		}
		// Referencing a non-constant Block static forces Block.<clinit> to run to completion now, with
		// Item still untouched - so the cycle is entered from Block, the vanilla-safe direction.
		forceBlockFirstStaticInit();
	}

	private static void forceBlockFirstStaticInit() {
		RetroAPI.LOGGER.debug("RetroAPI preLaunch: forcing Block-first static init ({} block slots)",
			Block.BLOCKS.length);
	}
}
