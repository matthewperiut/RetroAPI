package net.minecraft.client.gui.screen.world;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.SingleplayerInteractionManager;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.resource.language.TranslationStorage;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.storage.WorldSaveInfo;
import net.minecraft.world.storage.WorldStorageSource;

@Environment(EnvType.CLIENT)
public class SelectWorldScreen extends Screen {
	private final DateFormat dateFormat = new SimpleDateFormat();
	protected Screen parent;
	protected String title = "Select world";
	private boolean selected = false;
	private int selectedWorldId;
	private List<WorldSaveInfo> saves;
	private SelectWorldScreen.WorldListWidget worldList;
	private String worldText;
	private String conversionText;
	private boolean isInChildScreen;
	private ButtonWidget renameWorldButton;
	private ButtonWidget playSelectedWorldButton;
	private ButtonWidget deleteWorldButton;

	public SelectWorldScreen(Screen parent) {
		this.parent = parent;
	}

	@Override
	public void init() {
		TranslationStorage translationStorage = TranslationStorage.getInstance();
		this.title = translationStorage.get("selectWorld.title");
		this.worldText = translationStorage.get("selectWorld.world");
		this.conversionText = translationStorage.get("selectWorld.conversion");
		this.getSaves();
		this.worldList = new SelectWorldScreen.WorldListWidget();
		this.worldList.registerButtons(this.buttons, 4, 5);
		this.addButton();
	}

	private void getSaves() {
		WorldStorageSource worldStorageSource = this.minecraft.getWorldStorageSource();
		this.saves = worldStorageSource.getAll();
		Collections.sort(this.saves);
		this.selectedWorldId = -1;
	}

	protected String getSaveFileNames(int index) {
		return this.saves.get(index).getSaveName();
	}

	protected String getWorldName(int index) {
		String string = this.saves.get(index).getName();
		if (string == null || MathHelper.isNullOrEmpty(string)) {
			TranslationStorage translationStorage = TranslationStorage.getInstance();
			string = translationStorage.get("selectWorld.world") + " " + (index + 1);
		}

		return string;
	}

	public void addButton() {
		TranslationStorage translationStorage = TranslationStorage.getInstance();
		this.buttons
			.add(this.playSelectedWorldButton = new ButtonWidget(1, this.width / 2 - 154, this.height - 52, 150, 20, translationStorage.get("selectWorld.select")));
		this.buttons.add(this.renameWorldButton = new ButtonWidget(6, this.width / 2 - 154, this.height - 28, 70, 20, translationStorage.get("selectWorld.rename")));
		this.buttons.add(this.deleteWorldButton = new ButtonWidget(2, this.width / 2 - 74, this.height - 28, 70, 20, translationStorage.get("selectWorld.delete")));
		this.buttons.add(new ButtonWidget(3, this.width / 2 + 4, this.height - 52, 150, 20, translationStorage.get("selectWorld.create")));
		this.buttons.add(new ButtonWidget(0, this.width / 2 + 4, this.height - 28, 150, 20, translationStorage.get("gui.cancel")));
		this.playSelectedWorldButton.active = false;
		this.renameWorldButton.active = false;
		this.deleteWorldButton.active = false;
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
		if (button.active) {
			if (button.id == 2) {
				String string2 = this.getWorldName(this.selectedWorldId);
				if (string2 != null) {
					this.isInChildScreen = true;
					TranslationStorage translationStorage = TranslationStorage.getInstance();
					String string4 = translationStorage.get("selectWorld.deleteQuestion");
					String string5 = "'" + string2 + "' " + translationStorage.get("selectWorld.deleteWarning");
					String string6 = translationStorage.get("selectWorld.deleteButton");
					String string7 = translationStorage.get("gui.cancel");
					ConfirmScreen confirmScreen = new ConfirmScreen(this, string4, string5, string6, string7, this.selectedWorldId);
					this.minecraft.setScreen(confirmScreen);
				}
			} else if (button.id == 1) {
				this.selectWorld(this.selectedWorldId);
			} else if (button.id == 3) {
				this.minecraft.setScreen(new CreateWorldScreen(this));
			} else if (button.id == 6) {
				this.minecraft.setScreen(new EditWorldScreen(this, this.getSaveFileNames(this.selectedWorldId)));
			} else if (button.id == 0) {
				this.minecraft.setScreen(this.parent);
			} else {
				this.worldList.buttonClicked(button);
			}
		}
	}

	public void selectWorld(int id) {
		this.minecraft.setScreen(null);
		if (!this.selected) {
			this.selected = true;
			this.minecraft.interactionManager = new SingleplayerInteractionManager(this.minecraft);
			String string = this.getSaveFileNames(id);
			if (string == null) {
				string = "World" + id;
			}

			this.minecraft.startGame(string, this.getWorldName(id), 0L);
			this.minecraft.setScreen(null);
		}
	}

	@Override
	public void confirmed(boolean confirmed, int id) {
		if (this.isInChildScreen) {
			this.isInChildScreen = false;
			if (confirmed) {
				WorldStorageSource worldStorageSource = this.minecraft.getWorldStorageSource();
				worldStorageSource.flush();
				worldStorageSource.delete(this.getSaveFileNames(id));
				this.getSaves();
			}

			this.minecraft.setScreen(this);
		}
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.worldList.render(mouseX, mouseY, delta);
		this.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20, 16777215);
		super.render(mouseX, mouseY, delta);
	}

	@Environment(EnvType.CLIENT)
	class WorldListWidget extends EntryListWidget {
		public WorldListWidget() {
			super(SelectWorldScreen.this.minecraft, SelectWorldScreen.this.width, SelectWorldScreen.this.height, 32, SelectWorldScreen.this.height - 64, 36);
		}

		@Override
		protected int getEntryCount() {
			return SelectWorldScreen.this.saves.size();
		}

		@Override
		protected void entryClicked(int index, boolean doubleClick) {
			SelectWorldScreen.this.selectedWorldId = index;
			int i = SelectWorldScreen.this.selectedWorldId >= 0 && SelectWorldScreen.this.selectedWorldId < this.getEntryCount() ? 1 : 0;
			SelectWorldScreen.this.playSelectedWorldButton.active = (boolean)i;
			SelectWorldScreen.this.renameWorldButton.active = (boolean)i;
			SelectWorldScreen.this.deleteWorldButton.active = (boolean)i;
			if (doubleClick && i != 0) {
				SelectWorldScreen.this.selectWorld(index);
			}
		}

		@Override
		protected boolean isSelectedEntry(int index) {
			return index == SelectWorldScreen.this.selectedWorldId;
		}

		@Override
		protected int getEntriesHeight() {
			return SelectWorldScreen.this.saves.size() * 36;
		}

		@Override
		protected void renderBackground() {
			SelectWorldScreen.this.renderBackground();
		}

		@Override
		protected void renderEntry(int index, int x, int y, int i, Tessellator tessellator) {
			WorldSaveInfo worldSaveInfo = SelectWorldScreen.this.saves.get(index);
			String string7 = worldSaveInfo.getName();
			if (string7 == null || MathHelper.isNullOrEmpty(string7)) {
				string7 = SelectWorldScreen.this.worldText + " " + (index + 1);
			}

			String string8 = worldSaveInfo.getSaveName();
			string8 = string8 + " (" + SelectWorldScreen.this.dateFormat.format(new Date(worldSaveInfo.getLastPlayed()));
			long l = worldSaveInfo.getSize();
			string8 = string8 + ", " + (float)(l / 1024L * 100L / 1024L) / 100.0F + " MB)";
			String string10 = "";
			if (worldSaveInfo.isSameVersion()) {
				string10 = SelectWorldScreen.this.conversionText + " " + string10;
			}

			SelectWorldScreen.this.drawTextWithShadow(SelectWorldScreen.this.textRenderer, string7, x + 2, y + 1, 16777215);
			SelectWorldScreen.this.drawTextWithShadow(SelectWorldScreen.this.textRenderer, string8, x + 2, y + 12, 8421504);
			SelectWorldScreen.this.drawTextWithShadow(SelectWorldScreen.this.textRenderer, string10, x + 2, y + 12 + 10, 8421504);
		}
	}
}
