package net.minecraft.client.render.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.entity.passive.SheepEntity;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class SheepEntityRenderer extends LivingEntityRenderer<SheepEntity> {
	public SheepEntityRenderer(EntityModel model, EntityModel furModel, float shadowRadius) {
		super(model, shadowRadius);
		this.setDecorationModel(furModel);
	}

	protected boolean bindTexture(SheepEntity sheepEntity, int i, float f) {
		if (i == 0 && !sheepEntity.isSheared()) {
			this.bindTexture("/mob/sheep_fur.png");
			float f4 = sheepEntity.getBrightnessAtEyes(f);
			int i5 = sheepEntity.getColor();
			GL11.glColor3f(f4 * SheepEntity.COLORS[i5][0], f4 * SheepEntity.COLORS[i5][1], f4 * SheepEntity.COLORS[i5][2]);
			return true;
		} else {
			return false;
		}
	}
}
