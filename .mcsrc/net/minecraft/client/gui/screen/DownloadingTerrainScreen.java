package net.minecraft.client.gui.screen;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.client.resource.language.TranslationStorage;
import net.minecraft.network.packet.play.KeepAlivePacket;

@Environment(EnvType.CLIENT)
public class DownloadingTerrainScreen extends Screen {
	private ClientNetworkHandler networkHandler;
	private int ticks = 0;

	public DownloadingTerrainScreen(ClientNetworkHandler networkHandler) {
		this.networkHandler = networkHandler;
	}

	@Override
	protected void keyPressed(char character, int keyCode) {
	}

	@Override
	public void init() {
		this.buttons.clear();
	}

	@Override
	public void tick() {
		this.ticks++;
		if (this.ticks % 20 == 0) {
			this.networkHandler.sendPacket(new KeepAlivePacket());
		}

		if (this.networkHandler != null) {
			this.networkHandler.tick();
		}
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.renderBackgroundTexture(0);
		TranslationStorage translationStorage = TranslationStorage.getInstance();
		this.drawCenteredTextWithShadow(this.textRenderer, translationStorage.get("multiplayer.downloadingTerrain"), this.width / 2, this.height / 2 - 50, 16777215);
		super.render(mouseX, mouseY, delta);
	}
}
