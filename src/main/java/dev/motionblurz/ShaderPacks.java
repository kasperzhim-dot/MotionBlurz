package dev.motionblurz;

import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Method;

/** Asks Iris, if installed, whether a shader pack is active. */
final class ShaderPacks {
	private static Object api;
	private static Method inUse;

	static {
		if (FabricLoader.getInstance().isModLoaded("iris")) {
			try {
				Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
				api = type.getMethod("getInstance").invoke(null);
				inUse = type.getMethod("isShaderPackInUse");
			} catch (ReflectiveOperationException ignored) {
				api = null;
			}
		}
	}

	static boolean inUse() {
		try {
			return api != null && (boolean) inUse.invoke(api);
		} catch (ReflectiveOperationException e) {
			return false;
		}
	}
}
