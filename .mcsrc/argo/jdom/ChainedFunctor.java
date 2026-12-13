package argo.jdom;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class ChainedFunctor<T, U, V> implements Functor<T, V> {
	private final JsonNodeSelector<T, U> parentJsonNodeSelector;
	private final JsonNodeSelector<U, V> childJsonNodeSelector;

	ChainedFunctor(JsonNodeSelector jsonNodeSelector, JsonNodeSelector jsonNodeSelector2) {
		this.parentJsonNodeSelector = jsonNodeSelector;
		this.childJsonNodeSelector = jsonNodeSelector2;
	}

	@Override
	public boolean matchesNode(Object object) {
		return this.parentJsonNodeSelector.matches((T)object) && this.childJsonNodeSelector.matches(this.parentJsonNodeSelector.getValue((T)object));
	}

	@Override
	public Object applyTo(Object object) {
		Object object2;
		try {
			object2 = this.parentJsonNodeSelector.getValue((T)object);
		} catch (JsonNodeDoesNotMatchChainedJsonNodeSelectorException jsonNodeDoesNotMatchChainedJsonNodeSelectorException4) {
			throw JsonNodeDoesNotMatchChainedJsonNodeSelectorException.createUnchainedJsonNodeDoesNotMatchJsonNodeSelectorException(
				jsonNodeDoesNotMatchChainedJsonNodeSelectorException4, this.parentJsonNodeSelector
			);
		}

		try {
			return this.childJsonNodeSelector.getValue((U)object2);
		} catch (JsonNodeDoesNotMatchChainedJsonNodeSelectorException jsonNodeDoesNotMatchChainedJsonNodeSelectorException7) {
			throw JsonNodeDoesNotMatchChainedJsonNodeSelectorException.createChainedJsonNodeDoesNotMatchJsonNodeSelectorException(
				jsonNodeDoesNotMatchChainedJsonNodeSelectorException7, this.parentJsonNodeSelector
			);
		}
	}

	@Override
	public String shortForm() {
		return this.childJsonNodeSelector.shortForm();
	}

	@Override
	public String toString() {
		return this.parentJsonNodeSelector.toString() + ", with " + this.childJsonNodeSelector.toString();
	}
}
