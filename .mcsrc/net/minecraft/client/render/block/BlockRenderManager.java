package net.minecraft.client.render.block;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.LiquidBlock;
import net.minecraft.block.PistonBlock;
import net.minecraft.block.PistonHeadBlock;
import net.minecraft.block.RailBlock;
import net.minecraft.block.RedstoneWireBlock;
import net.minecraft.block.RepeaterBlock;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.util.math.Facings;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class BlockRenderManager {
	private BlockView blockView;
	private int textureOverride = -1;
	private boolean flipTextureHorizontally = false;
	private boolean skipFaceCulling = false;
	public static boolean fancyGraphics = true;
	public boolean inventoryColorEnabled = true;
	private int eastFaceRotation = 0;
	private int westFaceRotation = 0;
	private int southFaceRotation = 0;
	private int northFaceRotation = 0;
	private int topFaceRotation = 0;
	private int bottomFaceRotation = 0;
	private boolean useAo;
	private float selfBrightness;
	private float northBrightness;
	private float bottomBrightness;
	private float eastBrightness;
	private float southBrightness;
	private float topBrightness;
	private float westBrightness;
	private float northEastBottomBrightness;
	private float northBottomBrightness;
	private float northWestBottomBrightness;
	private float eastBottomBrightness;
	private float westBottomBrightness;
	private float southEastBottomBrightness;
	private float southBottomBrightness;
	private float southWestBottomBrightness;
	private float northEastTopBrightness;
	private float northTopBrightness;
	private float northWestTopBrightness;
	private float eastTopBrightness;
	private float southEastTopBrightness;
	private float southTopBrightness;
	private float westTopBrightness;
	private float southWestTopBrightness;
	private float northEastBrightness;
	private float southEastBrightness;
	private float northWestBrightness;
	private float southWestBrightness;
	private int useSurroundingBrightness = 1;
	private float firstVertexRed;
	private float secondVertexRed;
	private float thirdVertexRed;
	private float fourthVertexRed;
	private float firstVertexGreen;
	private float secondVertexGreen;
	private float thirdVertexGreen;
	private float fourthVertexGreen;
	private float firstVertexBlue;
	private float secondVertexBlue;
	private float thirdVertexBlue;
	private float fourthVertexBlue;
	private boolean topNorthEdgeTranslucent;
	private boolean topEastEdgeTranslucent;
	private boolean topWestEdgeTranslucent;
	private boolean topSouthEdgeTranslucent;
	private boolean northWestEdgeTranslucent;
	private boolean southEastEdgeTranslucent;
	private boolean southWestEdgeTranslucent;
	private boolean northEastEdgeTranslucent;
	private boolean bottomNorthEdgeTranslucent;
	private boolean bottomEastEdgeTranslucent;
	private boolean bottomWestEdgeTranslucent;
	private boolean bottomSouthEdgeTranslucent;

	public BlockRenderManager(BlockView blockView) {
		this.blockView = blockView;
	}

	public BlockRenderManager() {
	}

	public void renderWithTexture(Block block, int x, int y, int z, int textureOverride) {
		this.textureOverride = textureOverride;
		this.render(block, x, y, z);
		this.textureOverride = -1;
	}

	public void renderWithoutCulling(Block block, int x, int y, int z) {
		this.skipFaceCulling = true;
		this.render(block, x, y, z);
		this.skipFaceCulling = false;
	}

	public boolean render(Block block, int x, int y, int z) {
		int i = block.getRenderType();
		block.updateBoundingBox(this.blockView, x, y, z);
		if (i == 0) {
			return this.renderBlock(block, x, y, z);
		} else if (i == 4) {
			return this.renderFluid(block, x, y, z);
		} else if (i == 13) {
			return this.renderCactus(block, x, y, z);
		} else if (i == 1) {
			return this.renderCross(block, x, y, z);
		} else if (i == 6) {
			return this.renderCrop(block, x, y, z);
		} else if (i == 2) {
			return this.renderTorch(block, x, y, z);
		} else if (i == 3) {
			return this.renderFire(block, x, y, z);
		} else if (i == 5) {
			return this.renderRedstoneDust(block, x, y, z);
		} else if (i == 8) {
			return this.renderLadder(block, x, y, z);
		} else if (i == 7) {
			return this.renderDoor(block, x, y, z);
		} else if (i == 9) {
			return this.renderRail((RailBlock)block, x, y, z);
		} else if (i == 10) {
			return this.renderStairs(block, x, y, z);
		} else if (i == 11) {
			return this.renderFence(block, x, y, z);
		} else if (i == 12) {
			return this.renderLever(block, x, y, z);
		} else if (i == 14) {
			return this.renderBed(block, x, y, z);
		} else if (i == 15) {
			return this.renderRepeater(block, x, y, z);
		} else if (i == 16) {
			return this.renderPiston(block, x, y, z, false);
		} else {
			return i == 17 ? this.renderPistonHead(block, x, y, z, true) : false;
		}
	}

	private boolean renderBed(Block block, int x, int y, int z) {
		Tessellator tessellator = Tessellator.INSTANCE;
		int i6 = this.blockView.getBlockMeta(x, y, z);
		int j7 = BedBlock.getDirection(i6);
		int k8 = BedBlock.isHeadOfBed(i6);
		float f9 = 0.5F;
		float g10 = 1.0F;
		float h11 = 0.8F;
		float i12 = 0.6F;
		float j13 = g10;
		float k14 = g10;
		float l15 = g10;
		float m16 = f9;
		float n17 = h11;
		float o18 = i12;
		float p19 = f9;
		float q20 = h11;
		float r21 = i12;
		float s22 = f9;
		float t23 = h11;
		float u24 = i12;
		float v25 = block.getLuminance(this.blockView, x, y, z);
		tessellator.color(m16 * v25, p19 * v25, s22 * v25);
		int l26 = block.getTextureId(this.blockView, x, y, z, 0);
		int n29 = (l26 & 15) << 4;
		int o30 = l26 & 240;
		double d = n29 / 256.0F;
		double f38 = (n29 + 16 - 0.01) / 256.0;
		double h40 = o30 / 256.0F;
		double j42 = (o30 + 16 - 0.01) / 256.0;
		double l44 = x + block.minX;
		double n46 = x + block.maxX;
		double p48 = y + block.minY + 0.1875;
		double r50 = z + block.minZ;
		double t52 = z + block.maxZ;
		tessellator.vertex(l44, p48, t52, d, j42);
		tessellator.vertex(l44, p48, r50, d, h40);
		tessellator.vertex(n46, p48, r50, f38, h40);
		tessellator.vertex(n46, p48, t52, f38, j42);
		float w27 = block.getLuminance(this.blockView, x, y + 1, z);
		tessellator.color(j13 * w27, k14 * w27, l15 * w27);
		n29 = block.getTextureId(this.blockView, x, y, z, 1);
		o30 = (n29 & 15) << 4;
		int p36 = n29 & 240;
		double e = o30 / 256.0F;
		double g39 = (o30 + 16 - 0.01) / 256.0;
		double i41 = p36 / 256.0F;
		double k43 = (p36 + 16 - 0.01) / 256.0;
		double m45 = e;
		double o47 = g39;
		double q49 = i41;
		double s51 = i41;
		double u53 = e;
		double v54 = g39;
		double w55 = k43;
		double x56 = k43;
		if (j7 == 0) {
			o47 = e;
			q49 = k43;
			u53 = g39;
			x56 = i41;
		} else if (j7 == 2) {
			m45 = g39;
			s51 = k43;
			v54 = e;
			w55 = i41;
		} else if (j7 == 3) {
			m45 = g39;
			s51 = k43;
			v54 = e;
			w55 = i41;
			o47 = e;
			q49 = k43;
			u53 = g39;
			x56 = i41;
		}

		double y57 = x + block.minX;
		double z58 = x + block.maxX;
		double a59 = y + block.maxY;
		double b = z + block.minZ;
		double c = z + block.maxZ;
		tessellator.vertex(z58, a59, c, u53, w55);
		tessellator.vertex(z58, a59, b, m45, q49);
		tessellator.vertex(y57, a59, b, o47, s51);
		tessellator.vertex(y57, a59, c, v54, x56);
		l26 = Facings.TO_DIR[j7];
		if (k8 != 0) {
			l26 = Facings.TO_DIR[Facings.OPPOSITE[j7]];
		}

		int var67 = 4;
		switch (j7) {
			case 0:
				var67 = 5;
				break;
			case 1:
				var67 = 3;
			case 2:
			default:
				break;
			case 3:
				var67 = 2;
		}

		if (l26 != 2 && (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y, z - 1, 2))) {
			float x31 = block.getLuminance(this.blockView, x, y, z - 1);
			if (block.minZ > 0.0) {
				x31 = v25;
			}

			tessellator.color(n17 * x31, q20 * x31, t23 * x31);
			this.flipTextureHorizontally = var67 == 2;
			this.renderEastFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 2));
		}

		if (l26 != 3 && (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y, z + 1, 3))) {
			float y32 = block.getLuminance(this.blockView, x, y, z + 1);
			if (block.maxZ < 1.0) {
				y32 = v25;
			}

			tessellator.color(n17 * y32, q20 * y32, t23 * y32);
			this.flipTextureHorizontally = var67 == 3;
			this.renderWestFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 3));
		}

		if (l26 != 4 && (this.skipFaceCulling || block.isSideVisible(this.blockView, x - 1, y, z, 4))) {
			float z33 = block.getLuminance(this.blockView, x - 1, y, z);
			if (block.minX > 0.0) {
				z33 = v25;
			}

			tessellator.color(o18 * z33, r21 * z33, u24 * z33);
			this.flipTextureHorizontally = var67 == 4;
			this.renderNorthFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 4));
		}

		if (l26 != 5 && (this.skipFaceCulling || block.isSideVisible(this.blockView, x + 1, y, z, 5))) {
			float a34 = block.getLuminance(this.blockView, x + 1, y, z);
			if (block.maxX < 1.0) {
				a34 = v25;
			}

			tessellator.color(o18 * a34, r21 * a34, u24 * a34);
			this.flipTextureHorizontally = var67 == 5;
			this.renderSouthFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 5));
		}

		this.flipTextureHorizontally = false;
		return true;
	}

	public boolean renderTorch(Block block, int x, int y, int z) {
		int i = this.blockView.getBlockMeta(x, y, z);
		Tessellator tessellator = Tessellator.INSTANCE;
		float f7 = block.getLuminance(this.blockView, x, y, z);
		if (Block.BLOCKS_LIGHT_LUMINANCE[block.id] > 0) {
			f7 = 1.0F;
		}

		tessellator.color(f7, f7, f7);
		double d = 0.4F;
		double e = 0.5 - d;
		double f10 = 0.2F;
		if (i == 1) {
			this.renderTiltedTorch(block, x - e, y + f10, z, -d, 0.0);
		} else if (i == 2) {
			this.renderTiltedTorch(block, x + e, y + f10, z, d, 0.0);
		} else if (i == 3) {
			this.renderTiltedTorch(block, x, y + f10, z - e, 0.0, -d);
		} else if (i == 4) {
			this.renderTiltedTorch(block, x, y + f10, z + e, 0.0, d);
		} else {
			this.renderTiltedTorch(block, x, y, z, 0.0, 0.0);
		}

		return true;
	}

	private boolean renderRepeater(Block block, int x, int y, int z) {
		int i5 = this.blockView.getBlockMeta(x, y, z);
		int j6 = i5 & 3;
		int k7 = (i5 & 12) >> 2;
		this.renderBlock(block, x, y, z);
		Tessellator tessellator = Tessellator.INSTANCE;
		float f9 = block.getLuminance(this.blockView, x, y, z);
		if (Block.BLOCKS_LIGHT_LUMINANCE[block.id] > 0) {
			f9 = (f9 + 1.0F) * 0.5F;
		}

		tessellator.color(f9, f9, f9);
		double d = -0.1875;
		double e = 0.0;
		double f12 = 0.0;
		double g13 = 0.0;
		double h14 = 0.0;
		switch (j6) {
			case 0:
				h14 = -0.3125;
				f12 = RepeaterBlock.RENDER_OFFSET[k7];
				break;
			case 1:
				g13 = 0.3125;
				e = -RepeaterBlock.RENDER_OFFSET[k7];
				break;
			case 2:
				h14 = 0.3125;
				f12 = -RepeaterBlock.RENDER_OFFSET[k7];
				break;
			case 3:
				g13 = -0.3125;
				e = RepeaterBlock.RENDER_OFFSET[k7];
		}

		this.renderTiltedTorch(block, x + e, y + d, z + f12, 0.0, 0.0);
		this.renderTiltedTorch(block, x + g13, y + d, z + h14, 0.0, 0.0);
		int l15 = block.getTexture(1);
		int m16 = (l15 & 15) << 4;
		int n17 = l15 & 240;
		double i18 = m16 / 256.0F;
		double j19 = (m16 + 15.99F) / 256.0F;
		double k20 = n17 / 256.0F;
		double l21 = (n17 + 15.99F) / 256.0F;
		float g22 = 0.125F;
		float h23 = x + 1;
		float i24 = x + 1;
		float j25 = x + 0;
		float k26 = x + 0;
		float l27 = z + 0;
		float m28 = z + 1;
		float n29 = z + 1;
		float o = z + 0;
		float p = y + g22;
		if (j6 == 2) {
			h23 = i24 = x + 0;
			j25 = k26 = x + 1;
			l27 = o = z + 1;
			m28 = n29 = z + 0;
		} else if (j6 == 3) {
			h23 = k26 = x + 0;
			i24 = j25 = x + 1;
			l27 = m28 = z + 0;
			n29 = o = z + 1;
		} else if (j6 == 1) {
			h23 = k26 = x + 1;
			i24 = j25 = x + 0;
			l27 = m28 = z + 1;
			n29 = o = z + 0;
		}

		tessellator.vertex(k26, p, o, i18, k20);
		tessellator.vertex(j25, p, n29, i18, l21);
		tessellator.vertex(i24, p, m28, j19, l21);
		tessellator.vertex(h23, p, l27, j19, k20);
		return true;
	}

	public void renderExtendedPiston(Block block, int x, int y, int z) {
		this.skipFaceCulling = true;
		this.renderPiston(block, x, y, z, true);
		this.skipFaceCulling = false;
	}

	private boolean renderPiston(Block block, int x, int y, int z, boolean extended) {
		int i = this.blockView.getBlockMeta(x, y, z);
		int j = !extended && (i & 8) == 0 ? 0 : 1;
		int k = PistonBlock.getFacing(i);
		if (j != 0) {
			switch (k) {
				case 0:
					this.eastFaceRotation = 3;
					this.westFaceRotation = 3;
					this.southFaceRotation = 3;
					this.northFaceRotation = 3;
					block.setBoundingBox(0.0F, 0.25F, 0.0F, 1.0F, 1.0F, 1.0F);
					break;
				case 1:
					block.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.75F, 1.0F);
					break;
				case 2:
					this.southFaceRotation = 1;
					this.northFaceRotation = 2;
					block.setBoundingBox(0.0F, 0.0F, 0.25F, 1.0F, 1.0F, 1.0F);
					break;
				case 3:
					this.southFaceRotation = 2;
					this.northFaceRotation = 1;
					this.topFaceRotation = 3;
					this.bottomFaceRotation = 3;
					block.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.75F);
					break;
				case 4:
					this.eastFaceRotation = 1;
					this.westFaceRotation = 2;
					this.topFaceRotation = 2;
					this.bottomFaceRotation = 1;
					block.setBoundingBox(0.25F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
					break;
				case 5:
					this.eastFaceRotation = 2;
					this.westFaceRotation = 1;
					this.topFaceRotation = 1;
					this.bottomFaceRotation = 2;
					block.setBoundingBox(0.0F, 0.0F, 0.0F, 0.75F, 1.0F, 1.0F);
			}

			this.renderBlock(block, x, y, z);
			this.eastFaceRotation = 0;
			this.westFaceRotation = 0;
			this.southFaceRotation = 0;
			this.northFaceRotation = 0;
			this.topFaceRotation = 0;
			this.bottomFaceRotation = 0;
			block.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
		} else {
			switch (k) {
				case 0:
					this.eastFaceRotation = 3;
					this.westFaceRotation = 3;
					this.southFaceRotation = 3;
					this.northFaceRotation = 3;
				case 1:
				default:
					break;
				case 2:
					this.southFaceRotation = 1;
					this.northFaceRotation = 2;
					break;
				case 3:
					this.southFaceRotation = 2;
					this.northFaceRotation = 1;
					this.topFaceRotation = 3;
					this.bottomFaceRotation = 3;
					break;
				case 4:
					this.eastFaceRotation = 1;
					this.westFaceRotation = 2;
					this.topFaceRotation = 2;
					this.bottomFaceRotation = 1;
					break;
				case 5:
					this.eastFaceRotation = 2;
					this.westFaceRotation = 1;
					this.topFaceRotation = 1;
					this.bottomFaceRotation = 2;
			}

			this.renderBlock(block, x, y, z);
			this.eastFaceRotation = 0;
			this.westFaceRotation = 0;
			this.southFaceRotation = 0;
			this.northFaceRotation = 0;
			this.topFaceRotation = 0;
			this.bottomFaceRotation = 0;
		}

		return true;
	}

	private void renderPistonHeadYAxis(double x1, double x2, double y1, double y2, double z1, double z2, float brightness, double shiftU) {
		int i = 108;
		if (this.textureOverride >= 0) {
			i = this.textureOverride;
		}

		int j = (i & 15) << 4;
		int k = i & 240;
		Tessellator tessellator = Tessellator.INSTANCE;
		double d = (j + 0) / 256.0F;
		double e = (k + 0) / 256.0F;
		double f = (j + shiftU - 0.01) / 256.0;
		double g = (k + 4.0F - 0.01) / 256.0;
		tessellator.color(brightness, brightness, brightness);
		tessellator.vertex(x1, y2, z1, f, e);
		tessellator.vertex(x1, y1, z1, d, e);
		tessellator.vertex(x2, y1, z2, d, g);
		tessellator.vertex(x2, y2, z2, f, g);
	}

	private void renderPistonHeadZAxis(double x1, double x2, double y1, double y2, double z1, double z2, float brightness, double shiftU) {
		int i = 108;
		if (this.textureOverride >= 0) {
			i = this.textureOverride;
		}

		int j = (i & 15) << 4;
		int k = i & 240;
		Tessellator tessellator = Tessellator.INSTANCE;
		double d = (j + 0) / 256.0F;
		double e = (k + 0) / 256.0F;
		double f = (j + shiftU - 0.01) / 256.0;
		double g = (k + 4.0F - 0.01) / 256.0;
		tessellator.color(brightness, brightness, brightness);
		tessellator.vertex(x1, y1, z2, f, e);
		tessellator.vertex(x1, y1, z1, d, e);
		tessellator.vertex(x2, y2, z1, d, g);
		tessellator.vertex(x2, y2, z2, f, g);
	}

	private void renderPistonHeadXAxis(double x1, double x2, double y1, double y2, double z1, double z2, float brightness, double shiftU) {
		int i = 108;
		if (this.textureOverride >= 0) {
			i = this.textureOverride;
		}

		int j = (i & 15) << 4;
		int k = i & 240;
		Tessellator tessellator = Tessellator.INSTANCE;
		double d = (j + 0) / 256.0F;
		double e = (k + 0) / 256.0F;
		double f = (j + shiftU - 0.01) / 256.0;
		double g = (k + 4.0F - 0.01) / 256.0;
		tessellator.color(brightness, brightness, brightness);
		tessellator.vertex(x2, y1, z1, f, e);
		tessellator.vertex(x1, y1, z1, d, e);
		tessellator.vertex(x1, y2, z2, d, g);
		tessellator.vertex(x2, y2, z2, f, g);
	}

	public void renderPistonHeadWithoutCulling(Block block, int x, int y, int z, boolean extendedHalfway) {
		this.skipFaceCulling = true;
		this.renderPistonHead(block, x, y, z, (boolean)extendedHalfway);
		this.skipFaceCulling = false;
	}

	private boolean renderPistonHead(Block block, int x, int y, int z, boolean extendedHalfway) {
		int i = this.blockView.getBlockMeta(x, y, z);
		int j = PistonHeadBlock.getFacing(i);
		float f = block.getLuminance(this.blockView, x, y, z);
		float g = extendedHalfway ? 1.0F : 0.5F;
		double d = extendedHalfway ? 16.0 : 8.0;
		switch (j) {
			case 0:
				this.eastFaceRotation = 3;
				this.westFaceRotation = 3;
				this.southFaceRotation = 3;
				this.northFaceRotation = 3;
				block.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.25F, 1.0F);
				this.renderBlock(block, x, y, z);
				this.renderPistonHeadYAxis(x + 0.375F, x + 0.625F, y + 0.25F, y + 0.25F + g, z + 0.625F, z + 0.625F, f * 0.8F, d);
				this.renderPistonHeadYAxis(x + 0.625F, x + 0.375F, y + 0.25F, y + 0.25F + g, z + 0.375F, z + 0.375F, f * 0.8F, d);
				this.renderPistonHeadYAxis(x + 0.375F, x + 0.375F, y + 0.25F, y + 0.25F + g, z + 0.375F, z + 0.625F, f * 0.6F, d);
				this.renderPistonHeadYAxis(x + 0.625F, x + 0.625F, y + 0.25F, y + 0.25F + g, z + 0.625F, z + 0.375F, f * 0.6F, d);
				break;
			case 1:
				block.setBoundingBox(0.0F, 0.75F, 0.0F, 1.0F, 1.0F, 1.0F);
				this.renderBlock(block, x, y, z);
				this.renderPistonHeadYAxis(x + 0.375F, x + 0.625F, y - 0.25F + 1.0F - g, y - 0.25F + 1.0F, z + 0.625F, z + 0.625F, f * 0.8F, d);
				this.renderPistonHeadYAxis(x + 0.625F, x + 0.375F, y - 0.25F + 1.0F - g, y - 0.25F + 1.0F, z + 0.375F, z + 0.375F, f * 0.8F, d);
				this.renderPistonHeadYAxis(x + 0.375F, x + 0.375F, y - 0.25F + 1.0F - g, y - 0.25F + 1.0F, z + 0.375F, z + 0.625F, f * 0.6F, d);
				this.renderPistonHeadYAxis(x + 0.625F, x + 0.625F, y - 0.25F + 1.0F - g, y - 0.25F + 1.0F, z + 0.625F, z + 0.375F, f * 0.6F, d);
				break;
			case 2:
				this.southFaceRotation = 1;
				this.northFaceRotation = 2;
				block.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.25F);
				this.renderBlock(block, x, y, z);
				this.renderPistonHeadZAxis(x + 0.375F, x + 0.375F, y + 0.625F, y + 0.375F, z + 0.25F, z + 0.25F + g, f * 0.6F, d);
				this.renderPistonHeadZAxis(x + 0.625F, x + 0.625F, y + 0.375F, y + 0.625F, z + 0.25F, z + 0.25F + g, f * 0.6F, d);
				this.renderPistonHeadZAxis(x + 0.375F, x + 0.625F, y + 0.375F, y + 0.375F, z + 0.25F, z + 0.25F + g, f * 0.5F, d);
				this.renderPistonHeadZAxis(x + 0.625F, x + 0.375F, y + 0.625F, y + 0.625F, z + 0.25F, z + 0.25F + g, f, d);
				break;
			case 3:
				this.southFaceRotation = 2;
				this.northFaceRotation = 1;
				this.topFaceRotation = 3;
				this.bottomFaceRotation = 3;
				block.setBoundingBox(0.0F, 0.0F, 0.75F, 1.0F, 1.0F, 1.0F);
				this.renderBlock(block, x, y, z);
				this.renderPistonHeadZAxis(x + 0.375F, x + 0.375F, y + 0.625F, y + 0.375F, z - 0.25F + 1.0F - g, z - 0.25F + 1.0F, f * 0.6F, d);
				this.renderPistonHeadZAxis(x + 0.625F, x + 0.625F, y + 0.375F, y + 0.625F, z - 0.25F + 1.0F - g, z - 0.25F + 1.0F, f * 0.6F, d);
				this.renderPistonHeadZAxis(x + 0.375F, x + 0.625F, y + 0.375F, y + 0.375F, z - 0.25F + 1.0F - g, z - 0.25F + 1.0F, f * 0.5F, d);
				this.renderPistonHeadZAxis(x + 0.625F, x + 0.375F, y + 0.625F, y + 0.625F, z - 0.25F + 1.0F - g, z - 0.25F + 1.0F, f, d);
				break;
			case 4:
				this.eastFaceRotation = 1;
				this.westFaceRotation = 2;
				this.topFaceRotation = 2;
				this.bottomFaceRotation = 1;
				block.setBoundingBox(0.0F, 0.0F, 0.0F, 0.25F, 1.0F, 1.0F);
				this.renderBlock(block, x, y, z);
				this.renderPistonHeadXAxis(x + 0.25F, x + 0.25F + g, y + 0.375F, y + 0.375F, z + 0.625F, z + 0.375F, f * 0.5F, d);
				this.renderPistonHeadXAxis(x + 0.25F, x + 0.25F + g, y + 0.625F, y + 0.625F, z + 0.375F, z + 0.625F, f, d);
				this.renderPistonHeadXAxis(x + 0.25F, x + 0.25F + g, y + 0.375F, y + 0.625F, z + 0.375F, z + 0.375F, f * 0.6F, d);
				this.renderPistonHeadXAxis(x + 0.25F, x + 0.25F + g, y + 0.625F, y + 0.375F, z + 0.625F, z + 0.625F, f * 0.6F, d);
				break;
			case 5:
				this.eastFaceRotation = 2;
				this.westFaceRotation = 1;
				this.topFaceRotation = 1;
				this.bottomFaceRotation = 2;
				block.setBoundingBox(0.75F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
				this.renderBlock(block, x, y, z);
				this.renderPistonHeadXAxis(x - 0.25F + 1.0F - g, x - 0.25F + 1.0F, y + 0.375F, y + 0.375F, z + 0.625F, z + 0.375F, f * 0.5F, d);
				this.renderPistonHeadXAxis(x - 0.25F + 1.0F - g, x - 0.25F + 1.0F, y + 0.625F, y + 0.625F, z + 0.375F, z + 0.625F, f, d);
				this.renderPistonHeadXAxis(x - 0.25F + 1.0F - g, x - 0.25F + 1.0F, y + 0.375F, y + 0.625F, z + 0.375F, z + 0.375F, f * 0.6F, d);
				this.renderPistonHeadXAxis(x - 0.25F + 1.0F - g, x - 0.25F + 1.0F, y + 0.625F, y + 0.375F, z + 0.625F, z + 0.625F, f * 0.6F, d);
		}

		this.eastFaceRotation = 0;
		this.westFaceRotation = 0;
		this.southFaceRotation = 0;
		this.northFaceRotation = 0;
		this.topFaceRotation = 0;
		this.bottomFaceRotation = 0;
		block.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
		return true;
	}

	public boolean renderLever(Block block, int x, int y, int z) {
		int i5 = this.blockView.getBlockMeta(x, y, z);
		int j6 = i5 & 7;
		int k7 = (i5 & 8) > 0 ? 1 : 0;
		Tessellator tessellator = Tessellator.INSTANCE;
		int l9 = this.textureOverride >= 0 ? 1 : 0;
		if (l9 == 0) {
			this.textureOverride = Block.COBBLESTONE.textureId;
		}

		float f = 0.25F;
		float g = 0.1875F;
		float h = 0.1875F;
		if (j6 == 5) {
			block.setBoundingBox(0.5F - g, 0.0F, 0.5F - f, 0.5F + g, h, 0.5F + f);
		} else if (j6 == 6) {
			block.setBoundingBox(0.5F - f, 0.0F, 0.5F - g, 0.5F + f, h, 0.5F + g);
		} else if (j6 == 4) {
			block.setBoundingBox(0.5F - g, 0.5F - f, 1.0F - h, 0.5F + g, 0.5F + f, 1.0F);
		} else if (j6 == 3) {
			block.setBoundingBox(0.5F - g, 0.5F - f, 0.0F, 0.5F + g, 0.5F + f, h);
		} else if (j6 == 2) {
			block.setBoundingBox(1.0F - h, 0.5F - f, 0.5F - g, 1.0F, 0.5F + f, 0.5F + g);
		} else if (j6 == 1) {
			block.setBoundingBox(0.0F, 0.5F - f, 0.5F - g, h, 0.5F + f, 0.5F + g);
		}

		this.renderBlock(block, x, y, z);
		if (l9 == 0) {
			this.textureOverride = -1;
		}

		float i13 = block.getLuminance(this.blockView, x, y, z);
		if (Block.BLOCKS_LIGHT_LUMINANCE[block.id] > 0) {
			i13 = 1.0F;
		}

		tessellator.color(i13, i13, i13);
		int m14 = block.getTexture(0);
		if (this.textureOverride >= 0) {
			m14 = this.textureOverride;
		}

		int n15 = (m14 & 15) << 4;
		int o16 = m14 & 240;
		float j17 = n15 / 256.0F;
		float k18 = (n15 + 15.99F) / 256.0F;
		float l19 = o16 / 256.0F;
		float m20 = (o16 + 15.99F) / 256.0F;
		Vec3d[] vec3ds = new Vec3d[8];
		float n22 = 0.0625F;
		float o23 = 0.0625F;
		float p24 = 0.625F;
		vec3ds[0] = Vec3d.createCached(-n22, 0.0, -o23);
		vec3ds[1] = Vec3d.createCached(n22, 0.0, -o23);
		vec3ds[2] = Vec3d.createCached(n22, 0.0, o23);
		vec3ds[3] = Vec3d.createCached(-n22, 0.0, o23);
		vec3ds[4] = Vec3d.createCached(-n22, p24, -o23);
		vec3ds[5] = Vec3d.createCached(n22, p24, -o23);
		vec3ds[6] = Vec3d.createCached(n22, p24, o23);
		vec3ds[7] = Vec3d.createCached(-n22, p24, o23);

		for (int p25 = 0; p25 < 8; p25++) {
			if (k7 != 0) {
				vec3ds[p25].z -= 0.0625;
				vec3ds[p25].rotateX((float) Math.PI * 2.0F / 9.0F);
			} else {
				vec3ds[p25].z += 0.0625;
				vec3ds[p25].rotateX((float) -Math.PI * 2.0F / 9.0F);
			}

			if (j6 == 6) {
				vec3ds[p25].rotateY((float) (Math.PI / 2));
			}

			if (j6 < 5) {
				vec3ds[p25].y -= 0.375;
				vec3ds[p25].rotateX((float) (Math.PI / 2));
				if (j6 == 4) {
					vec3ds[p25].rotateY(0.0F);
				}

				if (j6 == 3) {
					vec3ds[p25].rotateY((float) Math.PI);
				}

				if (j6 == 2) {
					vec3ds[p25].rotateY((float) (Math.PI / 2));
				}

				if (j6 == 1) {
					vec3ds[p25].rotateY((float) (-Math.PI / 2));
				}

				vec3ds[p25].x += x + 0.5;
				vec3ds[p25].y += y + 0.5F;
				vec3ds[p25].z += z + 0.5;
			} else {
				vec3ds[p25].x += x + 0.5;
				vec3ds[p25].y += y + 0.125F;
				vec3ds[p25].z += z + 0.5;
			}
		}

		int var30 = null;
		Vec3d vec3d29 = null;
		Vec3d vec3d31 = null;
		Object object32 = null;

		for (int q = 0; q < 6; q++) {
			if (q == 0) {
				j17 = (n15 + 7) / 256.0F;
				k18 = (n15 + 9 - 0.01F) / 256.0F;
				l19 = (o16 + 6) / 256.0F;
				m20 = (o16 + 8 - 0.01F) / 256.0F;
			} else if (q == 2) {
				j17 = (n15 + 7) / 256.0F;
				k18 = (n15 + 9 - 0.01F) / 256.0F;
				l19 = (o16 + 6) / 256.0F;
				m20 = (o16 + 16 - 0.01F) / 256.0F;
			}

			if (q == 0) {
				var30 = vec3ds[0];
				vec3d29 = vec3ds[1];
				vec3d31 = vec3ds[2];
				object32 = vec3ds[3];
			} else if (q == 1) {
				var30 = vec3ds[7];
				vec3d29 = vec3ds[6];
				vec3d31 = vec3ds[5];
				object32 = vec3ds[4];
			} else if (q == 2) {
				var30 = vec3ds[1];
				vec3d29 = vec3ds[0];
				vec3d31 = vec3ds[4];
				object32 = vec3ds[5];
			} else if (q == 3) {
				var30 = vec3ds[2];
				vec3d29 = vec3ds[1];
				vec3d31 = vec3ds[5];
				object32 = vec3ds[6];
			} else if (q == 4) {
				var30 = vec3ds[3];
				vec3d29 = vec3ds[2];
				vec3d31 = vec3ds[6];
				object32 = vec3ds[7];
			} else if (q == 5) {
				var30 = vec3ds[0];
				vec3d29 = vec3ds[3];
				vec3d31 = vec3ds[7];
				object32 = vec3ds[4];
			}

			tessellator.vertex(var30.x, var30.y, var30.z, j17, m20);
			tessellator.vertex(vec3d29.x, vec3d29.y, vec3d29.z, k18, m20);
			tessellator.vertex(vec3d31.x, vec3d31.y, vec3d31.z, k18, l19);
			tessellator.vertex(((Vec3d)object32).x, ((Vec3d)object32).y, ((Vec3d)object32).z, j17, l19);
		}

		return true;
	}

	public boolean renderFire(Block block, int x, int y, int z) {
		Tessellator tessellator = Tessellator.INSTANCE;
		int i6 = block.getTexture(0);
		if (this.textureOverride >= 0) {
			i6 = this.textureOverride;
		}

		float f7 = block.getLuminance(this.blockView, x, y, z);
		tessellator.color(f7, f7, f7);
		int j8 = (i6 & 15) << 4;
		int k9 = i6 & 240;
		double d = j8 / 256.0F;
		double e = (j8 + 15.99F) / 256.0F;
		double f12 = k9 / 256.0F;
		double g13 = (k9 + 15.99F) / 256.0F;
		float g14 = 1.4F;
		if (!this.blockView.shouldSuffocate(x, y - 1, z) && !Block.FIRE.isFlammable(this.blockView, x, y - 1, z)) {
			float h16 = 0.2F;
			float i17 = 0.0625F;
			if ((x + y + z & 1) == 1) {
				d = j8 / 256.0F;
				e = (j8 + 15.99F) / 256.0F;
				f12 = (k9 + 16) / 256.0F;
				g13 = (k9 + 15.99F + 16.0F) / 256.0F;
			}

			if ((x / 2 + y / 2 + z / 2 & 1) == 1) {
				double j19 = e;
				e = d;
				d = j19;
			}

			if (Block.FIRE.isFlammable(this.blockView, x - 1, y, z)) {
				tessellator.vertex(x + h16, y + g14 + i17, z + 1, e, f12);
				tessellator.vertex(x + 0, y + 0 + i17, z + 1, e, g13);
				tessellator.vertex(x + 0, y + 0 + i17, z + 0, d, g13);
				tessellator.vertex(x + h16, y + g14 + i17, z + 0, d, f12);
				tessellator.vertex(x + h16, y + g14 + i17, z + 0, d, f12);
				tessellator.vertex(x + 0, y + 0 + i17, z + 0, d, g13);
				tessellator.vertex(x + 0, y + 0 + i17, z + 1, e, g13);
				tessellator.vertex(x + h16, y + g14 + i17, z + 1, e, f12);
			}

			if (Block.FIRE.isFlammable(this.blockView, x + 1, y, z)) {
				tessellator.vertex(x + 1 - h16, y + g14 + i17, z + 0, d, f12);
				tessellator.vertex(x + 1 - 0, y + 0 + i17, z + 0, d, g13);
				tessellator.vertex(x + 1 - 0, y + 0 + i17, z + 1, e, g13);
				tessellator.vertex(x + 1 - h16, y + g14 + i17, z + 1, e, f12);
				tessellator.vertex(x + 1 - h16, y + g14 + i17, z + 1, e, f12);
				tessellator.vertex(x + 1 - 0, y + 0 + i17, z + 1, e, g13);
				tessellator.vertex(x + 1 - 0, y + 0 + i17, z + 0, d, g13);
				tessellator.vertex(x + 1 - h16, y + g14 + i17, z + 0, d, f12);
			}

			if (Block.FIRE.isFlammable(this.blockView, x, y, z - 1)) {
				tessellator.vertex(x + 0, y + g14 + i17, z + h16, e, f12);
				tessellator.vertex(x + 0, y + 0 + i17, z + 0, e, g13);
				tessellator.vertex(x + 1, y + 0 + i17, z + 0, d, g13);
				tessellator.vertex(x + 1, y + g14 + i17, z + h16, d, f12);
				tessellator.vertex(x + 1, y + g14 + i17, z + h16, d, f12);
				tessellator.vertex(x + 1, y + 0 + i17, z + 0, d, g13);
				tessellator.vertex(x + 0, y + 0 + i17, z + 0, e, g13);
				tessellator.vertex(x + 0, y + g14 + i17, z + h16, e, f12);
			}

			if (Block.FIRE.isFlammable(this.blockView, x, y, z + 1)) {
				tessellator.vertex(x + 1, y + g14 + i17, z + 1 - h16, d, f12);
				tessellator.vertex(x + 1, y + 0 + i17, z + 1 - 0, d, g13);
				tessellator.vertex(x + 0, y + 0 + i17, z + 1 - 0, e, g13);
				tessellator.vertex(x + 0, y + g14 + i17, z + 1 - h16, e, f12);
				tessellator.vertex(x + 0, y + g14 + i17, z + 1 - h16, e, f12);
				tessellator.vertex(x + 0, y + 0 + i17, z + 1 - 0, e, g13);
				tessellator.vertex(x + 1, y + 0 + i17, z + 1 - 0, d, g13);
				tessellator.vertex(x + 1, y + g14 + i17, z + 1 - h16, d, f12);
			}

			if (Block.FIRE.isFlammable(this.blockView, x, y + 1, z)) {
				double k20 = x + 0.5 + 0.5;
				double m = x + 0.5 - 0.5;
				double o = z + 0.5 + 0.5;
				double q = z + 0.5 - 0.5;
				double s = x + 0.5 - 0.5;
				double u = x + 0.5 + 0.5;
				double w = z + 0.5 - 0.5;
				double x33 = z + 0.5 + 0.5;
				d = j8 / 256.0F;
				e = (j8 + 15.99F) / 256.0F;
				f12 = k9 / 256.0F;
				g13 = (k9 + 15.99F) / 256.0F;
				y++;
				g14 = -0.2F;
				if ((x + y + z & 1) == 0) {
					tessellator.vertex(s, y + g14, z + 0, e, f12);
					tessellator.vertex(k20, y + 0, z + 0, e, g13);
					tessellator.vertex(k20, y + 0, z + 1, d, g13);
					tessellator.vertex(s, y + g14, z + 1, d, f12);
					d = j8 / 256.0F;
					e = (j8 + 15.99F) / 256.0F;
					f12 = (k9 + 16) / 256.0F;
					g13 = (k9 + 15.99F + 16.0F) / 256.0F;
					tessellator.vertex(u, y + g14, z + 1, e, f12);
					tessellator.vertex(m, y + 0, z + 1, e, g13);
					tessellator.vertex(m, y + 0, z + 0, d, g13);
					tessellator.vertex(u, y + g14, z + 0, d, f12);
				} else {
					tessellator.vertex(x + 0, y + g14, x33, e, f12);
					tessellator.vertex(x + 0, y + 0, q, e, g13);
					tessellator.vertex(x + 1, y + 0, q, d, g13);
					tessellator.vertex(x + 1, y + g14, x33, d, f12);
					d = j8 / 256.0F;
					e = (j8 + 15.99F) / 256.0F;
					f12 = (k9 + 16) / 256.0F;
					g13 = (k9 + 15.99F + 16.0F) / 256.0F;
					tessellator.vertex(x + 1, y + g14, w, e, f12);
					tessellator.vertex(x + 1, y + 0, o, e, g13);
					tessellator.vertex(x + 0, y + 0, o, d, g13);
					tessellator.vertex(x + 0, y + g14, w, d, f12);
				}
			}
		} else {
			double h15 = x + 0.5 + 0.2;
			double i18 = x + 0.5 - 0.2;
			double l = z + 0.5 + 0.2;
			double n = z + 0.5 - 0.2;
			double p = x + 0.5 - 0.3;
			double r = x + 0.5 + 0.3;
			double t = z + 0.5 - 0.3;
			double v = z + 0.5 + 0.3;
			tessellator.vertex(p, y + g14, z + 1, e, f12);
			tessellator.vertex(h15, y + 0, z + 1, e, g13);
			tessellator.vertex(h15, y + 0, z + 0, d, g13);
			tessellator.vertex(p, y + g14, z + 0, d, f12);
			tessellator.vertex(r, y + g14, z + 0, e, f12);
			tessellator.vertex(i18, y + 0, z + 0, e, g13);
			tessellator.vertex(i18, y + 0, z + 1, d, g13);
			tessellator.vertex(r, y + g14, z + 1, d, f12);
			d = j8 / 256.0F;
			e = (j8 + 15.99F) / 256.0F;
			f12 = (k9 + 16) / 256.0F;
			g13 = (k9 + 15.99F + 16.0F) / 256.0F;
			tessellator.vertex(x + 1, y + g14, v, e, f12);
			tessellator.vertex(x + 1, y + 0, n, e, g13);
			tessellator.vertex(x + 0, y + 0, n, d, g13);
			tessellator.vertex(x + 0, y + g14, v, d, f12);
			tessellator.vertex(x + 0, y + g14, t, e, f12);
			tessellator.vertex(x + 0, y + 0, l, e, g13);
			tessellator.vertex(x + 1, y + 0, l, d, g13);
			tessellator.vertex(x + 1, y + g14, t, d, f12);
			h15 = x + 0.5 - 0.5;
			i18 = x + 0.5 + 0.5;
			l = z + 0.5 - 0.5;
			n = z + 0.5 + 0.5;
			p = x + 0.5 - 0.4;
			r = x + 0.5 + 0.4;
			t = z + 0.5 - 0.4;
			v = z + 0.5 + 0.4;
			tessellator.vertex(p, y + g14, z + 0, d, f12);
			tessellator.vertex(h15, y + 0, z + 0, d, g13);
			tessellator.vertex(h15, y + 0, z + 1, e, g13);
			tessellator.vertex(p, y + g14, z + 1, e, f12);
			tessellator.vertex(r, y + g14, z + 1, d, f12);
			tessellator.vertex(i18, y + 0, z + 1, d, g13);
			tessellator.vertex(i18, y + 0, z + 0, e, g13);
			tessellator.vertex(r, y + g14, z + 0, e, f12);
			d = j8 / 256.0F;
			e = (j8 + 15.99F) / 256.0F;
			f12 = k9 / 256.0F;
			g13 = (k9 + 15.99F) / 256.0F;
			tessellator.vertex(x + 0, y + g14, v, d, f12);
			tessellator.vertex(x + 0, y + 0, n, d, g13);
			tessellator.vertex(x + 1, y + 0, n, e, g13);
			tessellator.vertex(x + 1, y + g14, v, e, f12);
			tessellator.vertex(x + 1, y + g14, t, d, f12);
			tessellator.vertex(x + 1, y + 0, l, d, g13);
			tessellator.vertex(x + 0, y + 0, l, e, g13);
			tessellator.vertex(x + 0, y + g14, t, e, f12);
		}

		return true;
	}

	public boolean renderRedstoneDust(Block block, int x, int y, int z) {
		Tessellator tessellator = Tessellator.INSTANCE;
		int i6 = this.blockView.getBlockMeta(x, y, z);
		int j7 = block.getTexture(1, i6);
		if (this.textureOverride >= 0) {
			j7 = this.textureOverride;
		}

		float f8 = block.getLuminance(this.blockView, x, y, z);
		float g9 = i6 / 15.0F;
		float h = g9 * 0.6F + 0.4F;
		if (i6 == 0) {
			h = 0.3F;
		}

		float i11 = g9 * g9 * 0.7F - 0.5F;
		float j12 = g9 * g9 * 0.6F - 0.7F;
		if (i11 < 0.0F) {
			i11 = 0.0F;
		}

		if (j12 < 0.0F) {
			j12 = 0.0F;
		}

		tessellator.color(f8 * h, f8 * i11, f8 * j12);
		int k13 = (j7 & 15) << 4;
		int l14 = j7 & 240;
		double d = k13 / 256.0F;
		double e = (k13 + 15.99F) / 256.0F;
		double f17 = l14 / 256.0F;
		double g18 = (l14 + 15.99F) / 256.0F;
		int m19 = !RedstoneWireBlock.shouldConnectTo(this.blockView, x - 1, y, z, 1)
				&& (this.blockView.shouldSuffocate(x - 1, y, z) || !RedstoneWireBlock.shouldConnectTo(this.blockView, x - 1, y - 1, z, -1))
			? 0
			: 1;
		int n20 = !RedstoneWireBlock.shouldConnectTo(this.blockView, x + 1, y, z, 3)
				&& (this.blockView.shouldSuffocate(x + 1, y, z) || !RedstoneWireBlock.shouldConnectTo(this.blockView, x + 1, y - 1, z, -1))
			? 0
			: 1;
		int o = !RedstoneWireBlock.shouldConnectTo(this.blockView, x, y, z - 1, 2)
				&& (this.blockView.shouldSuffocate(x, y, z - 1) || !RedstoneWireBlock.shouldConnectTo(this.blockView, x, y - 1, z - 1, -1))
			? 0
			: 1;
		int p = !RedstoneWireBlock.shouldConnectTo(this.blockView, x, y, z + 1, 0)
				&& (this.blockView.shouldSuffocate(x, y, z + 1) || !RedstoneWireBlock.shouldConnectTo(this.blockView, x, y - 1, z + 1, -1))
			? 0
			: 1;
		if (!this.blockView.shouldSuffocate(x, y + 1, z)) {
			if (this.blockView.shouldSuffocate(x - 1, y, z) && RedstoneWireBlock.shouldConnectTo(this.blockView, x - 1, y + 1, z, -1)) {
				m19 = 1;
			}

			if (this.blockView.shouldSuffocate(x + 1, y, z) && RedstoneWireBlock.shouldConnectTo(this.blockView, x + 1, y + 1, z, -1)) {
				n20 = 1;
			}

			if (this.blockView.shouldSuffocate(x, y, z - 1) && RedstoneWireBlock.shouldConnectTo(this.blockView, x, y + 1, z - 1, -1)) {
				o = 1;
			}

			if (this.blockView.shouldSuffocate(x, y, z + 1) && RedstoneWireBlock.shouldConnectTo(this.blockView, x, y + 1, z + 1, -1)) {
				p = 1;
			}
		}

		float k23 = x + 0;
		float l24 = x + 1;
		float m25 = z + 0;
		float n26 = z + 1;
		int q = 0;
		if ((m19 != 0 || n20 != 0) && o == 0 && p == 0) {
			q = 1;
		}

		if ((o != 0 || p != 0) && n20 == 0 && m19 == 0) {
			q = 2;
		}

		if (q != 0) {
			d = (k13 + 16) / 256.0F;
			e = (k13 + 16 + 15.99F) / 256.0F;
			f17 = l14 / 256.0F;
			g18 = (l14 + 15.99F) / 256.0F;
		}

		if (q == 0) {
			if (n20 != 0 || o != 0 || p != 0 || m19 != 0) {
				if (m19 == 0) {
					k23 += 0.3125F;
				}

				if (m19 == 0) {
					d += 0.01953125;
				}

				if (n20 == 0) {
					l24 -= 0.3125F;
				}

				if (n20 == 0) {
					e -= 0.01953125;
				}

				if (o == 0) {
					m25 += 0.3125F;
				}

				if (o == 0) {
					f17 += 0.01953125;
				}

				if (p == 0) {
					n26 -= 0.3125F;
				}

				if (p == 0) {
					g18 -= 0.01953125;
				}
			}

			tessellator.vertex(l24, y + 0.015625F, n26, e, g18);
			tessellator.vertex(l24, y + 0.015625F, m25, e, f17);
			tessellator.vertex(k23, y + 0.015625F, m25, d, f17);
			tessellator.vertex(k23, y + 0.015625F, n26, d, g18);
			tessellator.color(f8, f8, f8);
			tessellator.vertex(l24, y + 0.015625F, n26, e, g18 + 0.0625);
			tessellator.vertex(l24, y + 0.015625F, m25, e, f17 + 0.0625);
			tessellator.vertex(k23, y + 0.015625F, m25, d, f17 + 0.0625);
			tessellator.vertex(k23, y + 0.015625F, n26, d, g18 + 0.0625);
		} else if (q == 1) {
			tessellator.vertex(l24, y + 0.015625F, n26, e, g18);
			tessellator.vertex(l24, y + 0.015625F, m25, e, f17);
			tessellator.vertex(k23, y + 0.015625F, m25, d, f17);
			tessellator.vertex(k23, y + 0.015625F, n26, d, g18);
			tessellator.color(f8, f8, f8);
			tessellator.vertex(l24, y + 0.015625F, n26, e, g18 + 0.0625);
			tessellator.vertex(l24, y + 0.015625F, m25, e, f17 + 0.0625);
			tessellator.vertex(k23, y + 0.015625F, m25, d, f17 + 0.0625);
			tessellator.vertex(k23, y + 0.015625F, n26, d, g18 + 0.0625);
		} else if (q == 2) {
			tessellator.vertex(l24, y + 0.015625F, n26, e, g18);
			tessellator.vertex(l24, y + 0.015625F, m25, d, g18);
			tessellator.vertex(k23, y + 0.015625F, m25, d, f17);
			tessellator.vertex(k23, y + 0.015625F, n26, e, f17);
			tessellator.color(f8, f8, f8);
			tessellator.vertex(l24, y + 0.015625F, n26, e, g18 + 0.0625);
			tessellator.vertex(l24, y + 0.015625F, m25, d, g18 + 0.0625);
			tessellator.vertex(k23, y + 0.015625F, m25, d, f17 + 0.0625);
			tessellator.vertex(k23, y + 0.015625F, n26, e, f17 + 0.0625);
		}

		if (!this.blockView.shouldSuffocate(x, y + 1, z)) {
			d = (k13 + 16) / 256.0F;
			e = (k13 + 16 + 15.99F) / 256.0F;
			f17 = l14 / 256.0F;
			g18 = (l14 + 15.99F) / 256.0F;
			if (this.blockView.shouldSuffocate(x - 1, y, z) && this.blockView.getBlockId(x - 1, y + 1, z) == Block.REDSTONE_WIRE.id) {
				tessellator.color(f8 * h, f8 * i11, f8 * j12);
				tessellator.vertex(x + 0.015625F, y + 1 + 0.021875F, z + 1, e, f17);
				tessellator.vertex(x + 0.015625F, y + 0, z + 1, d, f17);
				tessellator.vertex(x + 0.015625F, y + 0, z + 0, d, g18);
				tessellator.vertex(x + 0.015625F, y + 1 + 0.021875F, z + 0, e, g18);
				tessellator.color(f8, f8, f8);
				tessellator.vertex(x + 0.015625F, y + 1 + 0.021875F, z + 1, e, f17 + 0.0625);
				tessellator.vertex(x + 0.015625F, y + 0, z + 1, d, f17 + 0.0625);
				tessellator.vertex(x + 0.015625F, y + 0, z + 0, d, g18 + 0.0625);
				tessellator.vertex(x + 0.015625F, y + 1 + 0.021875F, z + 0, e, g18 + 0.0625);
			}

			if (this.blockView.shouldSuffocate(x + 1, y, z) && this.blockView.getBlockId(x + 1, y + 1, z) == Block.REDSTONE_WIRE.id) {
				tessellator.color(f8 * h, f8 * i11, f8 * j12);
				tessellator.vertex(x + 1 - 0.015625F, y + 0, z + 1, d, g18);
				tessellator.vertex(x + 1 - 0.015625F, y + 1 + 0.021875F, z + 1, e, g18);
				tessellator.vertex(x + 1 - 0.015625F, y + 1 + 0.021875F, z + 0, e, f17);
				tessellator.vertex(x + 1 - 0.015625F, y + 0, z + 0, d, f17);
				tessellator.color(f8, f8, f8);
				tessellator.vertex(x + 1 - 0.015625F, y + 0, z + 1, d, g18 + 0.0625);
				tessellator.vertex(x + 1 - 0.015625F, y + 1 + 0.021875F, z + 1, e, g18 + 0.0625);
				tessellator.vertex(x + 1 - 0.015625F, y + 1 + 0.021875F, z + 0, e, f17 + 0.0625);
				tessellator.vertex(x + 1 - 0.015625F, y + 0, z + 0, d, f17 + 0.0625);
			}

			if (this.blockView.shouldSuffocate(x, y, z - 1) && this.blockView.getBlockId(x, y + 1, z - 1) == Block.REDSTONE_WIRE.id) {
				tessellator.color(f8 * h, f8 * i11, f8 * j12);
				tessellator.vertex(x + 1, y + 0, z + 0.015625F, d, g18);
				tessellator.vertex(x + 1, y + 1 + 0.021875F, z + 0.015625F, e, g18);
				tessellator.vertex(x + 0, y + 1 + 0.021875F, z + 0.015625F, e, f17);
				tessellator.vertex(x + 0, y + 0, z + 0.015625F, d, f17);
				tessellator.color(f8, f8, f8);
				tessellator.vertex(x + 1, y + 0, z + 0.015625F, d, g18 + 0.0625);
				tessellator.vertex(x + 1, y + 1 + 0.021875F, z + 0.015625F, e, g18 + 0.0625);
				tessellator.vertex(x + 0, y + 1 + 0.021875F, z + 0.015625F, e, f17 + 0.0625);
				tessellator.vertex(x + 0, y + 0, z + 0.015625F, d, f17 + 0.0625);
			}

			if (this.blockView.shouldSuffocate(x, y, z + 1) && this.blockView.getBlockId(x, y + 1, z + 1) == Block.REDSTONE_WIRE.id) {
				tessellator.color(f8 * h, f8 * i11, f8 * j12);
				tessellator.vertex(x + 1, y + 1 + 0.021875F, z + 1 - 0.015625F, e, f17);
				tessellator.vertex(x + 1, y + 0, z + 1 - 0.015625F, d, f17);
				tessellator.vertex(x + 0, y + 0, z + 1 - 0.015625F, d, g18);
				tessellator.vertex(x + 0, y + 1 + 0.021875F, z + 1 - 0.015625F, e, g18);
				tessellator.color(f8, f8, f8);
				tessellator.vertex(x + 1, y + 1 + 0.021875F, z + 1 - 0.015625F, e, f17 + 0.0625);
				tessellator.vertex(x + 1, y + 0, z + 1 - 0.015625F, d, f17 + 0.0625);
				tessellator.vertex(x + 0, y + 0, z + 1 - 0.015625F, d, g18 + 0.0625);
				tessellator.vertex(x + 0, y + 1 + 0.021875F, z + 1 - 0.015625F, e, g18 + 0.0625);
			}
		}

		return true;
	}

	public boolean renderRail(RailBlock rail, int x, int y, int z) {
		Tessellator tessellator = Tessellator.INSTANCE;
		int i6 = this.blockView.getBlockMeta(x, y, z);
		int j7 = rail.getTexture(0, i6);
		if (this.textureOverride >= 0) {
			j7 = this.textureOverride;
		}

		if (rail.isAlwaysStraight()) {
			i6 &= 7;
		}

		float f8 = rail.getLuminance(this.blockView, x, y, z);
		tessellator.color(f8, f8, f8);
		int k9 = (j7 & 15) << 4;
		int l10 = j7 & 240;
		double d = k9 / 256.0F;
		double e = (k9 + 15.99F) / 256.0F;
		double f13 = l10 / 256.0F;
		double g14 = (l10 + 15.99F) / 256.0F;
		float g15 = 0.0625F;
		float h = x + 1;
		float i17 = x + 1;
		float j18 = x + 0;
		float k19 = x + 0;
		float l20 = z + 0;
		float m = z + 1;
		float n = z + 1;
		float o = z + 0;
		float p = y + g15;
		float q = y + g15;
		float r = y + g15;
		float s = y + g15;
		if (i6 == 1 || i6 == 2 || i6 == 3 || i6 == 7) {
			h = k19 = x + 1;
			i17 = j18 = x + 0;
			l20 = m = z + 1;
			n = o = z + 0;
		} else if (i6 == 8) {
			h = i17 = x + 0;
			j18 = k19 = x + 1;
			l20 = o = z + 1;
			m = n = z + 0;
		} else if (i6 == 9) {
			h = k19 = x + 0;
			i17 = j18 = x + 1;
			l20 = m = z + 0;
			n = o = z + 1;
		}

		if (i6 == 2 || i6 == 4) {
			p++;
			s++;
		} else if (i6 == 3 || i6 == 5) {
			q++;
			r++;
		}

		tessellator.vertex(h, p, l20, e, f13);
		tessellator.vertex(i17, q, m, e, g14);
		tessellator.vertex(j18, r, n, d, g14);
		tessellator.vertex(k19, s, o, d, f13);
		tessellator.vertex(k19, s, o, d, f13);
		tessellator.vertex(j18, r, n, d, g14);
		tessellator.vertex(i17, q, m, e, g14);
		tessellator.vertex(h, p, l20, e, f13);
		return true;
	}

	public boolean renderLadder(Block block, int x, int y, int z) {
		Tessellator tessellator = Tessellator.INSTANCE;
		int i = block.getTexture(0);
		if (this.textureOverride >= 0) {
			i = this.textureOverride;
		}

		float f7 = block.getLuminance(this.blockView, x, y, z);
		tessellator.color(f7, f7, f7);
		int j = (i & 15) << 4;
		int k = i & 240;
		double d = j / 256.0F;
		double e = (j + 15.99F) / 256.0F;
		double f12 = k / 256.0F;
		double g13 = (k + 15.99F) / 256.0F;
		int l = this.blockView.getBlockMeta(x, y, z);
		float g15 = 0.0F;
		float h = 0.05F;
		if (l == 5) {
			tessellator.vertex(x + h, y + 1 + g15, z + 1 + g15, d, f12);
			tessellator.vertex(x + h, y + 0 - g15, z + 1 + g15, d, g13);
			tessellator.vertex(x + h, y + 0 - g15, z + 0 - g15, e, g13);
			tessellator.vertex(x + h, y + 1 + g15, z + 0 - g15, e, f12);
		}

		if (l == 4) {
			tessellator.vertex(x + 1 - h, y + 0 - g15, z + 1 + g15, e, g13);
			tessellator.vertex(x + 1 - h, y + 1 + g15, z + 1 + g15, e, f12);
			tessellator.vertex(x + 1 - h, y + 1 + g15, z + 0 - g15, d, f12);
			tessellator.vertex(x + 1 - h, y + 0 - g15, z + 0 - g15, d, g13);
		}

		if (l == 3) {
			tessellator.vertex(x + 1 + g15, y + 0 - g15, z + h, e, g13);
			tessellator.vertex(x + 1 + g15, y + 1 + g15, z + h, e, f12);
			tessellator.vertex(x + 0 - g15, y + 1 + g15, z + h, d, f12);
			tessellator.vertex(x + 0 - g15, y + 0 - g15, z + h, d, g13);
		}

		if (l == 2) {
			tessellator.vertex(x + 1 + g15, y + 1 + g15, z + 1 - h, d, f12);
			tessellator.vertex(x + 1 + g15, y + 0 - g15, z + 1 - h, d, g13);
			tessellator.vertex(x + 0 - g15, y + 0 - g15, z + 1 - h, e, g13);
			tessellator.vertex(x + 0 - g15, y + 1 + g15, z + 1 - h, e, f12);
		}

		return true;
	}

	public boolean renderCross(Block block, int x, int y, int z) {
		Tessellator tessellator = Tessellator.INSTANCE;
		float f6 = block.getLuminance(this.blockView, x, y, z);
		int i7 = block.getColorMultiplier(this.blockView, x, y, z);
		float g = (i7 >> 16 & 0xFF) / 255.0F;
		float h = (i7 >> 8 & 0xFF) / 255.0F;
		float i10 = (i7 & 0xFF) / 255.0F;
		if (GameRenderer.anaglyph3d) {
			float j = (g * 30.0F + h * 59.0F + i10 * 11.0F) / 100.0F;
			float k = (g * 30.0F + h * 70.0F) / 100.0F;
			float l14 = (g * 30.0F + i10 * 70.0F) / 100.0F;
			g = j;
			h = k;
			i10 = l14;
		}

		tessellator.color(f6 * g, f6 * h, f6 * i10);
		double d = x;
		double e = y;
		double f16 = z;
		if (block == Block.GRASS) {
			long l17 = x * 3129871 ^ z * 116129781L ^ y;
			l17 = l17 * l17 * 42317861L + l17 * 11L;
			d += ((float)(l17 >> 16 & 15L) / 15.0F - 0.5) * 0.5;
			e += ((float)(l17 >> 20 & 15L) / 15.0F - 1.0) * 0.2;
			f16 += ((float)(l17 >> 24 & 15L) / 15.0F - 0.5) * 0.5;
		}

		this.renderCross(block, this.blockView.getBlockMeta(x, y, z), d, e, f16);
		return true;
	}

	public boolean renderCrop(Block block, int x, int y, int z) {
		Tessellator tessellator = Tessellator.INSTANCE;
		float f = block.getLuminance(this.blockView, x, y, z);
		tessellator.color(f, f, f);
		this.renderCrop(block, this.blockView.getBlockMeta(x, y, z), x, y - 0.0625F, z);
		return true;
	}

	public void renderTiltedTorch(Block block, double x, double y, double z, double xTilt, double zTilt) {
		Tessellator tessellator = Tessellator.INSTANCE;
		int i8 = block.getTexture(0);
		if (this.textureOverride >= 0) {
			i8 = this.textureOverride;
		}

		int j9 = (i8 & 15) << 4;
		int k10 = i8 & 240;
		float f11 = j9 / 256.0F;
		float g12 = (j9 + 15.99F) / 256.0F;
		float h13 = k10 / 256.0F;
		float i14 = (k10 + 15.99F) / 256.0F;
		double d = f11 + 0.02734375;
		double e = h13 + 0.0234375;
		double f17 = f11 + 0.03515625;
		double g18 = h13 + 0.03125;
		x += 0.5;
		z += 0.5;
		double h19 = x - 0.5;
		double i20 = x + 0.5;
		double j21 = z - 0.5;
		double k22 = z + 0.5;
		double l = 0.0625;
		double m = 0.625;
		tessellator.vertex(x + xTilt * (1.0 - m) - l, y + m, z + zTilt * (1.0 - m) - l, d, e);
		tessellator.vertex(x + xTilt * (1.0 - m) - l, y + m, z + zTilt * (1.0 - m) + l, d, g18);
		tessellator.vertex(x + xTilt * (1.0 - m) + l, y + m, z + zTilt * (1.0 - m) + l, f17, g18);
		tessellator.vertex(x + xTilt * (1.0 - m) + l, y + m, z + zTilt * (1.0 - m) - l, f17, e);
		tessellator.vertex(x - l, y + 1.0, j21, f11, h13);
		tessellator.vertex(x - l + xTilt, y + 0.0, j21 + zTilt, f11, i14);
		tessellator.vertex(x - l + xTilt, y + 0.0, k22 + zTilt, g12, i14);
		tessellator.vertex(x - l, y + 1.0, k22, g12, h13);
		tessellator.vertex(x + l, y + 1.0, k22, f11, h13);
		tessellator.vertex(x + xTilt + l, y + 0.0, k22 + zTilt, f11, i14);
		tessellator.vertex(x + xTilt + l, y + 0.0, j21 + zTilt, g12, i14);
		tessellator.vertex(x + l, y + 1.0, j21, g12, h13);
		tessellator.vertex(h19, y + 1.0, z + l, f11, h13);
		tessellator.vertex(h19 + xTilt, y + 0.0, z + l + zTilt, f11, i14);
		tessellator.vertex(i20 + xTilt, y + 0.0, z + l + zTilt, g12, i14);
		tessellator.vertex(i20, y + 1.0, z + l, g12, h13);
		tessellator.vertex(i20, y + 1.0, z - l, f11, h13);
		tessellator.vertex(i20 + xTilt, y + 0.0, z - l + zTilt, f11, i14);
		tessellator.vertex(h19 + xTilt, y + 0.0, z - l + zTilt, g12, i14);
		tessellator.vertex(h19, y + 1.0, z - l, g12, h13);
	}

	public void renderCross(Block block, int metadata, double x, double y, double z) {
		Tessellator tessellator = Tessellator.INSTANCE;
		int i7 = block.getTexture(0, metadata);
		if (this.textureOverride >= 0) {
			i7 = this.textureOverride;
		}

		int j8 = (i7 & 15) << 4;
		int k9 = i7 & 240;
		double d = j8 / 256.0F;
		double e = (j8 + 15.99F) / 256.0F;
		double f = k9 / 256.0F;
		double g = (k9 + 15.99F) / 256.0F;
		double h = x + 0.5 - 0.45F;
		double i15 = x + 0.5 + 0.45F;
		double j16 = z + 0.5 - 0.45F;
		double k17 = z + 0.5 + 0.45F;
		tessellator.vertex(h, y + 1.0, j16, d, f);
		tessellator.vertex(h, y + 0.0, j16, d, g);
		tessellator.vertex(i15, y + 0.0, k17, e, g);
		tessellator.vertex(i15, y + 1.0, k17, e, f);
		tessellator.vertex(i15, y + 1.0, k17, d, f);
		tessellator.vertex(i15, y + 0.0, k17, d, g);
		tessellator.vertex(h, y + 0.0, j16, e, g);
		tessellator.vertex(h, y + 1.0, j16, e, f);
		tessellator.vertex(h, y + 1.0, k17, d, f);
		tessellator.vertex(h, y + 0.0, k17, d, g);
		tessellator.vertex(i15, y + 0.0, j16, e, g);
		tessellator.vertex(i15, y + 1.0, j16, e, f);
		tessellator.vertex(i15, y + 1.0, j16, d, f);
		tessellator.vertex(i15, y + 0.0, j16, d, g);
		tessellator.vertex(h, y + 0.0, k17, e, g);
		tessellator.vertex(h, y + 1.0, k17, e, f);
	}

	public void renderCrop(Block block, int metadata, double x, double y, double z) {
		Tessellator tessellator = Tessellator.INSTANCE;
		int i7 = block.getTexture(0, metadata);
		if (this.textureOverride >= 0) {
			i7 = this.textureOverride;
		}

		int j8 = (i7 & 15) << 4;
		int k9 = i7 & 240;
		double d = j8 / 256.0F;
		double e = (j8 + 15.99F) / 256.0F;
		double f = k9 / 256.0F;
		double g = (k9 + 15.99F) / 256.0F;
		double h = x + 0.5 - 0.25;
		double i15 = x + 0.5 + 0.25;
		double j16 = z + 0.5 - 0.5;
		double k17 = z + 0.5 + 0.5;
		tessellator.vertex(h, y + 1.0, j16, d, f);
		tessellator.vertex(h, y + 0.0, j16, d, g);
		tessellator.vertex(h, y + 0.0, k17, e, g);
		tessellator.vertex(h, y + 1.0, k17, e, f);
		tessellator.vertex(h, y + 1.0, k17, d, f);
		tessellator.vertex(h, y + 0.0, k17, d, g);
		tessellator.vertex(h, y + 0.0, j16, e, g);
		tessellator.vertex(h, y + 1.0, j16, e, f);
		tessellator.vertex(i15, y + 1.0, k17, d, f);
		tessellator.vertex(i15, y + 0.0, k17, d, g);
		tessellator.vertex(i15, y + 0.0, j16, e, g);
		tessellator.vertex(i15, y + 1.0, j16, e, f);
		tessellator.vertex(i15, y + 1.0, j16, d, f);
		tessellator.vertex(i15, y + 0.0, j16, d, g);
		tessellator.vertex(i15, y + 0.0, k17, e, g);
		tessellator.vertex(i15, y + 1.0, k17, e, f);
		h = x + 0.5 - 0.5;
		i15 = x + 0.5 + 0.5;
		j16 = z + 0.5 - 0.25;
		k17 = z + 0.5 + 0.25;
		tessellator.vertex(h, y + 1.0, j16, d, f);
		tessellator.vertex(h, y + 0.0, j16, d, g);
		tessellator.vertex(i15, y + 0.0, j16, e, g);
		tessellator.vertex(i15, y + 1.0, j16, e, f);
		tessellator.vertex(i15, y + 1.0, j16, d, f);
		tessellator.vertex(i15, y + 0.0, j16, d, g);
		tessellator.vertex(h, y + 0.0, j16, e, g);
		tessellator.vertex(h, y + 1.0, j16, e, f);
		tessellator.vertex(i15, y + 1.0, k17, d, f);
		tessellator.vertex(i15, y + 0.0, k17, d, g);
		tessellator.vertex(h, y + 0.0, k17, e, g);
		tessellator.vertex(h, y + 1.0, k17, e, f);
		tessellator.vertex(h, y + 1.0, k17, d, f);
		tessellator.vertex(h, y + 0.0, k17, d, g);
		tessellator.vertex(i15, y + 0.0, k17, e, g);
		tessellator.vertex(i15, y + 1.0, k17, e, f);
	}

	public boolean renderFluid(Block block, int x, int y, int z) {
		Tessellator tessellator = Tessellator.INSTANCE;
		int i6 = block.getColorMultiplier(this.blockView, x, y, z);
		float f7 = (i6 >> 16 & 0xFF) / 255.0F;
		float g8 = (i6 >> 8 & 0xFF) / 255.0F;
		float h9 = (i6 & 0xFF) / 255.0F;
		int j10 = block.isSideVisible(this.blockView, x, y + 1, z, 1);
		int k11 = block.isSideVisible(this.blockView, x, y - 1, z, 0);
		boolean[] bls = new boolean[]{
			block.isSideVisible(this.blockView, x, y, z - 1, 2),
			block.isSideVisible(this.blockView, x, y, z + 1, 3),
			block.isSideVisible(this.blockView, x - 1, y, z, 4),
			block.isSideVisible(this.blockView, x + 1, y, z, 5)
		};
		if (j10 == 0 && k11 == 0 && !bls[0] && !bls[1] && !bls[2] && !bls[3]) {
			return false;
		}

		int l13 = 0;
		float i14 = 0.5F;
		float j15 = 1.0F;
		float k16 = 0.8F;
		float l17 = 0.6F;
		double d18 = 0.0;
		double e19 = 1.0;
		Material material = block.material;
		int m21 = this.blockView.getBlockMeta(x, y, z);
		float m22 = this.getFluidHeight(x, y, z, material);
		float n23 = this.getFluidHeight(x, y, z + 1, material);
		float o24 = this.getFluidHeight(x + 1, y, z + 1, material);
		float p25 = this.getFluidHeight(x + 1, y, z, material);
		if (this.skipFaceCulling || j10 != 0) {
			l13 = 1;
			int n26 = block.getTexture(1, m21);
			float r29 = (float)LiquidBlock.getFlowingAngle(this.blockView, x, y, z, material);
			if (r29 > -999.0F) {
				n26 = block.getTexture(2, m21);
			}

			int q31 = (n26 & 15) << 4;
			int s33 = n26 & 240;
			double f35 = (q31 + 8.0) / 256.0;
			double g38 = (s33 + 8.0) / 256.0;
			if (r29 < -999.0F) {
				r29 = 0.0F;
			} else {
				f35 = (q31 + 16) / 256.0F;
				g38 = (s33 + 16) / 256.0F;
			}

			float w44 = MathHelper.sin(r29) * 8.0F / 256.0F;
			float b = MathHelper.cos(r29) * 8.0F / 256.0F;
			float fg = block.getLuminance(this.blockView, x, y, z);
			tessellator.color(j15 * fg * f7, j15 * fg * g8, j15 * fg * h9);
			tessellator.vertex(x + 0, y + m22, z + 0, f35 - b - w44, g38 - b + w44);
			tessellator.vertex(x + 0, y + n23, z + 1, f35 - b + w44, g38 + b + w44);
			tessellator.vertex(x + 1, y + o24, z + 1, f35 + b + w44, g38 + b - w44);
			tessellator.vertex(x + 1, y + p25, z + 0, f35 + b - w44, g38 - b - w44);
		}

		if (this.skipFaceCulling || k11 != 0) {
			float q27 = block.getLuminance(this.blockView, x, y - 1, z);
			tessellator.color(i14 * q27, i14 * q27, i14 * q27);
			this.renderBottomFace(block, x, y, z, block.getTexture(0));
			l13 = 1;
		}

		for (int o28 = 0; o28 < 4; o28++) {
			int p30 = x;
			int r32 = y;
			int t34 = z;
			if (o28 == 0) {
				t34--;
			}

			if (o28 == 1) {
				t34++;
			}

			if (o28 == 2) {
				p30--;
			}

			if (o28 == 3) {
				p30++;
			}

			int u36 = block.getTexture(o28 + 2, m21);
			int v37 = (u36 & 15) << 4;
			int w39 = u36 & 240;
			if (this.skipFaceCulling || bls[o28]) {
				float s40;
				float fl;
				float fs;
				float x45;
				float c;
				float fh;
				if (o28 == 0) {
					s40 = m22;
					x45 = p25;
					c = x;
					fl = x + 1;
					fh = z;
					fs = z;
				} else if (o28 == 1) {
					s40 = o24;
					x45 = n23;
					c = x + 1;
					fl = x;
					fh = z + 1;
					fs = z + 1;
				} else if (o28 == 2) {
					s40 = n23;
					x45 = m22;
					c = x;
					fl = x;
					fh = z + 1;
					fs = z;
				} else {
					s40 = p25;
					x45 = o24;
					c = x + 1;
					fl = x + 1;
					fh = z;
					fs = z + 1;
				}

				l13 = 1;
				double h67 = (v37 + 0) / 256.0F;
				double i68 = (v37 + 16 - 0.01) / 256.0;
				double j69 = (w39 + (1.0F - s40) * 16.0F) / 256.0F;
				double k70 = (w39 + (1.0F - x45) * 16.0F) / 256.0F;
				double l71 = (w39 + 16 - 0.01) / 256.0;
				float ft = block.getLuminance(this.blockView, p30, r32, t34);
				if (o28 < 2) {
					ft *= k16;
				} else {
					ft *= l17;
				}

				tessellator.color(j15 * ft * f7, j15 * ft * g8, j15 * ft * h9);
				tessellator.vertex(c, y + s40, fh, h67, j69);
				tessellator.vertex(fl, y + x45, fs, i68, k70);
				tessellator.vertex(fl, y + 0, fs, i68, l71);
				tessellator.vertex(c, y + 0, fh, h67, l71);
			}
		}

		block.minY = d18;
		block.maxY = e19;
		return (boolean)l13;
	}

	private float getFluidHeight(int x, int y, int z, Material material) {
		int i = 0;
		float f = 0.0F;

		for (int j = 0; j < 4; j++) {
			int k = x - (j & 1);
			int l = y;
			int m = z - (j >> 1 & 1);
			if (this.blockView.getMaterial(k, l + 1, m) == material) {
				return 1.0F;
			}

			Material material11 = this.blockView.getMaterial(k, l, m);
			if (material11 == material) {
				int n = this.blockView.getBlockMeta(k, l, m);
				if (n >= 8 || n == 0) {
					f += LiquidBlock.getFluidHeightFromMeta(n) * 10.0F;
					i += 10;
				}

				f += LiquidBlock.getFluidHeightFromMeta(n);
				i++;
			} else if (!material11.isSolid()) {
				f++;
				i++;
			}
		}

		return 1.0F - f / i;
	}

	public void renderFallingBlockEntity(Block block, World world, int x, int y, int z) {
		float f = 0.5F;
		float g = 1.0F;
		float h = 0.8F;
		float i = 0.6F;
		Tessellator tessellator = Tessellator.INSTANCE;
		tessellator.startQuads();
		float j = block.getLuminance(world, x, y, z);
		float k = block.getLuminance(world, x, y - 1, z);
		if (k < j) {
			k = j;
		}

		tessellator.color(f * k, f * k, f * k);
		this.renderBottomFace(block, -0.5, -0.5, -0.5, block.getTexture(0));
		k = block.getLuminance(world, x, y + 1, z);
		if (k < j) {
			k = j;
		}

		tessellator.color(g * k, g * k, g * k);
		this.renderTopFace(block, -0.5, -0.5, -0.5, block.getTexture(1));
		k = block.getLuminance(world, x, y, z - 1);
		if (k < j) {
			k = j;
		}

		tessellator.color(h * k, h * k, h * k);
		this.renderEastFace(block, -0.5, -0.5, -0.5, block.getTexture(2));
		k = block.getLuminance(world, x, y, z + 1);
		if (k < j) {
			k = j;
		}

		tessellator.color(h * k, h * k, h * k);
		this.renderWestFace(block, -0.5, -0.5, -0.5, block.getTexture(3));
		k = block.getLuminance(world, x - 1, y, z);
		if (k < j) {
			k = j;
		}

		tessellator.color(i * k, i * k, i * k);
		this.renderNorthFace(block, -0.5, -0.5, -0.5, block.getTexture(4));
		k = block.getLuminance(world, x + 1, y, z);
		if (k < j) {
			k = j;
		}

		tessellator.color(i * k, i * k, i * k);
		this.renderSouthFace(block, -0.5, -0.5, -0.5, block.getTexture(5));
		tessellator.draw();
	}

	public boolean renderBlock(Block block, int x, int y, int z) {
		int i5 = block.getColorMultiplier(this.blockView, x, y, z);
		float f = (i5 >> 16 & 0xFF) / 255.0F;
		float g = (i5 >> 8 & 0xFF) / 255.0F;
		float h = (i5 & 0xFF) / 255.0F;
		if (GameRenderer.anaglyph3d) {
			float i9 = (f * 30.0F + g * 59.0F + h * 11.0F) / 100.0F;
			float j = (f * 30.0F + g * 70.0F) / 100.0F;
			float k = (f * 30.0F + h * 70.0F) / 100.0F;
			f = i9;
			g = j;
			h = k;
		}

		return Minecraft.isAmbientOcclusionEnabled() ? this.renderSmooth(block, x, y, z, f, g, h) : this.renderFlat(block, x, y, z, f, g, h);
	}

	public boolean renderSmooth(Block block, int x, int y, int z, float red, float green, float blue) {
		this.useAo = true;
		int i8 = 0;
		float f = this.selfBrightness;
		float g = this.selfBrightness;
		float h = this.selfBrightness;
		float i12 = this.selfBrightness;
		int j = 1;
		int k = 1;
		int l = 1;
		int m = 1;
		int n = 1;
		int o = 1;
		this.selfBrightness = block.getLuminance(this.blockView, x, y, z);
		this.northBrightness = block.getLuminance(this.blockView, x - 1, y, z);
		this.bottomBrightness = block.getLuminance(this.blockView, x, y - 1, z);
		this.eastBrightness = block.getLuminance(this.blockView, x, y, z - 1);
		this.southBrightness = block.getLuminance(this.blockView, x + 1, y, z);
		this.topBrightness = block.getLuminance(this.blockView, x, y + 1, z);
		this.westBrightness = block.getLuminance(this.blockView, x, y, z + 1);
		this.topEastEdgeTranslucent = Block.BLOCKS_ALLOW_VISION[this.blockView.getBlockId(x + 1, y + 1, z)];
		this.bottomEastEdgeTranslucent = Block.BLOCKS_ALLOW_VISION[this.blockView.getBlockId(x + 1, y - 1, z)];
		this.southEastEdgeTranslucent = Block.BLOCKS_ALLOW_VISION[this.blockView.getBlockId(x + 1, y, z + 1)];
		this.northEastEdgeTranslucent = Block.BLOCKS_ALLOW_VISION[this.blockView.getBlockId(x + 1, y, z - 1)];
		this.topWestEdgeTranslucent = Block.BLOCKS_ALLOW_VISION[this.blockView.getBlockId(x - 1, y + 1, z)];
		this.bottomWestEdgeTranslucent = Block.BLOCKS_ALLOW_VISION[this.blockView.getBlockId(x - 1, y - 1, z)];
		this.northWestEdgeTranslucent = Block.BLOCKS_ALLOW_VISION[this.blockView.getBlockId(x - 1, y, z - 1)];
		this.southWestEdgeTranslucent = Block.BLOCKS_ALLOW_VISION[this.blockView.getBlockId(x - 1, y, z + 1)];
		this.topSouthEdgeTranslucent = Block.BLOCKS_ALLOW_VISION[this.blockView.getBlockId(x, y + 1, z + 1)];
		this.topNorthEdgeTranslucent = Block.BLOCKS_ALLOW_VISION[this.blockView.getBlockId(x, y + 1, z - 1)];
		this.bottomSouthEdgeTranslucent = Block.BLOCKS_ALLOW_VISION[this.blockView.getBlockId(x, y - 1, z + 1)];
		this.bottomNorthEdgeTranslucent = Block.BLOCKS_ALLOW_VISION[this.blockView.getBlockId(x, y - 1, z - 1)];
		if (block.textureId == 3) {
			o = 0;
			n = 0;
			m = 0;
			l = 0;
			j = 0;
		}

		if (this.textureOverride >= 0) {
			o = 0;
			n = 0;
			m = 0;
			l = 0;
			j = 0;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y - 1, z, 0)) {
			if (this.useSurroundingBrightness <= 0) {
				i12 = this.bottomBrightness;
				h = this.bottomBrightness;
				g = this.bottomBrightness;
				f = this.bottomBrightness;
			} else {
				y--;
				this.northBottomBrightness = block.getLuminance(this.blockView, x - 1, y, z);
				this.eastBottomBrightness = block.getLuminance(this.blockView, x, y, z - 1);
				this.westBottomBrightness = block.getLuminance(this.blockView, x, y, z + 1);
				this.southBottomBrightness = block.getLuminance(this.blockView, x + 1, y, z);
				if (!this.bottomNorthEdgeTranslucent && !this.bottomWestEdgeTranslucent) {
					this.northEastBottomBrightness = this.northBottomBrightness;
				} else {
					this.northEastBottomBrightness = block.getLuminance(this.blockView, x - 1, y, z - 1);
				}

				if (!this.bottomSouthEdgeTranslucent && !this.bottomWestEdgeTranslucent) {
					this.northWestBottomBrightness = this.northBottomBrightness;
				} else {
					this.northWestBottomBrightness = block.getLuminance(this.blockView, x - 1, y, z + 1);
				}

				if (!this.bottomNorthEdgeTranslucent && !this.bottomEastEdgeTranslucent) {
					this.southEastBottomBrightness = this.southBottomBrightness;
				} else {
					this.southEastBottomBrightness = block.getLuminance(this.blockView, x + 1, y, z - 1);
				}

				if (!this.bottomSouthEdgeTranslucent && !this.bottomEastEdgeTranslucent) {
					this.southWestBottomBrightness = this.southBottomBrightness;
				} else {
					this.southWestBottomBrightness = block.getLuminance(this.blockView, x + 1, y, z + 1);
				}

				y++;
				f = (this.northWestBottomBrightness + this.northBottomBrightness + this.westBottomBrightness + this.bottomBrightness) / 4.0F;
				i12 = (this.westBottomBrightness + this.bottomBrightness + this.southWestBottomBrightness + this.southBottomBrightness) / 4.0F;
				h = (this.bottomBrightness + this.eastBottomBrightness + this.southBottomBrightness + this.southEastBottomBrightness) / 4.0F;
				g = (this.northBottomBrightness + this.northEastBottomBrightness + this.bottomBrightness + this.eastBottomBrightness) / 4.0F;
			}

			this.firstVertexRed = this.secondVertexRed = this.thirdVertexRed = this.fourthVertexRed = (j != 0 ? red : 1.0F) * 0.5F;
			this.firstVertexGreen = this.secondVertexGreen = this.thirdVertexGreen = this.fourthVertexGreen = (j != 0 ? green : 1.0F) * 0.5F;
			this.firstVertexBlue = this.secondVertexBlue = this.thirdVertexBlue = this.fourthVertexBlue = (j != 0 ? blue : 1.0F) * 0.5F;
			this.firstVertexRed *= f;
			this.firstVertexGreen *= f;
			this.firstVertexBlue *= f;
			this.secondVertexRed *= g;
			this.secondVertexGreen *= g;
			this.secondVertexBlue *= g;
			this.thirdVertexRed *= h;
			this.thirdVertexGreen *= h;
			this.thirdVertexBlue *= h;
			this.fourthVertexRed *= i12;
			this.fourthVertexGreen *= i12;
			this.fourthVertexBlue *= i12;
			this.renderBottomFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 0));
			i8 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y + 1, z, 1)) {
			if (this.useSurroundingBrightness <= 0) {
				i12 = this.topBrightness;
				h = this.topBrightness;
				g = this.topBrightness;
				f = this.topBrightness;
			} else {
				y++;
				this.northTopBrightness = block.getLuminance(this.blockView, x - 1, y, z);
				this.southTopBrightness = block.getLuminance(this.blockView, x + 1, y, z);
				this.eastTopBrightness = block.getLuminance(this.blockView, x, y, z - 1);
				this.westTopBrightness = block.getLuminance(this.blockView, x, y, z + 1);
				if (!this.topNorthEdgeTranslucent && !this.topWestEdgeTranslucent) {
					this.northEastTopBrightness = this.northTopBrightness;
				} else {
					this.northEastTopBrightness = block.getLuminance(this.blockView, x - 1, y, z - 1);
				}

				if (!this.topNorthEdgeTranslucent && !this.topEastEdgeTranslucent) {
					this.southEastTopBrightness = this.southTopBrightness;
				} else {
					this.southEastTopBrightness = block.getLuminance(this.blockView, x + 1, y, z - 1);
				}

				if (!this.topSouthEdgeTranslucent && !this.topWestEdgeTranslucent) {
					this.northWestTopBrightness = this.northTopBrightness;
				} else {
					this.northWestTopBrightness = block.getLuminance(this.blockView, x - 1, y, z + 1);
				}

				if (!this.topSouthEdgeTranslucent && !this.topEastEdgeTranslucent) {
					this.southWestTopBrightness = this.southTopBrightness;
				} else {
					this.southWestTopBrightness = block.getLuminance(this.blockView, x + 1, y, z + 1);
				}

				y--;
				i12 = (this.northWestTopBrightness + this.northTopBrightness + this.westTopBrightness + this.topBrightness) / 4.0F;
				f = (this.westTopBrightness + this.topBrightness + this.southWestTopBrightness + this.southTopBrightness) / 4.0F;
				g = (this.topBrightness + this.eastTopBrightness + this.southTopBrightness + this.southEastTopBrightness) / 4.0F;
				h = (this.northTopBrightness + this.northEastTopBrightness + this.topBrightness + this.eastTopBrightness) / 4.0F;
			}

			this.firstVertexRed = this.secondVertexRed = this.thirdVertexRed = this.fourthVertexRed = k != 0 ? red : 1.0F;
			this.firstVertexGreen = this.secondVertexGreen = this.thirdVertexGreen = this.fourthVertexGreen = k != 0 ? green : 1.0F;
			this.firstVertexBlue = this.secondVertexBlue = this.thirdVertexBlue = this.fourthVertexBlue = k != 0 ? blue : 1.0F;
			this.firstVertexRed *= f;
			this.firstVertexGreen *= f;
			this.firstVertexBlue *= f;
			this.secondVertexRed *= g;
			this.secondVertexGreen *= g;
			this.secondVertexBlue *= g;
			this.thirdVertexRed *= h;
			this.thirdVertexGreen *= h;
			this.thirdVertexBlue *= h;
			this.fourthVertexRed *= i12;
			this.fourthVertexGreen *= i12;
			this.fourthVertexBlue *= i12;
			this.renderTopFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 1));
			i8 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y, z - 1, 2)) {
			if (this.useSurroundingBrightness <= 0) {
				i12 = this.eastBrightness;
				h = this.eastBrightness;
				g = this.eastBrightness;
				f = this.eastBrightness;
			} else {
				z--;
				this.northEastBrightness = block.getLuminance(this.blockView, x - 1, y, z);
				this.eastBottomBrightness = block.getLuminance(this.blockView, x, y - 1, z);
				this.eastTopBrightness = block.getLuminance(this.blockView, x, y + 1, z);
				this.southEastBrightness = block.getLuminance(this.blockView, x + 1, y, z);
				if (!this.northWestEdgeTranslucent && !this.bottomNorthEdgeTranslucent) {
					this.northEastBottomBrightness = this.northEastBrightness;
				} else {
					this.northEastBottomBrightness = block.getLuminance(this.blockView, x - 1, y - 1, z);
				}

				if (!this.northWestEdgeTranslucent && !this.topNorthEdgeTranslucent) {
					this.northEastTopBrightness = this.northEastBrightness;
				} else {
					this.northEastTopBrightness = block.getLuminance(this.blockView, x - 1, y + 1, z);
				}

				if (!this.northEastEdgeTranslucent && !this.bottomNorthEdgeTranslucent) {
					this.southEastBottomBrightness = this.southEastBrightness;
				} else {
					this.southEastBottomBrightness = block.getLuminance(this.blockView, x + 1, y - 1, z);
				}

				if (!this.northEastEdgeTranslucent && !this.topNorthEdgeTranslucent) {
					this.southEastTopBrightness = this.southEastBrightness;
				} else {
					this.southEastTopBrightness = block.getLuminance(this.blockView, x + 1, y + 1, z);
				}

				z++;
				f = (this.northEastBrightness + this.northEastTopBrightness + this.eastBrightness + this.eastTopBrightness) / 4.0F;
				g = (this.eastBrightness + this.eastTopBrightness + this.southEastBrightness + this.southEastTopBrightness) / 4.0F;
				h = (this.eastBottomBrightness + this.eastBrightness + this.southEastBottomBrightness + this.southEastBrightness) / 4.0F;
				i12 = (this.northEastBottomBrightness + this.northEastBrightness + this.eastBottomBrightness + this.eastBrightness) / 4.0F;
			}

			this.firstVertexRed = this.secondVertexRed = this.thirdVertexRed = this.fourthVertexRed = (l != 0 ? red : 1.0F) * 0.8F;
			this.firstVertexGreen = this.secondVertexGreen = this.thirdVertexGreen = this.fourthVertexGreen = (l != 0 ? green : 1.0F) * 0.8F;
			this.firstVertexBlue = this.secondVertexBlue = this.thirdVertexBlue = this.fourthVertexBlue = (l != 0 ? blue : 1.0F) * 0.8F;
			this.firstVertexRed *= f;
			this.firstVertexGreen *= f;
			this.firstVertexBlue *= f;
			this.secondVertexRed *= g;
			this.secondVertexGreen *= g;
			this.secondVertexBlue *= g;
			this.thirdVertexRed *= h;
			this.thirdVertexGreen *= h;
			this.thirdVertexBlue *= h;
			this.fourthVertexRed *= i12;
			this.fourthVertexGreen *= i12;
			this.fourthVertexBlue *= i12;
			int p = block.getTextureId(this.blockView, x, y, z, 2);
			this.renderEastFace(block, x, y, z, p);
			if (fancyGraphics && p == 3 && this.textureOverride < 0) {
				this.firstVertexRed *= red;
				this.secondVertexRed *= red;
				this.thirdVertexRed *= red;
				this.fourthVertexRed *= red;
				this.firstVertexGreen *= green;
				this.secondVertexGreen *= green;
				this.thirdVertexGreen *= green;
				this.fourthVertexGreen *= green;
				this.firstVertexBlue *= blue;
				this.secondVertexBlue *= blue;
				this.thirdVertexBlue *= blue;
				this.fourthVertexBlue *= blue;
				this.renderEastFace(block, x, y, z, 38);
			}

			i8 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y, z + 1, 3)) {
			if (this.useSurroundingBrightness <= 0) {
				i12 = this.westBrightness;
				h = this.westBrightness;
				g = this.westBrightness;
				f = this.westBrightness;
			} else {
				z++;
				this.northWestBrightness = block.getLuminance(this.blockView, x - 1, y, z);
				this.southWestBrightness = block.getLuminance(this.blockView, x + 1, y, z);
				this.westBottomBrightness = block.getLuminance(this.blockView, x, y - 1, z);
				this.westTopBrightness = block.getLuminance(this.blockView, x, y + 1, z);
				if (!this.southWestEdgeTranslucent && !this.bottomSouthEdgeTranslucent) {
					this.northWestBottomBrightness = this.northWestBrightness;
				} else {
					this.northWestBottomBrightness = block.getLuminance(this.blockView, x - 1, y - 1, z);
				}

				if (!this.southWestEdgeTranslucent && !this.topSouthEdgeTranslucent) {
					this.northWestTopBrightness = this.northWestBrightness;
				} else {
					this.northWestTopBrightness = block.getLuminance(this.blockView, x - 1, y + 1, z);
				}

				if (!this.southEastEdgeTranslucent && !this.bottomSouthEdgeTranslucent) {
					this.southWestBottomBrightness = this.southWestBrightness;
				} else {
					this.southWestBottomBrightness = block.getLuminance(this.blockView, x + 1, y - 1, z);
				}

				if (!this.southEastEdgeTranslucent && !this.topSouthEdgeTranslucent) {
					this.southWestTopBrightness = this.southWestBrightness;
				} else {
					this.southWestTopBrightness = block.getLuminance(this.blockView, x + 1, y + 1, z);
				}

				z--;
				f = (this.northWestBrightness + this.northWestTopBrightness + this.westBrightness + this.westTopBrightness) / 4.0F;
				i12 = (this.westBrightness + this.westTopBrightness + this.southWestBrightness + this.southWestTopBrightness) / 4.0F;
				h = (this.westBottomBrightness + this.westBrightness + this.southWestBottomBrightness + this.southWestBrightness) / 4.0F;
				g = (this.northWestBottomBrightness + this.northWestBrightness + this.westBottomBrightness + this.westBrightness) / 4.0F;
			}

			this.firstVertexRed = this.secondVertexRed = this.thirdVertexRed = this.fourthVertexRed = (m != 0 ? red : 1.0F) * 0.8F;
			this.firstVertexGreen = this.secondVertexGreen = this.thirdVertexGreen = this.fourthVertexGreen = (m != 0 ? green : 1.0F) * 0.8F;
			this.firstVertexBlue = this.secondVertexBlue = this.thirdVertexBlue = this.fourthVertexBlue = (m != 0 ? blue : 1.0F) * 0.8F;
			this.firstVertexRed *= f;
			this.firstVertexGreen *= f;
			this.firstVertexBlue *= f;
			this.secondVertexRed *= g;
			this.secondVertexGreen *= g;
			this.secondVertexBlue *= g;
			this.thirdVertexRed *= h;
			this.thirdVertexGreen *= h;
			this.thirdVertexBlue *= h;
			this.fourthVertexRed *= i12;
			this.fourthVertexGreen *= i12;
			this.fourthVertexBlue *= i12;
			int q = block.getTextureId(this.blockView, x, y, z, 3);
			this.renderWestFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 3));
			if (fancyGraphics && q == 3 && this.textureOverride < 0) {
				this.firstVertexRed *= red;
				this.secondVertexRed *= red;
				this.thirdVertexRed *= red;
				this.fourthVertexRed *= red;
				this.firstVertexGreen *= green;
				this.secondVertexGreen *= green;
				this.thirdVertexGreen *= green;
				this.fourthVertexGreen *= green;
				this.firstVertexBlue *= blue;
				this.secondVertexBlue *= blue;
				this.thirdVertexBlue *= blue;
				this.fourthVertexBlue *= blue;
				this.renderWestFace(block, x, y, z, 38);
			}

			i8 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x - 1, y, z, 4)) {
			if (this.useSurroundingBrightness <= 0) {
				i12 = this.northBrightness;
				h = this.northBrightness;
				g = this.northBrightness;
				f = this.northBrightness;
			} else {
				this.northBottomBrightness = block.getLuminance(this.blockView, --x, y - 1, z);
				this.northEastBrightness = block.getLuminance(this.blockView, x, y, z - 1);
				this.northWestBrightness = block.getLuminance(this.blockView, x, y, z + 1);
				this.northTopBrightness = block.getLuminance(this.blockView, x, y + 1, z);
				if (!this.northWestEdgeTranslucent && !this.bottomWestEdgeTranslucent) {
					this.northEastBottomBrightness = this.northEastBrightness;
				} else {
					this.northEastBottomBrightness = block.getLuminance(this.blockView, x, y - 1, z - 1);
				}

				if (!this.southWestEdgeTranslucent && !this.bottomWestEdgeTranslucent) {
					this.northWestBottomBrightness = this.northWestBrightness;
				} else {
					this.northWestBottomBrightness = block.getLuminance(this.blockView, x, y - 1, z + 1);
				}

				if (!this.northWestEdgeTranslucent && !this.topWestEdgeTranslucent) {
					this.northEastTopBrightness = this.northEastBrightness;
				} else {
					this.northEastTopBrightness = block.getLuminance(this.blockView, x, y + 1, z - 1);
				}

				if (!this.southWestEdgeTranslucent && !this.topWestEdgeTranslucent) {
					this.northWestTopBrightness = this.northWestBrightness;
				} else {
					this.northWestTopBrightness = block.getLuminance(this.blockView, x, y + 1, z + 1);
				}

				x++;
				i12 = (this.northBottomBrightness + this.northWestBottomBrightness + this.northBrightness + this.northWestBrightness) / 4.0F;
				f = (this.northBrightness + this.northWestBrightness + this.northTopBrightness + this.northWestTopBrightness) / 4.0F;
				g = (this.northEastBrightness + this.northBrightness + this.northEastTopBrightness + this.northTopBrightness) / 4.0F;
				h = (this.northEastBottomBrightness + this.northBottomBrightness + this.northEastBrightness + this.northBrightness) / 4.0F;
			}

			this.firstVertexRed = this.secondVertexRed = this.thirdVertexRed = this.fourthVertexRed = (n != 0 ? red : 1.0F) * 0.6F;
			this.firstVertexGreen = this.secondVertexGreen = this.thirdVertexGreen = this.fourthVertexGreen = (n != 0 ? green : 1.0F) * 0.6F;
			this.firstVertexBlue = this.secondVertexBlue = this.thirdVertexBlue = this.fourthVertexBlue = (n != 0 ? blue : 1.0F) * 0.6F;
			this.firstVertexRed *= f;
			this.firstVertexGreen *= f;
			this.firstVertexBlue *= f;
			this.secondVertexRed *= g;
			this.secondVertexGreen *= g;
			this.secondVertexBlue *= g;
			this.thirdVertexRed *= h;
			this.thirdVertexGreen *= h;
			this.thirdVertexBlue *= h;
			this.fourthVertexRed *= i12;
			this.fourthVertexGreen *= i12;
			this.fourthVertexBlue *= i12;
			int r = block.getTextureId(this.blockView, x, y, z, 4);
			this.renderNorthFace(block, x, y, z, r);
			if (fancyGraphics && r == 3 && this.textureOverride < 0) {
				this.firstVertexRed *= red;
				this.secondVertexRed *= red;
				this.thirdVertexRed *= red;
				this.fourthVertexRed *= red;
				this.firstVertexGreen *= green;
				this.secondVertexGreen *= green;
				this.thirdVertexGreen *= green;
				this.fourthVertexGreen *= green;
				this.firstVertexBlue *= blue;
				this.secondVertexBlue *= blue;
				this.thirdVertexBlue *= blue;
				this.fourthVertexBlue *= blue;
				this.renderNorthFace(block, x, y, z, 38);
			}

			i8 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x + 1, y, z, 5)) {
			if (this.useSurroundingBrightness <= 0) {
				i12 = this.southBrightness;
				h = this.southBrightness;
				g = this.southBrightness;
				f = this.southBrightness;
			} else {
				this.southBottomBrightness = block.getLuminance(this.blockView, ++x, y - 1, z);
				this.southEastBrightness = block.getLuminance(this.blockView, x, y, z - 1);
				this.southWestBrightness = block.getLuminance(this.blockView, x, y, z + 1);
				this.southTopBrightness = block.getLuminance(this.blockView, x, y + 1, z);
				if (!this.bottomEastEdgeTranslucent && !this.northEastEdgeTranslucent) {
					this.southEastBottomBrightness = this.southEastBrightness;
				} else {
					this.southEastBottomBrightness = block.getLuminance(this.blockView, x, y - 1, z - 1);
				}

				if (!this.bottomEastEdgeTranslucent && !this.southEastEdgeTranslucent) {
					this.southWestBottomBrightness = this.southWestBrightness;
				} else {
					this.southWestBottomBrightness = block.getLuminance(this.blockView, x, y - 1, z + 1);
				}

				if (!this.topEastEdgeTranslucent && !this.northEastEdgeTranslucent) {
					this.southEastTopBrightness = this.southEastBrightness;
				} else {
					this.southEastTopBrightness = block.getLuminance(this.blockView, x, y + 1, z - 1);
				}

				if (!this.topEastEdgeTranslucent && !this.southEastEdgeTranslucent) {
					this.southWestTopBrightness = this.southWestBrightness;
				} else {
					this.southWestTopBrightness = block.getLuminance(this.blockView, x, y + 1, z + 1);
				}

				x--;
				f = (this.southBottomBrightness + this.southWestBottomBrightness + this.southBrightness + this.southWestBrightness) / 4.0F;
				i12 = (this.southBrightness + this.southWestBrightness + this.southTopBrightness + this.southWestTopBrightness) / 4.0F;
				h = (this.southEastBrightness + this.southBrightness + this.southEastTopBrightness + this.southTopBrightness) / 4.0F;
				g = (this.southEastBottomBrightness + this.southBottomBrightness + this.southEastBrightness + this.southBrightness) / 4.0F;
			}

			this.firstVertexRed = this.secondVertexRed = this.thirdVertexRed = this.fourthVertexRed = (o != 0 ? red : 1.0F) * 0.6F;
			this.firstVertexGreen = this.secondVertexGreen = this.thirdVertexGreen = this.fourthVertexGreen = (o != 0 ? green : 1.0F) * 0.6F;
			this.firstVertexBlue = this.secondVertexBlue = this.thirdVertexBlue = this.fourthVertexBlue = (o != 0 ? blue : 1.0F) * 0.6F;
			this.firstVertexRed *= f;
			this.firstVertexGreen *= f;
			this.firstVertexBlue *= f;
			this.secondVertexRed *= g;
			this.secondVertexGreen *= g;
			this.secondVertexBlue *= g;
			this.thirdVertexRed *= h;
			this.thirdVertexGreen *= h;
			this.thirdVertexBlue *= h;
			this.fourthVertexRed *= i12;
			this.fourthVertexGreen *= i12;
			this.fourthVertexBlue *= i12;
			int s = block.getTextureId(this.blockView, x, y, z, 5);
			this.renderSouthFace(block, x, y, z, s);
			if (fancyGraphics && s == 3 && this.textureOverride < 0) {
				this.firstVertexRed *= red;
				this.secondVertexRed *= red;
				this.thirdVertexRed *= red;
				this.fourthVertexRed *= red;
				this.firstVertexGreen *= green;
				this.secondVertexGreen *= green;
				this.thirdVertexGreen *= green;
				this.fourthVertexGreen *= green;
				this.firstVertexBlue *= blue;
				this.secondVertexBlue *= blue;
				this.thirdVertexBlue *= blue;
				this.fourthVertexBlue *= blue;
				this.renderSouthFace(block, x, y, z, 38);
			}

			i8 = 1;
		}

		this.useAo = false;
		return (boolean)i8;
	}

	public boolean renderFlat(Block block, int x, int y, int z, float red, float green, float blue) {
		this.useAo = false;
		Tessellator tessellator = Tessellator.INSTANCE;
		int i9 = 0;
		float f = 0.5F;
		float g = 1.0F;
		float h = 0.8F;
		float i13 = 0.6F;
		float j14 = g * red;
		float k15 = g * green;
		float l16 = g * blue;
		float m17 = f;
		float n = h;
		float o = i13;
		float p = f;
		float q = h;
		float r = i13;
		float s = f;
		float t = h;
		float u = i13;
		if (block != Block.GRASS_BLOCK) {
			m17 *= red;
			n *= red;
			o *= red;
			p *= green;
			q *= green;
			r *= green;
			s *= blue;
			t *= blue;
			u *= blue;
		}

		float v = block.getLuminance(this.blockView, x, y, z);
		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y - 1, z, 0)) {
			float w = block.getLuminance(this.blockView, x, y - 1, z);
			tessellator.color(m17 * w, p * w, s * w);
			this.renderBottomFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 0));
			i9 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y + 1, z, 1)) {
			float x28 = block.getLuminance(this.blockView, x, y + 1, z);
			if (block.maxY != 1.0 && !block.material.isFluid()) {
				x28 = v;
			}

			tessellator.color(j14 * x28, k15 * x28, l16 * x28);
			this.renderTopFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 1));
			i9 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y, z - 1, 2)) {
			float y29 = block.getLuminance(this.blockView, x, y, z - 1);
			if (block.minZ > 0.0) {
				y29 = v;
			}

			tessellator.color(n * y29, q * y29, t * y29);
			int j33 = block.getTextureId(this.blockView, x, y, z, 2);
			this.renderEastFace(block, x, y, z, j33);
			if (fancyGraphics && j33 == 3 && this.textureOverride < 0) {
				tessellator.color(n * y29 * red, q * y29 * green, t * y29 * blue);
				this.renderEastFace(block, x, y, z, 38);
			}

			i9 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y, z + 1, 3)) {
			float z30 = block.getLuminance(this.blockView, x, y, z + 1);
			if (block.maxZ < 1.0) {
				z30 = v;
			}

			tessellator.color(n * z30, q * z30, t * z30);
			int k34 = block.getTextureId(this.blockView, x, y, z, 3);
			this.renderWestFace(block, x, y, z, k34);
			if (fancyGraphics && k34 == 3 && this.textureOverride < 0) {
				tessellator.color(n * z30 * red, q * z30 * green, t * z30 * blue);
				this.renderWestFace(block, x, y, z, 38);
			}

			i9 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x - 1, y, z, 4)) {
			float a = block.getLuminance(this.blockView, x - 1, y, z);
			if (block.minX > 0.0) {
				a = v;
			}

			tessellator.color(o * a, r * a, u * a);
			int l35 = block.getTextureId(this.blockView, x, y, z, 4);
			this.renderNorthFace(block, x, y, z, l35);
			if (fancyGraphics && l35 == 3 && this.textureOverride < 0) {
				tessellator.color(o * a * red, r * a * green, u * a * blue);
				this.renderNorthFace(block, x, y, z, 38);
			}

			i9 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x + 1, y, z, 5)) {
			float b = block.getLuminance(this.blockView, x + 1, y, z);
			if (block.maxX < 1.0) {
				b = v;
			}

			tessellator.color(o * b, r * b, u * b);
			int m36 = block.getTextureId(this.blockView, x, y, z, 5);
			this.renderSouthFace(block, x, y, z, m36);
			if (fancyGraphics && m36 == 3 && this.textureOverride < 0) {
				tessellator.color(o * b * red, r * b * green, u * b * blue);
				this.renderSouthFace(block, x, y, z, 38);
			}

			i9 = 1;
		}

		return (boolean)i9;
	}

	public boolean renderCactus(Block block, int x, int y, int z) {
		int i5 = block.getColorMultiplier(this.blockView, x, y, z);
		float f = (i5 >> 16 & 0xFF) / 255.0F;
		float g = (i5 >> 8 & 0xFF) / 255.0F;
		float h = (i5 & 0xFF) / 255.0F;
		if (GameRenderer.anaglyph3d) {
			float i9 = (f * 30.0F + g * 59.0F + h * 11.0F) / 100.0F;
			float j = (f * 30.0F + g * 70.0F) / 100.0F;
			float k = (f * 30.0F + h * 70.0F) / 100.0F;
			f = i9;
			g = j;
			h = k;
		}

		return this.renderCactus(block, x, y, z, f, g, h);
	}

	public boolean renderCactus(Block block, int x, int y, int z, float red, float green, float blue) {
		Tessellator tessellator = Tessellator.INSTANCE;
		int i9 = 0;
		float f = 0.5F;
		float g = 1.0F;
		float h = 0.8F;
		float i13 = 0.6F;
		float j = f * red;
		float k = g * red;
		float l = h * red;
		float m = i13 * red;
		float n = f * green;
		float o = g * green;
		float p = h * green;
		float q = i13 * green;
		float r = f * blue;
		float s = g * blue;
		float t = h * blue;
		float u = i13 * blue;
		float v = 0.0625F;
		float w = block.getLuminance(this.blockView, x, y, z);
		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y - 1, z, 0)) {
			float x28 = block.getLuminance(this.blockView, x, y - 1, z);
			tessellator.color(j * x28, n * x28, r * x28);
			this.renderBottomFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 0));
			i9 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y + 1, z, 1)) {
			float y29 = block.getLuminance(this.blockView, x, y + 1, z);
			if (block.maxY != 1.0 && !block.material.isFluid()) {
				y29 = w;
			}

			tessellator.color(k * y29, o * y29, s * y29);
			this.renderTopFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 1));
			i9 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y, z - 1, 2)) {
			float z30 = block.getLuminance(this.blockView, x, y, z - 1);
			if (block.minZ > 0.0) {
				z30 = w;
			}

			tessellator.color(l * z30, p * z30, t * z30);
			tessellator.translate(0.0F, 0.0F, v);
			this.renderEastFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 2));
			tessellator.translate(0.0F, 0.0F, -v);
			i9 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x, y, z + 1, 3)) {
			float a = block.getLuminance(this.blockView, x, y, z + 1);
			if (block.maxZ < 1.0) {
				a = w;
			}

			tessellator.color(l * a, p * a, t * a);
			tessellator.translate(0.0F, 0.0F, -v);
			this.renderWestFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 3));
			tessellator.translate(0.0F, 0.0F, v);
			i9 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x - 1, y, z, 4)) {
			float b = block.getLuminance(this.blockView, x - 1, y, z);
			if (block.minX > 0.0) {
				b = w;
			}

			tessellator.color(m * b, q * b, u * b);
			tessellator.translate(v, 0.0F, 0.0F);
			this.renderNorthFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 4));
			tessellator.translate(-v, 0.0F, 0.0F);
			i9 = 1;
		}

		if (this.skipFaceCulling || block.isSideVisible(this.blockView, x + 1, y, z, 5)) {
			float c = block.getLuminance(this.blockView, x + 1, y, z);
			if (block.maxX < 1.0) {
				c = w;
			}

			tessellator.color(m * c, q * c, u * c);
			tessellator.translate(-v, 0.0F, 0.0F);
			this.renderSouthFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 5));
			tessellator.translate(v, 0.0F, 0.0F);
			i9 = 1;
		}

		return (boolean)i9;
	}

	public boolean renderFence(Block block, int x, int y, int z) {
		int i5 = 0;
		float f = 0.375F;
		float g = 0.625F;
		block.setBoundingBox(f, 0.0F, f, g, 1.0F, g);
		this.renderBlock(block, x, y, z);
		int var20 = true;
		int j8 = 0;
		int k9 = 0;
		if (this.blockView.getBlockId(x - 1, y, z) == block.id || this.blockView.getBlockId(x + 1, y, z) == block.id) {
			j8 = 1;
		}

		if (this.blockView.getBlockId(x, y, z - 1) == block.id || this.blockView.getBlockId(x, y, z + 1) == block.id) {
			k9 = 1;
		}

		int l10 = this.blockView.getBlockId(x - 1, y, z) == block.id ? 1 : 0;
		int m11 = this.blockView.getBlockId(x + 1, y, z) == block.id ? 1 : 0;
		int n = this.blockView.getBlockId(x, y, z - 1) == block.id ? 1 : 0;
		int o = this.blockView.getBlockId(x, y, z + 1) == block.id ? 1 : 0;
		if (j8 == 0 && k9 == 0) {
			j8 = 1;
		}

		f = 0.4375F;
		g = 0.5625F;
		float h = 0.75F;
		float i15 = 0.9375F;
		float j16 = l10 != 0 ? 0.0F : f;
		float k17 = m11 != 0 ? 1.0F : g;
		float l18 = n != 0 ? 0.0F : f;
		float m19 = o != 0 ? 1.0F : g;
		if (j8 != 0) {
			block.setBoundingBox(j16, h, f, k17, i15, g);
			this.renderBlock(block, x, y, z);
			var20 = true;
		}

		if (k9 != 0) {
			block.setBoundingBox(f, h, l18, g, i15, m19);
			this.renderBlock(block, x, y, z);
			var20 = true;
		}

		h = 0.375F;
		i15 = 0.5625F;
		if (j8 != 0) {
			block.setBoundingBox(j16, h, f, k17, i15, g);
			this.renderBlock(block, x, y, z);
			var20 = true;
		}

		if (k9 != 0) {
			block.setBoundingBox(f, h, l18, g, i15, m19);
			this.renderBlock(block, x, y, z);
			var20 = true;
		}

		block.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
		return var20;
	}

	public boolean renderStairs(Block block, int x, int y, int z) {
		int i = 0;
		int j = this.blockView.getBlockMeta(x, y, z);
		if (j == 0) {
			block.setBoundingBox(0.0F, 0.0F, 0.0F, 0.5F, 0.5F, 1.0F);
			this.renderBlock(block, x, y, z);
			block.setBoundingBox(0.5F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
			this.renderBlock(block, x, y, z);
			i = 1;
		} else if (j == 1) {
			block.setBoundingBox(0.0F, 0.0F, 0.0F, 0.5F, 1.0F, 1.0F);
			this.renderBlock(block, x, y, z);
			block.setBoundingBox(0.5F, 0.0F, 0.0F, 1.0F, 0.5F, 1.0F);
			this.renderBlock(block, x, y, z);
			i = 1;
		} else if (j == 2) {
			block.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 0.5F, 0.5F);
			this.renderBlock(block, x, y, z);
			block.setBoundingBox(0.0F, 0.0F, 0.5F, 1.0F, 1.0F, 1.0F);
			this.renderBlock(block, x, y, z);
			i = 1;
		} else if (j == 3) {
			block.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.5F);
			this.renderBlock(block, x, y, z);
			block.setBoundingBox(0.0F, 0.0F, 0.5F, 1.0F, 0.5F, 1.0F);
			this.renderBlock(block, x, y, z);
			i = 1;
		}

		block.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
		return (boolean)i;
	}

	public boolean renderDoor(Block block, int x, int y, int z) {
		Tessellator tessellator = Tessellator.INSTANCE;
		DoorBlock doorBlock = (DoorBlock)block;
		int i7 = 0;
		float f = 0.5F;
		float g = 1.0F;
		float h = 0.8F;
		float i11 = 0.6F;
		float j12 = block.getLuminance(this.blockView, x, y, z);
		float k = block.getLuminance(this.blockView, x, y - 1, z);
		if (doorBlock.minY > 0.0) {
			k = j12;
		}

		if (Block.BLOCKS_LIGHT_LUMINANCE[block.id] > 0) {
			k = 1.0F;
		}

		tessellator.color(f * k, f * k, f * k);
		this.renderBottomFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 0));
		int var15 = true;
		k = block.getLuminance(this.blockView, x, y + 1, z);
		if (doorBlock.maxY < 1.0) {
			k = j12;
		}

		if (Block.BLOCKS_LIGHT_LUMINANCE[block.id] > 0) {
			k = 1.0F;
		}

		tessellator.color(g * k, g * k, g * k);
		this.renderTopFace(block, x, y, z, block.getTextureId(this.blockView, x, y, z, 1));
		var15 = true;
		k = block.getLuminance(this.blockView, x, y, z - 1);
		if (doorBlock.minZ > 0.0) {
			k = j12;
		}

		if (Block.BLOCKS_LIGHT_LUMINANCE[block.id] > 0) {
			k = 1.0F;
		}

		tessellator.color(h * k, h * k, h * k);
		int j14 = block.getTextureId(this.blockView, x, y, z, 2);
		if (j14 < 0) {
			this.flipTextureHorizontally = true;
			j14 = -j14;
		}

		this.renderEastFace(block, x, y, z, j14);
		var15 = true;
		this.flipTextureHorizontally = false;
		k = block.getLuminance(this.blockView, x, y, z + 1);
		if (doorBlock.maxZ < 1.0) {
			k = j12;
		}

		if (Block.BLOCKS_LIGHT_LUMINANCE[block.id] > 0) {
			k = 1.0F;
		}

		tessellator.color(h * k, h * k, h * k);
		j14 = block.getTextureId(this.blockView, x, y, z, 3);
		if (j14 < 0) {
			this.flipTextureHorizontally = true;
			j14 = -j14;
		}

		this.renderWestFace(block, x, y, z, j14);
		var15 = true;
		this.flipTextureHorizontally = false;
		k = block.getLuminance(this.blockView, x - 1, y, z);
		if (doorBlock.minX > 0.0) {
			k = j12;
		}

		if (Block.BLOCKS_LIGHT_LUMINANCE[block.id] > 0) {
			k = 1.0F;
		}

		tessellator.color(i11 * k, i11 * k, i11 * k);
		j14 = block.getTextureId(this.blockView, x, y, z, 4);
		if (j14 < 0) {
			this.flipTextureHorizontally = true;
			j14 = -j14;
		}

		this.renderNorthFace(block, x, y, z, j14);
		var15 = true;
		this.flipTextureHorizontally = false;
		k = block.getLuminance(this.blockView, x + 1, y, z);
		if (doorBlock.maxX < 1.0) {
			k = j12;
		}

		if (Block.BLOCKS_LIGHT_LUMINANCE[block.id] > 0) {
			k = 1.0F;
		}

		tessellator.color(i11 * k, i11 * k, i11 * k);
		j14 = block.getTextureId(this.blockView, x, y, z, 5);
		if (j14 < 0) {
			this.flipTextureHorizontally = true;
			j14 = -j14;
		}

		this.renderSouthFace(block, x, y, z, j14);
		var15 = true;
		this.flipTextureHorizontally = false;
		return var15;
	}

	public void renderBottomFace(Block block, double x, double y, double z, int texture) {
		Tessellator tessellator = Tessellator.INSTANCE;
		if (this.textureOverride >= 0) {
			texture = this.textureOverride;
		}

		int i7 = (texture & 15) << 4;
		int j8 = texture & 240;
		double d = (i7 + block.minX * 16.0) / 256.0;
		double e = (i7 + block.maxX * 16.0 - 0.01) / 256.0;
		double f = (j8 + block.minZ * 16.0) / 256.0;
		double g = (j8 + block.maxZ * 16.0 - 0.01) / 256.0;
		if (block.minX < 0.0 || block.maxX > 1.0) {
			d = (i7 + 0.0F) / 256.0F;
			e = (i7 + 15.99F) / 256.0F;
		}

		if (block.minZ < 0.0 || block.maxZ > 1.0) {
			f = (j8 + 0.0F) / 256.0F;
			g = (j8 + 15.99F) / 256.0F;
		}

		double h = e;
		double i14 = d;
		double j15 = f;
		double k = g;
		if (this.bottomFaceRotation == 2) {
			d = (i7 + block.minZ * 16.0) / 256.0;
			f = (j8 + 16 - block.maxX * 16.0) / 256.0;
			e = (i7 + block.maxZ * 16.0) / 256.0;
			g = (j8 + 16 - block.minX * 16.0) / 256.0;
			j15 = f;
			k = g;
			h = d;
			i14 = e;
			f = g;
			g = j15;
		} else if (this.bottomFaceRotation == 1) {
			d = (i7 + 16 - block.maxZ * 16.0) / 256.0;
			f = (j8 + block.minX * 16.0) / 256.0;
			e = (i7 + 16 - block.minZ * 16.0) / 256.0;
			g = (j8 + block.maxX * 16.0) / 256.0;
			h = e;
			i14 = d;
			d = h;
			e = i14;
			j15 = g;
			k = f;
		} else if (this.bottomFaceRotation == 3) {
			d = (i7 + 16 - block.minX * 16.0) / 256.0;
			e = (i7 + 16 - block.maxX * 16.0 - 0.01) / 256.0;
			f = (j8 + 16 - block.minZ * 16.0) / 256.0;
			g = (j8 + 16 - block.maxZ * 16.0 - 0.01) / 256.0;
			h = e;
			i14 = d;
			j15 = f;
			k = g;
		}

		double l = x + block.minX;
		double m = x + block.maxX;
		double n = y + block.minY;
		double o = z + block.minZ;
		double p = z + block.maxZ;
		if (this.useAo) {
			tessellator.color(this.firstVertexRed, this.firstVertexGreen, this.firstVertexBlue);
			tessellator.vertex(l, n, p, i14, k);
			tessellator.color(this.secondVertexRed, this.secondVertexGreen, this.secondVertexBlue);
			tessellator.vertex(l, n, o, d, f);
			tessellator.color(this.thirdVertexRed, this.thirdVertexGreen, this.thirdVertexBlue);
			tessellator.vertex(m, n, o, h, j15);
			tessellator.color(this.fourthVertexRed, this.fourthVertexGreen, this.fourthVertexBlue);
			tessellator.vertex(m, n, p, e, g);
		} else {
			tessellator.vertex(l, n, p, i14, k);
			tessellator.vertex(l, n, o, d, f);
			tessellator.vertex(m, n, o, h, j15);
			tessellator.vertex(m, n, p, e, g);
		}
	}

	public void renderTopFace(Block block, double x, double y, double z, int texture) {
		Tessellator tessellator = Tessellator.INSTANCE;
		if (this.textureOverride >= 0) {
			texture = this.textureOverride;
		}

		int i7 = (texture & 15) << 4;
		int j8 = texture & 240;
		double d = (i7 + block.minX * 16.0) / 256.0;
		double e = (i7 + block.maxX * 16.0 - 0.01) / 256.0;
		double f = (j8 + block.minZ * 16.0) / 256.0;
		double g = (j8 + block.maxZ * 16.0 - 0.01) / 256.0;
		if (block.minX < 0.0 || block.maxX > 1.0) {
			d = (i7 + 0.0F) / 256.0F;
			e = (i7 + 15.99F) / 256.0F;
		}

		if (block.minZ < 0.0 || block.maxZ > 1.0) {
			f = (j8 + 0.0F) / 256.0F;
			g = (j8 + 15.99F) / 256.0F;
		}

		double h = e;
		double i14 = d;
		double j15 = f;
		double k = g;
		if (this.topFaceRotation == 1) {
			d = (i7 + block.minZ * 16.0) / 256.0;
			f = (j8 + 16 - block.maxX * 16.0) / 256.0;
			e = (i7 + block.maxZ * 16.0) / 256.0;
			g = (j8 + 16 - block.minX * 16.0) / 256.0;
			j15 = f;
			k = g;
			h = d;
			i14 = e;
			f = g;
			g = j15;
		} else if (this.topFaceRotation == 2) {
			d = (i7 + 16 - block.maxZ * 16.0) / 256.0;
			f = (j8 + block.minX * 16.0) / 256.0;
			e = (i7 + 16 - block.minZ * 16.0) / 256.0;
			g = (j8 + block.maxX * 16.0) / 256.0;
			h = e;
			i14 = d;
			d = h;
			e = i14;
			j15 = g;
			k = f;
		} else if (this.topFaceRotation == 3) {
			d = (i7 + 16 - block.minX * 16.0) / 256.0;
			e = (i7 + 16 - block.maxX * 16.0 - 0.01) / 256.0;
			f = (j8 + 16 - block.minZ * 16.0) / 256.0;
			g = (j8 + 16 - block.maxZ * 16.0 - 0.01) / 256.0;
			h = e;
			i14 = d;
			j15 = f;
			k = g;
		}

		double l = x + block.minX;
		double m = x + block.maxX;
		double n = y + block.maxY;
		double o = z + block.minZ;
		double p = z + block.maxZ;
		if (this.useAo) {
			tessellator.color(this.firstVertexRed, this.firstVertexGreen, this.firstVertexBlue);
			tessellator.vertex(m, n, p, e, g);
			tessellator.color(this.secondVertexRed, this.secondVertexGreen, this.secondVertexBlue);
			tessellator.vertex(m, n, o, h, j15);
			tessellator.color(this.thirdVertexRed, this.thirdVertexGreen, this.thirdVertexBlue);
			tessellator.vertex(l, n, o, d, f);
			tessellator.color(this.fourthVertexRed, this.fourthVertexGreen, this.fourthVertexBlue);
			tessellator.vertex(l, n, p, i14, k);
		} else {
			tessellator.vertex(m, n, p, e, g);
			tessellator.vertex(m, n, o, h, j15);
			tessellator.vertex(l, n, o, d, f);
			tessellator.vertex(l, n, p, i14, k);
		}
	}

	public void renderEastFace(Block block, double x, double y, double z, int texture) {
		Tessellator tessellator = Tessellator.INSTANCE;
		if (this.textureOverride >= 0) {
			texture = this.textureOverride;
		}

		int i7 = (texture & 15) << 4;
		int j8 = texture & 240;
		double d = (i7 + block.minX * 16.0) / 256.0;
		double e = (i7 + block.maxX * 16.0 - 0.01) / 256.0;
		double f = (j8 + 16 - block.maxY * 16.0) / 256.0;
		double g = (j8 + 16 - block.minY * 16.0 - 0.01) / 256.0;
		if (this.flipTextureHorizontally) {
			double h = d;
			d = e;
			e = h;
		}

		if (block.minX < 0.0 || block.maxX > 1.0) {
			d = (i7 + 0.0F) / 256.0F;
			e = (i7 + 15.99F) / 256.0F;
		}

		if (block.minY < 0.0 || block.maxY > 1.0) {
			f = (j8 + 0.0F) / 256.0F;
			g = (j8 + 15.99F) / 256.0F;
		}

		double var42 = e;
		double j15 = d;
		double k = f;
		double l = g;
		if (this.eastFaceRotation == 2) {
			d = (i7 + block.minY * 16.0) / 256.0;
			f = (j8 + 16 - block.minX * 16.0) / 256.0;
			e = (i7 + block.maxY * 16.0) / 256.0;
			g = (j8 + 16 - block.maxX * 16.0) / 256.0;
			k = f;
			l = g;
			var42 = d;
			j15 = e;
			f = g;
			g = k;
		} else if (this.eastFaceRotation == 1) {
			d = (i7 + 16 - block.maxY * 16.0) / 256.0;
			f = (j8 + block.maxX * 16.0) / 256.0;
			e = (i7 + 16 - block.minY * 16.0) / 256.0;
			g = (j8 + block.minX * 16.0) / 256.0;
			var42 = e;
			j15 = d;
			d = var42;
			e = j15;
			k = g;
			l = f;
		} else if (this.eastFaceRotation == 3) {
			d = (i7 + 16 - block.minX * 16.0) / 256.0;
			e = (i7 + 16 - block.maxX * 16.0 - 0.01) / 256.0;
			f = (j8 + block.maxY * 16.0) / 256.0;
			g = (j8 + block.minY * 16.0 - 0.01) / 256.0;
			var42 = e;
			j15 = d;
			k = f;
			l = g;
		}

		double m = x + block.minX;
		double n = x + block.maxX;
		double o = y + block.minY;
		double p = y + block.maxY;
		double q = z + block.minZ;
		if (this.useAo) {
			tessellator.color(this.firstVertexRed, this.firstVertexGreen, this.firstVertexBlue);
			tessellator.vertex(m, p, q, var42, k);
			tessellator.color(this.secondVertexRed, this.secondVertexGreen, this.secondVertexBlue);
			tessellator.vertex(n, p, q, d, f);
			tessellator.color(this.thirdVertexRed, this.thirdVertexGreen, this.thirdVertexBlue);
			tessellator.vertex(n, o, q, j15, l);
			tessellator.color(this.fourthVertexRed, this.fourthVertexGreen, this.fourthVertexBlue);
			tessellator.vertex(m, o, q, e, g);
		} else {
			tessellator.vertex(m, p, q, var42, k);
			tessellator.vertex(n, p, q, d, f);
			tessellator.vertex(n, o, q, j15, l);
			tessellator.vertex(m, o, q, e, g);
		}
	}

	public void renderWestFace(Block block, double x, double y, double z, int texture) {
		Tessellator tessellator = Tessellator.INSTANCE;
		if (this.textureOverride >= 0) {
			texture = this.textureOverride;
		}

		int i7 = (texture & 15) << 4;
		int j8 = texture & 240;
		double d = (i7 + block.minX * 16.0) / 256.0;
		double e = (i7 + block.maxX * 16.0 - 0.01) / 256.0;
		double f = (j8 + 16 - block.maxY * 16.0) / 256.0;
		double g = (j8 + 16 - block.minY * 16.0 - 0.01) / 256.0;
		if (this.flipTextureHorizontally) {
			double h = d;
			d = e;
			e = h;
		}

		if (block.minX < 0.0 || block.maxX > 1.0) {
			d = (i7 + 0.0F) / 256.0F;
			e = (i7 + 15.99F) / 256.0F;
		}

		if (block.minY < 0.0 || block.maxY > 1.0) {
			f = (j8 + 0.0F) / 256.0F;
			g = (j8 + 15.99F) / 256.0F;
		}

		double var42 = e;
		double j15 = d;
		double k = f;
		double l = g;
		if (this.westFaceRotation == 1) {
			d = (i7 + block.minY * 16.0) / 256.0;
			g = (j8 + 16 - block.minX * 16.0) / 256.0;
			e = (i7 + block.maxY * 16.0) / 256.0;
			f = (j8 + 16 - block.maxX * 16.0) / 256.0;
			k = f;
			l = g;
			var42 = d;
			j15 = e;
			f = g;
			g = k;
		} else if (this.westFaceRotation == 2) {
			d = (i7 + 16 - block.maxY * 16.0) / 256.0;
			f = (j8 + block.minX * 16.0) / 256.0;
			e = (i7 + 16 - block.minY * 16.0) / 256.0;
			g = (j8 + block.maxX * 16.0) / 256.0;
			var42 = e;
			j15 = d;
			d = var42;
			e = j15;
			k = g;
			l = f;
		} else if (this.westFaceRotation == 3) {
			d = (i7 + 16 - block.minX * 16.0) / 256.0;
			e = (i7 + 16 - block.maxX * 16.0 - 0.01) / 256.0;
			f = (j8 + block.maxY * 16.0) / 256.0;
			g = (j8 + block.minY * 16.0 - 0.01) / 256.0;
			var42 = e;
			j15 = d;
			k = f;
			l = g;
		}

		double m = x + block.minX;
		double n = x + block.maxX;
		double o = y + block.minY;
		double p = y + block.maxY;
		double q = z + block.maxZ;
		if (this.useAo) {
			tessellator.color(this.firstVertexRed, this.firstVertexGreen, this.firstVertexBlue);
			tessellator.vertex(m, p, q, d, f);
			tessellator.color(this.secondVertexRed, this.secondVertexGreen, this.secondVertexBlue);
			tessellator.vertex(m, o, q, j15, l);
			tessellator.color(this.thirdVertexRed, this.thirdVertexGreen, this.thirdVertexBlue);
			tessellator.vertex(n, o, q, e, g);
			tessellator.color(this.fourthVertexRed, this.fourthVertexGreen, this.fourthVertexBlue);
			tessellator.vertex(n, p, q, var42, k);
		} else {
			tessellator.vertex(m, p, q, d, f);
			tessellator.vertex(m, o, q, j15, l);
			tessellator.vertex(n, o, q, e, g);
			tessellator.vertex(n, p, q, var42, k);
		}
	}

	public void renderNorthFace(Block block, double x, double y, double z, int texture) {
		Tessellator tessellator = Tessellator.INSTANCE;
		if (this.textureOverride >= 0) {
			texture = this.textureOverride;
		}

		int i7 = (texture & 15) << 4;
		int j8 = texture & 240;
		double d = (i7 + block.minZ * 16.0) / 256.0;
		double e = (i7 + block.maxZ * 16.0 - 0.01) / 256.0;
		double f = (j8 + 16 - block.maxY * 16.0) / 256.0;
		double g = (j8 + 16 - block.minY * 16.0 - 0.01) / 256.0;
		if (this.flipTextureHorizontally) {
			double h = d;
			d = e;
			e = h;
		}

		if (block.minZ < 0.0 || block.maxZ > 1.0) {
			d = (i7 + 0.0F) / 256.0F;
			e = (i7 + 15.99F) / 256.0F;
		}

		if (block.minY < 0.0 || block.maxY > 1.0) {
			f = (j8 + 0.0F) / 256.0F;
			g = (j8 + 15.99F) / 256.0F;
		}

		double var42 = e;
		double j15 = d;
		double k = f;
		double l = g;
		if (this.northFaceRotation == 1) {
			d = (i7 + block.minY * 16.0) / 256.0;
			f = (j8 + 16 - block.maxZ * 16.0) / 256.0;
			e = (i7 + block.maxY * 16.0) / 256.0;
			g = (j8 + 16 - block.minZ * 16.0) / 256.0;
			k = f;
			l = g;
			var42 = d;
			j15 = e;
			f = g;
			g = k;
		} else if (this.northFaceRotation == 2) {
			d = (i7 + 16 - block.maxY * 16.0) / 256.0;
			f = (j8 + block.minZ * 16.0) / 256.0;
			e = (i7 + 16 - block.minY * 16.0) / 256.0;
			g = (j8 + block.maxZ * 16.0) / 256.0;
			var42 = e;
			j15 = d;
			d = var42;
			e = j15;
			k = g;
			l = f;
		} else if (this.northFaceRotation == 3) {
			d = (i7 + 16 - block.minZ * 16.0) / 256.0;
			e = (i7 + 16 - block.maxZ * 16.0 - 0.01) / 256.0;
			f = (j8 + block.maxY * 16.0) / 256.0;
			g = (j8 + block.minY * 16.0 - 0.01) / 256.0;
			var42 = e;
			j15 = d;
			k = f;
			l = g;
		}

		double m = x + block.minX;
		double n = y + block.minY;
		double o = y + block.maxY;
		double p = z + block.minZ;
		double q = z + block.maxZ;
		if (this.useAo) {
			tessellator.color(this.firstVertexRed, this.firstVertexGreen, this.firstVertexBlue);
			tessellator.vertex(m, o, q, var42, k);
			tessellator.color(this.secondVertexRed, this.secondVertexGreen, this.secondVertexBlue);
			tessellator.vertex(m, o, p, d, f);
			tessellator.color(this.thirdVertexRed, this.thirdVertexGreen, this.thirdVertexBlue);
			tessellator.vertex(m, n, p, j15, l);
			tessellator.color(this.fourthVertexRed, this.fourthVertexGreen, this.fourthVertexBlue);
			tessellator.vertex(m, n, q, e, g);
		} else {
			tessellator.vertex(m, o, q, var42, k);
			tessellator.vertex(m, o, p, d, f);
			tessellator.vertex(m, n, p, j15, l);
			tessellator.vertex(m, n, q, e, g);
		}
	}

	public void renderSouthFace(Block block, double x, double y, double z, int texture) {
		Tessellator tessellator = Tessellator.INSTANCE;
		if (this.textureOverride >= 0) {
			texture = this.textureOverride;
		}

		int i7 = (texture & 15) << 4;
		int j8 = texture & 240;
		double d = (i7 + block.minZ * 16.0) / 256.0;
		double e = (i7 + block.maxZ * 16.0 - 0.01) / 256.0;
		double f = (j8 + 16 - block.maxY * 16.0) / 256.0;
		double g = (j8 + 16 - block.minY * 16.0 - 0.01) / 256.0;
		if (this.flipTextureHorizontally) {
			double h = d;
			d = e;
			e = h;
		}

		if (block.minZ < 0.0 || block.maxZ > 1.0) {
			d = (i7 + 0.0F) / 256.0F;
			e = (i7 + 15.99F) / 256.0F;
		}

		if (block.minY < 0.0 || block.maxY > 1.0) {
			f = (j8 + 0.0F) / 256.0F;
			g = (j8 + 15.99F) / 256.0F;
		}

		double var42 = e;
		double j15 = d;
		double k = f;
		double l = g;
		if (this.southFaceRotation == 2) {
			d = (i7 + block.minY * 16.0) / 256.0;
			f = (j8 + 16 - block.minZ * 16.0) / 256.0;
			e = (i7 + block.maxY * 16.0) / 256.0;
			g = (j8 + 16 - block.maxZ * 16.0) / 256.0;
			k = f;
			l = g;
			var42 = d;
			j15 = e;
			f = g;
			g = k;
		} else if (this.southFaceRotation == 1) {
			d = (i7 + 16 - block.maxY * 16.0) / 256.0;
			f = (j8 + block.maxZ * 16.0) / 256.0;
			e = (i7 + 16 - block.minY * 16.0) / 256.0;
			g = (j8 + block.minZ * 16.0) / 256.0;
			var42 = e;
			j15 = d;
			d = var42;
			e = j15;
			k = g;
			l = f;
		} else if (this.southFaceRotation == 3) {
			d = (i7 + 16 - block.minZ * 16.0) / 256.0;
			e = (i7 + 16 - block.maxZ * 16.0 - 0.01) / 256.0;
			f = (j8 + block.maxY * 16.0) / 256.0;
			g = (j8 + block.minY * 16.0 - 0.01) / 256.0;
			var42 = e;
			j15 = d;
			k = f;
			l = g;
		}

		double m = x + block.maxX;
		double n = y + block.minY;
		double o = y + block.maxY;
		double p = z + block.minZ;
		double q = z + block.maxZ;
		if (this.useAo) {
			tessellator.color(this.firstVertexRed, this.firstVertexGreen, this.firstVertexBlue);
			tessellator.vertex(m, n, q, j15, l);
			tessellator.color(this.secondVertexRed, this.secondVertexGreen, this.secondVertexBlue);
			tessellator.vertex(m, n, p, e, g);
			tessellator.color(this.thirdVertexRed, this.thirdVertexGreen, this.thirdVertexBlue);
			tessellator.vertex(m, o, p, var42, k);
			tessellator.color(this.fourthVertexRed, this.fourthVertexGreen, this.fourthVertexBlue);
			tessellator.vertex(m, o, q, d, f);
		} else {
			tessellator.vertex(m, n, q, j15, l);
			tessellator.vertex(m, n, p, e, g);
			tessellator.vertex(m, o, p, var42, k);
			tessellator.vertex(m, o, q, d, f);
		}
	}

	public void render(Block block, int metadata, float brightness) {
		Tessellator tessellator = Tessellator.INSTANCE;
		if (this.inventoryColorEnabled) {
			int i5 = block.getColor(metadata);
			float f = (i5 >> 16 & 0xFF) / 255.0F;
			float h = (i5 >> 8 & 0xFF) / 255.0F;
			float j13 = (i5 & 0xFF) / 255.0F;
			GL11.glColor4f(f * brightness, h * brightness, j13 * brightness, 1.0F);
		}

		int j6 = block.getRenderType();
		if (j6 != 0 && j6 != 16) {
			if (j6 == 1) {
				tessellator.startQuads();
				tessellator.normal(0.0F, -1.0F, 0.0F);
				this.renderCross(block, metadata, -0.5, -0.5, -0.5);
				tessellator.draw();
			} else if (j6 == 13) {
				block.setupRenderBoundingBox();
				GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
				float g = 0.0625F;
				tessellator.startQuads();
				tessellator.normal(0.0F, -1.0F, 0.0F);
				this.renderBottomFace(block, 0.0, 0.0, 0.0, block.getTexture(0));
				tessellator.draw();
				tessellator.startQuads();
				tessellator.normal(0.0F, 1.0F, 0.0F);
				this.renderTopFace(block, 0.0, 0.0, 0.0, block.getTexture(1));
				tessellator.draw();
				tessellator.startQuads();
				tessellator.normal(0.0F, 0.0F, -1.0F);
				tessellator.translate(0.0F, 0.0F, g);
				this.renderEastFace(block, 0.0, 0.0, 0.0, block.getTexture(2));
				tessellator.translate(0.0F, 0.0F, -g);
				tessellator.draw();
				tessellator.startQuads();
				tessellator.normal(0.0F, 0.0F, 1.0F);
				tessellator.translate(0.0F, 0.0F, -g);
				this.renderWestFace(block, 0.0, 0.0, 0.0, block.getTexture(3));
				tessellator.translate(0.0F, 0.0F, g);
				tessellator.draw();
				tessellator.startQuads();
				tessellator.normal(-1.0F, 0.0F, 0.0F);
				tessellator.translate(g, 0.0F, 0.0F);
				this.renderNorthFace(block, 0.0, 0.0, 0.0, block.getTexture(4));
				tessellator.translate(-g, 0.0F, 0.0F);
				tessellator.draw();
				tessellator.startQuads();
				tessellator.normal(1.0F, 0.0F, 0.0F);
				tessellator.translate(-g, 0.0F, 0.0F);
				this.renderSouthFace(block, 0.0, 0.0, 0.0, block.getTexture(5));
				tessellator.translate(g, 0.0F, 0.0F);
				tessellator.draw();
				GL11.glTranslatef(0.5F, 0.5F, 0.5F);
			} else if (j6 == 6) {
				tessellator.startQuads();
				tessellator.normal(0.0F, -1.0F, 0.0F);
				this.renderCrop(block, metadata, -0.5, -0.5, -0.5);
				tessellator.draw();
			} else if (j6 == 2) {
				tessellator.startQuads();
				tessellator.normal(0.0F, -1.0F, 0.0F);
				this.renderTiltedTorch(block, -0.5, -0.5, -0.5, 0.0, 0.0);
				tessellator.draw();
			} else if (j6 == 10) {
				for (int k = 0; k < 2; k++) {
					if (k == 0) {
						block.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.5F);
					}

					if (k == 1) {
						block.setBoundingBox(0.0F, 0.0F, 0.5F, 1.0F, 0.5F, 1.0F);
					}

					GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
					tessellator.startQuads();
					tessellator.normal(0.0F, -1.0F, 0.0F);
					this.renderBottomFace(block, 0.0, 0.0, 0.0, block.getTexture(0));
					tessellator.draw();
					tessellator.startQuads();
					tessellator.normal(0.0F, 1.0F, 0.0F);
					this.renderTopFace(block, 0.0, 0.0, 0.0, block.getTexture(1));
					tessellator.draw();
					tessellator.startQuads();
					tessellator.normal(0.0F, 0.0F, -1.0F);
					this.renderEastFace(block, 0.0, 0.0, 0.0, block.getTexture(2));
					tessellator.draw();
					tessellator.startQuads();
					tessellator.normal(0.0F, 0.0F, 1.0F);
					this.renderWestFace(block, 0.0, 0.0, 0.0, block.getTexture(3));
					tessellator.draw();
					tessellator.startQuads();
					tessellator.normal(-1.0F, 0.0F, 0.0F);
					this.renderNorthFace(block, 0.0, 0.0, 0.0, block.getTexture(4));
					tessellator.draw();
					tessellator.startQuads();
					tessellator.normal(1.0F, 0.0F, 0.0F);
					this.renderSouthFace(block, 0.0, 0.0, 0.0, block.getTexture(5));
					tessellator.draw();
					GL11.glTranslatef(0.5F, 0.5F, 0.5F);
				}
			} else if (j6 == 11) {
				for (int l = 0; l < 4; l++) {
					float i12 = 0.125F;
					if (l == 0) {
						block.setBoundingBox(0.5F - i12, 0.0F, 0.0F, 0.5F + i12, 1.0F, i12 * 2.0F);
					}

					if (l == 1) {
						block.setBoundingBox(0.5F - i12, 0.0F, 1.0F - i12 * 2.0F, 0.5F + i12, 1.0F, 1.0F);
					}

					i12 = 0.0625F;
					if (l == 2) {
						block.setBoundingBox(0.5F - i12, 1.0F - i12 * 3.0F, -i12 * 2.0F, 0.5F + i12, 1.0F - i12, 1.0F + i12 * 2.0F);
					}

					if (l == 3) {
						block.setBoundingBox(0.5F - i12, 0.5F - i12 * 3.0F, -i12 * 2.0F, 0.5F + i12, 0.5F - i12, 1.0F + i12 * 2.0F);
					}

					GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
					tessellator.startQuads();
					tessellator.normal(0.0F, -1.0F, 0.0F);
					this.renderBottomFace(block, 0.0, 0.0, 0.0, block.getTexture(0));
					tessellator.draw();
					tessellator.startQuads();
					tessellator.normal(0.0F, 1.0F, 0.0F);
					this.renderTopFace(block, 0.0, 0.0, 0.0, block.getTexture(1));
					tessellator.draw();
					tessellator.startQuads();
					tessellator.normal(0.0F, 0.0F, -1.0F);
					this.renderEastFace(block, 0.0, 0.0, 0.0, block.getTexture(2));
					tessellator.draw();
					tessellator.startQuads();
					tessellator.normal(0.0F, 0.0F, 1.0F);
					this.renderWestFace(block, 0.0, 0.0, 0.0, block.getTexture(3));
					tessellator.draw();
					tessellator.startQuads();
					tessellator.normal(-1.0F, 0.0F, 0.0F);
					this.renderNorthFace(block, 0.0, 0.0, 0.0, block.getTexture(4));
					tessellator.draw();
					tessellator.startQuads();
					tessellator.normal(1.0F, 0.0F, 0.0F);
					this.renderSouthFace(block, 0.0, 0.0, 0.0, block.getTexture(5));
					tessellator.draw();
					GL11.glTranslatef(0.5F, 0.5F, 0.5F);
				}

				block.setBoundingBox(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
			}
		} else {
			if (j6 == 16) {
				metadata = 1;
			}

			block.setupRenderBoundingBox();
			GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
			tessellator.startQuads();
			tessellator.normal(0.0F, -1.0F, 0.0F);
			this.renderBottomFace(block, 0.0, 0.0, 0.0, block.getTexture(0, metadata));
			tessellator.draw();
			tessellator.startQuads();
			tessellator.normal(0.0F, 1.0F, 0.0F);
			this.renderTopFace(block, 0.0, 0.0, 0.0, block.getTexture(1, metadata));
			tessellator.draw();
			tessellator.startQuads();
			tessellator.normal(0.0F, 0.0F, -1.0F);
			this.renderEastFace(block, 0.0, 0.0, 0.0, block.getTexture(2, metadata));
			tessellator.draw();
			tessellator.startQuads();
			tessellator.normal(0.0F, 0.0F, 1.0F);
			this.renderWestFace(block, 0.0, 0.0, 0.0, block.getTexture(3, metadata));
			tessellator.draw();
			tessellator.startQuads();
			tessellator.normal(-1.0F, 0.0F, 0.0F);
			this.renderNorthFace(block, 0.0, 0.0, 0.0, block.getTexture(4, metadata));
			tessellator.draw();
			tessellator.startQuads();
			tessellator.normal(1.0F, 0.0F, 0.0F);
			this.renderSouthFace(block, 0.0, 0.0, 0.0, block.getTexture(5, metadata));
			tessellator.draw();
			GL11.glTranslatef(0.5F, 0.5F, 0.5F);
		}
	}

	public static boolean isSideLit(int renderType) {
		if (renderType == 0) {
			return true;
		} else if (renderType == 13) {
			return true;
		} else if (renderType == 10) {
			return true;
		} else {
			return renderType == 11 ? true : renderType == 16;
		}
	}
}
