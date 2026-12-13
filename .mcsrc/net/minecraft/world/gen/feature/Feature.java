package net.minecraft.world.gen.feature;

import java.util.Random;
import net.minecraft.world.World;

public abstract class Feature {
	public abstract boolean generate(World world, Random random, int x, int y, int z);

	public void prepare(double d0, double d1, double d2) {
	}
}
