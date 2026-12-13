package argo.jdom;

import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public abstract class JsonNode {
	JsonNode() {
	}

	public abstract JsonNodeType getType();

	public abstract String getText();

	public abstract Map<JsonStringNode, JsonNode> getFields();

	public abstract List<JsonNode> getElements();

	public final String getStringValue(Object... objects) {
		return this.wrapExceptionsFor(JsonNodeSelectors.aStringNode(objects), this, objects);
	}

	public final List<JsonNode> getArrayNode(Object... objects) {
		return this.wrapExceptionsFor(JsonNodeSelectors.anArrayNode(objects), this, objects);
	}

	private <T, V extends JsonNode> T wrapExceptionsFor(JsonNodeSelector<V, T> jsonNodeSelector, V jsonNode, Object[] objects) throws JsonNodeDoesNotMatchPathElementsException {
		try {
			return (T)jsonNodeSelector.getValue(jsonNode);
		} catch (JsonNodeDoesNotMatchChainedJsonNodeSelectorException jsonNodeDoesNotMatchChainedJsonNodeSelectorException) {
			throw JsonNodeDoesNotMatchPathElementsException.jsonNodeDoesNotMatchPathElementsException(
				jsonNodeDoesNotMatchChainedJsonNodeSelectorException, objects, JsonNodeFactories.array(jsonNode)
			);
		}
	}
}
