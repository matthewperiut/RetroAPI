package net.minecraft.world.storage;

import java.io.File;
import java.io.FilenameFilter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

class DataFilenameFilter implements FilenameFilter {
	public static final Pattern PATTERN = Pattern.compile("c\\.(-?[0-9a-z]+)\\.(-?[0-9a-z]+)\\.dat");

	private DataFilenameFilter() {
	}

	@Override
	public boolean accept(File file, String s) {
		Matcher matcher = PATTERN.matcher(s);
		return matcher.matches();
	}
}
