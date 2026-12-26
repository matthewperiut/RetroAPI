package com.periut.retrotweaks.mixin.auth.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import org.spongepowered.asm.mixin.Shadow;
import com.periut.retrotweaks.feature.auth.skin.data.ModelPartData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.Quad;
import net.minecraft.client.model.Vertex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(ModelPart.class)
public abstract class ModelPartMixin implements ModelPartData {
    @Shadow private Quad[] faces;
    @Shadow private int u;
    @Shadow private int v;
    @Shadow public boolean mirror;

    @Unique
    private int textureWidth = 64;

    @Unique
    private int textureHeight = 32;

    @WrapOperation(method = "addCuboid(FFFIIIF)V", at = @At(value = "NEW", target = "([Lnet/minecraft/client/model/Vertex;IIII)Lnet/minecraft/client/model/Quad;"))
    private Quad redirectQuad(Vertex[] vertices, int u1, int v1, int u2, int v2, Operation<Quad> original) {
        Quad quad = new Quad(vertices);

        vertices[0] = vertices[0].remap((float) u2 / textureWidth, (float) v1 / textureHeight);
        vertices[1] = vertices[1].remap((float) u1 / textureWidth, (float) v1 / textureHeight);
        vertices[2] = vertices[2].remap((float) u1 / textureWidth, (float) v2 / textureHeight);
        vertices[3] = vertices[3].remap((float) u2 / textureWidth, (float) v2 / textureHeight);

        return quad;
    }

    /**
     * A mod that brings its own texture sizes makes the faces past the hook above, for 64x32, which stretches a
     * 64x64 skin over the wrong parts. A part that was given another size is mapped by that size again.
     */
    @WrapMethod(method = "addCuboid(FFFIIIF)V")
    private void retrotweaks$mapBySize(float x, float y, float z, int w, int h, int d, float dilation, Operation<Void> original) {
        original.call(x, y, z, w, h, d, dilation);
        if (textureWidth == 64 && textureHeight == 32) return;
        int[][] uv = {
            {d + w, d, d + w + d, d + h}, {0, d, d, d + h}, {d, 0, d + w, d},
            {d + w, 0, d + w + w, d}, {d, d, d + w, d + h}, {d + w + d, d, d + w + d + w, d + h}};
        for (int i = 0; i < uv.length && i < faces.length; i++) {
            Vertex[] corners = faces[i].vertices;
            for (int c = 0; c < 4; c++) {
                int at = mirror ? 3 - c : c; // a mirrored face is turned round
                corners[at] = corners[at].remap((u + uv[i][c == 0 || c == 3 ? 2 : 0]) / (float) textureWidth,
                    (v + uv[i][c < 2 ? 1 : 3]) / (float) textureHeight);
            }
        }
    }

    public int getTextureWidth() {
        return textureWidth;
    }

    public void setTextureWidth(int textureWidth) {
        this.textureWidth = textureWidth;
    }

    public int getTextureHeight() {
        return textureHeight;
    }

    public void setTextureHeight(int textureHeight) {
        this.textureHeight = textureHeight;
    }
}
