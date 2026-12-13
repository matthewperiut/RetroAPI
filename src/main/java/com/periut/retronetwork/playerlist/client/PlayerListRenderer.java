package com.periut.retronetwork.playerlist.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.texture.SkinImageProcessor;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws the Tab list like modern Minecraft: columns of 20, a player head left of each name, a 5-bar ping icon on the
 * right, centred at the top. Heads come from the game's own skin download path ({@code TextureManager.downloadImage}
 * with the same URL an entity of that player uses, so a nearby player's already-loaded texture is shared and the
 * Lumy skin patch / RetroAuth rewrites apply); Steve's face shows until it has loaded, or if it never does.
 */
public final class PlayerListRenderer extends DrawContext {

	private static final PlayerListRenderer INSTANCE = new PlayerListRenderer();

	private static final int ROW = 9, ICON_W = 10, HEAD = 8, MAX_ROWS = 20, TOP = 10;
	private static final String PING_TEX = "/assets/retronetwork/textures/gui/ping.png";
	private static final String STEVE = "/mob/char.png";

	/** name -> skin URL we hold a reference on in the texture manager, dropped when the name leaves the list. */
	private static final Map<String, String> HELD = new HashMap<>();
	private static World heldWorld;

	/** Bars lit for a ping: modern's under 150, 300, 600, 1000 ms; 0 for not measured yet. */
	static int bars(int ping) {
		if (ping < 0) return 0;
		return ping < 150 ? 5 : ping < 300 ? 4 : ping < 600 ? 3 : ping < 1000 ? 2 : 1;
	}

	public static void render(Minecraft mc, PlayerListClient.Snapshot s, int screenW) {
		INSTANCE.draw(mc, mc.textRenderer, s, screenW);
	}

	/** Skin URL for a name: the loaded entity's own if one is nearby, else the URL the game itself would use. */
	private static String skinUrl(Minecraft mc, String name) {
		if (mc.world != null) {
			for (PlayerEntity p : mc.world.players) {
				if (name.equals(p.name) && p.skinUrl != null) return p.skinUrl;
			}
		}
		return "http://s3.amazonaws.com/MinecraftSkins/" + name + ".png";
	}

	/** Keep a download reference for each listed name's skin; release those that left (or all on a world change). */
	private static void syncSkins(Minecraft mc, String[] names) {
		TextureManager tm = mc.textureManager;
		if (heldWorld != mc.world) {
			for (String url : HELD.values()) tm.releaseImage(url);
			HELD.clear();
			heldWorld = mc.world;
		}
		java.util.Set<String> now = new java.util.HashSet<>(java.util.Arrays.asList(names));
		HELD.entrySet().removeIf(e -> {
			if (now.contains(e.getKey())) return false;
			tm.releaseImage(e.getValue());
			return true;
		});
		for (String name : names) {
			String url = skinUrl(mc, name), old = HELD.get(name);
			if (url.equals(old)) continue;
			tm.downloadImage(url, new SkinImageProcessor());
			if (old != null) tm.releaseImage(old);
			HELD.put(name, url);
		}
	}

	private static void quad(int x, int y, int w, int h, float u0, float v0, float u1, float v1) {
		Tessellator t = Tessellator.INSTANCE;
		t.startQuads();
		t.vertex(x, y + h, 0, u0, v1);
		t.vertex(x + w, y + h, 0, u1, v1);
		t.vertex(x + w, y, 0, u1, v0);
		t.vertex(x, y, 0, u0, v0);
		t.draw();
	}

	/** The 8x8 face plus hat layer of a 64x32 skin, or Steve's while the real one is not available. */
	private static void head(Minecraft mc, String name, int x, int y) {
		TextureManager tm = mc.textureManager;
		String url = HELD.get(name);
		int id = url == null ? -1 : tm.downloadTexture(url, null);
		tm.bindTexture(id >= 0 ? id : tm.getTextureId(STEVE));
		GL11.glEnable(3553);
		GL11.glEnable(3042);
		GL11.glBlendFunc(770, 771);
		GL11.glColor4f(1, 1, 1, 1);
		// the pack's skin mods may widen the skin to 64x64 (or leave 64x32), so scale V by the real height
		int th = Math.max(32, GL11.glGetTexLevelParameteri(3553, 0, 4097));
		float v0 = 8f / th, v1 = 16f / th;
		quad(x, y, HEAD, HEAD, 8 / 64f, v0, 16 / 64f, v1);
		quad(x, y, HEAD, HEAD, 40 / 64f, v0, 48 / 64f, v1);
		GL11.glDisable(3042);
	}

	/** Ping icon sheet: 10x8 cells, 0..5 bars then "unknown", stacked in a 16x64 PNG. */
	private static void ping(Minecraft mc, int bars, boolean unknown, int x, int y) {
		mc.textureManager.bindTexture(mc.textureManager.getTextureId(PING_TEX));
		GL11.glEnable(3553);
		GL11.glEnable(3042);
		GL11.glBlendFunc(770, 771);
		GL11.glColor4f(1, 1, 1, 1);
		int cell = unknown ? 6 : bars;
		quad(x, y, ICON_W, 8, 0, cell * 8 / 64f, ICON_W / 16f, (cell * 8 + 8) / 64f);
		GL11.glDisable(3042);
	}

	private void draw(Minecraft mc, TextRenderer font, PlayerListClient.Snapshot s, int screenW) {
		syncSkins(mc, s.names());
		int n = s.names().length;
		int rows = n, cols = 1;
		while (rows > MAX_ROWS) {
			cols++;
			rows = (n + cols - 1) / cols;
		}
		int nameW = 0;
		for (String name : s.names()) nameW = Math.max(nameW, font.getWidth(name));
		nameW = Math.min(nameW, Math.max(40, (screenW - 50) / cols - ICON_W - HEAD - 8));
		String footer = String.format("TPS: %.1f   MSPT: %.1f", s.tps(), s.mspt());
		int footerW = font.getWidth(footer);
		int cellW = Math.max(nameW + ICON_W + HEAD + 8, (footerW + 4 - (cols - 1)) / cols);
		int total = cols * cellW + (cols - 1);
		int x0 = (screenW - total) / 2;
		int bodyH = rows * ROW;
		int panelW = Math.max(total, footerW + 4);
		int px = (screenW - panelW) / 2;
		fill(px - 1, TOP - 1, px + panelW + 1, TOP + bodyH + 12, 0x80000000);
		for (int i = 0; i < n; i++) {
			int col = i / rows, row = i % rows;
			int x = x0 + col * (cellW + 1), y = TOP + row * ROW;
			fill(x, y, x + cellW, y + ROW - 1, 0x20FFFFFF);
			String name = s.names()[i];
			while (name.length() > 1 && font.getWidth(name) > nameW) name = name.substring(0, name.length() - 1);
			head(mc, s.names()[i], x + 1, y);
			font.drawWithShadow(name, x + HEAD + 3, y, 0xFFFFFF);
			ping(mc, bars(s.pings()[i]), s.pings()[i] < 0, x + cellW - ICON_W - 1, y);
		}
		font.drawWithShadow(footer, (screenW - footerW) / 2, TOP + bodyH + 2, 0xAAAAAA);
	}
}
