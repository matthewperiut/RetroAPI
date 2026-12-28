package com.periut.retroapi.mixin;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.spongepowered.asm.mixin.Mixins;

public class RetroAPIMixinPlugin implements IMixinConfigPlugin {
	// PURE atlas-coordinate math: these only rewrite vanilla's 256/16 atlas constants to RetroAPI's
	// expanded-atlas size. Under StationAPI the atlas IS StationAPI's, and its own arsenic/items mixins
	// already handle modded sprite UVs on these same vanilla paths, so RetroAPI's versions must NOT run.
	// (Atlas-INDEPENDENT render logic lives in mixin.client.render and is deliberately NOT here, so
	// RetroAPI's custom item rendering stays live under StationAPI.)
	private static final Set<String> ATLAS_MIXINS = Set.of(
		"com.periut.retroapi.mixin.client.atlas.AchievementsScreenMixin",
		"com.periut.retroapi.mixin.client.atlas.BlockRendererAtlasMixin",
		"com.periut.retroapi.mixin.client.atlas.BlockParticleMixin",
		"com.periut.retroapi.mixin.client.atlas.EntityRendererAtlasMixin",
		"com.periut.retroapi.mixin.client.atlas.ItemInHandRendererMixin",
		"com.periut.retroapi.mixin.client.atlas.ItemRendererMixin",
		"com.periut.retroapi.mixin.client.atlas.TextureManagerMixin",
		// Connected textures swap sprite indices of RetroAPI's own atlas (RetroCtm is off under StationAPI too).
		"com.periut.retroapi.mixin.client.ctm.CtmFaceMixin"
		// NOTE: client.PlayerArmorTextureMixin is NOT here. It only swaps the worn-armor texture PATH (no
		// atlas/UV math) and composes with StationAPI's station-armor-api wrap; disabling it under
		// StationAPI makes custom armor render as vanilla leather.
	);

	private static final Set<String> STATIONAPI_DISABLED_MIXINS = Set.of(
		// StationAPI @Redirects the furnace's SmeltingRecipeManager.craft calls to its stack-aware smelting;
		// RetroAPI's metadata smelting is handed to that instead (RetroRecipes.addSmelting(id, meta, out)).
		"com.periut.retroapi.mixin.recipe.FurnaceMetaSmeltingMixin",
		// StationAPI's flattening module redirects the Block.getHardness call these bind to, so there is
		// nothing left at the vanilla site and a required injection would fail at class load. The feature
		// is not lost: the StationAPI module answers StationAPI's own hook for it,
		// AbstractBlockState.calcBlockBreakingDelta, so breaking speed follows the cladding either way.
		"com.periut.retroapi.mixin.client.render.DisguisedHardnessMixin",
		"com.periut.retroapi.mixin.client.render.DisguisedHardnessMpMixin",
		// The server-side half of the same feature, off for the same reason: StationAPI's flattening
		// ServerPlayerInteractionManagerMixin owns that class's getHardness sites too, and its
		// calcBlockBreakingDelta hook answers for both sides at once, so the two stay in agreement.
		"com.periut.retroapi.mixin.network.DisguisedHardnessServerMixin",
		// StationAPI's arsenic renderer MERGES ItemRenderer.render, and an injector cannot target a
		// method another mixin has merged at the same priority: a hard InvalidInjectionException at
		// class load that `require = 0` and a higher priority do not avoid. The dropped-item scale is
		// therefore a no-StationAPI feature; StationAPI users get vanilla's sizing.
		"com.periut.retroapi.mixin.client.render.DroppedItemScaleMixin",
		"com.periut.retroapi.mixin.dimension.DimensionMixin",
		"com.periut.retroapi.mixin.dimension.RegionWorldStorageMixin",
		// NOTE: dimension.PlayerEntityMixin is NOT disabled - it provides RetroAPI's HasTeleportationManager
		// duck interface a portal casts to, and bridges the attached manager onto StationAPI's teleport slot
		// (StationPortalBridge) so RetroAPI portals teleport through StationAPI's dimension system.
		"com.periut.retroapi.mixin.dimension.PlayerDimensionMixin",
		"com.periut.retroapi.mixin.dimension.EntityReadDimensionMixin",
		"com.periut.retroapi.mixin.dimension.server.MinecraftServerMixin",
		"com.periut.retroapi.mixin.dimension.server.PlayerManagerMixin",
		"com.periut.retroapi.mixin.dimension.server.ServerPlayerEntityMixin",
		"com.periut.retroapi.mixin.dimension.client.ClientPlayerEntityMixin",
		// StationAPI owns the achievements screen, and the two cannot share it. This mixin filters a
		// page by swapping the static Achievements.ACHIEVEMENTS list for the duration of renderIcons,
		// but station-achievements walks that same list from injectors whose local indices and ordinals
		// assume the ORIGINAL one; a shorter list desynchronises them (white icons, and the screen stays
		// broken afterwards). Do not re-enable: under StationAPI, RetroAPI's pages are forwarded into
		// StationAPI's OWN page registry instead.
		"com.periut.retroapi.mixin.client.achievement.AchievementsPageScreenMixin",
		// register.ItemStackMixin is ONLY the numeric-id flattening half (clashes with StationAPI's
		// stationapi:id). The data-component half lives in component.ItemStackComponentMixin, which is
		// deliberately NOT disabled here so components keep working at runtime under StationAPI.
		"com.periut.retroapi.mixin.register.ItemStackMixin",
		// Id-width fix for vanilla code StationAPI's flattening owns under StationAPI (map colour counts); off there
		// so the two never patch the same constant.
		"com.periut.retroapi.mixin.item.MapItemExpandMixin",
		"com.periut.retroapi.mixin.register.PlayerInventorySidecarMixin",
		"com.periut.retroapi.mixin.network.BlockUpdatePacketMixin",
		"com.periut.retroapi.mixin.network.BlocksUpdatePacketMixin",
		"com.periut.retroapi.mixin.network.WorldChunkPacketMixin",
		"com.periut.retroapi.mixin.network.ChunkSendMixin",
		// Component network sync rides the slot/inventory packets; StationAPI owns item serialization
		// there (its item packets carry the full stack NBT, including retroapi:components, so component
		// data still syncs without these). The component STORAGE/holder (ItemStackComponentMixin) and
		// pickup carry (PlayerInventoryComponentMixin) stay active.
		"com.periut.retroapi.mixin.component.SlotUpdateComponentMixin",
		"com.periut.retroapi.mixin.component.InventoryComponentMixin",
		"com.periut.retroapi.mixin.component.ItemEntitySpawnComponentMixin",
		// Sound bridge stays RetroAPI-only when StationAPI is present (its packet layer owns sounds there).
		"com.periut.retroapi.mixin.network.ServerWorldSoundMixin",
		"com.periut.retroapi.mixin.client.ClientNetworkHandlerMixin",
		// StationAPI's registries own the item numbers.
		"com.periut.retroapi.mixin.network.client.EarlyItemsMixin",
		// Both interaction-manager mixins only widen the worldEvent(2001) break-packing constant
		// (256 -> 1<<28). StationAPI's station-flattening mixins do the identical widening, so RetroAPI's
		// must stay off to avoid double-@ModifyConstant on the same constant. RetroAPI's
		// WorldRendererMixin decode (left enabled) uses the matching 28-bit layout. See RetroIds.
		"com.periut.retroapi.mixin.client.ClientPlayerInteractionManagerMixin",
		"com.periut.retroapi.mixin.network.ServerPlayerInteractionManagerMixin",
		// PlayerRendererMixin rewrites the two `256` block-item guards in PlayerEntityRenderer.renderMore
		// so RetroAPI blocks (id>=256) render as 3D blocks in third person. StationAPI's flattening
		// PlayerEntityRendererMixin already does this (it @Redirects the same id reads to 255); with both
		// live EVERY held block (vanilla included) wrongly takes the flat-item branch.
		"com.periut.retroapi.mixin.client.PlayerRendererMixin",
		"com.periut.retroapi.mixin.client.sound.SoundEngineMixin",
		"com.periut.retroapi.mixin.client.sound.SoundsMixin",
		// Renderer mixin is a @Redirect; to avoid two configs rewriting EntityRenderDispatcher.<init>,
		// it stays disabled under StationAPI and renderers are forwarded through StationAPI's
		// EntityRendererRegisterEvent (see compat/StationAPIRegistryForwarder).
		"com.periut.retroapi.mixin.entity.client.EntityRenderDispatcherMixin",
		// StationAPI's station-items-v0 ContainerScreenMixin cancels and re-draws the vanilla HandledScreen
		// tooltip (posting a cancelable TooltipRenderEvent that CustomTooltipRendererImpl handles), so
		// RetroAPI's over-the-vanilla-draw tooltip mixin never runs / collides. Disable it and feed our
		// extra lines through StationAPI's CustomTooltipProvider instead (see stationapi.ItemTooltipBridgeMixin).
		"com.periut.retroapi.mixin.client.HandledScreenTooltipMixin",
		// Layered/dynamic HELD ITEM render under StationAPI. arsenic @Overwrites the vanilla HeldItemRenderer
		// and routes FIRST-PERSON held items straight into ArsenicOverlayRenderer.renderItem3D, bypassing the
		// vanilla renderItem(LivingEntity, ItemStack) that LayeredHeldItemMixin wraps. So the native wrap is
		// disabled here and stationapi.ArsenicHeldItemLayerMixin wraps renderItem3D instead (the single 3D
		// draw both first- and third-person funnel into). The GUI + dropped-item wrap
		// (LayeredItemRenderMixin) and per-layer tint (ItemColorMixin) stay LIVE: arsenic leaves those
		// vanilla paths intact for RetroAPI's items.
		"com.periut.retroapi.mixin.client.render.LayeredHeldItemMixin"
	);

	// The "apply ONLY when StationAPI is present" mixins live in the separate retroapi-stationapi mod, whose
	// own mixin config is only loaded when StationAPI is present, so they need no runtime gate here.

	// NOTE: entity.server.ServerEntityTrackerMixin and entity.server.TrackedEntityMixin are deliberately
	// NOT disabled under StationAPI. They are @Inject (composable) and guarded on isRetroEntity, while
	// StationAPI's equivalents are guarded on CustomSpawnDataProvider - disjoint entity sets, so RetroAPI's
	// OSL-based entity spawn path coexists orthogonally with StationAPI's MessagePacket path (no interference).

	// Hooks into optional OSL modules, by the class each changes. They are not in the config's list: Mixin
	// warns about every listed target it cannot find, also where the module is just not installed.
	private static final Map<String, String> OSL_MODULE_MIXINS = Map.of(
		"osl.OslBlockRegistryMixin", "net/ornithemc/osl/blocks/impl/BlockRegistryImpl",
		"osl.OslItemRegistryMixin", "net/ornithemc/osl/items/impl/ItemRegistryImpl",
		"osl.OslItemUtilMixin", "net/ornithemc/osl/items/impl/item/ItemUtil",
		"osl.OslLegacyStringIdsMixin", "net/ornithemc/osl/registries/api/registry/LegacyStringIds",
		"osl.OslSyncedRegistriesMixin", "net/ornithemc/osl/registries/impl/registry/SyncedRegistriesImpl",
		"osl.OslSyncedRegistryMixin", "net/ornithemc/osl/registries/impl/registry/SyncedRegistry"
	);

	private boolean stationAPIPresent;

	@Override
	public void onLoad(String mixinPackage) {
		stationAPIPresent = FabricLoader.getInstance().isModLoaded("stationapi");
		if (stationAPIPresent && FabricLoader.getInstance().isModLoaded("osl-items")) {
			Mixins.registerErrorHandlerClass(OslStationApiClash.class.getName());
		}
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		if (ATLAS_MIXINS.contains(mixinClassName) || STATIONAPI_DISABLED_MIXINS.contains(mixinClassName)) {
			return !stationAPIPresent;
		}
		// Custom Player Models replaces the chat screen wholesale; enabling the commands chat screen on
		// top of it leaves the player with neither.
		if (mixinClassName.equals("com.periut.retroapi.mixin.commands.client.MinecraftMixinChatEnabler")) {
			return !FabricLoader.getInstance().isModLoaded("cpm");
		}
		return true;
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
	}

	@Override
	public List<String> getMixins() {
		ClassLoader loader = RetroAPIMixinPlugin.class.getClassLoader();
		return OSL_MODULE_MIXINS.entrySet().stream()
			.filter(e -> loader.getResource(e.getValue() + ".class") != null)
			.map(Map.Entry::getKey).sorted().toList();
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
	}
}
