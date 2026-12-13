package com.periut.retronetwork.predict;

import com.periut.retroapi.config.Cat;
import com.periut.retroapi.config.Opt;
import com.periut.retroapi.config.Scope;

/**
 * Client prediction settings, under Options &gt; Configs... &gt; RetroTweaks &gt; Networking &gt;
 * Prediction, saved to {@code config/retrotweaks.json}. All of them are client-side: a client that turns one off just
 * stops predicting and behaves like vanilla, and the server answers whatever it is asked. Simulated ping for
 * testing lives in RetroNetwork's own config ({@code Debug > Simulated Ping}).
 */
public final class PredictConfig {

	private PredictConfig() {}

	public static final Predict PREDICT = new Predict();

	public static final class Predict {
		@Opt(name = "Enabled", desc = "Master switch for every prediction")
		public Boolean enabled = true;

		@Opt(name = "Block Breaks", desc = "Hold a broken block until the server agrees")
		public Boolean breaks = true;

		@Opt(name = "Item Drops", desc = "Throw dropped items at once")
		public Boolean drops = true;

		@Opt(name = "Drops On Other Servers", desc = "Also predict drops without RetroNetwork")
		public Boolean dropsOnVanillaServers = true;

		@Opt(name = "Hit Feedback", desc = "Flash and sound on hit, before the server")
		public Boolean hitFeedback = true;

		@Opt(name = "Hit Feedback On Players", desc = "Also on other players, when the server says PvP is on")
		public Boolean hitFeedbackPlayers = true;

		@Opt(name = "Predict Knockback", desc = "Push a mob or player you hit before the server does")
		public Boolean knockback = true;

		@Opt(name = "Extrapolate Mobs And Players", desc = "Keep a late mob or player moving for up to 2 ticks")
		public Boolean extrapolate = true;

		/** Off by default: measured, it cuts the drawn delay of other players by about 50 ms but makes their
		 *  motion less smooth (more frame-to-frame jumps at stops and turns). */
		@Opt(name = "Lead Mobs And Players", desc = "Draw them 2 ticks ahead along their velocity (less smooth)")
		public Boolean lead = false;

		@Opt(name = "One Tilt Per Hit", desc = "Health and hurt packets of one hit do not restart the tilt")
		public Boolean singleHurtTilt = true;

		@Opt(name = "Hurt Tilt Direction", desc = "Tilt the camera away from what hit you, as in singleplayer (RetroNetwork server)")
		public Boolean hurtDirection = true;

		@Opt(name = "Single Death Sound", desc = "A killing blow plays the death sound only, once, as in singleplayer")
		public Boolean singleDeathSound = true;

		@Opt(name = "Smooth Entities", desc = "Glide items to server corrections")
		public Boolean smoothEntities = true;

		@Opt(name = "Grounded Smoothing", desc = "Items glide without sinking into the ground")
		public Boolean groundedSmoothing = true;

		@Opt(name = "Mod Actions", desc = "Wrenches, covers, cladding, area tools at once")
		public Boolean modActions = true;

		@Opt(name = "Projectiles And Vehicles", desc = "Throw, shoot, place carts and boats at once")
		public Boolean ghosts = true;

		/**
		 * A mob or player whose position jumps (more than 4 blocks at over 2 blocks a tick: an enderman, /tp, a
		 * pearl) is moved there at once, as modern's teleport does, instead of being lerped and extrapolated across
		 * the gap; its motion history is cleared.
		 */
		@Opt(name = "Snap Teleports", desc = "Mobs and players that teleport jump at once, no glide across")
		public Boolean snapTeleports = true;

		@Opt(name = "Adaptive Mob Smoothing", desc = "Match mob and player lerp to packet timing")
		public Boolean adaptiveLerp = true;

		@Opt(name = "Open Screens At Once", desc = "Chest and backpack screens before the server")
		public Boolean localScreens = true;

		@Opt(name = "Prediction Log", desc = "Log every ack, handoff and rollback")
		public Boolean log = false;
	}

	public static boolean on(Boolean feature) {
		return Boolean.TRUE.equals(PREDICT.enabled) && Boolean.TRUE.equals(feature);
	}
}
