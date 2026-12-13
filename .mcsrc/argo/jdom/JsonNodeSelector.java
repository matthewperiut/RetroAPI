package argo.jdom;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class JsonNodeSelector<T, U> {
	final Functor<T, U> valueGetter;

	JsonNodeSelector(Functor functor) {
		this.valueGetter = functor;
	}

	public boolean matches(T object) {
		return this.valueGetter.matchesNode((T)object);
	}

	public U getValue(T object) {
		return this.valueGetter.applyTo((T)object);
	}

	public <V> JsonNodeSelector<T, V> with(JsonNodeSelector<U, V> jsonNodeSelector) {
		return (JsonNodeSelector<T, V>)(new JsonNodeSelector<>(new ChainedFunctor(this, jsonNodeSelector)));
	}

	String shortForm() {
		return this.valueGetter.shortForm();
	}

	@Override
	public String toString() {
		return this.valueGetter.toString();
	}
}
