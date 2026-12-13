package net.minecraft.client.render.block.entity;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityRegistry;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class MobSpawnerBlockEntityRenderer extends BlockEntityRenderer<MobSpawnerBlockEntity> {
	private Map<String, Entity> models = new HashMap<>();

	public void render(MobSpawnerBlockEntity mobSpawnerBlockEntity, double d, double e, double f, float g) {
		GL11.glPushMatrix();
		GL11.glTranslatef((float)d + 0.5F, (float)e, (float)f + 0.5F);
		Entity entity = this.models.get(mobSpawnerBlockEntity.getSpawnedEntityId());
		if (entity == null) {
			entity = EntityRegistry.create(mobSpawnerBlockEntity.getSpawnedEntityId(), null);
			this.models.put(mobSpawnerBlockEntity.getSpawnedEntityId(), entity);
		}

		if (entity != null) {
			entity.setWorld(mobSpawnerBlockEntity.world);
			float f7 = 0.4375F;
			GL11.glTranslatef(0.0F, 0.4F, 0.0F);
			GL11.glRotatef(
				(float)(mobSpawnerBlockEntity.lastRotation + (mobSpawnerBlockEntity.rotation - mobSpawnerBlockEntity.lastRotation) * g) * 10.0F, 0.0F, 1.0F, 0.0F
			);
			GL11.glRotatef(-30.0F, 1.0F, 0.0F, 0.0F);
			GL11.glTranslatef(0.0F, -0.4F, 0.0F);
			GL11.glScalef(f7, f7, f7);
			entity.setPositionAndAnglesKeepPrevAngles(d, e, f, 0.0F, 0.0F);
			EntityRenderDispatcher.INSTANCE.render(entity, 0.0, 0.0, 0.0, 0.0F, g);
		}

		GL11.glPopMatrix();
	}
}
