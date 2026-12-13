package net.minecraft.block;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.NoteBlockBlockEntity;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

public class NoteBlock extends BlockWithEntity {
	public NoteBlock(int id) {
		super(id, 74, Material.WOOD);
	}

	@Override
	public int getTexture(int side) {
		return this.textureId;
	}

	@Override
	public void neighborUpdate(World world, int x, int y, int z, int id) {
		if (id > 0 && Block.BLOCKS[id].canEmitRedstonePower()) {
			int i = world.isStrongPowered(x, y, z);
			NoteBlockBlockEntity noteBlockBlockEntity = (NoteBlockBlockEntity)world.getBlockEntity(x, y, z);
			if (noteBlockBlockEntity.powered != i) {
				if (i != 0) {
					noteBlockBlockEntity.playNote(world, x, y, z);
				}

				noteBlockBlockEntity.powered = (boolean)i;
			}
		}
	}

	@Override
	public boolean onUse(World world, int x, int y, int z, PlayerEntity player) {
		if (world.isRemote) {
			return true;
		}

		NoteBlockBlockEntity noteBlockBlockEntity = (NoteBlockBlockEntity)world.getBlockEntity(x, y, z);
		noteBlockBlockEntity.cycleNote();
		noteBlockBlockEntity.playNote(world, x, y, z);
		return true;
	}

	@Override
	public void onBlockBreakStart(World world, int x, int y, int z, PlayerEntity player) {
		if (!world.isRemote) {
			NoteBlockBlockEntity noteBlockBlockEntity = (NoteBlockBlockEntity)world.getBlockEntity(x, y, z);
			noteBlockBlockEntity.playNote(world, x, y, z);
		}
	}

	@Override
	protected BlockEntity createBlockEntity() {
		return new NoteBlockBlockEntity();
	}

	@Override
	public void onBlockAction(World world, int x, int y, int z, int data1, int data2) {
		float f = (float)Math.pow(2.0, (data2 - 12) / 12.0);
		String string = "harp";
		if (data1 == 1) {
			string = "bd";
		}

		if (data1 == 2) {
			string = "snare";
		}

		if (data1 == 3) {
			string = "hat";
		}

		if (data1 == 4) {
			string = "bassattack";
		}

		world.playSound(x + 0.5, y + 0.5, z + 0.5, "note." + string, 3.0F, f);
		world.addParticle("note", x + 0.5, y + 1.2, z + 0.5, data2 / 24.0, 0.0, 0.0);
	}
}
