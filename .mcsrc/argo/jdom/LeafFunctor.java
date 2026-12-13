package argo.jdom;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
abstract class LeafFunctor<T, V> implements Functor<T, V> {
	@Override
	public final Object applyTo(Object object) {
		if (!this.matchesNode((T)object)) {
			throw JsonNodeDoesNotMatchChainedJsonNodeSelectorException.createJsonNodeDoesNotMatchJsonNodeSelectorException(this);
		} else {
			return this.typeSafeApplyTo((T)object);
		}
	}

	protected abstract V typeSafeApplyTo(T object);
}
