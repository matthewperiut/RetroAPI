package com.periut.retroapi.mixin.client.ctm;

import net.minecraft.client.resource.pack.ZippedTexturePack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.zip.ZipFile;

/** The selected pack's open zip, so connected-texture rules inside it can be listed (CtmLoader). */
@Mixin(ZippedTexturePack.class)
public interface ZippedTexturePackAccessor {
	@Accessor("zip")
	ZipFile retroapi$getZip();
}
