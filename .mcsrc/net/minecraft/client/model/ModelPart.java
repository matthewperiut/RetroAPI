package net.minecraft.client.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.util.GlAllocationUtils;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class ModelPart {
	private Vertex[] corners;
	private Quad[] faces;
	private int u;
	private int v;
	public float pivotX;
	public float pivotY;
	public float pivotZ;
	public float pitch;
	public float yaw;
	public float roll;
	private boolean compiled = false;
	private int list = 0;
	public boolean mirror = false;
	public boolean visible = true;
	public boolean hidden = false;

	public ModelPart(int u, int v) {
		this.u = u;
		this.v = v;
	}

	public void addCuboid(float x, float y, float z, int sizeX, int sizeY, int sizeZ) {
		this.addCuboid(x, y, z, sizeX, sizeY, sizeZ, 0.0F);
	}

	public void addCuboid(float x, float y, float z, int sizeX, int sizeY, int sizeZ, float dilation) {
		this.corners = new Vertex[8];
		this.faces = new Quad[6];
		float f = x + sizeX;
		float g = y + sizeY;
		float h = z + sizeZ;
		x -= dilation;
		y -= dilation;
		z -= dilation;
		f += dilation;
		g += dilation;
		h += dilation;
		if (this.mirror) {
			float i11 = f;
			f = x;
			x = i11;
		}

		Vertex vertex12 = new Vertex(x, y, z, 0.0F, 0.0F);
		Vertex vertex13 = new Vertex(f, y, z, 0.0F, 8.0F);
		Vertex vertex14 = new Vertex(f, g, z, 8.0F, 8.0F);
		Vertex vertex15 = new Vertex(x, g, z, 8.0F, 0.0F);
		Vertex vertex16 = new Vertex(x, y, h, 0.0F, 0.0F);
		Vertex vertex17 = new Vertex(f, y, h, 0.0F, 8.0F);
		Vertex vertex18 = new Vertex(f, g, h, 8.0F, 8.0F);
		Vertex vertex19 = new Vertex(x, g, h, 8.0F, 0.0F);
		this.corners[0] = vertex12;
		this.corners[1] = vertex13;
		this.corners[2] = vertex14;
		this.corners[3] = vertex15;
		this.corners[4] = vertex16;
		this.corners[5] = vertex17;
		this.corners[6] = vertex18;
		this.corners[7] = vertex19;
		this.faces[0] = new Quad(
			new Vertex[]{vertex17, vertex13, vertex14, vertex18}, this.u + sizeZ + sizeX, this.v + sizeZ, this.u + sizeZ + sizeX + sizeZ, this.v + sizeZ + sizeY
		);
		this.faces[1] = new Quad(new Vertex[]{vertex12, vertex16, vertex19, vertex15}, this.u + 0, this.v + sizeZ, this.u + sizeZ, this.v + sizeZ + sizeY);
		this.faces[2] = new Quad(new Vertex[]{vertex17, vertex16, vertex12, vertex13}, this.u + sizeZ, this.v + 0, this.u + sizeZ + sizeX, this.v + sizeZ);
		this.faces[3] = new Quad(
			new Vertex[]{vertex14, vertex15, vertex19, vertex18}, this.u + sizeZ + sizeX, this.v + 0, this.u + sizeZ + sizeX + sizeX, this.v + sizeZ
		);
		this.faces[4] = new Quad(new Vertex[]{vertex13, vertex12, vertex15, vertex14}, this.u + sizeZ, this.v + sizeZ, this.u + sizeZ + sizeX, this.v + sizeZ + sizeY);
		this.faces[5] = new Quad(
			new Vertex[]{vertex16, vertex17, vertex18, vertex19},
			this.u + sizeZ + sizeX + sizeZ,
			this.v + sizeZ,
			this.u + sizeZ + sizeX + sizeZ + sizeX,
			this.v + sizeZ + sizeY
		);
		if (this.mirror) {
			for (int i20 = 0; i20 < this.faces.length; i20++) {
				this.faces[i20].flip();
			}
		}
	}

	public void setPivot(float x, float y, float z) {
		this.pivotX = x;
		this.pivotY = y;
		this.pivotZ = z;
	}

	public void render(float scale) {
		if (!this.hidden) {
			if (this.visible) {
				if (!this.compiled) {
					this.compileList(scale);
				}

				if (this.pitch != 0.0F || this.yaw != 0.0F || this.roll != 0.0F) {
					GL11.glPushMatrix();
					GL11.glTranslatef(this.pivotX * scale, this.pivotY * scale, this.pivotZ * scale);
					if (this.roll != 0.0F) {
						GL11.glRotatef(this.roll * (180.0F / (float)Math.PI), 0.0F, 0.0F, 1.0F);
					}

					if (this.yaw != 0.0F) {
						GL11.glRotatef(this.yaw * (180.0F / (float)Math.PI), 0.0F, 1.0F, 0.0F);
					}

					if (this.pitch != 0.0F) {
						GL11.glRotatef(this.pitch * (180.0F / (float)Math.PI), 1.0F, 0.0F, 0.0F);
					}

					GL11.glCallList(this.list);
					GL11.glPopMatrix();
				} else if (this.pivotX == 0.0F && this.pivotY == 0.0F && this.pivotZ == 0.0F) {
					GL11.glCallList(this.list);
				} else {
					GL11.glTranslatef(this.pivotX * scale, this.pivotY * scale, this.pivotZ * scale);
					GL11.glCallList(this.list);
					GL11.glTranslatef(-this.pivotX * scale, -this.pivotY * scale, -this.pivotZ * scale);
				}
			}
		}
	}

	public void renderForceTransform(float scale) {
		if (!this.hidden) {
			if (this.visible) {
				if (!this.compiled) {
					this.compileList(scale);
				}

				GL11.glPushMatrix();
				GL11.glTranslatef(this.pivotX * scale, this.pivotY * scale, this.pivotZ * scale);
				if (this.yaw != 0.0F) {
					GL11.glRotatef(this.yaw * (180.0F / (float)Math.PI), 0.0F, 1.0F, 0.0F);
				}

				if (this.pitch != 0.0F) {
					GL11.glRotatef(this.pitch * (180.0F / (float)Math.PI), 1.0F, 0.0F, 0.0F);
				}

				if (this.roll != 0.0F) {
					GL11.glRotatef(this.roll * (180.0F / (float)Math.PI), 0.0F, 0.0F, 1.0F);
				}

				GL11.glCallList(this.list);
				GL11.glPopMatrix();
			}
		}
	}

	public void transform(float scale) {
		if (!this.hidden) {
			if (this.visible) {
				if (!this.compiled) {
					this.compileList(scale);
				}

				if (this.pitch != 0.0F || this.yaw != 0.0F || this.roll != 0.0F) {
					GL11.glTranslatef(this.pivotX * scale, this.pivotY * scale, this.pivotZ * scale);
					if (this.roll != 0.0F) {
						GL11.glRotatef(this.roll * (180.0F / (float)Math.PI), 0.0F, 0.0F, 1.0F);
					}

					if (this.yaw != 0.0F) {
						GL11.glRotatef(this.yaw * (180.0F / (float)Math.PI), 0.0F, 1.0F, 0.0F);
					}

					if (this.pitch != 0.0F) {
						GL11.glRotatef(this.pitch * (180.0F / (float)Math.PI), 1.0F, 0.0F, 0.0F);
					}
				} else if (this.pivotX != 0.0F || this.pivotY != 0.0F || this.pivotZ != 0.0F) {
					GL11.glTranslatef(this.pivotX * scale, this.pivotY * scale, this.pivotZ * scale);
				}
			}
		}
	}

	private void compileList(float scale) {
		this.list = GlAllocationUtils.generateDisplayLists(1);
		GL11.glNewList(this.list, 4864);
		Tessellator tessellator = Tessellator.INSTANCE;

		for (int i = 0; i < this.faces.length; i++) {
			this.faces[i].render(tessellator, scale);
		}

		GL11.glEndList();
		this.compiled = true;
	}
}
