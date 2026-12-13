package argo.jdom;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class JsonNodeSelectors {
	private JsonNodeSelectors() {
	}

	public static JsonNodeSelector<JsonNode, String> aStringNode(Object... objects) {
		return chainOn(objects, new JsonNodeSelector<>(new LeafFunctor<JsonNode, String>() {
			public boolean matchesNode(JsonNode jsonNode) {
				return JsonNodeType.STRING == jsonNode.getType();
			}

			@Override
			public String shortForm() {
				return "A short form string";
			}

			public String typeSafeApplyTo(JsonNode jsonNode) {
				return jsonNode.getText();
			}

			@Override
			public String toString() {
				return "a value that is a string";
			}
		}));
	}

	public static JsonNodeSelector<JsonNode, List<JsonNode>> anArrayNode(Object... objects) {
		return chainOn(objects, new JsonNodeSelector<>(new LeafFunctor<JsonNode, List<JsonNode>>() {
			public boolean matchesNode(JsonNode jsonNode) {
				return JsonNodeType.ARRAY == jsonNode.getType();
			}

			@Override
			public String shortForm() {
				return "A short form array";
			}

			public List<JsonNode> typeSafeApplyTo(JsonNode jsonNode) {
				return jsonNode.getElements();
			}

			@Override
			public String toString() {
				return "an array";
			}
		}));
	}

	public static JsonNodeSelector<JsonNode, Map<JsonStringNode, JsonNode>> anObjectNode(Object... objects) {
		return chainOn(objects, new JsonNodeSelector<>(new LeafFunctor<JsonNode, Map<JsonStringNode, JsonNode>>() {
			public boolean matchesNode(JsonNode jsonNode) {
				return JsonNodeType.OBJECT == jsonNode.getType();
			}

			@Override
			public String shortForm() {
				return "A short form object";
			}

			public Map<JsonStringNode, JsonNode> typeSafeApplyTo(JsonNode jsonNode) {
				return jsonNode.getFields();
			}

			@Override
			public String toString() {
				return "an object";
			}
		}));
	}

	public static JsonNodeSelector<Map<JsonStringNode, JsonNode>, JsonNode> aField(String string) {
		return aField(JsonNodeFactories.string(string));
	}

	public static JsonNodeSelector<Map<JsonStringNode, JsonNode>, JsonNode> aField(JsonStringNode jsonStringNode) {
		return new JsonNodeSelector<>(new LeafFunctor<Map<JsonStringNode, JsonNode>, JsonNode>() {
			public boolean matchesNode(Map<JsonStringNode, JsonNode> map) {
				return map.containsKey(jsonStringNode);
			}

			@Override
			public String shortForm() {
				return "\"" + jsonStringNode.getText() + "\"";
			}

			public JsonNode typeSafeApplyTo(Map<JsonStringNode, JsonNode> map) {
				return (JsonNode)map.get(jsonStringNode);
			}

			@Override
			public String toString() {
				return "a field called [\"" + jsonStringNode.getText() + "\"]";
			}
		});
	}

	public static JsonNodeSelector<JsonNode, JsonNode> anObjectNodeWithField(String string) {
		return anObjectNode().with(aField(string));
	}

	public static JsonNodeSelector<List<JsonNode>, JsonNode> anElement(int i) {
		return new JsonNodeSelector<>(new LeafFunctor<List<JsonNode>, JsonNode>() {
			public boolean matchesNode(List<JsonNode> list) {
				return list.size() > i;
			}

			@Override
			public String shortForm() {
				return Integer.toString(i);
			}

			public JsonNode typeSafeApplyTo(List<JsonNode> list) {
				return (JsonNode)list.get(i);
			}

			@Override
			public String toString() {
				return "an element at index [" + i + "]";
			}
		});
	}

	public static JsonNodeSelector<JsonNode, JsonNode> anArrayNodeWithElement(int i) {
		return anArrayNode().with(anElement(i));
	}

	private static <T> JsonNodeSelector<JsonNode, T> chainOn(Object[] objects, JsonNodeSelector<JsonNode, T> jsonNodeSelector) {
		JsonNodeSelector jsonNodeSelector2 = jsonNodeSelector;

		for (int i = objects.length - 1; i >= 0; i--) {
			if (objects[i] instanceof Integer) {
				jsonNodeSelector2 = chainedJsonNodeSelector(anArrayNodeWithElement((Integer)objects[i]), jsonNodeSelector2);
			} else {
				if (!(objects[i] instanceof String)) {
					throw new IllegalArgumentException(
						"Element ["
							+ objects[i]
							+ "] of path elements"
							+ " ["
							+ Arrays.toString(objects)
							+ "] was of illegal type ["
							+ objects[i].getClass().getCanonicalName()
							+ "]; only Integer and String are valid."
					);
				}

				jsonNodeSelector2 = chainedJsonNodeSelector(anObjectNodeWithField((String)objects[i]), jsonNodeSelector2);
			}
		}

		return jsonNodeSelector2;
	}

	private static <T, U, V> JsonNodeSelector<T, V> chainedJsonNodeSelector(JsonNodeSelector<T, U> jsonNodeSelector, JsonNodeSelector<U, V> jsonNodeSelector2) {
		return (JsonNodeSelector<T, V>)(new JsonNodeSelector<>(new ChainedFunctor(jsonNodeSelector, jsonNodeSelector2)));
	}
}
