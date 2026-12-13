package com.periut.retronetwork.predict.mixin.client;

import com.periut.retronetwork.predict.client.AdaptiveLerp;
import com.periut.retronetwork.predict.client.RemoteMotion;

import net.minecraft.client.network.OtherPlayerEntity;
import net.minecraft.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class AdaptiveLerpLivingMixin implements AdaptiveLerp.Tracked, RemoteMotion.Tracked {
	@Unique private final int[] retronetwork$lerpLast = new int[1];
	@Unique private final float[] retronetwork$lerpAverage = new float[1];
	@Unique private final double[] retronetwork$motion = new double[12];

	@Override
	public double[] retronetwork$motion() {
		return this.retronetwork$motion;
	}

	@Inject(method = "setPositionAndAnglesAvoidEntities", at = @At("HEAD"))
	private void retronetwork$serverPosition(double x, double y, double z, float yaw, float pitch, int steps, CallbackInfo ci) {
		RemoteMotion.onServerPosition((LivingEntity) (Object) this, x, y, z);
	}

	@Override
	public int[] retronetwork$lerpLast() {
		return this.retronetwork$lerpLast;
	}

	@Override
	public float[] retronetwork$lerpAverage() {
		return this.retronetwork$lerpAverage;
	}

	@ModifyVariable(method = "setPositionAndAnglesAvoidEntities", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int retronetwork$adaptiveSteps(int steps) {
		return AdaptiveLerp.steps((LivingEntity) (Object) this, steps);
	}
}
