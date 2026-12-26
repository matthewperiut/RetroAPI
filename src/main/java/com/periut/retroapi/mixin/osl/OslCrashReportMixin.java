package com.periut.retroapi.mixin.osl;

import java.util.List;

import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.server.PlayerManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * OSL's server crash report (osl-crash-reports 0.2.0) asks the player manager for the player count and the player
 * limit through two methods of later versions that the b1.7.3 server jar does not have. The NoSuchMethodError
 * replaced the crash itself: no crash report was saved and server.log never named the cause. These are the two
 * methods, under the names OSL calls (no mapping has them, so nothing renames them).
 */
@Mixin(PlayerManager.class)
public class OslCrashReportMixin {
	@Shadow public List<ServerPlayerEntity> players;
	@Shadow private int maxPlayerCount;

	/** The player count. */
	@Unique
	public int m_43683916() {
		return this.players.size();
	}

	/** The player limit. */
	@Unique
	public int m_09531026() {
		return this.maxPlayerCount;
	}
}
