package net.minecraft.client.resource.pack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;

@Environment(EnvType.CLIENT)
public class TexturePacks {
	private List<TexturePack> availablePacks = new ArrayList<>();
	private TexturePack defaultPack = new BuiltInTexturePack();
	public TexturePack selected;
	private Map<String, TexturePack> availablePacksByKey = new HashMap<>();
	private Minecraft minecraft;
	private File dir;
	private String selectedName;

	public TexturePacks(Minecraft minecraft, File gameDir) {
		this.minecraft = minecraft;
		this.dir = new File(gameDir, "texturepacks");
		if (!this.dir.exists()) {
			this.dir.mkdirs();
		}

		this.selectedName = minecraft.options.skin;
		this.reload();
		this.selected.open();
	}

	public boolean select(TexturePack pack) {
		if (pack == this.selected) {
			return false;
		}

		this.selected.close();
		this.selectedName = pack.name;
		this.selected = pack;
		this.minecraft.options.skin = this.selectedName;
		this.minecraft.options.save();
		this.selected.open();
		return true;
	}

	public void reload() {
		ArrayList arrayList = new ArrayList();
		this.selected = null;
		arrayList.add(this.defaultPack);
		if (this.dir.exists() && this.dir.isDirectory()) {
			File[] files2 = this.dir.listFiles();

			for (File file : files2) {
				if (file.isFile() && file.getName().toLowerCase().endsWith(".zip")) {
					String string = file.getName() + ":" + file.length() + ":" + file.lastModified();

					try {
						if (!this.availablePacksByKey.containsKey(string)) {
							ZippedTexturePack zippedTexturePack = new ZippedTexturePack(file);
							zippedTexturePack.key = string;
							this.availablePacksByKey.put(string, zippedTexturePack);
							zippedTexturePack.load(this.minecraft);
						}

						TexturePack texturePack11 = this.availablePacksByKey.get(string);
						if (texturePack11.name.equals(this.selectedName)) {
							this.selected = texturePack11;
						}

						arrayList.add(texturePack11);
					} catch (IOException iOException) {
						iOException.printStackTrace();
					}
				}
			}
		}

		if (this.selected == null) {
			this.selected = this.defaultPack;
		}

		this.availablePacks.removeAll(arrayList);

		for (TexturePack texturePack5 : this.availablePacks) {
			texturePack5.unload(this.minecraft);
			this.availablePacksByKey.remove(texturePack5.key);
		}

		this.availablePacks = arrayList;
	}

	public List<TexturePack> getAvailable() {
		return new ArrayList<>(this.availablePacks);
	}
}
