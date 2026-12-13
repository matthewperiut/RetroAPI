package argo.jdom;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
interface Functor<T, V> {
	boolean matchesNode(T object);

	V applyTo(T object);

	String shortForm();
}
