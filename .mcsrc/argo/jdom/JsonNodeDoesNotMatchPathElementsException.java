package argo.jdom;

import argo.format.CompactJsonFormatter;
import argo.format.JsonFormatter;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class JsonNodeDoesNotMatchPathElementsException extends JsonNodeDoesNotMatchJsonNodeSelectorException {
	private static final JsonFormatter JSON_FORMATTER = new CompactJsonFormatter();

	static JsonNodeDoesNotMatchPathElementsException jsonNodeDoesNotMatchPathElementsException(
		JsonNodeDoesNotMatchChainedJsonNodeSelectorException jsonNodeDoesNotMatchChainedJsonNodeSelectorException, Object[] objects, JsonRootNode jsonRootNode
	) {
		return new JsonNodeDoesNotMatchPathElementsException(jsonNodeDoesNotMatchChainedJsonNodeSelectorException, objects, jsonRootNode);
	}

	private JsonNodeDoesNotMatchPathElementsException(
		JsonNodeDoesNotMatchChainedJsonNodeSelectorException jsonNodeDoesNotMatchChainedJsonNodeSelectorException, Object[] objects, JsonRootNode jsonRootNode
	) {
		super(formatMessage(jsonNodeDoesNotMatchChainedJsonNodeSelectorException, objects, jsonRootNode));
	}

	private static String formatMessage(
		JsonNodeDoesNotMatchChainedJsonNodeSelectorException jsonNodeDoesNotMatchChainedJsonNodeSelectorException, Object[] objects, JsonRootNode jsonRootNode
	) {
		return "Failed to find "
			+ jsonNodeDoesNotMatchChainedJsonNodeSelectorException.failedNode.toString()
			+ " at ["
			+ JsonNodeDoesNotMatchChainedJsonNodeSelectorException.getShortFormFailPath(jsonNodeDoesNotMatchChainedJsonNodeSelectorException.failPath)
			+ "] while resolving ["
			+ commaSeparate(objects)
			+ "] in "
			+ JSON_FORMATTER.format(jsonRootNode)
			+ ".";
	}

	private static String commaSeparate(Object[] objects) {
		StringBuilder stringBuilder = new StringBuilder();
		int i = 1;

		for (Object object : objects) {
			if (i == 0) {
				stringBuilder.append(".");
			}

			i = 0;
			if (object instanceof String) {
				stringBuilder.append("\"").append(object).append("\"");
			} else {
				stringBuilder.append(object);
			}
		}

		return stringBuilder.toString();
	}
}
