package net.minecraft.world.storage;

import java.io.File;
import java.io.FileFilter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

class DimensionFileFilter implements FileFilter {
	public static final Pattern PATTERN = Pattern.compile("[0-9a-z]|([0-9a-z][0-9a-z])");

	private DimensionFileFilter() {
	}

	@Override
	public boolean accept(File file) {
		if (file.isDirectory()) {
			Matcher matcher = PATTERN.matcher(file.getName());
			return matcher.matches();
		} else {
			return false;
		}
	}
}
