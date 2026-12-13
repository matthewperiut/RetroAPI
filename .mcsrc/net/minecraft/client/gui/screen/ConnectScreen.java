package net.minecraft.client.gui.screen;

import java.net.ConnectException;
import java.net.UnknownHostException;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ClientNetworkHandler;
import net.minecraft.client.resource.language.TranslationStorage;
import net.minecraft.network.packet.handshake.HandshakePacket;

@Environment(EnvType.CLIENT)
public class ConnectScreen extends Screen {
	private ClientNetworkHandler networkHandler;
	private boolean connectingCancelled = false;

	public ConnectScreen(Minecraft minecraft, String address, int port) {
		System.out.println("Connecting to " + address + ", " + port);
		minecraft.setWorld(null);
		(new Thread() {
			@Override
			public void run() {
				try {
					ConnectScreen.this.networkHandler = new ClientNetworkHandler(minecraft, address, port);
					if (ConnectScreen.this.connectingCancelled) {
						return;
					}

					ConnectScreen.this.networkHandler.sendPacket(new HandshakePacket(minecraft.session.username));
				} catch (UnknownHostException unknownHostException) {
					if (ConnectScreen.this.connectingCancelled) {
						return;
					}

					minecraft.setScreen(new DisconnectedScreen("connect.failed", "disconnect.genericReason", "Unknown host '" + address + "'"));
				} catch (ConnectException connectException) {
					if (ConnectScreen.this.connectingCancelled) {
						return;
					}

					minecraft.setScreen(new DisconnectedScreen("connect.failed", "disconnect.genericReason", connectException.getMessage()));
				} catch (Exception exception) {
					if (ConnectScreen.this.connectingCancelled) {
						return;
					}

					exception.printStackTrace();
					minecraft.setScreen(new DisconnectedScreen("connect.failed", "disconnect.genericReason", exception.toString()));
				}
			}
		}).start();
	}

	@Override
	public void tick() {
		if (this.networkHandler != null) {
			this.networkHandler.tick();
		}
	}

	@Override
	protected void keyPressed(char character, int keyCode) {
	}

	@Override
	public void init() {
		TranslationStorage translationStorage = TranslationStorage.getInstance();
		this.buttons.clear();
		this.buttons.add(new ButtonWidget(0, this.width / 2 - 100, this.height / 4 + 120 + 12, translationStorage.get("gui.cancel")));
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
		if (button.id == 0) {
			this.connectingCancelled = true;
			if (this.networkHandler != null) {
				this.networkHandler.disconnect();
			}

			this.minecraft.setScreen(new TitleScreen());
		}
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.renderBackground();
		TranslationStorage translationStorage = TranslationStorage.getInstance();
		if (this.networkHandler == null) {
			this.drawCenteredTextWithShadow(this.textRenderer, translationStorage.get("connect.connecting"), this.width / 2, this.height / 2 - 50, 16777215);
			this.drawCenteredTextWithShadow(this.textRenderer, "", this.width / 2, this.height / 2 - 10, 16777215);
		} else {
			this.drawCenteredTextWithShadow(this.textRenderer, translationStorage.get("connect.authorizing"), this.width / 2, this.height / 2 - 50, 16777215);
			this.drawCenteredTextWithShadow(this.textRenderer, this.networkHandler.message, this.width / 2, this.height / 2 - 10, 16777215);
		}

		super.render(mouseX, mouseY, delta);
	}
}
