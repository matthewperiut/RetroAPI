package com.periut.retroapi.mixin.client;

import com.periut.retroapi.client.screen.StationAPIWorldScreen;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.storage.WorldSaveInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;

@Mixin(SelectWorldScreen.class)
public abstract class MinecraftMixin extends Screen {
	private static final Logger LOGGER = LogManager.getLogger("RetroAPI");

	@Shadow
	private List<WorldSaveInfo> saves;

	@Shadow
	protected abstract String getSaveFileNames(int index);

	/** Whether the save's level.dat carries StationAPI's data-version tag. */
	@Unique
	private static boolean retroapi$isStationAPIWorld(File levelDat) {
		if (!levelDat.exists()) return false;
		try (InputStream in = new FileInputStream(levelDat)) {
			NbtCompound data = NbtIo.readCompressed(in).getCompound("Data");
			return data.contains("stationapi:data_versions") && data.getCompound("stationapi:data_versions").contains("stationapi");
		} catch (Exception e) {
			LOGGER.error("Failed to read level.dat for StationAPI detection", e);
			return false;
		}
	}

	@Inject(method = "getSaves", at = @At("TAIL"))
	private void retroapi$markStationAPIWorlds(CallbackInfo ci) {
		if (FabricLoader.getInstance().isModLoaded("stationapi")) return;

		File gameDir = ((MinecraftAccessor) this.minecraft).retroapi$getGameDir();
		File savesDir = new File(gameDir, "saves");

		for (int i = 0; i < this.saves.size(); i++) {
			WorldSaveInfo info = this.saves.get(i);
			if (retroapi$isStationAPIWorld(new File(new File(savesDir, info.getSaveName()), "level.dat"))) {
				String name = info.getName();
				if (name == null || name.trim().isEmpty()) {
					name = "World " + (i + 1);
				}
				this.saves.set(i, new WorldSaveInfo(
					info.getSaveName(),
					"§c[StationAPI] §r" + name,
					info.getLastPlayed(),
					info.getSize(),
					true
				));
			}
		}
	}

	@Inject(method = "selectWorld", at = @At("HEAD"), cancellable = true)
	private void retroapi$checkStationAPIWorld(int worldId, CallbackInfo ci) {
		if (FabricLoader.getInstance().isModLoaded("stationapi")) return;

		String worldFolder = this.getSaveFileNames(worldId);
		if (worldFolder == null) worldFolder = "World" + worldId;

		File gameDir = ((MinecraftAccessor) this.minecraft).retroapi$getGameDir();
		File worldDir = new File(new File(gameDir, "saves"), worldFolder);

		if (retroapi$isStationAPIWorld(new File(worldDir, "level.dat"))) {
			LOGGER.warn("StationAPI world detected without StationAPI: {}", worldDir);
			this.minecraft.setScreen(new StationAPIWorldScreen());
			ci.cancel();
		}
	}
}
