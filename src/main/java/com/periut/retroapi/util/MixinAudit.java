package com.periut.retroapi.util;

import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.FabricUtil;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.IMixinConfig;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Applies every pending mixin of EVERY mod at startup, so a broken one is reported in the first seconds
 * instead of crashing the game when some screen, renderer or entity first loads its target class.
 *
 * <p>Mixin applies lazily: a client mixin whose {@code @At} no longer matches, an accessor naming a field
 * that is not there, a {@code @Shadow} with the wrong owner, all compile and all launch; the crash comes
 * the moment the target class is loaded, which for a render or GUI class can be an hour into a session.
 * This asks Mixin which targets it is still waiting for (every selected config, every mod, this side
 * only), defines each with {@code initialize = false} so no static initializer runs, and logs every
 * failure with the mod and config that owns it.
 *
 * <p>Controlled by {@code -Dretroapi.mixinAudit}:
 * <ul>
 * <li>unset: on in a development environment ({@code runClient}/{@code runServer}), off in production;</li>
 * <li>{@code true}: on, failures are logged;</li>
 * <li>{@code strict}: on, and any failure throws after the report (CI, smoke runs);</li>
 * <li>{@code false}: off.</li>
 * </ul>
 * It runs once, when the client (or the dedicated server) reports ready, after every mod has initialised.
 */
public final class MixinAudit {
	private static final Logger LOGGER = LogManager.getLogger("RetroAPI/MixinAudit");
	public static final String PROPERTY = "retroapi.mixinAudit";

	private static boolean ran;

	private MixinAudit() {}

	/** Whether the audit is on for this launch. */
	public static boolean enabled() {
		String value = System.getProperty(PROPERTY);
		if (value == null || value.isEmpty()) {
			return FabricLoader.getInstance().isDevelopmentEnvironment();
		}
		return !"false".equalsIgnoreCase(value) && !"off".equalsIgnoreCase(value);
	}

	private static boolean strict() {
		return "strict".equalsIgnoreCase(System.getProperty(PROPERTY));
	}

	/** Runs the audit if it is enabled and has not run yet. Safe to call from both entrypoints. */
	public static synchronized void runIfEnabled() {
		if (ran || !enabled()) {
			return;
		}
		ran = true;
		Result result;
		try {
			result = run(MixinAudit.class.getClassLoader());
		} catch (Throwable t) {
			// The audit reads Mixin internals; a Mixin upgrade must not cost anyone a launch.
			LOGGER.warn("Mixin audit unavailable on this Mixin version ({}); skipped", t.toString());
			return;
		}
		result.log();
		if (strict() && !result.failures.isEmpty()) {
			throw new IllegalStateException("Mixin audit (-D" + PROPERTY + "=strict): "
				+ result.failures.size() + " mixin target(s) failed to apply; see the log above");
		}
	}

	/** What an audit found. */
	public static final class Result {
		public int configs;
		public int targets;
		public int applied;
		/** target -> "modid (config): error" */
		public final Map<String, String> failures = new TreeMap<>();
		/** target -> owning configs, for targets that exist only on the other side. */
		public final Map<String, String> wrongSide = new TreeMap<>();
		/** target -> owning configs, for targets that are not on the classpath at all. */
		public final Map<String, String> absent = new TreeMap<>();
		/** target -> owning configs, for classes already loaded before their mixins could apply. */
		public final Map<String, String> notApplied = new TreeMap<>();

		void log() {
			boolean clean = failures.isEmpty() && notApplied.isEmpty();
			String summary = String.format("Mixin audit: %d pending target(s) from %d config(s); %d applied, %d FAILED"
					+ "%s%s%s", targets, configs, applied, failures.size(),
				wrongSide.isEmpty() ? "" : ", " + wrongSide.size() + " other-side only",
				absent.isEmpty() ? "" : ", " + absent.size() + " missing",
				notApplied.isEmpty() ? "" : ", " + notApplied.size() + " loaded too early");
			if (clean) {
				LOGGER.debug(summary);
			} else {
				LOGGER.error(summary);
			}
			failures.forEach((target, why) ->
				LOGGER.error("  FAILED {} <- {}", target, why));
			notApplied.forEach((target, who) ->
				LOGGER.error("  NOT APPLIED {} <- {}: the class was loaded before these mixins could apply", target, who));
			wrongSide.forEach((target, who) ->
				LOGGER.warn("  OTHER SIDE {} <- {}: a mixin in the common \"mixins\" list targets a class this side does not have; "
					+ "move it to \"client\"/\"server\"", target, who));
			absent.forEach((target, who) ->
				LOGGER.warn("  MISSING {} <- {}: target class not found", target, who));
		}
	}

	/** Force-applies every pending mixin target through {@code loader}. */
	public static Result run(ClassLoader loader) throws ReflectiveOperationException {
		Result result = new Result();
		Map<String, List<String>> owners = new LinkedHashMap<>();
		Map<Object, Collection<String>> unhandledByConfig = new LinkedHashMap<>();

		for (Object config : configs()) {
			result.configs++;
			Collection<String> unhandled = unhandledTargets(config);
			unhandledByConfig.put(config, unhandled);
			String who = describe(config);
			for (String target : unhandled) {
				owners.computeIfAbsent(target, k -> new ArrayList<>()).add(who);
			}
		}
		result.targets = owners.size();

		for (Map.Entry<String, List<String>> entry : owners.entrySet()) {
			String binary = entry.getKey().replace('/', '.');
			String who = String.join(", ", entry.getValue());
			try {
				Class.forName(binary, false, loader);
				result.applied++;
			} catch (ClassNotFoundException e) {
				result.absent.put(binary, who);
			} catch (Throwable t) {
				if (isWrongSide(t)) {
					result.wrongSide.put(binary, who);
				} else {
					result.failures.put(binary, who + ": " + chain(t));
					LOGGER.debug("Mixin audit: {} failed", binary, t);
				}
			}
		}

		// Whatever is still unhandled after being loaded was defined before its config was ready (or was
		// loaded by another classloader): its mixins are silently missing.
		for (Map.Entry<Object, Collection<String>> entry : unhandledByConfig.entrySet()) {
			for (String target : unhandledTargets(entry.getKey())) {
				String binary = target.replace('/', '.');
				if (!result.failures.containsKey(binary) && !result.absent.containsKey(binary)
						&& !result.wrongSide.containsKey(binary)) {
					result.applied--;
					result.notApplied.merge(binary, describe(entry.getKey()), (a, b) -> a + ", " + b);
				}
			}
		}
		if (result.applied < 0) {
			result.applied = 0;
		}
		return result;
	}

	// --- Mixin internals --------------------------------------------------------------------------------

	/** The processor's selected configs ({@code MixinProcessor.configs}). */
	private static List<?> configs() throws ReflectiveOperationException {
		Object transformer = MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
		if (transformer == null) {
			throw new IllegalStateException("no active mixin transformer");
		}
		Object processor = fieldOfType(transformer, "MixinProcessor");
		Field configs = processor.getClass().getDeclaredField("configs");
		configs.setAccessible(true);
		return new ArrayList<>((List<?>) configs.get(processor));
	}

	@SuppressWarnings("unchecked")
	private static Collection<String> unhandledTargets(Object config) throws ReflectiveOperationException {
		Method method = config.getClass().getDeclaredMethod("getUnhandledTargets");
		method.setAccessible(true);
		return new ArrayList<>((Set<String>) method.invoke(config));
	}

	private static Object fieldOfType(Object owner, String simpleTypeName) throws ReflectiveOperationException {
		for (Class<?> c = owner.getClass(); c != null; c = c.getSuperclass()) {
			for (Field field : c.getDeclaredFields()) {
				if (field.getType().getSimpleName().equals(simpleTypeName)) {
					field.setAccessible(true);
					return field.get(owner);
				}
			}
		}
		throw new NoSuchFieldException(simpleTypeName + " in " + owner.getClass().getName());
	}

	private static String describe(Object config) {
		if (config instanceof IMixinConfig mixinConfig) {
			String modId = FabricUtil.getModId(mixinConfig);
			return modId + " (" + mixinConfig.getName() + ")";
		}
		return String.valueOf(config);
	}

	/** Fabric's env stripping: "Cannot load class X in environment type CLIENT". */
	private static boolean isWrongSide(Throwable t) {
		for (Throwable c = t; c != null; c = c.getCause() == c ? null : c.getCause()) {
			String message = c.getMessage();
			if (message != null && message.contains("in environment type")) {
				return true;
			}
		}
		return false;
	}

	/** Mixin nests the useful message a few causes deep; put the chain on one line. */
	private static String chain(Throwable t) {
		StringBuilder sb = new StringBuilder();
		for (Throwable c = t; c != null && sb.length() < 800; c = c.getCause() == c ? null : c.getCause()) {
			if (sb.length() > 0) {
				sb.append(" | caused by ");
			}
			sb.append(c.getClass().getSimpleName()).append(": ").append(c.getMessage());
		}
		return sb.toString();
	}
}
