package net.minecraft.world.chunk;

import net.minecraft.block.Block;

public class BlockSource {
	private static byte[] BLOCKS = new byte[256];

	public static void fill(byte[] blocks) {
		for (int i = 0; i < blocks.length; i++) {
			blocks[i] = BLOCKS[blocks[i] & 0xFF];
		}
	}

	static {
		try {
			for (int i = 0; i < 256; i++) {
				int j = (byte)i;
				if (j != 0 && Block.BLOCKS[j & 0xFF] == null) {
					j = 0;
				}

				BLOCKS[i] = (byte)j;
			}
		} catch (Exception exception) {
			exception.printStackTrace();
		}
	}
}
