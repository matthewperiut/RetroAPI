package net.minecraft.client.gui.screen.ingame;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.network.packet.play.UpdateSignPacket;
import net.minecraft.util.CharacterUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class SignEditScreen extends Screen {
	protected String title = "Edit sign message:";
	private SignBlockEntity sign;
	private int ticksSinceOpened;
	private int currentRow = 0;
	private static final String VALID_CHARACTERS = CharacterUtils.VALID_CHARACTERS;

	public SignEditScreen(SignBlockEntity sign) {
		this.sign = sign;
	}

	@Override
	public void init() {
		this.buttons.clear();
		Keyboard.enableRepeatEvents(true);
		this.buttons.add(new ButtonWidget(0, this.width / 2 - 100, this.height / 4 + 120, "Done"));
	}

	@Override
	public void removed() {
		Keyboard.enableRepeatEvents(false);
		if (this.minecraft.world.isRemote) {
			this.minecraft.getNetworkHandler().sendPacket(new UpdateSignPacket(this.sign.x, this.sign.y, this.sign.z, this.sign.texts));
		}
	}

	@Override
	public void tick() {
		this.ticksSinceOpened++;
	}

	@Override
	protected void buttonClicked(ButtonWidget button) {
		if (button.active) {
			if (button.id == 0) {
				this.sign.markDirty();
				this.minecraft.setScreen(null);
			}
		}
	}

	@Override
	protected void keyPressed(char character, int keyCode) {
		if (keyCode == 200) {
			this.currentRow = this.currentRow - 1 & 3;
		}

		if (keyCode == 208 || keyCode == 28) {
			this.currentRow = this.currentRow + 1 & 3;
		}

		if (keyCode == 14 && this.sign.texts[this.currentRow].length() > 0) {
			this.sign.texts[this.currentRow] = this.sign.texts[this.currentRow].substring(0, this.sign.texts[this.currentRow].length() - 1);
		}

		if (VALID_CHARACTERS.indexOf(character) >= 0 && this.sign.texts[this.currentRow].length() < 15) {
			this.sign.texts[this.currentRow] = this.sign.texts[this.currentRow] + character;
		}
	}

	@Override
	public void render(int mouseX, int mouseY, float delta) {
		this.renderBackground();
		this.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 40, 16777215);
		GL11.glPushMatrix();
		GL11.glTranslatef(this.width / 2, 0.0F, 50.0F);
		float f = 93.75F;
		GL11.glScalef(-f, -f, -f);
		GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F);
		Block block = this.sign.getBlock();
		if (block == Block.SIGN) {
			float g = this.sign.getPushedBlockData() * 360 / 16.0F;
			GL11.glRotatef(g, 0.0F, 1.0F, 0.0F);
			GL11.glTranslatef(0.0F, -1.0625F, 0.0F);
		} else {
			int i = this.sign.getPushedBlockData();
			float h = 0.0F;
			if (i == 2) {
				h = 180.0F;
			}

			if (i == 4) {
				h = 90.0F;
			}

			if (i == 5) {
				h = -90.0F;
			}

			GL11.glRotatef(h, 0.0F, 1.0F, 0.0F);
			GL11.glTranslatef(0.0F, -1.0625F, 0.0F);
		}

		if (this.ticksSinceOpened / 6 % 2 == 0) {
			this.sign.currentRow = this.currentRow;
		}

		BlockEntityRenderDispatcher.INSTANCE.render(this.sign, -0.5, -0.75, -0.5, 0.0F);
		this.sign.currentRow = -1;
		GL11.glPopMatrix();
		super.render(mouseX, mouseY, delta);
	}
}
