package net.minecraft.entity;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.EnvironmentInterface;
import net.fabricmc.api.EnvironmentInterfaces;

@EnvironmentInterfaces(@EnvironmentInterface(value = EnvType.SERVER, itf = SpawnableEntity.class))
public interface Monster extends SpawnableEntity {
}
