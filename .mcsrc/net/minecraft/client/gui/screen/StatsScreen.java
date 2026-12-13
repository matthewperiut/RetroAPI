package net.minecraft.client.gui.screen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.resource.language.TranslationStorage;
import net.minecraft.item.Item;
import net.minecraft.stat.ItemOrBlockStat;
import net.minecraft.stat.PlayerStats;
import net.minecraft.stat.Stat;
import net.minecraft.stat.Stats;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class StatsScreen extends Screen {
	private static ItemRenderer itemRenderer = new ItemRenderer();
	protected Screen parent;
	protected String title = "Select world";
	private StatsScreen.GeneralStatsListWidget generalStats;
	private StatsScreen.ItemStatsListWidget itemStats;
	private StatsScreen.BlockStatsListWidget blockStats;
	private PlayerStats stats;
	private EntryListWidget selectedStatsList = null;

	public StatsScreen(Screen parent, PlayerStats stats) {
		this.parent = parent;
		this.stats = stats;
	}

	@Override
	public void init() {
		this.title = I18n.getTranslation("gui.stats");
		this.generalStats = new StatsScreen.GeneralStatsListWidget();
		this.generalStats.registerButtons(this.buttons, 1, 1);
		this.itemStats = new StatsScreen.ItemStatsListWidget();
		this.itemStats.registerButtons(this.buttons, 1, 1);
		this.blockStats = new StatsScreen.BlockStatsListWidget();
		this.blockStats.registerButtons(this.buttons, 1, 1);
		this.selectedStatsList = this.generalStats;
		this.createButtons();
	}

	public void createButtons() {
		TranslationStorage translationStorage = TranslationStorage.getInstance();
		this.buttons.add(new ButtonWidget(0, this.width / 2 + 4, this.height - 28, 150, 20, translationStorage.get("gui.done")));
		this.buttons.add(new ButtonWidget(1, this.width / 2 - 154, this.height - 52, 100, 20, translationStorage.get("stat.generalButton")));
		ButtonWidget buttonWidget2;
		this.buttons.add(buttonWidget2 = new ButtonWidget(2, this.width / 2 - 46, this.height - 52, 100, 20, translationStorage.get("stat.blocksButton")));
		ButtonWidget buttonWidget3;
		this.buttons.add(buttonWidget3 = new ButtonWidget(3, this.width / 2 + 62, this.height - 52, 100, 20, translationStorage.get("stat.itemsButton")));
		if (this.blockStats.getEntryCount() == 0) {
			buttonWidget2.active = false;
		}

		if (this.itemStats.getEntryCount() == 0) {
			buttonWidget3.active = false;
		}
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
		if (button.active) {
			if (button.id == 0) {
				this.minecraft.setScreen(this.parent);
			} else if (button.id == 1) {
				this.selectedStatsList = this.generalStats;
			} else if (button.id == 3) {
				this.selectedStatsList = this.itemStats;
			} else if (button.id == 2) {
				this.selectedStatsList = this.blockStats;
			} else {
				this.selectedStatsList.buttonClicked(button);
			}
		}
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.selectedStatsList.render(mouseX, mouseY, delta);
		this.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20, 16777215);
		super.render(mouseX, mouseY, delta);
	}

	private void render(int mouseX, int mouseY, int tickDelta) {
		this.renderIcon(mouseX + 1, mouseY + 1);
		GL11.glEnable(32826);
		GL11.glPushMatrix();
		GL11.glRotatef(180.0F, 1.0F, 0.0F, 0.0F);
		Lighting.turnOn();
		GL11.glPopMatrix();
		itemRenderer.renderGuiItem(this.textRenderer, this.minecraft.textureManager, tickDelta, 0, Item.ITEMS[tickDelta].getTextureId(0), mouseX + 2, mouseY + 2);
		Lighting.turnOff();
		GL11.glDisable(32826);
	}

	private void renderIcon(int x, int y) {
		this.renderIcon(x, y, 0, 0);
	}

	private void renderIcon(int x, int y, int u, int v) {
		int i = this.minecraft.textureManager.getTextureId("/gui/slot.png");
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		this.minecraft.textureManager.bindTexture(i);
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.startQuads();
		tessellator.vertex(x + 0, y + 18, this.zOffset, (u + 0) * 0.0078125F, (v + 18) * 0.0078125F);
		tessellator.vertex(x + 18, y + 18, this.zOffset, (u + 18) * 0.0078125F, (v + 18) * 0.0078125F);
		tessellator.vertex(x + 18, y + 0, this.zOffset, (u + 18) * 0.0078125F, (v + 0) * 0.0078125F);
		tessellator.vertex(x + 0, y + 0, this.zOffset, (u + 0) * 0.0078125F, (v + 0) * 0.0078125F);
		tessellator.draw();
	}

	@Environment(EnvType.CLIENT)
	abstract class AbstractStatsListWidget extends EntryListWidget {
		protected int clickedIconId = -1;
		protected List<ItemOrBlockStat> entries;
		protected Comparator<ItemOrBlockStat> statComparator;
		protected int selectedTab = -1;
		protected int statSortOrder = 0;

		protected AbstractStatsListWidget() {
			super(StatsScreen.this.minecraft, StatsScreen.this.width, StatsScreen.this.height, 32, StatsScreen.this.height - 64, 20);
			this.setRenderSelectionHighlight(false);
			this.setHeader(true, 20);
		}

		@Override
		protected void entryClicked(int index, boolean doubleClick) {
		}

		@Override
		protected boolean isSelectedEntry(int index) {
			return false;
		}

		@Override
		protected void renderBackground() {
			StatsScreen.this.renderBackground();
		}

		@Override
		protected void renderHeader(int x, int y, Tessellator tessellator) {
			if (!Mouse.isButtonDown(0)) {
				this.clickedIconId = -1;
			}

			if (this.clickedIconId == 0) {
				StatsScreen.this.renderIcon(x + 115 - 18, y + 1, 0, 0);
			} else {
				StatsScreen.this.renderIcon(x + 115 - 18, y + 1, 0, 18);
			}

			if (this.clickedIconId == 1) {
				StatsScreen.this.renderIcon(x + 165 - 18, y + 1, 0, 0);
			} else {
				StatsScreen.this.renderIcon(x + 165 - 18, y + 1, 0, 18);
			}

			if (this.clickedIconId == 2) {
				StatsScreen.this.renderIcon(x + 215 - 18, y + 1, 0, 0);
			} else {
				StatsScreen.this.renderIcon(x + 215 - 18, y + 1, 0, 18);
			}

			if (this.selectedTab != -1) {
				int i = 79;
				int j = 18;
				if (this.selectedTab == 1) {
					i = 129;
				} else if (this.selectedTab == 2) {
					i = 179;
				}

				if (this.statSortOrder == 1) {
					j = 36;
				}

				StatsScreen.this.renderIcon(x + i, y + 1, j, 0);
			}
		}

		@Override
		protected void headerClicked(int x, int y) {
			this.clickedIconId = -1;
			if (x >= 79 && x < 115) {
				this.clickedIconId = 0;
			} else if (x >= 129 && x < 165) {
				this.clickedIconId = 1;
			} else if (x >= 179 && x < 215) {
				this.clickedIconId = 2;
			}

			if (this.clickedIconId >= 0) {
				this.click(this.clickedIconId);
				StatsScreen.this.minecraft.soundManager.playSound("random.click", 1.0F, 1.0F);
			}
		}

		@Override
		protected final int getEntryCount() {
			return this.entries.size();
		}

		protected final ItemOrBlockStat getEntry(int index) {
			return this.entries.get(index);
		}

		protected abstract String getColumnHeader(int column);

		protected void renderStat(ItemOrBlockStat stat, int x, int y, boolean isRowEven) {
			if (stat != null) {
				String string5 = stat.format(StatsScreen.this.stats.get(stat));
				StatsScreen.this.drawTextWithShadow(
					StatsScreen.this.textRenderer, string5, x - StatsScreen.this.textRenderer.getWidth(string5), y + 5, isRowEven ? 16777215 : 9474192
				);
			} else {
				String string6 = "-";
				StatsScreen.this.drawTextWithShadow(
					StatsScreen.this.textRenderer, string6, x - StatsScreen.this.textRenderer.getWidth(string6), y + 5, isRowEven ? 16777215 : 9474192
				);
			}
		}

		@Override
		protected void renderDecorations(int mouseX, int mouseY) {
			if (mouseY >= this.top && mouseY <= this.bottom) {
				int i = this.getEntryAt(mouseX, mouseY);
				int j = StatsScreen.this.width / 2 - 92 - 16;
				if (i >= 0) {
					if (mouseX < j + 40 || mouseX > j + 40 + 20) {
						return;
					}

					ItemOrBlockStat itemOrBlockStat = this.getEntry(i);
					this.renderStat(itemOrBlockStat, mouseX, mouseY);
				} else {
					String string = "";
					if (mouseX >= j + 115 - 18 && mouseX <= j + 115) {
						string = this.getColumnHeader(0);
					} else if (mouseX >= j + 165 - 18 && mouseX <= j + 165) {
						string = this.getColumnHeader(1);
					} else {
						if (mouseX < j + 215 - 18 || mouseX > j + 215) {
							return;
						}

						string = this.getColumnHeader(2);
					}

					string = ("" + TranslationStorage.getInstance().get(string)).trim();
					if (string.length() > 0) {
						int k = mouseX + 12;
						int l = mouseY - 12;
						int m = StatsScreen.this.textRenderer.getWidth(string);
						StatsScreen.this.fillGradient(k - 3, l - 3, k + m + 3, l + 8 + 3, -1073741824, -1073741824);
						StatsScreen.this.textRenderer.drawWithShadow(string, k, l, -1);
					}
				}
			}
		}

		protected void renderStat(ItemOrBlockStat stat, int x, int y) {
			if (stat != null) {
				Item item = Item.ITEMS[stat.getItemOrBlockId()];
				String string = ("" + TranslationStorage.getInstance().getClientTranslation(item.getTranslationKey())).trim();
				if (string.length() > 0) {
					int i = x + 12;
					int j = y - 12;
					int k = StatsScreen.this.textRenderer.getWidth(string);
					StatsScreen.this.fillGradient(i - 3, j - 3, i + k + 3, j + 8 + 3, -1073741824, -1073741824);
					StatsScreen.this.textRenderer.drawWithShadow(string, i, j, -1);
				}
			}
		}

		protected void click(int buttonDownTime) {
			if (buttonDownTime != this.selectedTab) {
				this.selectedTab = buttonDownTime;
				this.statSortOrder = -1;
			} else if (this.statSortOrder == -1) {
				this.statSortOrder = 1;
			} else {
				this.selectedTab = -1;
				this.statSortOrder = 0;
			}

			Collections.sort(this.entries, this.statComparator);
		}
	}

	@Environment(EnvType.CLIENT)
	class BlockStatsListWidget extends StatsScreen.AbstractStatsListWidget {
		public BlockStatsListWidget() {
			this.entries = new ArrayList<>();

			for (ItemOrBlockStat itemOrBlockStat : Stats.BLOCK_MINED_STATS) {
				int i = 0;
				int j = itemOrBlockStat.getItemOrBlockId();
				if (StatsScreen.this.stats.get(itemOrBlockStat) > 0) {
					i = 1;
				} else if (Stats.USED[j] != null && StatsScreen.this.stats.get(Stats.USED[j]) > 0) {
					i = 1;
				} else if (Stats.CRAFTED[j] != null && StatsScreen.this.stats.get(Stats.CRAFTED[j]) > 0) {
					i = 1;
				}

				if (i != 0) {
					this.entries.add(itemOrBlockStat);
				}
			}

			this.statComparator = new Comparator<ItemOrBlockStat>() {
				public int compare(ItemOrBlockStat itemOrBlockStat, ItemOrBlockStat itemOrBlockStat2) {
					int i = itemOrBlockStat.getItemOrBlockId();
					int j = itemOrBlockStat2.getItemOrBlockId();
					Object object5 = null;
					Object object11 = null;
					if (BlockStatsListWidget.this.selectedTab == 2) {
						object5 = Stats.MINE_BLOCK[i];
						object11 = Stats.MINE_BLOCK[j];
					} else if (BlockStatsListWidget.this.selectedTab == 0) {
						object5 = Stats.CRAFTED[i];
						object11 = Stats.CRAFTED[j];
					} else if (BlockStatsListWidget.this.selectedTab == 1) {
						object5 = Stats.USED[i];
						object11 = Stats.USED[j];
					}

					if (object5 != null || object11 != null) {
						if (object5 == null) {
							return 1;
						}

						if (object11 == null) {
							return -1;
						}

						int k = StatsScreen.this.stats.get((Stat)object5);
						int l = StatsScreen.this.stats.get((Stat)object11);
						if (k != l) {
							return (k - l) * BlockStatsListWidget.this.statSortOrder;
						}
					}

					return i - j;
				}
			};
		}

		@Override
		protected void renderHeader(int x, int y, Tessellator tessellator) {
			super.renderHeader(x, y, tessellator);
			if (this.clickedIconId == 0) {
				StatsScreen.this.renderIcon(x + 115 - 18 + 1, y + 1 + 1, 18, 18);
			} else {
				StatsScreen.this.renderIcon(x + 115 - 18, y + 1, 18, 18);
			}

			if (this.clickedIconId == 1) {
				StatsScreen.this.renderIcon(x + 165 - 18 + 1, y + 1 + 1, 36, 18);
			} else {
				StatsScreen.this.renderIcon(x + 165 - 18, y + 1, 36, 18);
			}

			if (this.clickedIconId == 2) {
				StatsScreen.this.renderIcon(x + 215 - 18 + 1, y + 1 + 1, 54, 18);
			} else {
				StatsScreen.this.renderIcon(x + 215 - 18, y + 1, 54, 18);
			}
		}

		@Override
		protected void renderEntry(int index, int x, int y, int i, Tessellator tessellator) {
			ItemOrBlockStat itemOrBlockStat = this.getEntry(index);
			int i7 = itemOrBlockStat.getItemOrBlockId();
			StatsScreen.this.render(x + 40, y, i7);
			this.renderStat((ItemOrBlockStat)Stats.CRAFTED[i7], x + 115, y, index % 2 == 0);
			this.renderStat((ItemOrBlockStat)Stats.USED[i7], x + 165, y, index % 2 == 0);
			this.renderStat(itemOrBlockStat, x + 215, y, index % 2 == 0);
		}

		@Override
		protected String getColumnHeader(int column) {
			if (column == 0) {
				return "stat.crafted";
			} else {
				return column == 1 ? "stat.used" : "stat.mined";
			}
		}
	}

	@Environment(EnvType.CLIENT)
	class GeneralStatsListWidget extends EntryListWidget {
		public GeneralStatsListWidget() {
			super(StatsScreen.this.minecraft, StatsScreen.this.width, StatsScreen.this.height, 32, StatsScreen.this.height - 64, 10);
			this.setRenderSelectionHighlight(false);
		}

		@Override
		protected int getEntryCount() {
			return Stats.GENERAL_STATS.size();
		}

		@Override
		protected void entryClicked(int index, boolean doubleClick) {
		}

		@Override
		protected boolean isSelectedEntry(int index) {
			return false;
		}

		@Override
		protected int getEntriesHeight() {
			return this.getEntryCount() * 10;
		}

		@Override
		protected void renderBackground() {
			StatsScreen.this.renderBackground();
		}

		@Override
		protected void renderEntry(int index, int x, int y, int i, Tessellator tessellator) {
			Stat stat = Stats.GENERAL_STATS.get(index);
			StatsScreen.this.drawTextWithShadow(StatsScreen.this.textRenderer, stat.stringId, x + 2, y + 1, index % 2 == 0 ? 16777215 : 9474192);
			String string = stat.format(StatsScreen.this.stats.get(stat));
			StatsScreen.this.drawTextWithShadow(
				StatsScreen.this.textRenderer, string, x + 2 + 213 - StatsScreen.this.textRenderer.getWidth(string), y + 1, index % 2 == 0 ? 16777215 : 9474192
			);
		}
	}

	@Environment(EnvType.CLIENT)
	class ItemStatsListWidget extends StatsScreen.AbstractStatsListWidget {
		public ItemStatsListWidget() {
			this.entries = new ArrayList<>();

			for (ItemOrBlockStat itemOrBlockStat : Stats.ITEM_STATS) {
				int i = 0;
				int j = itemOrBlockStat.getItemOrBlockId();
				if (StatsScreen.this.stats.get(itemOrBlockStat) > 0) {
					i = 1;
				} else if (Stats.BROKEN[j] != null && StatsScreen.this.stats.get(Stats.BROKEN[j]) > 0) {
					i = 1;
				} else if (Stats.CRAFTED[j] != null && StatsScreen.this.stats.get(Stats.CRAFTED[j]) > 0) {
					i = 1;
				}

				if (i != 0) {
					this.entries.add(itemOrBlockStat);
				}
			}

			this.statComparator = new Comparator<ItemOrBlockStat>() {
				public int compare(ItemOrBlockStat itemOrBlockStat, ItemOrBlockStat itemOrBlockStat2) {
					int i = itemOrBlockStat.getItemOrBlockId();
					int j = itemOrBlockStat2.getItemOrBlockId();
					Object object5 = null;
					Object object11 = null;
					if (ItemStatsListWidget.this.selectedTab == 0) {
						object5 = Stats.BROKEN[i];
						object11 = Stats.BROKEN[j];
					} else if (ItemStatsListWidget.this.selectedTab == 1) {
						object5 = Stats.CRAFTED[i];
						object11 = Stats.CRAFTED[j];
					} else if (ItemStatsListWidget.this.selectedTab == 2) {
						object5 = Stats.USED[i];
						object11 = Stats.USED[j];
					}

					if (object5 != null || object11 != null) {
						if (object5 == null) {
							return 1;
						}

						if (object11 == null) {
							return -1;
						}

						int k = StatsScreen.this.stats.get((Stat)object5);
						int l = StatsScreen.this.stats.get((Stat)object11);
						if (k != l) {
							return (k - l) * ItemStatsListWidget.this.statSortOrder;
						}
					}

					return i - j;
				}
			};
		}

		@Override
		protected void renderHeader(int x, int y, Tessellator tessellator) {
			super.renderHeader(x, y, tessellator);
			if (this.clickedIconId == 0) {
				StatsScreen.this.renderIcon(x + 115 - 18 + 1, y + 1 + 1, 72, 18);
			} else {
				StatsScreen.this.renderIcon(x + 115 - 18, y + 1, 72, 18);
			}

			if (this.clickedIconId == 1) {
				StatsScreen.this.renderIcon(x + 165 - 18 + 1, y + 1 + 1, 18, 18);
			} else {
				StatsScreen.this.renderIcon(x + 165 - 18, y + 1, 18, 18);
			}

			if (this.clickedIconId == 2) {
				StatsScreen.this.renderIcon(x + 215 - 18 + 1, y + 1 + 1, 36, 18);
			} else {
				StatsScreen.this.renderIcon(x + 215 - 18, y + 1, 36, 18);
			}
		}

		@Override
		protected void renderEntry(int index, int x, int y, int i, Tessellator tessellator) {
			ItemOrBlockStat itemOrBlockStat = this.getEntry(index);
			int i7 = itemOrBlockStat.getItemOrBlockId();
			StatsScreen.this.render(x + 40, y, i7);
			this.renderStat((ItemOrBlockStat)Stats.BROKEN[i7], x + 115, y, index % 2 == 0);
			this.renderStat((ItemOrBlockStat)Stats.CRAFTED[i7], x + 165, y, index % 2 == 0);
			this.renderStat(itemOrBlockStat, x + 215, y, index % 2 == 0);
		}

		@Override
		protected String getColumnHeader(int column) {
			if (column == 1) {
				return "stat.crafted";
			} else {
				return column == 2 ? "stat.used" : "stat.depleted";
			}
		}
	}
}
