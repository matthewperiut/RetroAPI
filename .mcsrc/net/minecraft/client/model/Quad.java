package net.minecraft.client.model;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Tessellator;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class Quad {
	public Vertex[] vertices;
	public int verticesCount = 0;
	private boolean flipNormal = false;

	public Quad(Vertex[] vertices) {
		this.vertices = vertices;
		this.verticesCount = vertices.length;
	}

	public Quad(Vertex[] vertices, int u1, int v1, int u2, int v2) {
		this(vertices);
		float f = 0.0015625F;
		float g = 0.003125F;
		vertices[0] = vertices[0].remap(u2 / 64.0F - f, v1 / 32.0F + g);
		vertices[1] = vertices[1].remap(u1 / 64.0F + f, v1 / 32.0F + g);
		vertices[2] = vertices[2].remap(u1 / 64.0F + f, v2 / 32.0F - g);
		vertices[3] = vertices[3].remap(u2 / 64.0F - f, v2 / 32.0F - g);
	}

	public void flip() {
		Vertex[] vertexs = new Vertex[this.vertices.length];

		for (int i = 0; i < this.vertices.length; i++) {
			vertexs[i] = this.vertices[this.vertices.length - i - 1];
		}

		this.vertices = vertexs;
	}

	public void render(Tessellator tessellator, float f) {
		Vec3d vec3d3 = this.vertices[1].pos.relativize(this.vertices[0].pos);
		Vec3d vec3d4 = this.vertices[1].pos.relativize(this.vertices[2].pos);
		Vec3d vec3d5 = vec3d4.crossProduct(vec3d3).normalize();
		tessellator.startQuads();
		if (this.flipNormal) {
			tessellator.normal(-((float)vec3d5.x), -((float)vec3d5.y), -((float)vec3d5.z));
		} else {
			tessellator.normal((float)vec3d5.x, (float)vec3d5.y, (float)vec3d5.z);
		}

		for (int i = 0; i < 4; i++) {
			Vertex vertex = this.vertices[i];
			tessellator.vertex((float)vertex.pos.x * f, (float)vertex.pos.y * f, (float)vertex.pos.z * f, vertex.u, vertex.v);
		}

		tessellator.draw();
	}
}
