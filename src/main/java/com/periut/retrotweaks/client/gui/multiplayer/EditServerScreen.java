package com.periut.retrotweaks.client.gui.multiplayer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import com.periut.retroapi.client.gui.RetroTextField;
import com.periut.retroapi.client.gui.RetroTextFieldHolder;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.resource.language.TranslationStorage;

import org.lwjgl.input.Keyboard;

/**
 * Add-a-server / edit-a-server screen, on plain vanilla {@link TextFieldWidget}s. From MojangFix,
 * except that Enter works: the original compared the typed {@code character} against
 * {@code Keyboard.KEY_RETURN} (a keycode) so it never matched.
 */
@Environment(EnvType.CLIENT)
public class EditServerScreen extends Screen {

	private static final int ID_SAVE = 0;
	private static final int ID_CANCEL = 1;

	/** Name stored when the server-name field is left blank, and the ghost hint drawn in it meanwhile. */
	private static final String DEFAULT_SERVER_NAME = "Minecraft Server";

	private final ServerData server;
	private final MultiplayerScreen parent;
	private ButtonWidget button;
	private TextFieldWidget nameTextField;
	private TextFieldWidget ipTextField;

	public EditServerScreen(MultiplayerScreen parent, ServerData server) {
		this.parent = parent;
		this.server = server;
	}

	@Override
	public void tick() {
		this.nameTextField.tick();
		this.ipTextField.tick();
	}

	@Override
	public void init() {
		Keyboard.enableRepeatEvents(true);
		this.buttons.add(this.button = new ButtonWidget(ID_SAVE, this.width / 2 - 100, this.height / 4 + 96 + 12,
			this.server == null ? "Add Server" : "Edit"));
		this.buttons.add(new ButtonWidget(ID_CANCEL, this.width / 2 - 100, this.height / 4 + 120 + 12,
			TranslationStorage.getInstance().get("gui.cancel")));
		this.nameTextField = new TextFieldWidget(this, this.textRenderer, this.width / 2 - 100, 60, 200, 20,
			this.server == null ? "" : this.server.getName());
		this.nameTextField.setMaxLength(32);
		// RetroAPI backs the widget with a RetroTextField, whose placeholder lines up with the text.
		((RetroTextFieldHolder) this.nameTextField).retroapi$getRetroField().setHint(DEFAULT_SERVER_NAME);
		// Focused on open, matching DirectConnectScreen's single field: typing works immediately
		// without a click, and it gives Tab a defined starting point (name -> address -> name ...).
		this.nameTextField.focused = true;
		this.ipTextField = new TextFieldWidget(this, this.textRenderer, this.width / 2 - 100, 106, 200, 20,
			this.server == null ? "" : this.server.getIp());
		this.ipTextField.setMaxLength(32);
		this.updateButton();
	}

	/**
	 * Only the address is required. A blank name is filled in with {@link #DEFAULT_SERVER_NAME} on
	 * save (see {@link #resolvedServerName()}), so it never blocks the Add/Edit button.
	 */
	private void updateButton() {
		this.button.active = this.ipTextField.getText().trim().length() > 0;
	}

	/** The field's own text, or {@link #DEFAULT_SERVER_NAME} if that is blank or whitespace-only. */
	private String resolvedServerName() {
		String name = this.nameTextField.getText();
		return name.trim().length() > 0 ? name : DEFAULT_SERVER_NAME;
	}

	@Override
	public void removed() {
		Keyboard.enableRepeatEvents(false);
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
		if (!button.active) return;
		switch (button.id) {
			case ID_SAVE:
				if (this.server != null) {
					this.server.setName(this.resolvedServerName());
					this.server.setIp(this.ipTextField.getText());
				} else {
					this.parent.getServersList().add(new ServerData(this.resolvedServerName(), this.ipTextField.getText()));
				}
				this.parent.saveServers();
				this.minecraft.setScreen(this.parent);
				return;
			case ID_CANCEL:
				this.minecraft.setScreen(this.parent);
				return;
			default:
		}
	}

	@Override
	protected void keyPressed(char character, int keyCode) {
		if (keyCode == Keyboard.KEY_TAB) {
			// Not forwarded like every other key: TextFieldWidget#keyPressed calls Screen#handleTab()
			// itself when focused, so forwarding Tab to both fields would fire it twice in one press
			// (the second from the field that just received focus) and toggle focus straight back.
			this.handleTab();
			return;
		}
		this.nameTextField.keyPressed(character, keyCode);
		this.ipTextField.keyPressed(character, keyCode);
		this.updateButton();
		if (keyCode == Keyboard.KEY_RETURN) {
			this.buttonClicked(this.button);
		}
	}

	/** Moves focus between the two fields; see the Tab handling in {@link #keyPressed(char, int)}. */
	@Override
	public void handleTab() {
		if (this.nameTextField.focused) {
			this.nameTextField.setFocused(false);
			this.ipTextField.setFocused(true);
		} else {
			this.ipTextField.setFocused(false);
			this.nameTextField.setFocused(true);
		}
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int button) {
		super.mouseClicked(mouseX, mouseY, button);
		this.nameTextField.mouseClicked(mouseX, mouseY, button);
		this.ipTextField.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.renderBackground();
		this.drawCenteredTextWithShadow(this.textRenderer,
			this.server == null ? "Add Server" : "Edit Server Info", this.width / 2, 20, 0xFFFFFF);
		this.drawTextWithShadow(this.textRenderer, "Server Name:", this.width / 2 - 100, 47, 0xA0A0A0);
		this.drawTextWithShadow(this.textRenderer, "Server Address:", this.width / 2 - 100, 94, 0xA0A0A0);
		this.nameTextField.render();
		if (!RetroTextField.enhanceVanillaFields && !this.nameTextField.focused
			&& this.nameTextField.getText().length() == 0) {
			// Plain vanilla widget (RetroAPI's field turned off): the hint goes exactly where the text
			// would start, and only while unfocused, where it cannot collide with the "_" caret.
			this.drawTextWithShadow(this.textRenderer, DEFAULT_SERVER_NAME,
				this.width / 2 - 100 + 4, 60 + (20 - 8) / 2, 0x707070);
		}
		this.ipTextField.render();
		super.render(mouseX, mouseY, delta);
	}
}
