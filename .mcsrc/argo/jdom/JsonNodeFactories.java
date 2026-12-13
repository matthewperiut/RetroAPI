package argo.jdom;

import java.util.Arrays;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class JsonNodeFactories {
	private JsonNodeFactories() {
	}

	public static JsonNode nullNode() {
		return JsonConstants.NULL;
	}

	public static JsonNode trueNode() {
		return JsonConstants.TRUE;
	}

	public static JsonNode falseNode() {
		return JsonConstants.FALSE;
	}

	public static JsonStringNode string(String string) {
		return new JsonStringNode(string);
	}

	public static JsonNode number(String string) {
		return new JsonNumberNode(string);
	}

	public static JsonRootNode array(Iterable<JsonNode> iterable) {
		return new JsonArray(iterable);
	}

	public static JsonRootNode array(JsonNode... jsonNodes) {
		return array(Arrays.asList(jsonNodes));
	}

	public static JsonRootNode object(Map<JsonStringNode, JsonNode> map) {
		return new JsonObject(map);
	}
}
