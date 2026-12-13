package com.periut.retroapi.world;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;

/**
 * Offline check: {@link RetroWorlds#unwrap} on a dedicated server. The classes are loaded again in a loader that
 * hides {@code net.minecraft.world.WorldRegion} (the server jar does not have it) and unwrap gets a BlockView that
 * is not a World. It must answer null, not throw NoClassDefFoundError. The same loader is first shown to fail on
 * the unguarded path, so the check cannot pass by not hiding anything. Run by `check`.
 */
public final class RetroWorldsSideTest {
	private static final String CLIENT_ONLY = "net.minecraft.world.WorldRegion";

	public static void main(String[] args) throws Exception {
		List<URL> urls = new ArrayList<>();
		for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) urls.add(new File(entry).toURI().toURL());
		try (URLClassLoader server = new URLClassLoader(urls.toArray(new URL[0]), ClassLoader.getPlatformClassLoader()) {
			@Override
			protected Class<?> findClass(String name) throws ClassNotFoundException {
				if (CLIENT_ONLY.equals(name)) throw new ClassNotFoundException(name);
				return super.findClass(name);
			}
		}) {
			Class<?> blockView = Class.forName("net.minecraft.world.BlockView", false, server);
			Object view = Proxy.newProxyInstance(server, new Class<?>[] { blockView }, (proxy, method, a) -> {
				if (method.getDeclaringClass() == Object.class) return method.getName().equals("equals") ? proxy == a[0] : method.getName().equals("hashCode") ? 0 : "view";
				throw new AssertionError("unwrap read the view: " + method);
			});

			// the unguarded path does reach the hidden class
			Method region = Class.forName(RetroWorlds.class.getName() + "$RegionUnwrap", true, server).getDeclaredMethod("tryUnwrap", blockView);
			region.setAccessible(true);
			try {
				region.invoke(null, view);
				throw new AssertionError("WorldRegion was not hidden: the check below would prove nothing");
			} catch (InvocationTargetException e) {
				if (!(e.getCause() instanceof NoClassDefFoundError)) throw e;
			}

			Class<?> worlds = Class.forName(RetroWorlds.class.getName(), true, server);
			Object world = worlds.getMethod("unwrap", blockView).invoke(null, view);
			if (world != null) throw new AssertionError("unwrap(non-World view) on a server = " + world + ", expected null");
			if (worlds.getMethod("unwrap", blockView).invoke(null, (Object) null) != null) throw new AssertionError("unwrap(null) != null");
		}
		System.out.println("RetroWorldsSideTest: unwrap on a server without client classes returns null: OK");
	}
}
