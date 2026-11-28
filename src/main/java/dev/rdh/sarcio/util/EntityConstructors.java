package dev.rdh.sarcio.util;

import java.lang.reflect.Constructor;
import net.minecraft.world.World;

public final class EntityConstructors {
	private static final ClassValue<Constructor<?>> CACHE = new ClassValue<>() {
		@Override
		protected Constructor<?> computeValue(Class<?> type) {
			try {
				return type.getConstructor(World.class);
			} catch (NoSuchMethodException e) {
				return null;
			}
		}
	};

	private EntityConstructors() {}

	public static Constructor<?> get(Class<?> type) {
		return CACHE.get(type);
	}

	public static Constructor<?> get(Class<?> type, Class<?>[] parameterTypes) {
		if (parameterTypes != null && parameterTypes.length == 1 && parameterTypes[0] == World.class) {
			return CACHE.get(type);
		}
		return null;
	}
}
