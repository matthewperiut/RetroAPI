package net.minecraft.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.Session;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

@Environment(EnvType.CLIENT)
public class TestInteractionManager extends InteractionManager {
	public TestInteractionManager(Minecraft minecraft) {
		super(minecraft);
		this.noTick = true;
	}

	@Override
	public void preparePlayerRespawn(PlayerEntity player) {
		for (int i = 0; i < 9; i++) {
			if (player.inventory.main[i] == null) {
				this.minecraft.player.inventory.main[i] = new ItemStack(Session.CREATIVE_INVENTORY.get(i));
			} else {
				this.minecraft.player.inventory.main[i].count = 1;
			}
		}
	}

	@Override
	public boolean canBeRendered() {
		return false;
	}

	@Override
	public void setWorld(World world) {
		super.setWorld(world);
	}

	@Override
	public void tick() {
	}
}
