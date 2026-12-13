package net.minecraft.util;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class CharacterUtils {
	public static final String VALID_CHARACTERS = loadValidCharacters();
	public static final char[] INVALID_CHARS_WORLD_NAME = new char[]{'/', '\n', '\r', '\t', '\u0000', '\f', '`', '?', '*', '\\', '<', '>', '|', '"', ':'};

	private static String loadValidCharacters() {
		String string0 = "";

		try {
			BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(CharacterUtils.class.getResourceAsStream("/font.txt"), "UTF-8"));
			String string3 = "";

			while ((string3 = bufferedReader.readLine()) != null) {
				if (!string3.startsWith("#")) {
					string0 = string0 + string3;
				}
			}

			bufferedReader.close();
		} catch (Exception object) {
		}

		return string0;
	}
}
