package net.minecraft.util.crash;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.ornithemc.osl.crashreports.impl.crash.CrashReportExtensionImpl;

@Environment(EnvType.CLIENT)
public class CrashReport implements CrashReportExtensionImpl {
	public final String description;
	public final Throwable exception;

	public CrashReport(String description, Throwable exception) {
		this.description = description;
		this.exception = exception;
	}
}
