package net.minecraft.client.render;

import java.nio.Buffer;
import java.nio.FloatBuffer;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.TestInteractionManager;
import net.minecraft.client.particle.FireSmokeParticle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.particle.RainSplashParticle;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.platform.Lighting;
import net.minecraft.client.util.GlAllocationUtils;
import net.minecraft.client.util.ScreenScaler;
import net.minecraft.client.util.SmoothUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.ChunkSource;
import net.minecraft.world.chunk.LegacyChunkCache;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GLContext;
import org.lwjgl.util.glu.GLU;

@Environment(EnvType.CLIENT)
public class GameRenderer {
	public static boolean anaglyph3d = false;
	public static int activeEye;
	private Minecraft client;
	private float viewDistance = 0.0F;
	public HeldItemRenderer heldItemRenderer;
	private int ticks;
	private Entity targetedEntity = null;
	private SmoothUtil cinematicCameraYawSmoother = new SmoothUtil();
	private SmoothUtil cinematicCameraPitchSmoother = new SmoothUtil();
	private SmoothUtil f_49954986 = new SmoothUtil();
	private SmoothUtil f_45824848 = new SmoothUtil();
	private SmoothUtil f_09739681 = new SmoothUtil();
	private SmoothUtil f_60257034 = new SmoothUtil();
	private float thirdPersonDistance = 4.0F;
	private float prevThirdPersonDistance = 4.0F;
	private float thirdPersonYaw = 0.0F;
	private float prevThirdPersonYaw = 0.0F;
	private float thirdPersonPitch = 0.0F;
	private float prevThirdPersonPitch = 0.0F;
	private float cameraRoll = 0.0F;
	private float prevCameraRoll = 0.0F;
	private float cameraRollAmount = 0.0F;
	private float prevCameraRollAmount = 0.0F;
	private boolean renderFog = false;
	private double zoom = 1.0;
	private double zoomX = 0.0;
	private double zoomY = 0.0;
	private long lastInactiveTime = System.currentTimeMillis();
	private long lastFrameTime = 0L;
	private Random random = new Random();
	private int rainSoundCounter = 0;
	volatile int leftEyeRenderPass = 0;
	volatile int rightEyeRenderPass = 0;
	FloatBuffer fogColorBuffer = GlAllocationUtils.allocateFloatBuffer(16);
	float fogRed;
	float fogGreen;
	float fogBlue;
	private float lastViewBob;
	private float viewBob;

	public GameRenderer(Minecraft client) {
		this.client = client;
		this.heldItemRenderer = new HeldItemRenderer(client);
	}

	public void updateCamera() {
		this.lastViewBob = this.viewBob;
		this.prevThirdPersonDistance = this.thirdPersonDistance;
		this.prevThirdPersonYaw = this.thirdPersonYaw;
		this.prevThirdPersonPitch = this.thirdPersonPitch;
		this.prevCameraRoll = this.cameraRoll;
		this.prevCameraRollAmount = this.cameraRollAmount;
		if (this.client.camera == null) {
			this.client.camera = this.client.player;
		}

		float f = this.client
			.world
			.getLuminance(MathHelper.floor(this.client.camera.x), MathHelper.floor(this.client.camera.y), MathHelper.floor(this.client.camera.z));
		float g = (3 - this.client.options.viewDistance) / 3.0F;
		float h = f * (1.0F - g) + g;
		this.viewBob = this.viewBob + (h - this.viewBob) * 0.1F;
		this.ticks++;
		this.heldItemRenderer.tick();
		this.renderRain();
	}

	public void updateTargetedEntity(float tickDelta) {
		if (this.client.camera != null) {
			if (this.client.world != null) {
				double d = this.client.interactionManager.getReachDistance();
				this.client.crosshairTarget = this.client.camera.raycast(d, tickDelta);
				double e = d;
				Vec3d vec3d4 = this.client.camera.getPosition(tickDelta);
				if (this.client.crosshairTarget != null) {
					e = this.client.crosshairTarget.pos.distanceTo(vec3d4);
				}

				if (this.client.interactionManager instanceof TestInteractionManager) {
					d = 32.0;
					e = 32.0;
				} else {
					if (e > 3.0) {
						e = 3.0;
					}

					d = e;
				}

				Vec3d vec3d5 = this.client.camera.getLookVector(tickDelta);
				Vec3d vec3d6 = vec3d4.add(vec3d5.x * d, vec3d5.y * d, vec3d5.z * d);
				this.targetedEntity = null;
				float f7 = 1.0F;
				List list = this.client
					.world
					.getEntities(this.client.camera, this.client.camera.boundingBox.stretch(vec3d5.x * d, vec3d5.y * d, vec3d5.z * d).expand(f7, f7, f7));
				double f9 = 0.0;

				for (int i = 0; i < list.size(); i++) {
					Entity entity = (Entity)list.get(i);
					if (entity.isCollidable()) {
						float g12 = entity.getTargetingMargin();
						Box box = entity.boundingBox.expand(g12, g12, g12);
						HitResult hitResult = box.raycast(vec3d4, vec3d6);
						if (box.contains(vec3d4)) {
							if (0.0 < f9 || f9 == 0.0) {
								this.targetedEntity = entity;
								f9 = 0.0;
							}
						} else if (hitResult != null) {
							double g15 = vec3d4.distanceTo(hitResult.pos);
							if (g15 < f9 || f9 == 0.0) {
								this.targetedEntity = entity;
								f9 = g15;
							}
						}
					}
				}

				if (this.targetedEntity != null && !(this.client.interactionManager instanceof TestInteractionManager)) {
					this.client.crosshairTarget = new HitResult(this.targetedEntity);
				}
			}
		}
	}

	private float getFov(float tickDelta) {
		LivingEntity livingEntity = this.client.camera;
		float f = 70.0F;
		if (livingEntity.isInFluid(Material.WATER)) {
			f = 60.0F;
		}

		if (livingEntity.health <= 0) {
			float g = livingEntity.deathTime + tickDelta;
			f /= (1.0F - 500.0F / (g + 500.0F)) * 2.0F + 1.0F;
		}

		return f + this.prevCameraRoll + (this.cameraRoll - this.prevCameraRoll) * tickDelta;
	}

	private void applyDamageTiltEffect(float tickDelta) {
		LivingEntity livingEntity = this.client.camera;
		float f = livingEntity.hurtTime - tickDelta;
		if (livingEntity.health <= 0) {
			float g = livingEntity.deathTime + tickDelta;
			GL11.glRotatef(40.0F - 8000.0F / (g + 200.0F), 0.0F, 0.0F, 1.0F);
		}

		if (!(f < 0.0F)) {
			f /= livingEntity.damagedTime;
			f = MathHelper.sin(f * f * f * f * (float) Math.PI);
			float h = livingEntity.damagedSwingDir;
			GL11.glRotatef(-h, 0.0F, 1.0F, 0.0F);
			GL11.glRotatef(-f * 14.0F, 0.0F, 0.0F, 1.0F);
			GL11.glRotatef(h, 0.0F, 1.0F, 0.0F);
		}
	}

	private void applyViewBobbing(float tickDelta) {
		if (this.client.camera instanceof PlayerEntity) {
			PlayerEntity playerEntity = (PlayerEntity)this.client.camera;
			float f = playerEntity.horizontalSpeed - playerEntity.prevHorizontalSpeed;
			float g = -(playerEntity.horizontalSpeed + f * tickDelta);
			float h = playerEntity.prevStepBobbingAmount + (playerEntity.stepBobbingAmount - playerEntity.prevStepBobbingAmount) * tickDelta;
			float i = playerEntity.prevTilt + (playerEntity.tilt - playerEntity.prevTilt) * tickDelta;
			GL11.glTranslatef(MathHelper.sin(g * (float) Math.PI) * h * 0.5F, -Math.abs(MathHelper.cos(g * (float) Math.PI) * h), 0.0F);
			GL11.glRotatef(MathHelper.sin(g * (float) Math.PI) * h * 3.0F, 0.0F, 0.0F, 1.0F);
			GL11.glRotatef(Math.abs(MathHelper.cos(g * (float) Math.PI - 0.2F) * h) * 5.0F, 1.0F, 0.0F, 0.0F);
			GL11.glRotatef(i, 1.0F, 0.0F, 0.0F);
		}
	}

	private void applyCameraTransform(float tickDelta) {
		LivingEntity livingEntity = this.client.camera;
		float f3 = livingEntity.standingEyeHeight - 1.62F;
		double d = livingEntity.prevX + (livingEntity.x - livingEntity.prevX) * tickDelta;
		double e = livingEntity.prevY + (livingEntity.y - livingEntity.prevY) * tickDelta - f3;
		double f6 = livingEntity.prevZ + (livingEntity.z - livingEntity.prevZ) * tickDelta;
		GL11.glRotatef(this.prevCameraRollAmount + (this.cameraRollAmount - this.prevCameraRollAmount) * tickDelta, 0.0F, 0.0F, 1.0F);
		if (livingEntity.isSleeping()) {
			f3 = (float)(f3 + 1.0);
			GL11.glTranslatef(0.0F, 0.3F, 0.0F);
			if (!this.client.options.debugCamera) {
				int i7 = this.client.world.getBlockId(MathHelper.floor(livingEntity.x), MathHelper.floor(livingEntity.y), MathHelper.floor(livingEntity.z));
				if (i7 == Block.BED.id) {
					int j9 = this.client.world.getBlockMeta(MathHelper.floor(livingEntity.x), MathHelper.floor(livingEntity.y), MathHelper.floor(livingEntity.z));
					int k10 = j9 & 3;
					GL11.glRotatef(k10 * 90, 0.0F, 1.0F, 0.0F);
				}

				GL11.glRotatef(livingEntity.prevYaw + (livingEntity.yaw - livingEntity.prevYaw) * tickDelta + 180.0F, 0.0F, -1.0F, 0.0F);
				GL11.glRotatef(livingEntity.prevPitch + (livingEntity.pitch - livingEntity.prevPitch) * tickDelta, -1.0F, 0.0F, 0.0F);
			}
		} else if (this.client.options.thirdPerson) {
			double g8 = this.prevThirdPersonDistance + (this.thirdPersonDistance - this.prevThirdPersonDistance) * tickDelta;
			if (this.client.options.debugCamera) {
				float g11 = this.prevThirdPersonYaw + (this.thirdPersonYaw - this.prevThirdPersonYaw) * tickDelta;
				float i13 = this.prevThirdPersonPitch + (this.thirdPersonPitch - this.prevThirdPersonPitch) * tickDelta;
				GL11.glTranslatef(0.0F, 0.0F, (float)(-g8));
				GL11.glRotatef(i13, 1.0F, 0.0F, 0.0F);
				GL11.glRotatef(g11, 0.0F, 1.0F, 0.0F);
			} else {
				float h12 = livingEntity.yaw;
				float j14 = livingEntity.pitch;
				double h15 = -MathHelper.sin(h12 / 180.0F * (float) Math.PI) * MathHelper.cos(j14 / 180.0F * (float) Math.PI) * g8;
				double i16 = MathHelper.cos(h12 / 180.0F * (float) Math.PI) * MathHelper.cos(j14 / 180.0F * (float) Math.PI) * g8;
				double j17 = -MathHelper.sin(j14 / 180.0F * (float) Math.PI) * g8;

				for (int l18 = 0; l18 < 8; l18++) {
					float k19 = (l18 & 1) * 2 - 1;
					float l20 = (l18 >> 1 & 1) * 2 - 1;
					float m = (l18 >> 2 & 1) * 2 - 1;
					k19 *= 0.1F;
					l20 *= 0.1F;
					m *= 0.1F;
					HitResult hitResult = this.client
						.world
						.raycast(Vec3d.createCached(d + k19, e + l20, f6 + m), Vec3d.createCached(d - h15 + k19 + m, e - j17 + l20, f6 - i16 + m));
					if (hitResult != null) {
						double k23 = hitResult.pos.distanceTo(Vec3d.createCached(d, e, f6));
						if (k23 < g8) {
							g8 = k23;
						}
					}
				}

				GL11.glRotatef(livingEntity.pitch - j14, 1.0F, 0.0F, 0.0F);
				GL11.glRotatef(livingEntity.yaw - h12, 0.0F, 1.0F, 0.0F);
				GL11.glTranslatef(0.0F, 0.0F, (float)(-g8));
				GL11.glRotatef(h12 - livingEntity.yaw, 0.0F, 1.0F, 0.0F);
				GL11.glRotatef(j14 - livingEntity.pitch, 1.0F, 0.0F, 0.0F);
			}
		} else {
			GL11.glTranslatef(0.0F, 0.0F, -0.1F);
		}

		if (!this.client.options.debugCamera) {
			GL11.glRotatef(livingEntity.prevPitch + (livingEntity.pitch - livingEntity.prevPitch) * tickDelta, 1.0F, 0.0F, 0.0F);
			GL11.glRotatef(livingEntity.prevYaw + (livingEntity.yaw - livingEntity.prevYaw) * tickDelta + 180.0F, 0.0F, 1.0F, 0.0F);
		}

		GL11.glTranslatef(0.0F, f3, 0.0F);
		d = livingEntity.prevX + (livingEntity.x - livingEntity.prevX) * tickDelta;
		e = livingEntity.prevY + (livingEntity.y - livingEntity.prevY) * tickDelta - f3;
		f6 = livingEntity.prevZ + (livingEntity.z - livingEntity.prevZ) * tickDelta;
		this.renderFog = this.client.worldRenderer.hasFog(d, e, f6, tickDelta);
	}

	private void renderWorld(float tickDelta, int eye) {
		this.viewDistance = 256 >> this.client.options.viewDistance;
		GL11.glMatrixMode(5889);
		GL11.glLoadIdentity();
		float f = 0.07F;
		if (this.client.options.anaglyph3d) {
			GL11.glTranslatef(-(eye * 2 - 1) * f, 0.0F, 0.0F);
		}

		if (this.zoom != 1.0) {
			GL11.glTranslatef((float)this.zoomX, (float)(-this.zoomY), 0.0F);
			GL11.glScaled(this.zoom, this.zoom, 1.0);
			GLU.gluPerspective(this.getFov(tickDelta), (float)this.client.displayWidth / this.client.displayHeight, 0.05F, this.viewDistance * 2.0F);
		} else {
			GLU.gluPerspective(this.getFov(tickDelta), (float)this.client.displayWidth / this.client.displayHeight, 0.05F, this.viewDistance * 2.0F);
		}

		GL11.glMatrixMode(5888);
		GL11.glLoadIdentity();
		if (this.client.options.anaglyph3d) {
			GL11.glTranslatef((eye * 2 - 1) * 0.1F, 0.0F, 0.0F);
		}

		this.applyDamageTiltEffect(tickDelta);
		if (this.client.options.bobView) {
			this.applyViewBobbing(tickDelta);
		}

		float g = this.client.player.lastScreenDistortion + (this.client.player.changeDimensionCooldown - this.client.player.lastScreenDistortion) * tickDelta;
		if (g > 0.0F) {
			float h = 5.0F / (g * g + 5.0F) - g * 0.04F;
			h *= h;
			GL11.glRotatef((this.ticks + tickDelta) * 20.0F, 0.0F, 1.0F, 1.0F);
			GL11.glScalef(1.0F / h, 1.0F, 1.0F);
			GL11.glRotatef(-(this.ticks + tickDelta) * 20.0F, 0.0F, 1.0F, 1.0F);
		}

		this.applyCameraTransform(tickDelta);
	}

	private void renderFirstPersonHand(float tickDelta, int eye) {
		GL11.glLoadIdentity();
		if (this.client.options.anaglyph3d) {
			GL11.glTranslatef((eye * 2 - 1) * 0.1F, 0.0F, 0.0F);
		}

		GL11.glPushMatrix();
		this.applyDamageTiltEffect(tickDelta);
		if (this.client.options.bobView) {
			this.applyViewBobbing(tickDelta);
		}

		if (!this.client.options.thirdPerson && !this.client.camera.isSleeping() && !this.client.options.hideHud) {
			this.heldItemRenderer.render(tickDelta);
		}

		GL11.glPopMatrix();
		if (!this.client.options.thirdPerson && !this.client.camera.isSleeping()) {
			this.heldItemRenderer.renderScreenOverlays(tickDelta);
			this.applyDamageTiltEffect(tickDelta);
		}

		if (this.client.options.bobView) {
			this.applyViewBobbing(tickDelta);
		}
	}

	public void onFrameUpdate(float tickDelta) {
		if (!Display.isActive()) {
			if (System.currentTimeMillis() - this.lastInactiveTime > 500L) {
				this.client.pauseGame();
			}
		} else {
			this.lastInactiveTime = System.currentTimeMillis();
		}

		if (this.client.focused) {
			this.client.mouse.poll();
			float f = this.client.options.mouseSensitivity * 0.6F + 0.2F;
			float g = f * f * f * 8.0F;
			float h = this.client.mouse.deltaX * g;
			float i8 = this.client.mouse.deltaY * g;
			int l10 = 1;
			if (this.client.options.invertYMouse) {
				l10 = -1;
			}

			if (this.client.options.cinematicMode) {
				h = this.cinematicCameraYawSmoother.smooth(h, 0.05F * g);
				i8 = this.cinematicCameraPitchSmoother.smooth(i8, 0.05F * g);
			}

			this.client.player.changeLookDirection(h, i8 * l10);
		}

		if (!this.client.skipGameRender) {
			anaglyph3d = this.client.options.anaglyph3d;
			ScreenScaler screenScaler = new ScreenScaler(this.client.options, this.client.displayWidth, this.client.displayHeight);
			int i5 = screenScaler.getScaledWidth();
			int j = screenScaler.getScaledHeight();
			int k = Mouse.getX() * i5 / this.client.displayWidth;
			int m11 = j - Mouse.getY() * j / this.client.displayHeight - 1;
			int n = 200;
			if (this.client.options.fpsLimit == 1) {
				n = 120;
			}

			if (this.client.options.fpsLimit == 2) {
				n = 40;
			}

			if (this.client.world != null) {
				if (this.client.options.fpsLimit == 0) {
					this.renderFrame(tickDelta, 0L);
				} else {
					this.renderFrame(tickDelta, this.lastFrameTime + 1000000000 / n);
				}

				if (this.client.options.fpsLimit == 2) {
					long l13 = (this.lastFrameTime + 1000000000 / n - System.nanoTime()) / 1000000L;
					if (l13 > 0L && l13 < 500L) {
						try {
							Thread.sleep(l13);
						} catch (InterruptedException interruptedException15) {
							interruptedException15.printStackTrace();
						}
					}
				}

				this.lastFrameTime = System.nanoTime();
				if (!this.client.options.hideHud || this.client.currentScreen != null) {
					this.client.inGameHud.render(tickDelta, this.client.currentScreen != null, k, m11);
				}
			} else {
				GL11.glViewport(0, 0, this.client.displayWidth, this.client.displayHeight);
				GL11.glMatrixMode(5889);
				GL11.glLoadIdentity();
				GL11.glMatrixMode(5888);
				GL11.glLoadIdentity();
				this.setupHudRender();
				if (this.client.options.fpsLimit == 2) {
					long m14 = (this.lastFrameTime + 1000000000 / n - System.nanoTime()) / 1000000L;
					if (m14 < 0L) {
						m14 += 10L;
					}

					if (m14 > 0L && m14 < 500L) {
						try {
							Thread.sleep(m14);
						} catch (InterruptedException interruptedException16) {
							interruptedException16.printStackTrace();
						}
					}
				}

				this.lastFrameTime = System.nanoTime();
			}

			if (this.client.currentScreen != null) {
				GL11.glClear(256);
				this.client.currentScreen.render(k, m11, tickDelta);
				if (this.client.currentScreen != null && this.client.currentScreen.particlesGui != null) {
					this.client.currentScreen.particlesGui.render(tickDelta);
				}
			}
		}
	}

	public void renderFrame(float tickDelta, long time) {
		GL11.glEnable(2884);
		GL11.glEnable(2929);
		if (this.client.camera == null) {
			this.client.camera = this.client.player;
		}

		this.updateTargetedEntity(tickDelta);
		LivingEntity livingEntity = this.client.camera;
		WorldRenderer worldRenderer = this.client.worldRenderer;
		ParticleManager particleManager = this.client.particleManager;
		double d = livingEntity.lastTickX + (livingEntity.x - livingEntity.lastTickX) * tickDelta;
		double e = livingEntity.lastTickY + (livingEntity.y - livingEntity.lastTickY) * tickDelta;
		double f = livingEntity.lastTickZ + (livingEntity.z - livingEntity.lastTickZ) * tickDelta;
		ChunkSource chunkSource = this.client.world.getChunkSource();
		if (chunkSource instanceof LegacyChunkCache) {
			LegacyChunkCache legacyChunkCache = (LegacyChunkCache)chunkSource;
			int j = MathHelper.floor((int)d) >> 4;
			int k = MathHelper.floor((int)f) >> 4;
			legacyChunkCache.setSpawnPoint(j, k);
		}

		for (int i = 0; i < 2; i++) {
			if (this.client.options.anaglyph3d) {
				activeEye = i;
				if (activeEye == 0) {
					GL11.glColorMask(false, true, true, false);
				} else {
					GL11.glColorMask(true, false, false, false);
				}
			}

			GL11.glViewport(0, 0, this.client.displayWidth, this.client.displayHeight);
			this.updateSkyAndFogColors(tickDelta);
			GL11.glClear(16640);
			GL11.glEnable(2884);
			this.renderWorld(tickDelta, i);
			Frustum.getInstance();
			if (this.client.options.viewDistance < 2) {
				this.applyFog(-1, tickDelta);
				worldRenderer.renderSky(tickDelta);
			}

			GL11.glEnable(2912);
			this.applyFog(1, tickDelta);
			if (this.client.options.ao) {
				GL11.glShadeModel(7425);
			}

			FrustumCuller frustumCuller = new FrustumCuller();
			frustumCuller.prepare(d, e, f);
			this.client.worldRenderer.cullChunks(frustumCuller, tickDelta);
			if (i == 0) {
				while (!this.client.worldRenderer.compileChunks(livingEntity, false) && time != 0L) {
					long l15 = time - System.nanoTime();
					if (l15 < 0L || l15 > 1000000000L) {
						break;
					}
				}
			}

			this.applyFog(0, tickDelta);
			GL11.glEnable(2912);
			GL11.glBindTexture(3553, this.client.textureManager.getTextureId("/terrain.png"));
			Lighting.turnOff();
			worldRenderer.render(livingEntity, 0, tickDelta);
			GL11.glShadeModel(7424);
			Lighting.turnOn();
			worldRenderer.renderEntities(livingEntity.getPosition(tickDelta), frustumCuller, tickDelta);
			particleManager.renderLit(livingEntity, tickDelta);
			Lighting.turnOff();
			this.applyFog(0, tickDelta);
			particleManager.render(livingEntity, tickDelta);
			if (this.client.crosshairTarget != null && livingEntity.isInFluid(Material.WATER) && livingEntity instanceof PlayerEntity) {
				PlayerEntity playerEntity16 = (PlayerEntity)livingEntity;
				GL11.glDisable(3008);
				worldRenderer.renderMiningProgress(playerEntity16, this.client.crosshairTarget, 0, playerEntity16.inventory.getSelectedItem(), tickDelta);
				worldRenderer.renderBlockOutline(playerEntity16, this.client.crosshairTarget, 0, playerEntity16.inventory.getSelectedItem(), tickDelta);
				GL11.glEnable(3008);
			}

			GL11.glBlendFunc(770, 771);
			this.applyFog(0, tickDelta);
			GL11.glEnable(3042);
			GL11.glDisable(2884);
			GL11.glBindTexture(3553, this.client.textureManager.getTextureId("/terrain.png"));
			if (this.client.options.fancyGraphics) {
				if (this.client.options.ao) {
					GL11.glShadeModel(7425);
				}

				GL11.glColorMask(false, false, false, false);
				int l17 = worldRenderer.render(livingEntity, 1, tickDelta);
				if (this.client.options.anaglyph3d) {
					if (activeEye == 0) {
						GL11.glColorMask(false, true, true, true);
					} else {
						GL11.glColorMask(true, false, false, true);
					}
				} else {
					GL11.glColorMask(true, true, true, true);
				}

				if (l17 > 0) {
					worldRenderer.renderLastChunks(1, tickDelta);
				}

				GL11.glShadeModel(7424);
			} else {
				worldRenderer.render(livingEntity, 1, tickDelta);
			}

			GL11.glDepthMask(true);
			GL11.glEnable(2884);
			GL11.glDisable(3042);
			if (this.zoom == 1.0 && livingEntity instanceof PlayerEntity && this.client.crosshairTarget != null && !livingEntity.isInFluid(Material.WATER)) {
				PlayerEntity playerEntity18 = (PlayerEntity)livingEntity;
				GL11.glDisable(3008);
				worldRenderer.renderMiningProgress(playerEntity18, this.client.crosshairTarget, 0, playerEntity18.inventory.getSelectedItem(), tickDelta);
				worldRenderer.renderBlockOutline(playerEntity18, this.client.crosshairTarget, 0, playerEntity18.inventory.getSelectedItem(), tickDelta);
				GL11.glEnable(3008);
			}

			this.renderSnow(tickDelta);
			GL11.glDisable(2912);
			if (this.targetedEntity != null) {
			}

			this.applyFog(0, tickDelta);
			GL11.glEnable(2912);
			worldRenderer.renderClouds(tickDelta);
			GL11.glDisable(2912);
			this.applyFog(1, tickDelta);
			if (this.zoom == 1.0) {
				GL11.glClear(256);
				this.renderFirstPersonHand(tickDelta, i);
			}

			if (!this.client.options.anaglyph3d) {
				return;
			}
		}

		GL11.glColorMask(true, true, true, false);
	}

	private void renderRain() {
		float f1 = this.client.world.getRainGradient(1.0F);
		if (!this.client.options.fancyGraphics) {
			f1 /= 2.0F;
		}

		if (f1 != 0.0F) {
			this.random.setSeed(this.ticks * 312987231L);
			LivingEntity livingEntity = this.client.camera;
			World world = this.client.world;
			int i = MathHelper.floor(livingEntity.x);
			int j = MathHelper.floor(livingEntity.y);
			int k = MathHelper.floor(livingEntity.z);
			int l = 10;
			double d = 0.0;
			double e = 0.0;
			double f10 = 0.0;
			int m = 0;

			for (int n = 0; n < (int)(100.0F * f1 * f1); n++) {
				int o = i + this.random.nextInt(l) - this.random.nextInt(l);
				int p = k + this.random.nextInt(l) - this.random.nextInt(l);
				int q = world.getTopSolidBlockY(o, p);
				int r = world.getBlockId(o, q - 1, p);
				if (q <= j + l && q >= j - l && world.getBiomeSource().getBiome(o, p).canRain()) {
					float g = this.random.nextFloat();
					float h = this.random.nextFloat();
					if (r > 0) {
						if (Block.BLOCKS[r].material == Material.LAVA) {
							this.client.particleManager.addParticle(new FireSmokeParticle(world, o + g, q + 0.1F - Block.BLOCKS[r].minY, p + h, 0.0, 0.0, 0.0));
						} else {
							if (this.random.nextInt(++m) == 0) {
								d = o + g;
								e = q + 0.1F - Block.BLOCKS[r].minY;
								f10 = p + h;
							}

							this.client.particleManager.addParticle(new RainSplashParticle(world, o + g, q + 0.1F - Block.BLOCKS[r].minY, p + h));
						}
					}
				}
			}

			if (m > 0 && this.random.nextInt(3) < this.rainSoundCounter++) {
				this.rainSoundCounter = 0;
				if (e > livingEntity.y + 1.0
					&& world.getTopSolidBlockY(MathHelper.floor(livingEntity.x), MathHelper.floor(livingEntity.z)) > MathHelper.floor(livingEntity.y)) {
					this.client.world.playSound(d, e, f10, "ambient.weather.rain", 0.1F, 0.5F);
				} else {
					this.client.world.playSound(d, e, f10, "ambient.weather.rain", 0.2F, 1.0F);
				}
			}
		}
	}

	protected void renderSnow(float tickDelta) {
		float f2 = this.client.world.getRainGradient(tickDelta);
		if (!(f2 <= 0.0F)) {
			LivingEntity livingEntity = this.client.camera;
			World world = this.client.world;
			int i5 = MathHelper.floor(livingEntity.x);
			int j6 = MathHelper.floor(livingEntity.y);
			int k7 = MathHelper.floor(livingEntity.z);
			Tessellator tessellator = Tessellator.INSTANCE;
			GL11.glDisable(2884);
			GL11.glNormal3f(0.0F, 1.0F, 0.0F);
			GL11.glEnable(3042);
			GL11.glBlendFunc(770, 771);
			GL11.glAlphaFunc(516, 0.01F);
			GL11.glBindTexture(3553, this.client.textureManager.getTextureId("/environment/snow.png"));
			double d = livingEntity.lastTickX + (livingEntity.x - livingEntity.lastTickX) * tickDelta;
			double e = livingEntity.lastTickY + (livingEntity.y - livingEntity.lastTickY) * tickDelta;
			double f11 = livingEntity.lastTickZ + (livingEntity.z - livingEntity.lastTickZ) * tickDelta;
			int l12 = MathHelper.floor(e);
			int m13 = 5;
			if (this.client.options.fancyGraphics) {
				m13 = 10;
			}

			Biome[] biomes = world.getBiomeSource().getBiomesInArea(i5 - m13, k7 - m13, m13 * 2 + 1, m13 * 2 + 1);
			int n15 = 0;

			for (int o16 = i5 - m13; o16 <= i5 + m13; o16++) {
				for (int p17 = k7 - m13; p17 <= k7 + m13; p17++) {
					Biome biome19 = biomes[n15++];
					if (biome19.canSnow()) {
						int r = world.getTopSolidBlockY(o16, p17);
						if (r < 0) {
							r = 0;
						}

						int t = r;
						if (t < l12) {
							t = l12;
						}

						int v = j6 - m13;
						int x = j6 + m13;
						if (v < r) {
							v = r;
						}

						if (x < r) {
							x = r;
						}

						float h29 = 1.0F;
						if (v != x) {
							this.random.setSeed(o16 * o16 * 3121 + o16 * 45238971 + p17 * p17 * 418711 + p17 * 13761);
							float j31 = this.ticks + tickDelta;
							float k33 = ((this.ticks & 511) + tickDelta) / 512.0F;
							float l34 = this.random.nextFloat() + j31 * 0.01F * (float)this.random.nextGaussian();
							float m36 = this.random.nextFloat() + j31 * (float)this.random.nextGaussian() * 0.001F;
							double i37 = o16 + 0.5F - livingEntity.x;
							double j40 = p17 + 0.5F - livingEntity.z;
							float p41 = MathHelper.sqrt(i37 * i37 + j40 * j40) / m13;
							tessellator.startQuads();
							float q42 = world.getLuminance(o16, t, p17);
							GL11.glColor4f(q42, q42, q42, ((1.0F - p41 * p41) * 0.3F + 0.5F) * f2);
							tessellator.setOffset(-d * 1.0, -e * 1.0, -f11 * 1.0);
							tessellator.vertex(o16 + 0, v, p17 + 0.5, 0.0F * h29 + l34, v * h29 / 4.0F + k33 * h29 + m36);
							tessellator.vertex(o16 + 1, v, p17 + 0.5, 1.0F * h29 + l34, v * h29 / 4.0F + k33 * h29 + m36);
							tessellator.vertex(o16 + 1, x, p17 + 0.5, 1.0F * h29 + l34, x * h29 / 4.0F + k33 * h29 + m36);
							tessellator.vertex(o16 + 0, x, p17 + 0.5, 0.0F * h29 + l34, x * h29 / 4.0F + k33 * h29 + m36);
							tessellator.vertex(o16 + 0.5, v, p17 + 0, 0.0F * h29 + l34, v * h29 / 4.0F + k33 * h29 + m36);
							tessellator.vertex(o16 + 0.5, v, p17 + 1, 1.0F * h29 + l34, v * h29 / 4.0F + k33 * h29 + m36);
							tessellator.vertex(o16 + 0.5, x, p17 + 1, 1.0F * h29 + l34, x * h29 / 4.0F + k33 * h29 + m36);
							tessellator.vertex(o16 + 0.5, x, p17 + 0, 0.0F * h29 + l34, x * h29 / 4.0F + k33 * h29 + m36);
							tessellator.setOffset(0.0, 0.0, 0.0);
							tessellator.draw();
						}
					}
				}
			}

			GL11.glBindTexture(3553, this.client.textureManager.getTextureId("/environment/rain.png"));
			if (this.client.options.fancyGraphics) {
				m13 = 10;
			}

			n15 = 0;

			for (int var38 = i5 - m13; var38 <= i5 + m13; var38++) {
				for (int q18 = k7 - m13; q18 <= k7 + m13; q18++) {
					Biome biome20 = biomes[n15++];
					if (biome20.canRain()) {
						int s = world.getTopSolidBlockY(var38, q18);
						int u = j6 - m13;
						int w = j6 + m13;
						if (u < s) {
							u = s;
						}

						if (w < s) {
							w = s;
						}

						float g28 = 1.0F;
						if (u != w) {
							this.random.setSeed(var38 * var38 * 3121 + var38 * 45238971 + q18 * q18 * 418711 + q18 * 13761);
							float i30 = ((this.ticks + var38 * var38 * 3121 + var38 * 45238971 + q18 * q18 * 418711 + q18 * 13761 & 31) + tickDelta)
								/ 32.0F
								* (3.0F + this.random.nextFloat());
							double g32 = var38 + 0.5F - livingEntity.x;
							double h35 = q18 + 0.5F - livingEntity.z;
							float n38 = MathHelper.sqrt(g32 * g32 + h35 * h35) / m13;
							tessellator.startQuads();
							float o39 = world.getLuminance(var38, 128, q18) * 0.85F + 0.15F;
							GL11.glColor4f(o39, o39, o39, ((1.0F - n38 * n38) * 0.5F + 0.5F) * f2);
							tessellator.setOffset(-d * 1.0, -e * 1.0, -f11 * 1.0);
							tessellator.vertex(var38 + 0, u, q18 + 0.5, 0.0F * g28, u * g28 / 4.0F + i30 * g28);
							tessellator.vertex(var38 + 1, u, q18 + 0.5, 1.0F * g28, u * g28 / 4.0F + i30 * g28);
							tessellator.vertex(var38 + 1, w, q18 + 0.5, 1.0F * g28, w * g28 / 4.0F + i30 * g28);
							tessellator.vertex(var38 + 0, w, q18 + 0.5, 0.0F * g28, w * g28 / 4.0F + i30 * g28);
							tessellator.vertex(var38 + 0.5, u, q18 + 0, 0.0F * g28, u * g28 / 4.0F + i30 * g28);
							tessellator.vertex(var38 + 0.5, u, q18 + 1, 1.0F * g28, u * g28 / 4.0F + i30 * g28);
							tessellator.vertex(var38 + 0.5, w, q18 + 1, 1.0F * g28, w * g28 / 4.0F + i30 * g28);
							tessellator.vertex(var38 + 0.5, w, q18 + 0, 0.0F * g28, w * g28 / 4.0F + i30 * g28);
							tessellator.setOffset(0.0, 0.0, 0.0);
							tessellator.draw();
						}
					}
				}
			}

			GL11.glEnable(2884);
			GL11.glDisable(3042);
			GL11.glAlphaFunc(516, 0.1F);
		}
	}

	public void setupHudRender() {
		ScreenScaler screenScaler = new ScreenScaler(this.client.options, this.client.displayWidth, this.client.displayHeight);
		GL11.glClear(256);
		GL11.glMatrixMode(5889);
		GL11.glLoadIdentity();
		GL11.glOrtho(0.0, screenScaler.rawScaledWidth, screenScaler.rawScaledHeight, 0.0, 1000.0, 3000.0);
		GL11.glMatrixMode(5888);
		GL11.glLoadIdentity();
		GL11.glTranslatef(0.0F, 0.0F, -2000.0F);
	}

	private void updateSkyAndFogColors(float tickDelta) {
		World world = this.client.world;
		LivingEntity livingEntity = this.client.camera;
		float f = 1.0F / (4 - this.client.options.viewDistance);
		f = 1.0F - (float)Math.pow(f, 0.25);
		Vec3d vec3d5 = world.getSkyColor(this.client.camera, tickDelta);
		float g = (float)vec3d5.x;
		float h = (float)vec3d5.y;
		float i = (float)vec3d5.z;
		Vec3d vec3d9 = world.getFogColor(tickDelta);
		this.fogRed = (float)vec3d9.x;
		this.fogGreen = (float)vec3d9.y;
		this.fogBlue = (float)vec3d9.z;
		this.fogRed = this.fogRed + (g - this.fogRed) * f;
		this.fogGreen = this.fogGreen + (h - this.fogGreen) * f;
		this.fogBlue = this.fogBlue + (i - this.fogBlue) * f;
		float j = world.getRainGradient(tickDelta);
		if (j > 0.0F) {
			float k = 1.0F - j * 0.5F;
			float m = 1.0F - j * 0.4F;
			this.fogRed *= k;
			this.fogGreen *= k;
			this.fogBlue *= m;
		}

		float l = world.getThunderGradient(tickDelta);
		if (l > 0.0F) {
			float n = 1.0F - l * 0.5F;
			this.fogRed *= n;
			this.fogGreen *= n;
			this.fogBlue *= n;
		}

		if (this.renderFog) {
			Vec3d vec3d15 = world.getCloudColor(tickDelta);
			this.fogRed = (float)vec3d15.x;
			this.fogGreen = (float)vec3d15.y;
			this.fogBlue = (float)vec3d15.z;
		} else if (livingEntity.isInFluid(Material.WATER)) {
			this.fogRed = 0.02F;
			this.fogGreen = 0.02F;
			this.fogBlue = 0.2F;
		} else if (livingEntity.isInFluid(Material.LAVA)) {
			this.fogRed = 0.6F;
			this.fogGreen = 0.1F;
			this.fogBlue = 0.0F;
		}

		float o = this.lastViewBob + (this.viewBob - this.lastViewBob) * tickDelta;
		this.fogRed *= o;
		this.fogGreen *= o;
		this.fogBlue *= o;
		if (this.client.options.anaglyph3d) {
			float p = (this.fogRed * 30.0F + this.fogGreen * 59.0F + this.fogBlue * 11.0F) / 100.0F;
			float q = (this.fogRed * 30.0F + this.fogGreen * 70.0F) / 100.0F;
			float r = (this.fogRed * 30.0F + this.fogBlue * 70.0F) / 100.0F;
			this.fogRed = p;
			this.fogGreen = q;
			this.fogBlue = r;
		}

		GL11.glClearColor(this.fogRed, this.fogGreen, this.fogBlue, 0.0F);
	}

	private void applyFog(int mode, float tickDelta) {
		LivingEntity livingEntity = this.client.camera;
		GL11.glFog(2918, this.updateFogColorBuffer(this.fogRed, this.fogGreen, this.fogBlue, 1.0F));
		GL11.glNormal3f(0.0F, -1.0F, 0.0F);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		if (this.renderFog) {
			GL11.glFogi(2917, 2048);
			GL11.glFogf(2914, 0.1F);
			float f = 1.0F;
			float i = 1.0F;
			float l = 1.0F;
			if (this.client.options.anaglyph3d) {
				float o = (f * 30.0F + i * 59.0F + l * 11.0F) / 100.0F;
				float r = (f * 30.0F + i * 70.0F) / 100.0F;
				float u = (f * 30.0F + l * 70.0F) / 100.0F;
			}
		} else if (livingEntity.isInFluid(Material.WATER)) {
			GL11.glFogi(2917, 2048);
			GL11.glFogf(2914, 0.1F);
			float g = 0.4F;
			float j = 0.4F;
			float m = 0.9F;
			if (this.client.options.anaglyph3d) {
				float p = (g * 30.0F + j * 59.0F + m * 11.0F) / 100.0F;
				float s = (g * 30.0F + j * 70.0F) / 100.0F;
				float v = (g * 30.0F + m * 70.0F) / 100.0F;
			}
		} else if (livingEntity.isInFluid(Material.LAVA)) {
			GL11.glFogi(2917, 2048);
			GL11.glFogf(2914, 2.0F);
			float h = 0.4F;
			float k = 0.3F;
			float n = 0.3F;
			if (this.client.options.anaglyph3d) {
				float q = (h * 30.0F + k * 59.0F + n * 11.0F) / 100.0F;
				float t = (h * 30.0F + k * 70.0F) / 100.0F;
				float w = (h * 30.0F + n * 70.0F) / 100.0F;
			}
		} else {
			GL11.glFogi(2917, 9729);
			GL11.glFogf(2915, this.viewDistance * 0.25F);
			GL11.glFogf(2916, this.viewDistance);
			if (mode < 0) {
				GL11.glFogf(2915, 0.0F);
				GL11.glFogf(2916, this.viewDistance * 0.8F);
			}

			if (GLContext.getCapabilities().GL_NV_fog_distance) {
				GL11.glFogi(34138, 34139);
			}

			if (this.client.world.dimension.isNether) {
				GL11.glFogf(2915, 0.0F);
			}
		}

		GL11.glEnable(2903);
		GL11.glColorMaterial(1028, 4608);
	}

	private FloatBuffer updateFogColorBuffer(float red, float green, float blue, float alpha) {
		((Buffer)this.fogColorBuffer).clear();
		this.fogColorBuffer.put(red).put(green).put(blue).put(alpha);
		((Buffer)this.fogColorBuffer).flip();
		return this.fogColorBuffer;
	}
}
