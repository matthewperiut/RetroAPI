package argo.jdom;

import java.util.LinkedList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class JsonNodeDoesNotMatchChainedJsonNodeSelectorException extends JsonNodeDoesNotMatchJsonNodeSelectorException {
	final Functor failedNode;
	final List<JsonNodeSelector> failPath;

	static JsonNodeDoesNotMatchJsonNodeSelectorException createJsonNodeDoesNotMatchJsonNodeSelectorException(Functor functor) {
		return new JsonNodeDoesNotMatchChainedJsonNodeSelectorException(functor, new LinkedList());
	}

	static JsonNodeDoesNotMatchJsonNodeSelectorException createChainedJsonNodeDoesNotMatchJsonNodeSelectorException(
		JsonNodeDoesNotMatchChainedJsonNodeSelectorException jsonNodeDoesNotMatchChainedJsonNodeSelectorException, JsonNodeSelector jsonNodeSelector
	) {
		LinkedList linkedList = new LinkedList<>(jsonNodeDoesNotMatchChainedJsonNodeSelectorException.failPath);
		linkedList.add(jsonNodeSelector);
		return new JsonNodeDoesNotMatchChainedJsonNodeSelectorException(jsonNodeDoesNotMatchChainedJsonNodeSelectorException.failedNode, linkedList);
	}

	static JsonNodeDoesNotMatchJsonNodeSelectorException createUnchainedJsonNodeDoesNotMatchJsonNodeSelectorException(
		JsonNodeDoesNotMatchChainedJsonNodeSelectorException jsonNodeDoesNotMatchChainedJsonNodeSelectorException, JsonNodeSelector jsonNodeSelector
	) {
		LinkedList linkedList = new LinkedList();
		linkedList.add(jsonNodeSelector);
		return new JsonNodeDoesNotMatchChainedJsonNodeSelectorException(jsonNodeDoesNotMatchChainedJsonNodeSelectorException.failedNode, linkedList);
	}

	private JsonNodeDoesNotMatchChainedJsonNodeSelectorException(Functor functor, List list) {
		super("Failed to match any JSON node at [" + getShortFormFailPath(list) + "]");
		this.failedNode = functor;
		this.failPath = list;
	}

	static String getShortFormFailPath(List<JsonNodeSelector> list) {
		StringBuilder stringBuilder = new StringBuilder();

		for (int i = list.size() - 1; i >= 0; i--) {
			stringBuilder.append(((JsonNodeSelector)list.get(i)).shortForm());
			if (i != 0) {
				stringBuilder.append(".");
			}
		}

		return stringBuilder.toString();
	}

	@Override
	public String toString() {
		return "JsonNodeDoesNotMatchJsonNodeSelectorException{failedNode=" + this.failedNode + ", failPath=" + this.failPath + '}';
	}
}
